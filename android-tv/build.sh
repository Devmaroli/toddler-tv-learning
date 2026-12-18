#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to an Android SDK with platform 35 and build-tools 35.0.0 installed}"
: "${TV_KEYSTORE:?Set TV_KEYSTORE to your private PKCS12 signing keystore}"
: "${TV_KS_PASS:?Set TV_KS_PASS to the keystore password}"
bt="${TV_BUILD_TOOLS:-$ANDROID_HOME/build-tools/35.0.0}"
jar="${TV_ANDROID_JAR:-$ANDROID_HOME/platforms/android-35/android.jar}"
root="$PWD"; key="$(realpath "$TV_KEYSTORE")"
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/classes" "$tmp/dex" out
python3 package-assets.py
"$bt/aapt2" compile --dir res -o "$tmp/resources.zip"
"$bt/aapt2" link -I "$jar" --manifest AndroidManifest.xml "$tmp/resources.zip" -A assets -o "$tmp/base.apk"
if [ -n "${TV_ECJ_JAR:-}" ]; then
 java -jar "$TV_ECJ_JAR" -nowarn -proc:none -source 8 -target 8 -bootclasspath "$jar" -d "$tmp/classes" src/com/devmaroli/toddlerlearningtv/MainActivity.java
else
 javac -proc:none -source 8 -target 8 -bootclasspath "$jar" -d "$tmp/classes" src/com/devmaroli/toddlerlearningtv/MainActivity.java
fi
mapfile -t files < <(find "$tmp/classes" -name '*.class' | sort)
"$bt/d8" --min-api 23 --lib "$jar" --output "$tmp/dex" "${files[@]}"
(cd "$tmp/dex"; zip -q -0 "$tmp/base.apk" classes.dex)
"$bt/zipalign" -f 4 "$tmp/base.apk" "$tmp/aligned.apk"
"$bt/apksigner" sign --ks "$key" --ks-pass env:TV_KS_PASS --ks-key-alias toddler-tv --out "$root/out/Toddler-Learning-TV-1.0.apk" "$tmp/aligned.apk"
"$bt/apksigner" verify --verbose "$root/out/Toddler-Learning-TV-1.0.apk"
"$bt/zipalign" -c 4 "$root/out/Toddler-Learning-TV-1.0.apk"
