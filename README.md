# ovo-chatslo Android

<p align="center">
  <img src="banner.png" alt="ovo-chatslo，原生 Android 聊天客户端" width="100%">
</p>

Android 客户端，Java 编写，纯系统控件，没有 WebView 套壳，不依赖第三方 UI 库。

当前版本：**3.0.61**（versionCode 461）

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

## 更新日志

| 版本 | 说明 |
| --- | --- |
| 3.0.61 | 新应用图标；AI 页头像换成图形标识；版本号统一到 3.0.61；构建脚本改为单处版本号 |
| 2.4.57 | 底栏改好友/通讯录/我的；论坛与消息移入通讯录；下线视频与 AI 入口；附件菜单去掉视频 |
| 2.4.56 | 修复聊天气泡被拉满整行，按内容宽度自适应 |
| 2.4.55 | 修复消息左滑不出引用，手势统一接管 |
| 2.4.54 | 语音波形气泡与名片气泡 |
| 2.4.53 | 超过 100 字自动折叠，点开可展开 |
| 2.4.50 | 公告编辑按钮、历史消息同步 |
| 2.3.1 | 群资料进群即预取，打开群资料秒开 |
| 2.0 | 设置新增自动更新 |
| 1.0 | 首个公开发布 |

## License

GNU General Public License v3.0 — see [LICENSE](LICENSE).

Copyright (C) 2026 rswmovo
