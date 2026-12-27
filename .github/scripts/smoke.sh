#!/bin/bash
# Installs the test APK on the emulator, walks through a few screens and keeps screenshots,
# UI dumps and the logcat in ./smoke. Fails on an app crash.
set -x
OUT=smoke
PKG=com.jk.smarttubephone
SPLASH=com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity
mkdir -p $OUT

shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
# tap_text <dump name> <text...>: taps the first node with that text / description
tap_text() {
  local name=$1; shift
  local xy
  xy=$(python3 .github/scripts/find.py "$OUT/$name.xml" "$@") || return 1
  adb shell input tap $xy
  echo "$xy"
}
# tap_nth_row <dump name>: taps the second clickable row below the top quarter (a settings entry)
tap_nth_row() {
  local xy
  xy=$(python3 - "$OUT/$1.xml" <<'PY'
import re, sys, xml.etree.ElementTree as ET
rows = []
for n in ET.parse(sys.argv[1]).iter("node"):
    if n.get("clickable") == "true":
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds", ""))
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            if y1 > 500 and x2 - x1 > 600:
                rows.append(((x1 + x2) // 2, (y1 + y2) // 2))
if len(rows) > 1:
    print(*rows[1])
else:
    sys.exit(1)
PY
) || return 1
  adb shell input tap $xy
  echo "$xy"
}
dump() { adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 && adb pull /sdcard/ui.xml "$OUT/$1.xml" > /dev/null 2>&1; }
step() { shot "$1"; dump "$1"; }

APK=$(ls apk/*.apk | head -1)
adb install -r -g "$APK" || exit 1
adb shell settings put system accelerometer_rotation 0
adb shell wm user-rotation lock 0
adb logcat -c
adb logcat -G 16M || true

# Home
adb shell am start -W -n $PKG/$SPLASH
sleep 30
step 01_home

# Scroll the home feed
adb shell input swipe 540 1900 540 900 400
sleep 4
step 02_home_scrolled

# Settings section (last pill: scroll the pill row first) and one settings dialog
adb shell input swipe 1000 365 80 365 250
sleep 1
adb shell input swipe 1000 365 80 365 250
sleep 2
dump 02a_pills
if XY=$(tap_text 02a_pills "Settings"); then
  sleep 5
  step 02b_settings
  if XY=$(tap_nth_row 02b_settings); then
    sleep 4
    step 02c_settings_dialog
    adb shell input keyevent KEYCODE_BACK
    sleep 3
  fi
fi

# Account button: sign-in code screen
dump 02d_before_account
if tap_text 02d_before_account "Account" > /dev/null; then
  sleep 4
  step 02e_account_dialog
  if tap_text 02e_account_dialog "Add account" "Sign in" "Add" > /dev/null; then
    sleep 10
    step 02f_sign_in
    adb shell input keyevent KEYCODE_BACK
    sleep 3
  fi
  adb shell input keyevent KEYCODE_BACK
  sleep 3
fi

# Search for a video and open the first result
if tap_text 02d_before_account "Search" > /dev/null; then
  sleep 3
  adb shell input text "big%sbuck%sbunny"
  adb shell input keyevent KEYCODE_ENTER
  sleep 12
  step 02g_search
  adb shell input keyevent KEYCODE_BACK
  sleep 1
  adb shell input keyevent KEYCODE_BACK
  sleep 3
fi

# A video by link (Big Buck Bunny)
adb shell am start -W -a android.intent.action.VIEW -d "https://www.youtube.com/watch?v=aqz-KE-bpKQ" $PKG
sleep 35
step 03_player

# Show the controls
adb shell input tap 540 380
sleep 1
step 04_controls

# Info panel scrolled to the suggestions
adb shell input swipe 540 2000 540 1000 400
sleep 4
step 05_suggestions

# Landscape
adb shell wm user-rotation lock 1
sleep 8
step 06_landscape
adb shell input tap 1200 540
sleep 1
step 07_landscape_controls
adb shell wm user-rotation lock 0
sleep 6

# Home button: picture-in-picture
adb shell input keyevent KEYCODE_HOME
sleep 6
step 08_pip

# Back into the app
adb shell am start -W -n $PKG/$SPLASH
sleep 8
step 09_reopen

# Leave the player
adb shell input keyevent KEYCODE_BACK
sleep 5
step 10_after_back

# Settings dialog via the account button area: open the app settings section by long list
adb shell dumpsys activity activities | grep -E "ResumedActivity|topResumed" > $OUT/activities.txt
adb shell pidof $PKG > $OUT/pid.txt
adb logcat -d -v time > $OUT/logcat.txt
adb logcat -d -b crash > $OUT/crash.txt
grep -E "FATAL|AndroidRuntime|VideoLoader|PlayerUI|ExoPlayer|PlaybackFragment|PlaybackActivity|MediaServiceCore|YouTube|Error|error" $OUT/logcat.txt | grep -iE "smarttube|liskov|exo|player|video|FATAL|AndroidRuntime" | tail -400 > $OUT/logcat-player.txt

if grep -q "FATAL EXCEPTION" $OUT/logcat.txt || [ -s $OUT/crash.txt ]; then
  echo "App crashed:"
  grep -A40 "FATAL EXCEPTION" $OUT/logcat.txt | head -120
  exit 1
fi
exit 0
