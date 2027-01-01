#!/bin/bash
# 우분투 패키지로 APK를 만든다: apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
# 서명 키는 공개 저장소에 올리지 않는다. KEY=키파일 PASS=비밀번호파일 ./build.sh 나올파일.apk
set -e
cd "$(dirname "$0")"
OUT=$(realpath "$1"); T=$(mktemp -d); J=/usr/lib/android-sdk/platforms/android-23/android.jar
mkdir "$T/c"
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath $J -d "$T/c" src/kr/gagyebu/alrim/*.java
dalvik-exchange --dex --min-sdk-version=26 --output="$T/classes.dex" "$T/c"
aapt package -f -M AndroidManifest.xml -S res -I $J -F "$T/a.apk"
(cd "$T" && aapt add a.apk classes.dex > /dev/null)
zipalign -f -p 4 "$T/a.apk" "$T/b.apk"
apksigner sign --ks "$KEY" --ks-pass "file:$PASS" --out "$OUT" "$T/b.apk"
apksigner verify -v --min-sdk-version 26 "$OUT" | head -5
