#!/usr/bin/env bash
# Automatic check of RAJA OS Sadu on an Android emulator (1920x1080): every layout is opened, the remote's
# arrows are pressed, OK opens an app, the layout picker is driven with the remote, and the choice must survive
# a restart. Screenshots and report.txt go to shots/.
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

for L in $(seq 0 18); do
  N=$(printf %02d $L)
  log "layout $N"
  adb shell am force-stop $PKG
  start --ei theme $L --ei layout -1 --ez noprompt true
  f0=$(focused)
  [ "$(has "layout:$N")" -ge 1 ] && ok "layout:$N is on screen" || bad "layout:$N not found"
  [ -n "$f0" ] && ok "focus on start: $f0" || bad "nothing focused on start"
  adb exec-out screencap -p > "$OUT/layout_$N.png"
  key DPAD_LEFT; f1=$(focused)
  key DPAD_LEFT; f2=$(focused)
  [ "$f1" != "$f0" ] || [ "$f2" != "$f0" ] && ok "left moves focus: $f0 -> $f1 -> $f2" || bad "left did not move focus ($f0)"
  key DPAD_RIGHT; f3=$(focused)
  [ "$f3" != "$f2" ] && ok "right moves back: $f3" || log "  · right: $f3 (end of row or single item)"
  key DPAD_DOWN; f4=$(focused); log "  · down: $f4"
  key DPAD_UP; f5=$(focused); log "  · up: $f5"
  adb exec-out screencap -p > "$OUT/layout_${N}_moved.png"
  # OK on the first app opens it.
  adb shell am force-stop $PKG
  start --ez noprompt true
  fo=$(focused)
  key DPAD_CENTER; sleep 3
  t=$(top)
  case "$t" in
    $PKG/*) bad "OK on $fo stayed in RAJA OS ($t)";;
    "") bad "OK on $fo: no resumed activity";;
    *) ok "OK on $fo opened $t";;
  esac
done

log "favourites (layout 06)"
adb shell am force-stop $PKG
start --ei layout 6 --ez noprompt true
dump; [ "$(grep -c 'ما فيه مفضلة بعد' /tmp/u.xml)" -ge 1 ] && ok "empty favourites message shown" || log "  · favourites were not empty"
fa=$(focused)
adb shell input keyevent --longpress DPAD_CENTER; sleep 3
dump; n=$(has "$(echo "$fa" | tr -d '"')")
[ "$n" -ge 2 ] && ok "long OK added $fa to favourites (shown $n times)" || bad "long OK did not add $fa (shown $n times)"
adb exec-out screencap -p > "$OUT/favourites_added.png"

log "look picker with the remote (الإعدادات ← تخصيص الواجهة ← شكل الواجهة)"
adb shell am force-stop $PKG
start --ei theme 0 --ei layout -1 --ez noprompt true
for i in 1 2 3 4 5 6 7 8; do f=$(focused); [ "$f" = '"الإعدادات"' ] && break; if [ "$f" = '"بحث"' ]; then key DPAD_LEFT; else key DPAD_UP; fi; done
[ "$(focused)" = '"الإعدادات"' ] && ok "reached the settings button" || bad "could not reach settings ($(focused))"
key DPAD_CENTER; sleep 2
for i in 1 2 3 4 5 6 7 8; do f=$(focused); [ "$f" = '"تخصيص الواجهة"' ] && break; key DPAD_DOWN; done
[ "$(focused)" = '"تخصيص الواجهة"' ] && ok "reached تخصيص الواجهة" || bad "could not reach تخصيص الواجهة ($(focused))"
key DPAD_CENTER; sleep 2
f=$(focused); [ "$f" = '"customize:theme"' ] && ok "customize opens on شكل الواجهة" || bad "customize focus: $f"
adb exec-out screencap -p > "$OUT/customize.png"
key DPAD_CENTER; sleep 2
f=$(focused); [ "$f" = '"theme-option:0"' ] && ok "look picker opens on the current look ($f)" || bad "look picker focus: $f"
for i in 1 2 3 4 5 6 7; do key DPAD_DOWN; done
f=$(focused); [ "$f" = '"theme-option:7"' ] && ok "moved to $f (preview shown)" || bad "expected theme-option:7, got $f"
adb exec-out screencap -p > "$OUT/picker_preview_07.png"
key DPAD_CENTER; sleep 1
key BACK; key BACK; key BACK; sleep 2
dump; [ "$(has layout:07)" -ge 1 ] && ok "home shows look 07 with its own layout" || bad "home did not switch to 07"
adb shell am force-stop $PKG; start --ez noprompt true
dump; [ "$(has layout:07)" -ge 1 ] && ok "look 07 kept after restart" || bad "look not kept after restart"

log "look and layout chosen separately (الطائف + توزيع الرياض)"
adb shell am force-stop $PKG; start --ei theme 1 --ei layout 4 --ez noprompt true
dump; [ "$(has layout:04)" -ge 1 ] && ok "look 01 shows layout 04" || bad "layout 04 not shown with look 01"
adb exec-out screencap -p > "$OUT/taif_look_riyadh_layout.png"
adb shell am force-stop $PKG; start --ei theme 3 --ez noprompt true
dump; [ "$(has layout:04)" -ge 1 ] && ok "changing only the look kept layout 04" || bad "layout lost when the look changed"

log "moving apps with the remote (تعديل الأماكن)"
adb shell am force-stop $PKG; start --ei theme 0 --ei layout 1 --ez noprompt true --ez edit true
a1=$(focused); key DPAD_CENTER; sleep 1; key DPAD_LEFT; b1=$(focused); key DPAD_CENTER; sleep 2
adb shell am force-stop $PKG; start --ez noprompt true
dump; order=$(grep -o 'content-desc="[^"]*"' /tmp/u.xml | sed 's/content-desc=//' | grep -v ':' | tr '\n' ' ')
log "  · picked $a1, dropped on $b1; order now: $(echo $order | cut -c1-200)"
first=$(focused)
[ "$first" = "$b1" ] && ok "the two apps swapped places and the order was kept after restart" || bad "swap not kept (first is $first, expected $b1)"
adb exec-out screencap -p > "$OUT/after_move.png"

log "hide system apps"
c0=$(grep -o 'content-desc="[^"]*"' /tmp/u.xml | grep -c 'app\|"[A-Z]')
adb shell am force-stop $PKG; start --ez noprompt true --ez hide true
dump; c1=$(grep -o 'content-desc="[^"]*"' /tmp/u.xml | grep -vc ':')
[ "$c1" -lt "$c0" ] && ok "fewer cards with system apps hidden ($c0 -> $c1)" || bad "hiding changed nothing ($c0 -> $c1)"
[ "$(has 'الإعدادات')" -ge 1 ] && ok "settings button still there" || bad "settings button gone"
adb exec-out screencap -p > "$OUT/hidden_system.png"
adb shell am force-stop $PKG; start --ez noprompt true --ez hide false
dump; c2=$(grep -o 'content-desc="[^"]*"' /tmp/u.xml | grep -vc ':')
[ "$c2" -eq "$c0" ] && ok "apps came back when the switch was turned off ($c2)" || bad "apps did not come back ($c2 vs $c0)"
f=$(focused); [ "$f" = "$b1" ] && ok "moved order still in place after showing system apps again" || log "  · first card now $f"

log "screen fitting (ضبط الصورة حسب مقاس الشاشة)"
adb shell am force-stop $PKG; start --ez noprompt true --ez calib true; sleep 2
f=$(focused); [ "$f" = '"calib:size"' ] && ok "fitting panel opens on the size row" || bad "fitting focus: $f"
for i in 1 2 3 4 5; do key DPAD_LEFT; done
adb exec-out screencap -p > "$OUT/calibration_95.png"
for i in 1 2 3 4 5 6; do f=$(focused); [ "$f" = '"calib:save"' ] && break; key DPAD_DOWN; f=$(focused); [ "$f" = '"calib:save"' ] && break; key DPAD_LEFT; done
f=$(focused); [ "$f" = '"calib:save"' ] && ok "reached حفظ" || bad "could not reach حفظ ($f)"
key DPAD_CENTER; sleep 1
cs=$(adb shell run-as $PKG cat shared_prefs/raja.xml | grep -o 'calS" value="[0-9.]*' | grep -o '[0-9.]*$')
[ "$cs" = "0.95" ] && ok "size 95% saved" || bad "saved size: $cs"

log "after rebooting the emulator"
adb reboot; adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; do sleep 3; done; sleep 10
adb shell wm density 320
start --ez noprompt true
dump; [ "$(has layout:01)" -ge 1 ] && ok "layout kept after reboot" || bad "layout lost after reboot"
f=$(focused); [ "$f" = "$b1" ] && ok "app order kept after reboot" || bad "order after reboot: $f"
adb exec-out screencap -p > "$OUT/after_reboot.png"

cs=$(adb shell run-as $PKG cat shared_prefs/raja.xml | grep -o 'calS" value="[0-9.]*' | grep -o '[0-9.]*$')
[ "$cs" = "0.95" ] && ok "screen size kept after reboot ($cs)" || bad "screen size after reboot: $cs"

log "gallery designs (معرض الواجهات)"
for SC in shubra shafa okaz masmak jeddah ula baha farasan street seats cafe tram uclgate uclhall; do
  adb shell am force-stop $PKG
  start --es scene $SC --ez noprompt true
  dump; [ "$(has scene:$SC)" -ge 1 ] && ok "$SC shown" || bad "$SC not shown"
  f0=$(focused); [ -n "$f0" ] && ok "$SC: focus on $f0" || bad "$SC: nothing focused"
  adb exec-out screencap -p > "$OUT/scene_$SC.png"
done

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
