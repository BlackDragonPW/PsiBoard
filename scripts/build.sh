#!/usr/bin/env bash
# Rebuild PixelBoard-maths against a stock Gboard bundle.
# Layout expected under $WORK (default /home/claude):
#   new/GboardMathsKeyboardPatch.kt   <- the rewritten patch
#   up/tools/patcher.jar  up/tools/APKEditor.jar  up/patches/PixelBoard.mpp
#   kotlinc/bin/kotlinc   /tmp/o/PB.jar (compiled PixelBoard patches, for -cp / friend-paths)
#   $1 = Gboard .apkm / .apk   (default: $WORK/input/gboard.apkm)
set -euo pipefail
WORK=${WORK:-/home/claude}; O=${O:-/tmp/o}; IN=${1:-$WORK/input/gboard.apkm}
cd "$WORK"
for f in new/GboardMathsKeyboardPatch.kt up/tools/patcher.jar up/patches/PixelBoard.mpp kotlinc/bin/kotlinc "$O/PB.jar" "$IN"; do
  [ -e "$f" ] || { echo "MISSING: $f"; exit 1; }
done
mkdir -p "$O" "$O/tmp"

# 1. Input -> single APK (the split bundle must be merged, or Package Rename breaks the splits).
rm -rf "$O/b" "$O/in.apk"
case "$IN" in
  *.apkm|*.xapk|*.zip) unzip -q -o "$IN" -d "$O/b"
                       java -jar up/tools/APKEditor.jar m -i "$O/b" -o "$O/in.apk" ;;
  *.apk) cp "$IN" "$O/in.apk" ;;
esac

# 2. ABI gate. Every PixelBoard patch accepts 64-bit only.
ABIS=$(unzip -l "$O/in.apk" | grep -o 'lib/[a-z0-9_-]*/' | sort -u | tr '\n' ' ')
echo "ABIs in input: $ABIS"
case "$ABIS" in *arm64-v8a*) ;; *)
  echo "ERROR: no arm64-v8a libs. Get the arm64-v8a build of Gboard 18.8.3 from APKMirror."
  echo "       (set FORCE_ABI=1 to try anyway; expect the patcher to reject it)"
  [ "${FORCE_ABI:-0}" = 1 ] || exit 2 ;;
esac
STRIP=$(echo "$ABIS" | grep -q arm64-v8a && echo arm64-v8a || echo armeabi-v7a)

# 3. Compile. Errors are fatal (the old script hid them behind `grep error || true`).
rm -rf "$O/m"; mkdir -p "$O/m"
kotlinc/bin/kotlinc -jvm-target 17 -cp up/tools/patcher.jar:"$O/PB.jar" -Xfriend-paths="$O/PB.jar" \
  -d "$O/m" new/*.kt 2>&1 | tee "$O/kotlinc.log" | grep -E "error:" && { echo "COMPILE FAILED"; exit 3; } || true
cp up/patches/PixelBoard.mpp "$O/PB-maths.mpp"; (cd "$O/m" && zip -qr "$O/PB-maths.mpp" com)

# 4. Signing key + options.
[ -f "$O/k.ks" ] || keytool -genkeypair -keystore "$O/k.ks" -alias pixelboard -keyalg RSA -keysize 2048 \
  -validity 10000 -storepass pixelboard -keypass pixelboard -dname CN=PixelBoardDev >/dev/null 2>&1
SHA=$(keytool -exportcert -keystore "$O/k.ks" -alias pixelboard -storepass pixelboard | sha256sum | cut -d' ' -f1)
echo '[{"patches":{"Package Rename":{"enabled":true,"options":{"app_display_name":"PixelBoard","signing_certificate_sha256":"'$SHA'"}},"Maths Keyboard":{"enabled":true}}}]' > "$O/opt.json"

# 5. Patch. A failure here is fatal; the log tells why.
rm -f "$O/out.apk"
cd up
set +e
timeout 280 java -Xmx2900m -jar tools/patcher.jar patch -p "$O/PB-maths.mpp" --options-file="$O/opt.json" \
  --exclusive -e "Maths Keyboard" -e "Package Rename" --striplibs="$STRIP" -f --signer=PixelBoard \
  --keystore="$O/k.ks" --keystore-password=pixelboard --keystore-entry-alias=pixelboard \
  --keystore-entry-password=pixelboard --temporary-files-path="$O/tmp" -o "$O/out.apk" \
  -r "$O/result.json" "$O/in.apk" > "$O/patch.log" 2>&1
RC=$?; set -e
grep -E "SEVERE|Applied|FAILED|Caused|Saved" "$O/patch.log" | cut -c1-300 | head -20 || true
[ $RC -eq 0 ] && [ -f "$O/out.apk" ] || { echo "PATCH FAILED (rc=$RC), see $O/patch.log"; exit 4; }
ls -la "$O/out.apk"
