#!/bin/bash
# Takes the README's screenshots on the emulator: phone first, then the same screens at a tablet's size.
# Opens the Blender Foundation's films, which are free to show (Creative Commons). Never fails on a
# missing screen: look at what it kept in ./shots.
set -x
OUT=shots
PKG=com.jk.smarttubephone
SPLASH=com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity
FILM=https://www.youtube.com/watch?v=aqz-KE-bpKQ
CHANNEL=https://www.youtube.com/@BlenderOfficial
mkdir -p $OUT

shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
dump() { adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 && adb pull /sdcard/ui.xml "$OUT/$1.xml" > /dev/null 2>&1; }
# tap_text <text...>: taps the first node with that text or description
tap_text() {
  local xy
  dump last
  xy=$(python3 .github/scripts/find.py "$OUT/last.xml" "$@") || return 1
  adb shell input tap $xy
}
back() { adb shell input keyevent KEYCODE_BACK; sleep 3; }
open_link() { adb shell am start -W -a android.intent.action.VIEW -d "$1" $PKG; }
fresh() { adb shell am force-stop $PKG; sleep 1; adb shell am start -W -n $PKG/$SPLASH; sleep "${1:-12}"; }

# screens <prefix> <tap x> <tap y>: the tap lands on the video and shows the controls
screens() {
  local p=$1 x=$2 y=$3

  fresh 20
  shot "$p-home"
  if tap_text "Search"; then
    sleep 3
    adb shell input text "blender%sopen%smovie"
    adb shell input keyevent KEYCODE_ENTER
    sleep 12
    shot "$p-search"
  fi

  fresh
  open_link $CHANNEL
  sleep 15
  shot "$p-channel"

  # The player: twenty seconds in, so there is a picture
  open_link $FILM
  sleep 40
  shot "$p-player"
  adb shell input tap $x $y
  sleep 1
  shot "$p-controls"
  tap_text "Quality" && sleep 4 && shot "$p-quality" && back
  adb shell input tap $x $y
  sleep 1
  tap_text "Play on TV" && sleep 6 && shot "$p-cast" && back
  tap_text "Comments" && sleep 8 && shot "$p-comments" && back
  adb shell input tap $x $y
  sleep 1
  tap_text "Minimize" && sleep 5 && shot "$p-mini"

  fresh
  tap_text "Account" && sleep 5 && shot "$p-settings"
}

APK=$(ls apk/*.apk | head -1)
adb install -r -g "$APK" || exit 1
adb logcat -c
# An empty status bar, no "Viewing full screen" bubble
adb shell settings put secure icon_blacklist clock,battery,wifi,mobile,airplane,volume,alarm_clock,location,bluetooth,rotate,ethernet,vpn
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell settings put global heads_up_notifications_enabled 0
adb shell cmd notification set_dnd none
adb shell settings put system accelerometer_rotation 0

adb shell wm user-rotation lock 0
screens phone 540 380
# Fullscreen
open_link $FILM
sleep 25
adb shell wm user-rotation lock 1
sleep 8
shot phone-fullscreen
adb shell input tap 1200 540
sleep 1
shot phone-fullscreen-controls
adb shell wm user-rotation lock 0

# An 11 inch tablet in landscape: 1280 x 800 dp
adb shell am force-stop $PKG
adb shell wm size 2560x1600
adb shell wm density 320
sleep 8
screens tablet 850 500
adb shell wm size reset
adb shell wm density reset

adb logcat -d -v time > $OUT/logcat.txt
rm -f $OUT/last.xml
exit 0
