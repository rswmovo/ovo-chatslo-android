/* ovophp_jni.c —— 把内置 PHP 解释器（纯 C）接到 Android/Java 上。
   Java 侧 com.ovo.chats.PhpBridge 调 nativeRun 拿正文和响应头。 */
#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include <stdio.h>
#include <signal.h>
#include <setjmp.h>
#include <unistd.h>
#include "php.h"

static JavaVM *g_vm = NULL;
static jclass g_bridge = NULL;
static jmethodID g_http = NULL;

static sigjmp_buf g_jmp;
static volatile sig_atomic_t g_in_php = 0;
static volatile int g_sig = 0;

static void crash_handler(int sig) {
    if (g_in_php) {
        g_sig = sig;
        g_in_php = 0;
        siglongjmp(g_jmp, 1);
    }
    signal(sig, SIG_DFL);
    raise(sig);
}

/* PHP 里的 curl / file_get_contents(http) 走这里，落到 Java 的 HttpURLConnection */
static char *ovo_http(const char *url, const char *post, const char *ctype,
                      const char *extra, int *status) {
    if (!g_vm || !g_bridge || !g_http || !url) return NULL;
    JNIEnv *env = NULL;
    int attached = 0;
    if ((*g_vm)->GetEnv(g_vm, (void **) &env, JNI_VERSION_1_6) != JNI_OK) {
        if ((*g_vm)->AttachCurrentThread(g_vm, &env, NULL) != JNI_OK) return NULL;
        attached = 1;
    }
    jstring ju = (*env)->NewStringUTF(env, url);
    jstring jp = post ? (*env)->NewStringUTF(env, post) : NULL;
    jstring jc = ctype ? (*env)->NewStringUTF(env, ctype) : NULL;
    jstring je = extra ? (*env)->NewStringUTF(env, extra) : NULL;
    jstring out = (jstring) (*env)->CallStaticObjectMethod(g_bridge, g_http, ju, jp, jc, je);
    char *ret = NULL;
    if (out) {
        const char *s = (*env)->GetStringUTFChars(env, out, NULL);
        if (s) { ret = strdup(s); (*env)->ReleaseStringUTFChars(env, out, s); }
        (*env)->DeleteLocalRef(env, out);
    }
    if (ju) (*env)->DeleteLocalRef(env, ju);
    if (jp) (*env)->DeleteLocalRef(env, jp);
    if (jc) (*env)->DeleteLocalRef(env, jc);
    if (je) (*env)->DeleteLocalRef(env, je);
    if (attached) (*g_vm)->DetachCurrentThread(g_vm);
    if (status) *status = ret ? 200 : 0;
    return ret;
}

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved) {
    g_vm = vm;
    JNIEnv *env = NULL;
    if ((*vm)->GetEnv(vm, (void **) &env, JNI_VERSION_1_6) != JNI_OK) return JNI_ERR;
    jclass c = (*env)->FindClass(env, "com/ovo/chats/PhpBridge");
    if (c) {
        g_bridge = (jclass) (*env)->NewGlobalRef(env, c);
        g_http = (*env)->GetStaticMethodID(env, c, "httpFetch",
                "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;");
    }
    php_set_http_hook(ovo_http);
    return JNI_VERSION_1_6;
}

static char *to_c(JNIEnv *env, jbyteArray a, size_t *len, int *mustFree) {
    *mustFree = 0;
    *len = 0;
    if (!a) return NULL;
    jsize n = (*env)->GetArrayLength(env, a);
    char *p = malloc((size_t) n + 1);
    if (!p) return NULL;
    (*env)->GetByteArrayRegion(env, a, 0, n, (jbyte *) p);
    p[n] = 0;
    *len = (size_t) n;
    *mustFree = 1;
    return p;
}

static const char *cs(JNIEnv *env, jstring s) {
    return s ? (*env)->GetStringUTFChars(env, s, NULL) : NULL;
}

/* 返回 {正文, 额外响应头} */
JNIEXPORT jobjectArray JNICALL
Java_com_ovo_chats_PhpBridge_nativeRun(JNIEnv *env, jclass cls, jbyteArray jsrc,
                                       jstring jquery, jbyteArray jpost, jstring jctype,
                                       jstring jcookie, jstring jroot, jstring jpath,
                                       jstring jmethod) {
    size_t slen = 0, plen = 0;
    int f1 = 0, f2 = 0;
    char *src = to_c(env, jsrc, &slen, &f1);
    char *post = to_c(env, jpost, &plen, &f2);

    const char *query = cs(env, jquery);
    const char *ctype = cs(env, jctype);
    const char *cookie = cs(env, jcookie);
    const char *root = cs(env, jroot);
    const char *path = cs(env, jpath);
    const char *method = cs(env, jmethod);

    PhpReq pr;
    memset(&pr, 0, sizeof pr);
    pr.query = query;
    pr.post = post;
    pr.post_len = plen;
    pr.content_type = ctype;
    pr.cookie = cookie;
    pr.root = root;
    pr.path = path;
    pr.method = method;

    char *hdrs = NULL;
    char *out = NULL;

    g_sig = 0;
    struct sigaction sa, old_segv, old_bus, old_abrt;
    memset(&sa, 0, sizeof sa);
    sa.sa_handler = crash_handler;
    sigemptyset(&sa.sa_mask);
    sigaction(SIGSEGV, &sa, &old_segv);
    sigaction(SIGBUS, &sa, &old_bus);
    sigaction(SIGABRT, &sa, &old_abrt);

    if (sigsetjmp(g_jmp, 1) == 0) {
        g_in_php = 1;
        out = php_run(src ? src : "", slen, &pr, &hdrs);
        g_in_php = 0;
    } else {
        if (out) { free(out); out = NULL; }
        if (hdrs) { free(hdrs); hdrs = NULL; }
    }
    sigaction(SIGSEGV, &old_segv, NULL);
    sigaction(SIGBUS, &old_bus, NULL);
    sigaction(SIGABRT, &old_abrt, NULL);

    char note[256];
    note[0] = 0;
    if (g_sig) snprintf(note, sizeof note,
            "这段 PHP 踩内存崩了（信号 %d），已经拦下，App 没退出。把脚本改简单点再试。", g_sig);

    if (out == NULL && !g_sig) {
        out = strdup("");
    }

    jobjectArray arr = (*env)->NewObjectArray(env, 2, (*env)->FindClass(env, "java/lang/String"), NULL);
    jstring a0 = (*env)->NewStringUTF(env, out ? out : note);
    jstring a1 = (*env)->NewStringUTF(env, hdrs ? hdrs : "");
    (*env)->SetObjectArrayElement(env, arr, 0, a0);
    (*env)->SetObjectArrayElement(env, arr, 1, a1);

    if (out) free(out);
    if (hdrs) free(hdrs);
    if (f1 && src) free(src);
    if (f2 && post) free(post);
    if (query) (*env)->ReleaseStringUTFChars(env, jquery, query);
    if (ctype) (*env)->ReleaseStringUTFChars(env, jctype, ctype);
    if (cookie) (*env)->ReleaseStringUTFChars(env, jcookie, cookie);
    if (root) (*env)->ReleaseStringUTFChars(env, jroot, root);
    if (path) (*env)->ReleaseStringUTFChars(env, jpath, path);
    if (method) (*env)->ReleaseStringUTFChars(env, jmethod, method);
    return arr;
}
