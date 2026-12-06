package com.ovo.chats;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 用户守则 + 隐私政策，与 iOS 版文案一致 */
public final class Legal {

    public static final String KEY = "lg.legal.agreed";

    private Legal() {}

    public static boolean agreed() {
        return App.prefs().getBoolean(KEY, false);
    }

    public static void setAgreed(boolean v) {
        App.prefs().edit().putBoolean(KEY, v).apply();
    }

    public static String rules() {
        return "ovo-chatslo 用户守则\n\n"
            + "本守则依据《中华人民共和国网络安全法》《互联网信息服务管理办法》《网络信息内容生态治理规定》"
            + "《中华人民共和国民法典》《中华人民共和国未成年人保护法》等法律法规制定。你注册、登录或使用本应用，"
            + "即表示已阅读并同意本守则全部条款。\n\n"
            + "一、账号与身份\n"
            + "1. 你应使用真实、合法的信息注册账号，不得冒用他人身份、不得批量注册或买卖账号。\n"
            + "2. 账号及密码由你自行保管，因保管不善造成的损失由你自行承担。\n"
            + "3. 发现账号被盗用，应立即修改密码并通过应用内反馈渠道告知我们。\n\n"
            + "二、内容规范\n"
            + "1. 禁止发布、传播含有下列内容的信息：危害国家安全、泄露国家秘密、颠覆国家政权、破坏国家统一、"
            + "损害国家荣誉和利益的；煽动民族仇恨、破坏民族团结的；破坏国家宗教政策、宣扬邪教和封建迷信的；"
            + "散布谣言、扰乱社会秩序、破坏社会稳定的；散布淫秽、色情、赌博、暴力、凶杀、恐怖或者教唆犯罪的；"
            + "侮辱或者诽谤他人、侵害他人合法权益的；法律、行政法规禁止的其他内容。\n"
            + "2. 禁止发布侵犯他人著作权、商标权、肖像权、名誉权、隐私权的内容。转载他人作品须获得授权并注明来源。\n"
            + "3. 禁止发布垃圾广告、诈骗信息、虚假中奖信息、恶意链接、木马病毒以及任何形式的引流欺诈内容。\n"
            + "4. 禁止利用技术手段刷量、刷评论、刷关注、恶意举报，或使用自动化脚本干扰服务正常运行。\n\n"
            + "三、社区行为\n"
            + "1. 尊重他人，理性表达。禁止人身攻击、地域歧视、性别歧视、民族歧视及任何形式的仇恨言论。\n"
            + "2. 禁止骚扰、威胁、恶意曝光他人隐私信息（包括真实姓名、住址、电话、身份证号、工作单位等）。\n"
            + "3. 评论区与私信同样适用本守则。\n\n"
            + "四、未成年人保护\n"
            + "1. 未满十八周岁的用户应在监护人陪同并同意下使用本应用。\n"
            + "2. 禁止发布任何涉及未成年人的色情、暴力、虐待、诱导自残或其他侵害未成年人权益的内容。\n"
            + "3. 监护人发现未成年人权益受到侵害的，可通过应用内渠道联系我们要求删除相关内容。\n\n"
            + "五、知识产权\n"
            + "1. 你在本应用发布的原创内容，著作权归你所有；你授予我们在本应用内展示、存储、传输该内容的非独占许可。\n"
            + "2. 本应用的软件、界面设计、图标、商标等知识产权归开发者所有，未经许可不得复制、反编译或二次分发。\n\n"
            + "六、违规处理\n"
            + "1. 对违反本守则的内容，我们有权采取删除内容、限制功能、暂停或终止账号等措施。\n"
            + "2. 涉嫌违法犯罪的，我们将依法保存记录并向有关主管部门报告。\n"
            + "3. 你对处理结果有异议的，可通过应用内反馈渠道申诉。\n\n"
            + "七、免责与变更\n"
            + "1. 因不可抗力、网络故障、第三方服务中断导致的服务暂停，我们不承担赔偿责任，但会尽力恢复。\n"
            + "2. 本守则可能随法律法规和产品功能调整而更新，更新后在应用内公示，继续使用即视为接受。\n\n"
            + "八、其他\n"
            + "本守则的订立、执行与解释适用中华人民共和国法律。争议协商不成的，提交开发者所在地有管辖权的人民法院处理。";
    }

