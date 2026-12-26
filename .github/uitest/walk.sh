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
adb shell input text demo; sleep .5; adb shell input keyevent 66; sleep .8; adb shell input text demo; shot login-filled 1; adb shell input keyevent 66; shot splash 0.4
fresh() { adb shell am force-stop $P; sleep 1; adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1 >/dev/null 2>&1; sleep 8; }
tab() { fresh; k $UP; for i in $(seq 1 "$1"); do k $LT; done; k $OK; }
shot home-match 14; sleep 7; shot home-title 1
k $DN; shot home-matches; k $LT; shot home-matches2; k $DN $LT; shot home-channels; k $DN $LT $LT $LT $LT; shot home-films; k $DN; shot home-shows
k $BK; shot home-back; k $UP; shot bar 1
tab 1; shot live 3; k $DN $DN; shot live-cat; k $LT; shot live-channel 5; k $DN $DN; shot live-channel3 5
k $OK; shot player 2; k $OK; shot player-list; k $BK; shot player-closed; k $BK; shot live-again 4; k $LT; shot live-buttons; k $BK; shot live-back
tab 2; shot matches 3; k $DN; shot matches-live; k $DN $LT; shot matches-second; k $OK; shot match-channel 4; k $BK; shot matches-return 3; k $LT $OK; shot four 3
tab 3; shot films 3; k $LT $LT; shot films-cat; k $DN $LT $LT; shot films-grid; k $DN $DN $DN; shot films-deep
k $OK; shot film 4; k $DN; shot film-similar; k $UP $OK; shot film-playing 45; k $BK; sleep 1; who after-film; k $BK; shot film-resume 3; k $BK; shot films-return 3; k $BK; shot films-top
tab 4; shot series 3; k $DN $OK; shot show 4; who show; k $DN; who show-dn; k $DN; who show-dn2; shot show-dn; k $LT; who show-dn-lt; shot show-episode; k $OK; sleep 45; k $BK; sleep 1; k $BK; shot show-resume 3
tab 5; shot downloads 2
tab 7; shot settings 2; k $DN $DN $DN $DN; shot settings-play; k $LT $OK; shot settings-switch
fresh; shot home-continue 2; k $DN; shot home-continue2; k $UP $UP $LT $LT $LT $LT $LT $LT $OK; shot search 2; k $DN; shot search-new; k $UP; adb shell input text raja; shot search-typed 3; k $DN; shot search-row
adb logcat -d | grep -E "AndroidRuntime: (FATAL|Process|java|kotlin|[[:space:]]+at com.raja)" | head -80 > "$O/crash.txt"
adb shell pidof $P > "$O/alive.txt"; cat "$O/crash.txt" "$O/alive.txt"
cd "$O" && for f in *.png; do convert "$f" -resize 1280x -quality 85 "${f%.png}.jpg" && rm "$f"; done; ls
