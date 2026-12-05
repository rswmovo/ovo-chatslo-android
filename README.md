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


## License

GNU General Public License v3.0 — see [LICENSE](LICENSE).

Copyright (C) 2026 rswmovo
