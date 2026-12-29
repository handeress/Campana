#!/usr/bin/env bash
# bash android/build.sh CARPETA_CON_MANIFIESTO SALIDA.apk [assets]. Compila sin Gradle. Firma de prueba; la firma de verdad la pone Claude aparte.
set -euo pipefail
raiz="$(cd "$(dirname "$0")/.." && pwd)"; d="$raiz/$1"; out="$2"; assets="${3:-}"; sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:?}}"; t="$sdk/build-tools/35.0.0"; p="$sdk/platforms/android-35/android.jar"
mkdir -p "$(dirname "$out")"; w="$(mktemp -d)"; trap 'rm -rf "$w"' EXIT; mkdir -p "$w/c" "$w/d" "$w/r"
v="$(grep -oP "VERSION='\K[\d.]+" "$raiz/web/index.html")"; n="$(git -C "$raiz" rev-list --count HEAD)"
"$t/aapt2" compile --dir "$d/res" -o "$w/res.zip"
"$t/aapt2" link -I "$p" --manifest "$d/AndroidManifest.xml" --java "$w/r" --version-code "$n" --version-name "$v" --min-sdk-version 29 --target-sdk-version 35 ${assets:+-A "$raiz/$assets"} -o "$w/b.apk" "$w/res.zip"
find "$d/src" "$w/r" -name '*.java' > "$w/f"; javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -nowarn -classpath "$p" -d "$w/c" @"$w/f"
find "$w/c" -name '*.class' > "$w/k"; "$t/d8" --min-api 29 --lib "$p" --output "$w/d" @"$w/k"; (cd "$w/d" && zip -q "$w/b.apk" classes.dex); "$t/zipalign" -f 4 "$w/b.apk" "$out.sinfirma"
k="$HOME/.android/debug.keystore"; [ -f "$k" ] || { mkdir -p "$HOME/.android"; keytool -genkeypair -keystore "$k" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug" 2>/dev/null; }
"$t/apksigner" sign --ks "$k" --ks-pass pass:android --v4-signing-enabled false --out "$out" "$out.sinfirma"; echo "$out $v ($n)"
