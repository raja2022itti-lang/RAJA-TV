#!/usr/bin/env bash
# Walks the TV app with the remote's keys only, a picture at each stop.
set -u
D=.github/uitest; O=$HOME/shots; mkdir -p "$O"
python3 $D/server.py > "$O/server.log" 2>&1 &
sleep 2; curl -s localhost:8787/api/schedule | head -c 80; echo
P=com.raja.tv.exp; n=0
k() { for x in "$@"; do adb shell input keyevent "$x"; sleep 0.45; done; }
UP=19; DN=20; LT=21; RT=22; OK=23; BK=4
shot() { sleep "${2:-1.6}"; n=$((n+1)); adb exec-out screencap -p > "$O/$(printf %02d $n)-$1.png"; }
# What holds the selection, as the accessibility tree says.
who() { sleep 1; adb exec-out uiautomator dump /dev/tty 2>/dev/null | tr '>' '\n' | grep -A2 'focused="true"' | grep -oE 'text="[^"]*"|bounds="[^"]*"|class="[^"]*"' | tr '\n' ' ' >> "$O/focus.txt"; echo " <- $1" >> "$O/focus.txt"; }
adb install -r "$1"
for i in $(adb shell ime list -s | tr -d '\r'); do adb shell ime disable "$i"; done
adb logcat -c
adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1 >/dev/null 2>&1
sleep 9; k $UP; shot login 1; k $DN
adb shell input text demo; sleep .5; adb shell input keyevent 66; sleep .8; adb shell input text demo; shot login-filled 1; adb shell input keyevent 66
fresh() { adb shell am force-stop $P; sleep 1; adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1 >/dev/null 2>&1; sleep 8; }
tab() { fresh; k $UP; for i in $(seq 1 "$1"); do k $LT; done; k $OK; }
shot home-match 14; sleep 7; shot home-title 1
k $DN; shot home-matches; k $LT; shot home-matches2; k $DN $LT; shot home-channels; k $DN $LT $LT $LT $LT; shot home-films; k $DN; shot home-shows
k $BK; shot home-back; k $UP; shot bar 1
tab 2; shot matches 3; k $DN $LT; shot second; k $OK; shot second-channel 5; k $BK; sleep 3
k $DN $LT $LT; shot third; k $OK; shot picker 3; k $LT; k $RT; shot picker-side; k $DN $DN; shot picker-down; k $BK; shot picker-back
k $DN; shot picker-back-dn; tab 2; k $DN $LT $LT $OK; sleep 3; k $DN $OK; shot picked 6; k $BK; sleep 3; shot after-picked; k $DN $LT $LT $OK; shot picked-again 5
fresh; k $DN $LT $LT; shot home-third; k $OK; shot home-picked 5
adb logcat -d | grep -E "AndroidRuntime: (FATAL|Process|java|kotlin|[[:space:]]+at com.raja)" | head -80 > "$O/crash.txt"
adb shell pidof $P > "$O/alive.txt"; cat "$O/crash.txt" "$O/alive.txt"
cd "$O" && for f in *.png; do convert "$f" -resize 1280x -quality 85 "${f%.png}.jpg" && rm "$f"; done; ls
