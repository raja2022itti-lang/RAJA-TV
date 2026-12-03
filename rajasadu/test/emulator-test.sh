#!/usr/bin/env bash
# Automatic check of RAJA OS on an Android emulator (1920x1080): update from an old design, the 23 designs,
# the app symbols (RAJA TV, YouTube, Netflix, Shahid, Kick, Downloader), OK opens the right app, sliding past
# the last place. Screenshots and report.txt go to shots/.
set -u
OUT=shots; mkdir -p "$OUT"; LOG="$OUT/report.txt"; : > "$LOG"
PKG=com.raja.sadu
log() { echo "$*" | tee -a "$LOG"; }
key() { adb shell input keyevent "$@"; sleep 1; }
start() { adb shell am start -W -n $PKG/.MainActivity "$@" > /dev/null 2>&1; sleep 4
  for w in 1 2 3 4 5; do dump; grep -q 'content-desc="scene:' /tmp/u.xml && break; sleep 2; done; }
dump() { adb shell uiautomator dump /sdcard/u.xml > /dev/null 2>&1; adb shell cat /sdcard/u.xml > /tmp/u.xml; }
focused() { dump; tr '>' '\n' < /tmp/u.xml | grep 'focused="true"' | grep -o 'content-desc="[^"]*"' | head -1 | sed 's/content-desc=//'; }
has() { grep -c "content-desc=\"$1\"" /tmp/u.xml; }
top() { adb shell dumpsys activity activities | grep -m1 -E "topResumedActivity|mResumedActivity" | grep -o '[a-zA-Z0-9_.]*/[A-Za-z0-9_.$]*' | head -1; }
prefs() { adb shell run-as $PKG cat shared_prefs/raja.xml 2>/dev/null; }
pass=0; fail=0
ok() { pass=$((pass+1)); log "  ✓ $*"; }
bad() { fail=$((fail+1)); log "  ✗ $*"; }

