#!/bin/bash
# リリース版 APK を作り、dist/Preview-<版>.apk に置く。
# ~/.gradle/gradle.properties に previewStoreFile などがあればその鍵で、無ければデバッグ鍵で署名する
# (app/build.gradle 参照)。デバッグ鍵の APK は端末で試す用で、Play には出せない。
# 使い方: ./build_app.sh            → APK を作るだけ
#         ./build_app.sh --install  → つないだ端末にも入れる (adb)
set -euo pipefail
cd "$(dirname "$0")"

# システムに JDK が無ければ Android Studio 同梱のものを使う
if [ -z "${JAVA_HOME:-}" ] && ! /usr/libexec/java_home >/dev/null 2>&1; then
    export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi

./gradlew testDebugUnitTest assembleRelease

version=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle)
apk="dist/Preview-$version.apk"
mkdir -p dist
cp app/build/outputs/apk/release/app-release.apk "$apk"
echo "作成: $apk"

if [ "${1:-}" = "--install" ]; then
    adb="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
    "$adb" install -r "$apk"
fi
