#!/usr/bin/env bash
# The sign-in: a server that always answers 404, then one that stumbles once.
set -u
D=.github/uitest; O=$HOME/shots; mkdir -p "$O"; python3 $D/server.py > "$O/server.log" 2>&1 &
P=com.raja.tv.exp; n=0
k() { for x in "$@"; do adb shell input keyevent "$x"; sleep 0.6; done; }
shot() { sleep "${2:-1.6}"; n=$((n+1)); adb exec-out screencap -p > "$O/$(printf %02d $n)-$1.png"; }
open() { adb shell am force-stop $P; adb shell pm clear $P >/dev/null; adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1 >/dev/null 2>&1; sleep 9; }
sign() { open; k 23; sleep 2; adb shell input text "$1"; sleep 1; adb shell input keyevent 66; sleep 2; adb shell input text demo; sleep 1; k 4; k 20 20 20 23; }
adb install -r "$1"; adb logcat -c
sign refused; shot refused 9
sign once; shot once 14
adb logcat -d | grep -E "AndroidRuntime: (FATAL|Process|java|kotlin|[[:space:]]+at com.raja)" | head -60 > "$O/crash.txt"; cat "$O/crash.txt"