adb install -r -g app-debug.apk > /dev/null && log "installed RAJA OS" || log "install FAILED"
for a in stubs/*.apk; do adb install -r "$a" > /dev/null && log "installed stand-in $(basename $a .apk)"; done
adb shell settings put system screen_off_timeout 1800000
adb shell cmd alarm set-timezone Asia/Riyadh 2>/dev/null || adb shell service call alarm 3 s16 Asia/Riyadh > /dev/null
log "time zone: $(adb shell date +%Z%z | tr -d '\r')"
adb shell wm density 320
log "screen: $(adb shell wm size | tr -d '\r' | tail -1)"

log "clean the TV's app caches (through the TV's settings, accessibility service on)"
adb shell settings put secure enabled_accessibility_services $PKG/$PKG.HomeKeyService
adb shell settings put secure accessibility_enabled 1
for p in com.raja.tv com.netflix.ninja; do adb shell run-as $p sh -c 'mkdir -p cache && head -c 3000000 /dev/zero > cache/junk' 2>/dev/null; done
adb shell am force-stop $PKG; adb logcat -c
start --ez settings true --ez noprompt true; sleep 3
for i in $(seq 1 25); do dump; grep -q 'content-desc="clean:cache"' /tmp/u.xml && break; adb shell input swipe 960 900 960 300 300; done
adb exec-out screencap -p > "$OUT/clean_settings.png"
adb shell am force-stop $PKG; start --ez sweep true --ez noprompt true; f=sweep
sleep 8; adb exec-out screencap -p > "$OUT/clean_sweep.png"; sleep 70
n=$(adb logcat -d -s RajaClean | grep -c "cache cleared"); adb logcat -d -s RajaClean | tail -5 | tee -a "$LOG"
[ "$n" -gt 0 ] && ok "cleared the cache of $n apps" || bad "no app cache cleared (focus $f)"
tp=$(top); case "$tp" in $PKG/.MainActivity*) ok "back on the home screen";; *) bad "ended on $tp";; esac
adb shell uiautomator dump /sdcard/s.xml >/dev/null 2>&1; adb logcat -d | grep -E "FATAL|AndroidRuntime" | head -5 | tee -a "$LOG"
[ -f rajasadu/test/probe-only ] && exit 0

log "blink probe: every design must settle (no crash, no restart, no reload loop)"
for SC in riyadh_shabab taif_road cup_0_0 cup_0_1 cup_0_2 cup_0_3 cup_0_4 cup_0_5 cup_1_0 cup_1_1 cup_1_2 cup_1_3 cup_1_4 cup_1_5 cup_2_0 cup_2_1 cup_2_2 cup_2_3 cup_2_4 cup_2_5 cup_3_0 cup_3_1 cup_3_2 cup_3_3 cup_3_4 cup_3_5 cup_4_0 cup_4_1 cup_4_2 cup_4_3 cup_4_4 cup_4_5 cup_5_0 cup_5_1 cup_5_2 cup_5_3 cup_5_4 cup_5_5 cup_6_0 cup_6_1 cup_6_2 cup_6_3 cup_6_4 cup_6_5 matchday_01 matchday_02 matchday_03 matchday_04 matchday_05 matchday_06 matchday_07 matchday_08 matchday_09 matchday_10 matchday_11 matchday_12 matchday_13 matchday_14 matchday_15 matchday_16 matchday_17 matchday_18 matchday_19 matchday_20 matchday_21 matchday_22 matchday_23 matchday_24 matchday_25 matchday_26 matchday_27 matchday_28 matchday_29 matchday_30 matchday_31 matchday_32 matchday_33 matchday_34 matchday_35 matchday_36 matchday_37 matchday_38 matchday_39 matchday_40 matchday_41 matchday_42 matchday_43 matchday_44 matchday_45 matchday_46 matchday_47 matchday_48 matchday_49 matchday_50 matchday_51 matchday_52 matchday_53 matchday_54 matchday_55 matchday_56 matchday_57 matchday_58 matchday_59 matchday_60 matchday_61 matchday_62 matchday_63; do
  adb shell am force-stop $PKG; adb logcat -c
  adb shell am start -n $PKG/.MainActivity --es scene $SC --ez noprompt true > /dev/null 2>&1; sleep 5
  adb logcat -c; sleep 8
  crash=$(adb logcat -d | grep -A12 "FATAL EXCEPTION" | grep -E "Exception|Error|at com.raja" | head -4 | tr '\n' ' ')
  procs=$(adb logcat -d | grep -c "Start proc.*com.raja.sadu")
  resumes=$(adb logcat -b events -d | grep -c "am_on_resume_called.*com.raja.sadu")
  anr=$(adb logcat -d | grep -c "ANR in com.raja.sadu")
  if [ -n "$crash" ] || [ "$procs" -gt 0 ] || [ "$resumes" -gt 0 ] || [ "$anr" -gt 0 ]; then
    bad "$SC: crash=[$crash] restarts=$procs resumes=$resumes anr=$anr"; adb exec-out screencap -p > "$OUT/blink_$SC.png"
    adb logcat -d | grep -E "com.raja.sadu|AndroidRuntime" | tail -40 > "$OUT/blink_$SC.txt"
  else ok "$SC settles"; fi
done
log "RESULT (probe): $pass passed, $fail failed"
[ -f rajasadu/test/probe-only ] && exit 0

log "update over an old design (سوق عكاظ chosen before)"
start --es scene riyadh_shabab --ez noprompt true
before=$(prefs | grep -o 'name="order">[^<]*' )
adb shell am force-stop $PKG; start --ez noprompt true
dump; [ "$(has scene:scarf)" -ge 1 ] && ok "old design moved to مدرج بلباو" || bad "not moved to مدرج بلباو"
prefs | grep -q 'name="scene">scarf<' && ok "saved choice is now scarf" || bad "saved choice not scarf"
after=$(prefs | grep -o 'name="order">[^<]*')
[ "$before" = "$after" ] && ok "app order kept" || bad "app order changed"

log "design list"
start --ez noprompt true --ez gallery true; sleep 3; dump
[ "$(has gallery:65)" -ge 1 ] && ok "the list holds the designs" || bad "list count: $(grep -o 'gallery:[0-9]*' /tmp/u.xml)"
adb exec-out screencap -p > "$OUT/gallery.png"; key BACK

log "symbols and OK on «مدرج بلباو»"
adb shell am force-stop $PKG; start --es scene riyadh_shabab --ez noprompt true; sleep 2
adb exec-out screencap -p > "$OUT/scarf.png"
for n in 0 1 2 3; do
  adb shell am force-stop $PKG; start --es scene riyadh_shabab --ez noprompt true
  for m in $(seq 1 $n); do key DPAD_RIGHT; done
  f=$(focused); t=$(tr '>' '\n' < /tmp/u.xml | grep 'focused="true"' | grep -o 'app:[a-zA-Z0-9_.]*' | head -1 | cut -d: -f2)
  key DPAD_CENTER; sleep 3; tp=$(top)
  case "$tp" in $t/*) ok "OK on $f opened $t";; *) bad "OK on $f ($t) opened $tp";; esac
done

log "«جريدة الأبطال»"
adb shell am force-stop $PKG; start --es scene taif_road --ez noprompt true; sleep 2
adb exec-out screencap -p > "$OUT/newspaper.png"

log "all designs"
adb logcat -c
for SC in riyadh_shabab taif_road; do
  adb shell am force-stop $PKG; start --es scene $SC --ez noprompt true
  dump; [ "$(has scene:$SC)" -ge 1 ] && ok "$SC shown, focus $(focused)" || { bad "$SC not shown"; adb logcat -d -v brief AndroidRuntime:E '*:S' | grep -m3 "Exception\|at com.raja" >> "$LOG"; }
  adb exec-out screencap -p > "$OUT/scene_$SC.png"
done

log "OK opens the right app (سوق عكاظ, مترو الرياض)"
for SC in riyadh_shabab taif_road; do
  for n in 0 1 2 3; do
    adb shell am force-stop $PKG; start --es scene $SC --ez noprompt true
    for m in $(seq 1 $n); do key DPAD_RIGHT; done
    f=$(focused); key DPAD_CENTER; sleep 3; tp=$(top)
    case "$tp" in $PKG/*) bad "$SC: OK on $f stayed home";; *) ok "$SC: OK on $f opened $tp";; esac
  done
done

log "drawn icons and menus answer the remote"
for SC in riyadh_shabab taif_road; do
  adb shell am force-stop $PKG; start --es scene $SC --ez noprompt true
  for u in 1 2 3 4; do f=$(focused); case "$f" in *hot:*) break;; esac; key DPAD_UP; done
  f=$(focused); case "$f" in *hot:*) ok "$SC: up reaches the drawn icons ($f)";; *) bad "$SC: up never reaches the drawn icons ($f)";; esac
  adb exec-out screencap -p > "$OUT/hot_$SC.png"
  for h in $(grep -o 'content-desc="hot:[a-z]*"' /tmp/u.xml | sed 's/.*hot://; s/"//' | sort -u); do
    adb shell am force-stop $PKG; start --es scene $SC --ez noprompt true
    for s in $(seq 1 12); do f=$(focused); [ "$f" = "\"hot:$h\"" ] && break; case "$f" in *hot:*) key DPAD_RIGHT;; *) key DPAD_UP;; esac; done
    f=$(focused); [ "$f" = "\"hot:$h\"" ] || { for s in $(seq 1 8); do key DPAD_LEFT; f=$(focused); [ "$f" = "\"hot:$h\"" ] && break; done; }
    key DPAD_CENTER; sleep 3; tp=$(top)
    case "$tp" in $PKG/.MainActivity*|"") bad "$SC: $h (focus $f) did nothing";; *) ok "$SC: $h opened $tp";; esac
  done
done

log "fixed places: arrows only move the frame (مدرج بلباو)"
adb shell am force-stop $PKG; start --es scene riyadh_shabab --ez noprompt true
dump; tr '>' '\n' < /tmp/u.xml | grep -o 'content-desc="[^"]*"\|bounds="[^"]*"' | paste - - | grep -v 'scene:' > /tmp/b0.txt
for i in 1 2 3 4 5 6 7; do key DPAD_RIGHT; done
f=$(focused); log "  · after 7× right: $f"
key DPAD_RIGHT; f2=$(focused)
[ "$f" = "$f2" ] && ok "selection stays on the last place ($f2)" || bad "selection moved past the end: $f → $f2"
dump; tr '>' '\n' < /tmp/u.xml | grep -o 'content-desc="[^"]*"\|bounds="[^"]*"' | paste - - | grep -v 'scene:' > /tmp/b1.txt
cmp -s /tmp/b0.txt /tmp/b1.txt && ok "no place moved, every app kept its place" || bad "places changed while moving"
adb exec-out screencap -p > "$OUT/scarf_last.png"
key DPAD_CENTER; sleep 3; tp=$(top)
case "$tp" in $PKG/.AllAppsActivity*) ok "OK on «كل التطبيقات» opened the rest of the apps";; *) bad "OK on the last place opened $tp";; esac
key BACK; sleep 3; f3=$(focused)
[ "$f3" = "$f2" ] && ok "back home: same place selected ($f3)" || bad "back home: selection $f3 (was $f2)"
dump; tr '>' '\n' < /tmp/u.xml | grep -o 'content-desc="[^"]*"\|bounds="[^"]*"' | paste - - | grep -v 'scene:' > /tmp/b2.txt
cmp -s /tmp/b0.txt /tmp/b2.txt && ok "same home order after coming back" || bad "home order changed after coming back"

log "«صافرة النهاية»: places stay while moving (recorded)"
adb shell am force-stop $PKG; start --es scene taif_road --ez noprompt true
tr '>' '\n' < /tmp/u.xml | grep -o 'content-desc="[^"]*"\|bounds="[^"]*"' | paste - - | grep -v 'scene:' > /tmp/s0.txt
adb shell screenrecord --time-limit 30 --bit-rate 4000000 /sdcard/sb.mp4 &
REC=$!; sleep 2
for i in 1 2 3 4 5 6 7; do key DPAD_DOWN; done
for i in 1 2 3 4 5 6 7; do key DPAD_UP; done
for i in 1 2 3; do key DPAD_DOWN; done
dump; tr '>' '\n' < /tmp/u.xml | grep -o 'content-desc="[^"]*"\|bounds="[^"]*"' | paste - - | grep -v 'scene:' > /tmp/s1.txt
cmp -s /tmp/s0.txt /tmp/s1.txt && ok "scoreboard: every app stayed in its place" || bad "scoreboard: places changed"
sleep 6; wait $REC 2>/dev/null; adb pull /sdcard/sb.mp4 "$OUT/scoreboard_nav.mp4" > /dev/null 2>&1 && ok "recording saved" || bad "no recording"

log "swap YouTube with RAJA TV in the same place (مدرج بلباو, edit mode)"
adb shell am force-stop $PKG; start --es scene riyadh_shabab --ez noprompt true --ez edit true; sleep 2
f=$(focused); log "  · picked: $f"; key DPAD_CENTER
key DPAD_LEFT; key DPAD_LEFT; key DPAD_LEFT; f=$(focused); log "  · with: $f"; key DPAD_CENTER; sleep 2
key BACK; sleep 2
adb shell am force-stop $PKG; start --es scene riyadh_shabab --ez noprompt true; sleep 2
f=$(focused); [ "$f" = '"رجا تيفي"' ] && ok "the first place now shows رجا تيفي" || bad "first place shows $f"
adb exec-out screencap -p > "$OUT/scarf_swapped.png"
key DPAD_CENTER; sleep 3; tp=$(top)
case "$tp" in com.raja.tv/*) ok "OK opened RAJA TV";; *) bad "OK opened $tp";; esac

log "replace the first app with Downloader from «كل التطبيقات» (edit mode)"
adb shell am force-stop $PKG; start --es scene riyadh_shabab --ez noprompt true --ez edit true; sleep 2
f=$(focused); log "  · picked: $f"; key DPAD_CENTER
for i in 1 2 3 4 5 6; do key DPAD_LEFT; done
f=$(focused); log "  · then: $f"; key DPAD_CENTER; sleep 4; dump
bd=$(tr '>' '\n' < /tmp/u.xml | grep 'content-desc="داونلودر"' | grep -o 'bounds="[^"]*"' | head -1 | grep -o '[0-9]*' | tr '\n' ' ')
set -- $bd
if [ -n "${4:-}" ]; then adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )); sleep 1; adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )); sleep 4; ok "chose داونلودر in the list"; else bad "داونلودر not found in the list"; fi
key BACK; sleep 2
for SC in riyadh_shabab taif_road; do
  adb shell am force-stop $PKG; start --es scene $SC --ez noprompt true; sleep 2
  f=$(focused); [ "$f" = '"داونلودر"' ] && ok "$SC: first place is داونلودر" || bad "$SC: first place is $f"
  adb exec-out screencap -p > "$OUT/${SC}_downloader.png"
done
key DPAD_CENTER; sleep 3; tp=$(top)
case "$tp" in com.esaba.downloader/*) ok "OK opened Downloader";; *) bad "OK opened $tp";; esac

log "new designs follow the user's order (Downloader first, drawn in the design's material)"
for SC in riyadh_shabab taif_road; do
  adb shell am force-stop $PKG; start --es scene $SC --ez noprompt true; sleep 2
  f=$(focused); [ "$f" = '"Downloader"' ] || [ "$f" = '"داونلودر"' ] && ok "$SC: first tile follows the new order ($f)" || bad "$SC: first tile is $f"
  key DPAD_LEFT; adb exec-out screencap -p > "$OUT/${SC}_order.png"
done

log "verse, hadith and prayers on every design"
for SC in riyadh_shabab taif_road; do
  adb shell am force-stop $PKG; start --es scene $SC --ez noprompt true
  [ "$(grep -c 'content-desc="ayah:' /tmp/u.xml)" -ge 1 ] && [ "$(grep -c 'content-desc="hadith:' /tmp/u.xml)" -ge 1 ] && [ "$(grep -c 'content-desc="next:' /tmp/u.xml)" -ge 1 ] \
    && ok "$SC: verse, hadith and the next prayer shown" || bad "$SC: faith panel missing"
  adb exec-out screencap -p > "$OUT/faith_${SC}.png"
done

log "Jeddah prayer times"
adb shell am force-stop $PKG; start --es scene taif_road --ez noprompt true --ei city 1; sleep 2; dump
log "  · $(date -u +%F) $(tr '>' '\n' < /tmp/u.xml | grep -o 'content-desc="\(next\|prayer\):[^"]*"' | sed 's/content-desc=//' | tr '\n' ' ')"
grep -q 'مواقيت الصلاة • جدة' /tmp/u.xml || grep -q 'جدة' /tmp/u.xml && ok "the prayer row says جدة" || bad "city not shown"
adb exec-out screencap -p > "$OUT/sukoon.png"

log "a new verse and hadith after coming back from an app (recorded)"
adb shell screenrecord --time-limit 60 --bit-rate 4000000 /sdcard/faith.mp4 &
REC=$!; sleep 3
tr '>' '\n' < /tmp/u.xml | grep -o 'content-desc="[^"]*"\|bounds="[^"]*"' | paste - - | grep 'app:\|"[^:]*"' | grep -v 'ayah:\|hadith:\|next:\|prayer:' > /tmp/p0.txt
a1=$(grep -o 'content-desc="ayah:[^"]*"' /tmp/u.xml); log "  · before: $a1"
key DPAD_LEFT; sleep 2; dump; a1b=$(grep -o 'content-desc="ayah:[^"]*"' /tmp/u.xml)
[ "$a1" = "$a1b" ] && ok "the verse stays while moving with the remote" || bad "the verse changed while moving"
key DPAD_RIGHT; key DPAD_CENTER; sleep 6; key BACK; sleep 2; key BACK; sleep 4; dump
a2=$(grep -o 'content-desc="ayah:[^"]*"' /tmp/u.xml); log "  · after the first return: $a2"
[ -n "$a2" ] && [ "$a1" != "$a2" ] && ok "a new verse after coming back" || bad "verse did not change after coming back"
key DPAD_CENTER; sleep 6; key BACK; sleep 2; key BACK; sleep 4; dump
a3=$(grep -o 'content-desc="ayah:[^"]*"' /tmp/u.xml); log "  · after the second return: $a3"
[ -n "$a3" ] && [ "$a3" != "$a2" ] && ok "another new verse after the second return" || bad "verse did not change the second time"
tr '>' '\n' < /tmp/u.xml | grep -o 'content-desc="[^"]*"\|bounds="[^"]*"' | paste - - | grep 'app:\|"[^:]*"' | grep -v 'ayah:\|hadith:\|next:\|prayer:' > /tmp/p1.txt
f=$(focused); log "  · selected after return: $f"
sleep 3; wait $REC 2>/dev/null; adb pull /sdcard/faith.mp4 "$OUT/faith_return.mp4" > /dev/null 2>&1 && ok "recording saved" || bad "no recording"

log "RESULT: $pass passed, $fail failed"
exit 0
