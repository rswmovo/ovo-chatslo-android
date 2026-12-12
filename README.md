# ovo-chatslo Android

Android 客户端，Java 编写，纯系统控件，没有 WebView 套壳，不依赖第三方 UI 库。

## 结构

    app/src/main/java/com/ovo/chats/    页面、网络、设计 token
    app/src/main/res/                   资源
    app/src/main/AndroidManifest.xml
    build.sh                            构建脚本（aapt2 / javac / d8 / apksigner）

## 构建

    bash build.sh

需要 JDK 11 与 Android SDK 34（build-tools android-14、platform-34）。最低支持 API 23。
版本号三处要同步：`build.sh`、`AndroidManifest.xml`、`Config.java`。

## 配置

接口地址与分享码在 `com/ovo/chats/Config.java`，仓库里提交的是占位值，发版前自行填。

## 界面

底部三个入口：好友、通讯录、我的。论坛与消息都在通讯录里打开。

3.0.3 是一次性的吉伊卡哇皮肤版：底栏贴纸、淡蓝壁纸、奶油粉配色、圆体字，素材在网上找图后抠图处理，放在 `Assets/Kawaii/` 与 `res/drawable-nodpi/`，仅作界面装饰。下一版删掉这些图即回到常规外观。

## Releases

| 版本 | 说明 |
| --- | --- |
| 3.0.5 吉伊卡哇版 | 音效开关与首启询问、金币条与每条评论挂贴纸、气泡角上趴角色、卡片白描边 |
| 3.0.4 吉伊卡哇版 | 贴纸字体、四个界面音效、更多贴图：底栏换动作图，主按钮做成贴纸片，登录页换大图 |
| 3.0.3 吉伊卡哇版 | 一次性皮肤版：底栏三个按钮换成贴纸，主界面铺淡蓝壁纸，配色改奶油粉，登录页与我的页放角色，字体走圆体 |
| 2.4.57 | 底栏改好友/通讯录/我的；论坛与消息移入通讯录；下线视频与 AI 入口；附件菜单去掉视频；我的页去掉视频号入口 |
| 2.4.56 | 修复聊天气泡被拉满整行，按内容宽度自适应 |
| 2.4.55 | 修复消息左滑不出引用，手势统一接管 |
| 2.4.54 | 语音波形气泡与名片气泡 |
| 2.4.53 | 超过 100 字自动折叠，点开可展开 |
| 2.4.51 | 新图标 |
| 2.4.50 | 公告编辑按钮、历史消息同步 |
| 2.4.49 | 修复消息文本被压成窄条 |
| 2.3.1 | 群资料进群即预取，打开群资料秒开 |
| 2.0 | 设置新增自动更新 |
| 1.0 | 首个公开发布 |

## License

GNU General Public License v3.0 — see [LICENSE](LICENSE).

Copyright (C) 2026 rswmovo