    public static String privacy() {
        return "ovo-chatslo 隐私政策\n\n"
            + "我们依据《中华人民共和国个人信息保护法》《中华人民共和国数据安全法》《中华人民共和国网络安全法》"
            + "《中华人民共和国民法典》《儿童个人信息网络保护规定》等法律法规处理你的个人信息，并遵循合法、正当、必要"
            + "和诚信原则，坚持最小必要收集。\n\n"
            + "一、我们收集的信息\n"
            + "1. 账号信息：你注册时填写的昵称、密码（加密存储，我们无法查看明文）、头像、个性签名。\n"
            + "2. 内容信息：你发布的动态、视频、图片、评论、点赞、关注关系及私信内容。\n"
            + "3. 设备与日志信息：设备型号、操作系统版本、应用版本、网络类型、IP 地址、访问时间与错误日志，用于安全防护和故障排查。\n"
            + "4. 权限信息：相册（选择图片视频）、相机与麦克风（拍摄）、通知（消息提醒）。上述权限均在你主动触发功能时申请，"
            + "你可以随时在系统设置中关闭，关闭后仅影响对应功能。\n\n"
            + "二、收集与使用目的\n"
            + "1. 提供账号注册登录、内容发布、评论互动、消息通知等核心功能。\n"
            + "2. 保障服务安全：识别异常登录、拦截攻击与垃圾信息、防范欺诈。\n"
            + "3. 改进产品体验：统计功能使用情况与崩溃信息，该统计不用于识别你的个人身份。\n"
            + "我们不会将你的个人信息用于本政策未载明的其他目的；如需变更用途，将再次征得你的同意。\n\n"
            + "三、本地存储\n"
            + "为免去重复登录，我们在设备本地保存登录凭证与偏好设置（如主题、语言、是否已同意本政策）。"
            + "这些数据存储在你的设备中，卸载应用即被清除。\n\n"
            + "四、共享、转让与公开披露\n"
            + "1. 我们不会出售你的个人信息。\n"
            + "2. 仅在下列情形共享：取得你的单独同意；为提供必要服务而委托合作方处理（如云存储、内容分发），"
            + "我们会通过协议约束其仅按我们的要求处理并承担保密义务；法律法规规定或司法机关、行政机关依法要求。\n"
            + "3. 发生合并、分立、解散等情形需要转移个人信息的，我们会告知你接收方信息，并要求其继续履行本政策义务。\n\n"
            + "五、存储与安全\n"
            + "1. 你的个人信息存储于中华人民共和国境内。\n"
            + "2. 我们采取传输加密、访问控制、最小权限、日志审计等措施保护信息安全。\n"
            + "3. 发生个人信息泄露、篡改、丢失的，我们将立即采取补救措施，并按法律规定告知你并向主管部门报告。\n\n"
            + "六、你的权利\n"
            + "1. 查阅与复制：你可以在个人主页查看并修改昵称、头像、签名等资料。\n"
            + "2. 更正与补充：发现信息有误的，可自行修改或联系我们协助更正。\n"
            + "3. 删除：你可以删除自己发布的内容；我们违反法律法规或约定处理你的信息时，你有权要求删除。\n"
            + "4. 注销账号：你可以通过应用内反馈渠道申请注销，注销后我们将删除或匿名化你的个人信息，法律法规另有规定的除外。\n"
            + "5. 撤回同意：你可以通过系统设置关闭权限或停止使用本应用来撤回同意，撤回不影响此前基于同意已进行的处理。\n\n"
            + "七、未成年人信息\n"
            + "我们不会主动收集不满十四周岁儿童的个人信息。若你是未成年人，请在监护人指导下使用本应用；"
            + "监护人如发现我们在未获同意的情况下收集了儿童个人信息，可联系我们要求删除。\n\n"
            + "八、政策更新\n"
            + "本政策更新后将在应用内公示，重大变更将以弹窗等显著方式通知你并重新征得同意。\n\n"
            + "九、联系我们\n"
            + "如对本政策有任何疑问、意见或投诉，可通过应用内“反馈”入口联系我们，我们将在十五个工作日内答复。";
    }

    public static String fullText() {
        return rules() + "\n\n————————————\n\n" + privacy();
    }

    /** 只读阅读页 */
    public static void showReader(final Activity host) {
        FrameLayout root = new FrameLayout(host);
        root.setBackgroundColor(Ui.CREAM);

        final LinearLayout col = new LinearLayout(host);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(host, 20), Ui.dp(host, 44), Ui.dp(host, 20), Ui.dp(host, 20));
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        /* 状态栏和导航栏都要让位，否则底部按钮点不到、列表也滑不动 */
        col.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getSystemWindowInsetTop();
            int bottom = insets.getSystemWindowInsetBottom();
            v.setPadding(Ui.dp(host, 20), Ui.dp(host, 24) + top, Ui.dp(host, 20), Ui.dp(host, 16) + bottom);
            return insets;
        });

        col.addView(Ui.title(host, "用户守则与隐私政策", 20));
        TextView sub = Ui.text(host, "请完整阅读以下条款", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(host, 6);
        col.addView(sub, slp);

        ScrollView scroll = new ScrollView(host);
        LinearLayout.LayoutParams scp = new LinearLayout.LayoutParams(-1, 0, 1f);
        scp.topMargin = Ui.dp(host, 12);
        col.addView(scroll, scp);
        TextView body = Ui.text(host, fullText(), 12.5f, Ui.INK, false);
        body.setLineSpacing(Ui.dp(host, 3.5f), 1f);
        body.setBackground(Ui.shape(Ui.SOFT, Ui.dp(host, 16)));
        body.setPadding(Ui.dp(host, 14), Ui.dp(host, 14), Ui.dp(host, 14), Ui.dp(host, 18));
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.addView(body, new android.widget.FrameLayout.LayoutParams(-1, -2));

        TextView back = Ui.pill(host, "返回", Ui.GREEN, Color.WHITE);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, Ui.dp(host, 48));
        blp.topMargin = Ui.dp(host, 14);
        col.addView(back, blp);
        back.setOnClickListener(v -> host.finish());

        host.setContentView(root);
    }
}