# ovo-chatslo Android

Android 客户端，Java 编写，纯系统控件，没有 WebView 套壳，不依赖第三方 UI 库。

当前版本：**3.0.72**（versionCode 472）

## 结构

    app/src/main/java/com/ovo/chats/    120 个 Java 文件：页面、网络、设计 token
    app/src/main/res/                   资源（图标、贴图、音效）
    app/src/main/assets/                字体
    app/src/main/AndroidManifest.xml
    build.sh                            构建脚本（aapt2 / javac / d8 / apksigner）

## 构建

    bash build.sh

需要 JDK 11 与 Android SDK 34（build-tools android-14、platform-34），最低支持 API 23。

版本号只改 `build.sh` 顶部两行：

    VER=3.0.61
    VCODE=461

构建时会自动写进 `AndroidManifest.xml` 与 `Config.java`，不用手动同步三处。

## 配置

接口地址与分享码在 `com/ovo/chats/Config.java`，仓库里提交的是占位值，发版前自行填。

## 界面

底部三个入口：好友、通讯录、我的。论坛与消息都在通讯录里打开。自绘弹窗接管了系统弹窗，外观、字体、语言、插件、多账号、应用锁都在「我的」里。

论坛有自己的帖子账户：头像、名字跟聊天账号分开，点作者头像进对方帖子主页，可以关注。

## 更新日志

| 版本 | 说明 |
| --- | --- |
| 3.0.72 | 底部导航改真导航栏常驻、详情页圆形返回箭头压在帖子上、头像排最右真关注按钮与私聊、帖子私聊方角气泡带时间可发图、评论卡片与真实点赞、归属地只显示省、跨年入口下线 |
| 3.0.70 | 帖子主页显示 IP、详情页关注按钮、论坛底部导航、真搜索、评论去掉语音 |
| 3.0.69 | 应用图标换成那双眼睛 |
| 3.0.68 | AI 头像换成自带的脸，论坛顶部收藏旁加本人主页入口 |
| 3.0.67 | 新增帖子主页：名字、头像、背景图、简介可改，显示帖子数、粉丝数、关注数，主页按最新分页列出帖子；论坛点作者头像或名字进对方主页，可关注取关；论坛作者名头像统一取帖子账户资料；发帖、评论未建帖子账户时弹「先创建帖子账户」并可直接去创建；我的新增「帖子主页」与「注销账号」，注销需输密码并二次确认 |

更早的版本见 [Releases](../../releases)。


## License

GNU General Public License v3.0 — see [LICENSE](LICENSE).

Copyright (C) 2026 rswmovo
