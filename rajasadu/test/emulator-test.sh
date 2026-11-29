#!/usr/bin/env bash
# Automatic check of RAJA OS Sadu on an Android emulator (1920x1080): Sadu and the 14 clean gallery
# designs are opened, the remote's arrows are pressed, and OK opens an app. Screenshots and report.txt go to shots/.
set -u
OUT=shots; mkdir -p "$OUT"; LOG="$OUT/report.txt"; : > "$LOG"
PKG=com.raja.sadu
log() { echo "$*" | tee -a "$LOG"; }
key() { adb shell input keyevent "$@"; sleep 1; }
start() { adb shell am start -W -n $PKG/.MainActivity "$@" > /dev/null 2>&1; sleep 4
  for w in 1 2 3 4 5; do dump; grep -q 'content-desc="layout:\|content-desc="scene:' /tmp/u.xml && break; sleep 2; done; }
dump() { adb shell uiautomator dump /sdcard/u.xml > /dev/null 2>&1; adb shell cat /sdcard/u.xml > /tmp/u.xml; }
focused() { dump; tr '>' '\n' < /tmp/u.xml | grep 'focused="true"' | grep -o 'content-desc="[^"]*"' | head -1 | sed 's/content-desc=//'; }
has() { grep -c "content-desc=\"$1\"" /tmp/u.xml; }
top() { adb shell dumpsys activity activities | grep -m1 -E "topResumedActivity|mResumedActivity" | grep -o '[a-z0-9_.]*/[A-Za-z0-9_.$]*' | head -1; }
pass=0; fail=0
ok() { pass=$((pass+1)); log "  ✓ $*"; }
bad() { fail=$((fail+1)); log "  ✗ $*"; }

adb install -r -g app-debug.apk > /dev/null && log "installed" || log "install FAILED"
adb shell settings put system screen_off_timeout 1800000
adb shell wm density 320
log "screen: $(adb shell wm size | tr -d '\r' | tail -1), $(adb shell wm density | tr -d '\r' | tail -1)"
adb shell pm list packages -3 | sed 's/package://' > "$OUT/third-party-apps.txt"
log "launcher apps on the emulator: $(adb shell cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.LAUNCHER 2>/dev/null | grep -c 'packageName=')"

log "Sadu home"
start --es scene "" --ez noprompt true
dump; [ "$(has layout:00)" -ge 1 ] && ok "Sadu shown" || bad "Sadu not shown"
adb exec-out screencap -p > "$OUT/sadu.png"

log "gallery designs (clean)"
for SC in shubra shafa okaz masmak balad hegra dheeayn farasan street seats cafe tram gate hall; do
  adb shell am force-stop $PKG
  start --es scene $SC --ez noprompt true
  dump; [ "$(has scene:$SC)" -ge 1 ] && ok "$SC shown" || bad "$SC not shown"
  f0=$(focused); [ -n "$f0" ] && ok "$SC: focus on $f0" || bad "$SC: nothing focused"
  adb exec-out screencap -p > "$OUT/scene_$SC.png"
done

log "screen fitting panel"
adb shell am force-stop $PKG
start --es scene masmak --ez noprompt true --ez calib true
sleep 3; f=$(focused); log "  · focus: $f"; adb exec-out screencap -p > "$OUT/calib.png"
key BACK

log "four places in a row, then the fifth and sixth (سوق عكاظ) — recorded"
adb shell am force-stop $PKG
start --es scene okaz --ez noprompt true
adb shell screenrecord --time-limit 40 --bit-rate 4000000 /sdcard/demo.mp4 &
REC=$!
sleep 2
s1=$(focused); key DPAD_RIGHT; s2=$(focused); key DPAD_RIGHT; s3=$(focused); key DPAD_RIGHT; s4=$(focused)
sleep 1; key DPAD_RIGHT; s5=$(focused); sleep 1; key DPAD_RIGHT; s6=$(focused)
log "  · 1:$s1 2:$s2 3:$s3 4:$s4 5:$s5 6:$s6"
[ -n "$s5" ] && [ "$s5" != "$s4" ] && [ "$s6" != "$s5" ] && ok "moving past the fourth slides the row (5th then 6th chosen)" || bad "row did not slide"
dump; [ "$(has "$(echo $s1 | tr -d '"')")" -eq 0 ] && ok "first app left the screen after two steps" || log "  · first app still shown"
adb exec-out screencap -p > "$OUT/okaz_sixth.png"
sleep 1; key DPAD_CENTER; sleep 4
t=$(top); case "$t" in $PKG/*) bad "OK on $s6 stayed in RAJA OS ($t)";; *) ok "OK on $s6 opened $t";; esac
sleep 3; wait $REC 2>/dev/null; adb pull /sdcard/demo.mp4 "$OUT/demo_okaz.mp4" > /dev/null 2>&1 && ok "recording saved" || bad "no recording"

log "RESULT: $pass passed, $fail failed"
exit 0
