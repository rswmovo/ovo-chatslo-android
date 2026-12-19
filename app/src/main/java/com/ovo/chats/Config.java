package com.ovo.chats;

public final class Config {
    public static final String API_BASE = "https://a9dff57310a1c009a.app.workbuddy.host/api";
    public static final String ORIGIN = "https://a9dff57310a1c009a.app.workbuddy.host";
    public static final String SHARE_CODE = "2AADU6GCOD";

    /** 服务端返回的多半是相对路径，统一补成绝对地址 */
    public static String mediaUrl(String url) {
        if (url == null) return "";
        String u = url.trim();
        if (u.isEmpty()) return "";
        if (u.contains("lloo.xo.je")) u = u.replace("lloo.xo.je", "a9dff57310a1c009a.app.workbuddy.host");
        if (u.startsWith("http://") || u.startsWith("https://")
                || u.startsWith("content://") || u.startsWith("file:")
                || u.startsWith("android.resource")) return u;
        if (u.startsWith("//")) return "https:" + u;
        if (u.startsWith("/")) return ORIGIN + u;
        return ORIGIN + "/" + u;
    }
    public static final String VERSION = "3.0.30";
    public static final int VERSION_CODE = 430;

    public static final String CLIENT_KEY = "OVO-CLIENT-9f3a7c1e5b284d06a7c3e1f0b95d4821";

    /** 站长账号：在群里无论什么角色都挂「站长」标签 */
    public static final int WEBMASTER = 1;
    public static final int WEBMASTER_COLOR = 0xFFEBA833;

    private Config() {}
}
