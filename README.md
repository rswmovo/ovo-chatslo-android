# ovo-chatslo Android

Native Android client in Java, platform views only, no WebView wrapper and no
third-party UI library.

## Layout

    app/src/main/java/com/ovo/chats/    activities, pages, networking, design tokens
    app/src/main/res/                   icons, strings, themes
    app/src/main/AndroidManifest.xml

## Build

    ./gradlew assembleRelease

Requires JDK 11 and Android SDK 34. Minimum supported version is API 23.

## Configuration

Endpoint and client key live in `com/ovo/chats/Config.java`. The committed values
are placeholders; fill in your own before shipping. Never commit real keys.


## Releases

| 版本 | 说明 |
| --- | --- |
| 2.3.3 | 「我的」统计行收进卡片，修文字左偏；菜单图标全部换成 Material 字形，返回箭头、行尾箭头、点赞心形同步替换；聊天列表新增「群聊」「好友」分组标题并按 20dp 对齐；论坛帖子加载真实头像 |
| 2.3.2 | 图标统一改用 Material Icons 字体（与 iOS 同一字形，不再用表情符号充当图标）；底栏图标与文字改为垂直居中排布；AI 页、聊天页点空白处收起键盘，切页自动收起；主题与强调色切换即时生效（不再是重启才生效的空操作）；清除缓存真正删除 cacheDir 内容 |
| 2.3.1 | 群资料进群即预取，打开群资料秒开（本地缓存 5 分钟，后台静默刷新）；修复评论发送按钮空内容仍可点、安卓设置自动更新开关触发整页重建的控件问题 |
| 2.0 | 视频评论发送按钮改为圆角；设置新增「自动更新」（启动时检查 GitHub Release，自动下载并调用系统安装器）；新增安装包下载通道 ApkProvider |
| 1.0 | 首个公开发布 |

## License

GNU General Public License v3.0 — see [LICENSE](LICENSE).

Copyright (C) 2026 rswmovo
