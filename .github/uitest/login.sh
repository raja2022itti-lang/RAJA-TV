#!/usr/bin/env bash
# The sign-in with the TV's own on-screen keyboard.
set -u
D=.github/uitest; O=$HOME/shots; mkdir -p "$O"; python3 $D/server.py > "$O/server.log" 2>&1 &
P=com.raja.tv.exp; n=0
k() { for x in "$@"; do adb shell input keyevent "$x"; sleep 0.6; done; }
shot() { sleep "${2:-1.6}"; n=$((n+1)); adb exec-out screencap -p > "$O/$(printf %02d $n)-$1.png"; }
open() { adb shell am force-stop $P; adb shell pm clear $P >/dev/null; adb shell monkey -p $P -c android.intent.category.LEANBACK_LAUNCHER 1 >/dev/null 2>&1; sleep 9; }
adb install -r "$1"; adb shell ime list -s; adb logcat -c
open; shot opened; k 23; shot user-ok 3; adb shell input text demo; shot user-typed; adb shell input keyevent 66; shot pass-next 3
adb shell input text 'demo'; shot pass-typed 2; k 4; shot keyboard-closed; k 20; shot down; k 20; shot down2
open; k 4; k 20; shot pass-focus 2; k 66; shot pass-enter 3; k 4 4
open; k 23; sleep 2; adb shell input text demo; k 66; sleep 1; adb shell input text demo; k 66; shot signed-in 12
adb logcat -d | grep -E "AndroidRuntime: (FATAL|Process|java|kotlin|[[:space:]]+at com.raja)" | head -60 > "$O/crash.txt"; cat "$O/crash.txt"
