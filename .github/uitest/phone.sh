#!/usr/bin/env bash
set -u
D=.github/uitest; O=$HOME/shots; mkdir -p "$O"; python3 $D/server.py > "$O/server.log" 2>&1 &
sleep 2; P=com.raja.tv.exp; n=0
shot() { sleep "${2:-2}"; n=$((n+1)); adb exec-out screencap -p > "$O/$(printf %02d $n)-$1.png"; }
tap() { # by the text on the screen
  adb exec-out uiautomator dump /dev/tty 2>/dev/null | python3 -c "
import re,sys
t=sys.stdin.read()
m=[x for x in re.findall(r'text=\"([^\"]*)\"[^>]*?bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"',t) if x[0]=='$1']
x=m[-1] if m else None
print((int(x[1])+int(x[3]))//2,(int(x[2])+int(x[4]))//2) if x else print('')" > /tmp/xy; [ -s /tmp/xy ] && grep -q . /tmp/xy && adb shell input tap $(cat /tmp/xy) || echo "no: $1" >> "$O/miss.txt"; }
adb install -r "$1"; for i in $(adb shell ime list -s | tr -d '\r'); do adb shell ime disable "$i"; done
adb logcat -c; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 9
shot login; adb shell input text demo; adb shell input keyevent 66; sleep 1; adb shell input text demo; shot login-filled; adb shell input keyevent 66
shot home 14; adb shell input swipe 500 1700 500 700 300; shot home-down
tap القنوات; shot channels 3; tap "RAJA SPORT 1 4K"; shot channel 6; adb shell input keyevent 4; shot channel-back
tap أفلام; shot films 3; tap مسلسلات; shot shows 3; adb shell input tap 850 800; shot show 4; adb shell input keyevent 4
tap الإعدادات; shot settings 3
adb logcat -d | grep -E "AndroidRuntime: (FATAL|Process|java|kotlin|[[:space:]]+at com.raja)" | head -60 > "$O/crash.txt"; adb shell pidof $P > "$O/alive.txt"; cat "$O/crash.txt" "$O/miss.txt"
