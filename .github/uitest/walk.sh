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
adb install -r "$1"
for i in $(adb shell ime list -s | tr -d '\r'); do adb shell ime disable "$i"; done
adb logcat -c
adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1 >/dev/null 2>&1
sleep 9; k $UP $OK; shot login 1; k $DN
adb shell input text demo; sleep .5; adb shell input keyevent 66; sleep .8; adb shell input text demo; shot login-filled 1; adb shell input keyevent 66
shot home-match 14
k $LT; shot home-second 1; sleep 9; shot home-banner2 1
k $DN; shot home-row1; k $LT $LT $LT; shot home-row1-moved
k $DN; shot home-row2; k $DN $LT $LT; shot home-films; k $DN; shot home-shows
k $BK; shot home-back; k $UP; shot bar
k $LT $OK; shot live 3; k $DN $DN; shot live-cat; k $UP; k $LT; shot live-channel 4; k $DN $DN; shot live-channel3 4
k $OK; shot player 2; k $OK; shot player-list; k $BK; k $BK; shot live-again 3
k $BK $UP; k $LT $OK; shot matches 3; k $DN $LT; shot matches-second; k $OK; shot match-channel 3; k $BK
k $BK; shot home-from-matches 2; k $UP $LT $LT $LT $OK; shot films 3; k $LT $LT; shot films-cat; k $DN $LT $LT; shot films-grid; k $DN $DN $DN; shot films-deep
k $OK; shot film 3; k $OK; shot film-playing 5; k $BK $BK; shot film-resume 2; k $BK; shot films-return 2
k $BK $BK; k $UP $LT $LT $LT $LT $OK; shot series 3; k $DN $OK; shot show 3; k $DN; shot show-seasons 1; k $DN $LT; shot show-episode
k $BK $BK $BK; k $UP $LT $LT $LT $LT $LT $OK; shot downloads 2; k $BK; k $UP $LT $LT $LT $LT $LT $LT $LT $OK; shot settings 2; k $DN $DN $DN $DN; shot settings-play; k $LT $OK; shot settings-switch
k $BK; shot home-continue 2; k $UP $LT $LT $LT $LT $LT $LT $OK; shot search 2
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime" -A 25 | head -120 > "$O/crash.txt"
adb shell pidof $P > "$O/alive.txt"; cat "$O/crash.txt" "$O/alive.txt"
cd "$O" && for f in *.png; do convert "$f" -resize 1280x -quality 85 "${f%.png}.jpg" && rm "$f"; done; ls
