#!/usr/bin/env bash
# Builds tiny stand-in apps (no code) with the real package names of RAJA TV, Netflix, Shahid, Kick and Downloader,
# so the launcher's symbols can be checked on the emulator. Each opens a blank screen labelled with its name.
set -e
SDK=${ANDROID_HOME:-$ANDROID_SDK_ROOT}
BT=$(ls -d $SDK/build-tools/* | sort | tail -1)
JAR=$SDK/platforms/android-34/android.jar
KS=$HOME/.android/debug.keystore
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass android -keypass android -alias androiddebugkey -dname "CN=Android Debug" -keyalg RSA -validity 9999 >/dev/null 2>&1
mkdir -p stubs
mk() { # pkg label rgb
  d=stubs/$1; mkdir -p $d/res/mipmap
  python3 - "$d/res/mipmap/ic.png" "$3" "$4" <<'P'
import sys, zlib, struct
path, hexc, shape = sys.argv[1], sys.argv[2], sys.argv[3]
r, g, b = int(hexc[0:2], 16), int(hexc[2:4], 16), int(hexc[4:6], 16)
W = 192
def mark(x, y):
    if shape == "arrow":   # Downloader: white down-arrow
        return (84 <= x <= 108 and 40 <= y <= 110) or (110 <= y <= 150 and abs(x - 96) <= (150 - y))
    if shape == "k":       # Kick: black K
        return (50 <= x <= 76 and 40 <= y <= 152) or (abs((x - 76) - abs(y - 96)) <= 13 and 76 <= x <= 146 and 40 <= y <= 152)
    return False
fg = (255, 255, 255) if shape == "arrow" else (0, 0, 0)
rows = b"".join(b"\x00" + b"".join(bytes(fg if mark(x, y) else (r, g, b)) for x in range(W)) for y in range(W))
def chunk(t, d): return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", W, W, 8, 2, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b""))
P
  cat > $d/AndroidManifest.xml <<M
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="$1" android:versionCode="1" android:versionName="1">
  <uses-feature android:name="android.software.leanback" android:required="false"/>
  <application android:label="$2" android:icon="@mipmap/ic" android:hasCode="false">
    <activity android:name="android.app.Activity" android:exported="true" android:label="$2">
      <intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/><category android:name="android.intent.category.LEANBACK_LAUNCHER"/></intent-filter>
    </activity>
  </application>
</manifest>
M
  $BT/aapt2 compile --dir $d/res -o $d/res.zip
  $BT/aapt2 link -o $d/u.apk -I $JAR --manifest $d/AndroidManifest.xml $d/res.zip --min-sdk-version 24 --target-sdk-version 34
  $BT/zipalign -f 4 $d/u.apk $d/a.apk
  $BT/apksigner sign --ks "$KS" --ks-pass pass:android --key-pass pass:android --out stubs/$1.apk $d/a.apk
}
mk com.raja.tv "RAJA TV" 0B1530 none
mk com.netflix.ninja "Netflix" 000000 none
mk net.mbc.shahidTV "Shahid" 0E2A20 none
mk com.kick.mobile "Kick" 53FC18 k
mk com.esaba.downloader "Downloader" F57C00 arrow
ls stubs/*.apk
