#!/usr/bin/env bash
# The owner's own app: its stream controls, a channel that stops, and the backup user taking over.
set -u
D=.github/uitest; O=$HOME/shots; mkdir -p "$O"; python3 $D/server.py > "$O/server.log" 2>&1 &
P=com.raja.tv.mine; n=0
k() { for x in "$@"; do adb shell input keyevent "$x"; sleep 0.6; done; }
UP=19; DN=20; LT=21; RT=22; OK=23; BK=4
shot() { sleep "${2:-1.6}"; n=$((n+1)); adb exec-out screencap -p > "$O/$(printf %02d $n)-$1.png"; }
fresh() { adb shell am force-stop $P; sleep 1; adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1 >/dev/null 2>&1; sleep 8; }
tab() { fresh; k $UP; for i in $(seq 1 "$1"); do k $LT; done; k $OK; }
sign() { adb shell input text "$1"; sleep .5; adb shell input keyevent 66; sleep .8; adb shell input text demo; adb shell input keyevent 66; sleep 14; }
adb install -r "$1"; for i in $(adb shell ime list -s | tr -d '\r'); do adb shell ime disable "$i"; done; adb logcat -c
fresh; sign backup; shot home
tab 7; sleep 2; k $LT $DN; shot users; k $OK; sleep 2; shot adduser; sign demo; shot home2
tab 7; sleep 2; k $DN $DN $DN $DN $DN $DN; shot stream; k $LT; k $DN $DN $DN $DN; k $OK; shot backup-set
tab 1; k $LT; sleep 2; k $OK; sleep 3; k 9; shot play 7; shot cut 7; shot cut2 9; shot cut3 12; shot moved 25; shot moved2 25; shot moved3 25
tab 7; sleep 2; k $DN $DN $DN $DN $DN $DN $LT $UP $UP $UP $OK; shot hls-on; echo "== HLS" >> "$O/server.log"; tab 1; k $LT; sleep 2; k $OK; sleep 3; k 8; shot hls-play 14
adb logcat -d | grep -E "AndroidRuntime: (FATAL|Process|java|kotlin|[[:space:]]+at com.raja)" | head -60 > "$O/crash.txt"; adb shell pidof $P > "$O/alive.txt"; cat "$O/crash.txt" "$O/alive.txt"
