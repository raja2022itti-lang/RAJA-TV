#!/usr/bin/env bash
# Automatic check of RAJA OS Sadu on an Android emulator (1920x1080): every layout is opened, the remote's
# arrows are pressed, OK opens an app, the layout picker is driven with the remote, and the choice must survive
# a restart. Screenshots and report.txt go to shots/.
set -u
OUT=shots; mkdir -p "$OUT"; LOG="$OUT/report.txt"; : > "$LOG"
PKG=com.raja.sadu
log() { echo "$*" | tee -a "$LOG"; }
key() { adb shell input keyevent "$@"; sleep 1; }
start() { adb shell am start -W -n $PKG/.MainActivity "$@" > /dev/null 2>&1; sleep 4; }
dump() { adb shell uiautomator dump /sdcard/u.xml > /dev/null 2>&1; adb shell cat /sdcard/u.xml > /tmp/u.xml; }
focused() { dump; tr '>' '\n' < /tmp/u.xml | grep 'focused="true"' | grep -o 'content-desc="[^"]*"' | head -1 | sed 's/content-desc=//'; }
has() { grep -c "content-desc=\"$1\"" /tmp/u.xml; }
top() { adb shell dumpsys activity activities | grep -m1 -E "topResumedActivity|mResumedActivity" | grep -o '[a-z0-9_.]*/[A-Za-z0-9_.$]*' | head -1; }
pass=0; fail=0
ok() { pass=$((pass+1)); log "  ✓ $*"; }
bad() { fail=$((fail+1)); log "  ✗ $*"; }

adb install -r -g app-debug.apk > /dev/null && log "installed" || log "install FAILED"
adb shell settings put system screen_off_timeout 1800000
# A TV screen: 1920x1080 landscape at TV density.
adb shell wm size 1080x1920; adb shell wm density 320
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1
adb shell wm size; adb shell wm density
adb shell pm list packages -3 | sed 's/package://' > "$OUT/third-party-apps.txt"
log "launcher apps on the emulator: $(adb shell cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.LAUNCHER 2>/dev/null | grep -c 'packageName=')"

for L in 0 1 2 3 4 5 6 7 8 9 10 11; do
  N=$(printf %02d $L)
  log "layout $N"
  adb shell am force-stop $PKG
  start --ei layout $L --ez noprompt true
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
key DPAD_DOWN; fa=$(focused)
adb shell input keyevent --longpress DPAD_CENTER; sleep 3
dump; n=$(has "$(echo "$fa" | tr -d '"')")
[ "$n" -ge 2 ] && ok "long OK added $fa to favourites (shown $n times)" || bad "long OK did not add $fa (shown $n times)"
adb exec-out screencap -p > "$OUT/favourites_added.png"

log "layout picker with the remote"
adb shell am force-stop $PKG
start --ei layout 0 --ez noprompt true
for i in 1 2 3 4 5 6; do f=$(focused); [ "$f" = '"الإعدادات"' ] && break; key DPAD_UP; done
[ "$(focused)" = '"الإعدادات"' ] && ok "reached the settings button" || bad "could not reach settings ($(focused))"
key DPAD_CENTER; sleep 2
for i in 1 2 3 4 5 6 7 8; do f=$(focused); [ "$f" = '"توزيع التطبيقات"' ] && break; key DPAD_DOWN; done
[ "$(focused)" = '"توزيع التطبيقات"' ] && ok "reached المظهر ← توزيع التطبيقات" || bad "could not reach the layout setting ($(focused))"
key DPAD_CENTER; sleep 2
f=$(focused); [ "$f" = '"layout-option:00"' ] && ok "picker opens on the current layout ($f)" || bad "picker focus: $f"
dump; c=$(grep -o 'content-desc="layout-option:[0-9]*"' /tmp/u.xml | wc -l); log "  · options visible on screen: $c"
adb exec-out screencap -p > "$OUT/picker.png"
for i in 1 2 3 4 5 6 7; do key DPAD_DOWN; done
f=$(focused); [ "$f" = '"layout-option:07"' ] && ok "moved to $f" || bad "expected option 07, got $f"
key DPAD_CENTER; sleep 1
adb exec-out screencap -p > "$OUT/picker_chosen_07.png"
key BACK; key BACK; sleep 2
dump; [ "$(has layout:07)" -ge 1 ] && ok "home switched to layout 07 right after choosing" || bad "home did not switch to 07"
adb exec-out screencap -p > "$OUT/home_after_pick_07.png"
adb shell am force-stop $PKG
start --ez noprompt true
dump; [ "$(has layout:07)" -ge 1 ] && ok "layout 07 kept after the app was closed and opened again" || bad "layout not kept after restart"
adb reboot; adb wait-for-device; adb shell wm size 1080x1920; until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; do sleep 3; done; sleep 10
adb shell wm size 1080x1920; adb shell wm density 320; adb shell settings put system user_rotation 1
start --ez noprompt true
dump; [ "$(has layout:07)" -ge 1 ] && ok "layout 07 kept after rebooting the emulator" || bad "layout not kept after reboot"
adb exec-out screencap -p > "$OUT/after_reboot.png"

log "RESULT: $pass passed, $fail failed"
exit 0
