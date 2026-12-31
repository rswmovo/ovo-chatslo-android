#!/bin/bash
set -e
# 版本号只在这里改，其余地方都从这里取
VER=${VER:-3.0.68}
VCODE=${VCODE:-468}
SDK=~/android-sdk
BT=$SDK/build-tools/android-14
PLAT=$SDK/platform-34/android-34/android.jar
cd "$(dirname "$0")"
rm -rf build/classes build/gen build/res.zip build/base.apk build/dex
# 版本号写进 Config.java（脚本顶部两行是唯一入口）
CFG=app/src/main/java/com/ovo/chats/Config.java
sed -i "s/public static final String VERSION = \".*\";/public static final String VERSION = \"$VER\";/" "$CFG"
sed -i "s/public static final int VERSION_CODE = .*;/public static final int VERSION_CODE = $VCODE;/" "$CFG"
# 版本号写进 AndroidManifest.xml
MAN=app/src/main/AndroidManifest.xml
sed -i "s/android:versionCode=\"[0-9]*\"/android:versionCode=\"$VCODE\"/" "$MAN"
sed -i "s/android:versionName=\"[^\"]*\"/android:versionName=\"$VER\"/" "$MAN"
mkdir -p build/classes build/gen build/dex

$BT/aapt2 compile --dir app/src/main/res -o build/res.zip
$BT/aapt2 link -o build/base.apk -I $PLAT \
  --manifest app/src/main/AndroidManifest.xml -R build/res.zip --auto-add-overlay -A app/src/main/assets \
  --java build/gen --min-sdk-version 23 --target-sdk-version 34 \
  --version-code $VCODE --version-name $VER

find build/gen -name "R.java" > build/sources.txt
find app/src/main/java -name "*.java" >> build/sources.txt
~/jdk-11.0.21+9/bin/javac -nowarn -source 8 -target 8 -encoding UTF-8 -classpath $PLAT:libs/zxing-core-3.5.3.jar \
  -d build/classes @build/sources.txt 2>&1 | grep -v "警告\|warning" || true
if [ ! -f build/classes/com/ovo/chats/MainActivity.class ]; then echo "JAVAC FAILED"; exit 1; fi

$BT/d8 --lib $PLAT --min-api 23 --output build/dex $(find build/classes -name "*.class") libs/zxing-core-3.5.3.jar
cd build/dex && zip -q ../base.apk classes.dex && cd ../..

if [ ! -f build/ks.jks ]; then
  ~/jdk-11.0.21+9/bin/keytool -genkeypair -keystore build/ks.jks -alias ovo -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass ovochats -keypass ovochats \
    -dname "CN=ovo-chatslo,OU=dev,O=ovo,L=NA,S=NA,C=CN" >/dev/null 2>&1
fi

# 内置 PHP 引擎：把 NDK 编出来的 .so 打进 APK
if [ -d app/src/main/jniLibs ]; then
  rm -rf build/nativelib && mkdir -p build/nativelib/lib
  cp -r app/src/main/jniLibs/* build/nativelib/lib/
  ( cd build/nativelib && zip -qr ../base.apk lib )
fi

$BT/zipalign -f 4 build/base.apk build/aligned.apk
$BT/apksigner sign --ks build/ks.jks --ks-pass pass:ovochats --key-pass pass:ovochats \
  --out ovo-chatslo-android-$VER.apk build/aligned.apk
$BT/apksigner verify ovo-chatslo-android-$VER.apk && ls -la ovo-chatslo-android-$VER.apk
