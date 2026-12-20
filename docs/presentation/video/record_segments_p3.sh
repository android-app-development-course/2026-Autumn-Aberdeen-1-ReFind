#!/bin/bash
# ReFind demo recording — phase 3: real on-device matching + persistence.
# Re-records the demo for the new local-first flow:
#   fresh install (JSON seed) -> report wizard with PRIVATE DETAILS input
#   -> success page with VIEW MATCH -> MatchFound with engine score/chips
#   -> verification chat generated from the private note
#   -> force-stop + relaunch: reports and match survive (persistence)
# Produces raw/p3_seg*.mp4; demo_p3.mp4 is assembled by assemble_demo_p3.sh
# with the ffmpeg concat *filter* (the concat demuxer chokes on
# screenrecord's variable timestamps).
#
# All mechanisms and hard-won rules inherited from record_segments.sh:
#  * Emulator startup jitter breaks blind tap timing — every pre-recording
#    step waits for its target screen text via uiautomator dump, and
#    recording segments replay coordinates cached during rehearsal (tap_at).
#  * screenrecord starting on the wizard success screen yields dead files;
#    seg4a starts at the submit step, seg4b starts on the settled success
#    screen (proven fine last round).
#  * screenrecord dies when uimode toggles — the dark segment reuses last
#    round's raw/seg9.mp4 screenshot slides, recorded fresh never.
#  * The app UI language is the device locale on first launch (en-US here),
#    so an unrecorded setup pass switches the in-app language to 中文 via
#    Profile > Language; every recorded segment then matches Chinese text.
#
# Usage: record_segments_p3.sh rehearse   # cache taps, no recording
#        record_segments_p3.sh record     # fresh install + full recording
# Rehearse and record both start from a fresh install, so cached
# coordinates and list layouts match the recorded run exactly.
set -u
cd "$(dirname "$0")"
ADB=~/Library/Android/sdk/platform-tools/adb
APK=../../../app/build/outputs/apk/release/app-release.apk
RAW=raw
mkdir -p $RAW
MODE=${1:-rehearse}
TAPS=$RAW/.taps.p3

has_text() {  # $1 = text expected on the current screen
  for i in $(seq 1 30); do
    $ADB shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    if $ADB shell cat /sdcard/ui.xml 2>/dev/null | grep -q "$1"; then
      return 0
    fi
    sleep 0.5
  done
  echo "TIMEOUT waiting for: $1"
  exit 1
}

locate() {  # $1 = on-screen text; $2 = below-offset px (0 = tap the text)
  $ADB shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  $ADB shell cat /sdcard/ui.xml 2>/dev/null | python3 -c '
import sys, re
x = sys.stdin.read(); t = sys.argv[1]; below = int(sys.argv[2]); hits = []
for m in re.finditer(r"<node [^>]*>", x):
    n = m.group(0)
    vals = [v.group(1) for v in (re.search(r" text=\"([^\"]*)\"", n), re.search(r"content-desc=\"([^\"]*)\"", n)) if v]
    if any(t in v for v in vals):
        b = list(map(int, re.findall(r"\d+", re.search(r"bounds=\"([^\"]*)\"", n).group(1))))
        # exact match first, then leftmost/topmost
        hits.append((0 if t in vals else 1, (b[0] + b[2]) // 2, (b[1] + b[3]) // 2, b[3]))
if hits:
    h = sorted(hits)[0]
    print(h[1], (h[3] + below) if below else h[2])
' "$1" "$2"
}

TAPS=$TAPS; : > $TAPS
tap_text() {  # $1 = text; $2 = cache key (optional). Dumps until found, taps, caches.
  local key=${2:-$1} c=""
  for i in $(seq 1 30); do
    c=$(locate "$1" 0)
    if [ -n "$c" ]; then
      $ADB shell input tap $c
      printf '%s\t%s\n' "$key" "$c" >> $TAPS
      return 0
    fi
    sleep 0.4
  done
  echo "TIMEOUT tapping: $1"
  exit 1
}

tap_below() {  # $1 = anchor text, $2 = px below its bottom edge (the field
               # itself has no dumpable text), $3 = cache key
  local key=$3 c=""
  for i in $(seq 1 30); do
    c=$(locate "$1" "$2")
    if [ -n "$c" ]; then
      $ADB shell input tap $c
      printf '%s\t%s\n' "$key" "$c" >> $TAPS
      return 0
    fi
    sleep 0.4
  done
  echo "TIMEOUT tapping below: $1"
  exit 1
}

find_text() {  # cache coordinates WITHOUT tapping (for tap_at replay points)
  local key=$1 c=""
  for i in $(seq 1 30); do
    c=$(locate "$2" 0)
    if [ -n "$c" ]; then
      printf '%s\t%s\n' "$key" "$c" >> $TAPS
      return 0
    fi
    sleep 0.4
  done
  echo "TIMEOUT locating: $2"
  exit 1
}

# During recording: replay the coordinates found in the rehearsal, so no
# uiautomator dump (heavy) competes with the app while frames are captured.
tap_at() {  # $1 = cache key
  local key val c=""
  while IFS=$'\t' read -r key val; do
    [ "$key" = "$1" ] && c=$val
  done < $TAPS
  if [ -z "$c" ]; then echo "no cached tap for: $1"; exit 1; fi
  $ADB shell input tap $c
}

rec_start() {  # $1 = segment file, $2 = time limit seconds
  if [ "$MODE" = rehearse ]; then return 0; fi
  $ADB shell "screenrecord --bit-rate 14000000 --time-limit $2 /sdcard/$1" &
  REC=$!
  sleep 0.8
}
rec_stop() {
  if [ "$MODE" = rehearse ]; then return 0; fi
  wait $REC 2>/dev/null
  $ADB pull /sdcard/$1 $RAW/$1 2>&1 | tail -1
  $ADB shell rm /sdcard/$1
}

# ---------- fresh install: seed lands on first launch ----------
echo "== fresh install =="
$ADB uninstall com.refind.app >/dev/null 2>&1
$ADB install "$APK" 2>&1 | tail -1
sleep 2   # let PackageManager settle; a start right after install once
          # coincided with a System UI ANR on this emulator
$ADB shell settings get global animator_duration_scale  # must print 1.0

# ---------- unrecorded: switch the in-app language to Chinese ----------
# First launch follows the device locale (en-US); the demo records Chinese.
echo "== language setup =="
$ADB shell input keyevent 3; sleep 1
$ADB shell am start -n com.refind.app/.MainActivity
has_text "Sign in"
tap_text "Sign in" "setup:signin"
has_text "Report an item"; sleep 1.2          # feed settled
tap_text "Profile" "setup:tab_profile"
sleep 1.2
if ! $ADB shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 &&
   $ADB shell cat /sdcard/ui.xml 2>/dev/null | grep -q Language; then
  $ADB shell input swipe 540 1700 540 800 300; sleep 0.8
fi
has_text "Language"
tap_text "Language"
has_text "中文"
tap_text "中文" "setup:zh"
sleep 1.2
$ADB shell am force-stop com.refind.app; sleep 1

# ---------- warm-up: cache the sign-in coordinates, end on the launcher ----------
$ADB shell am start -n com.refind.app/.MainActivity
has_text "登录"
tap_text "登录" "signin"
has_text "发布一条报告"
sleep 1.5
$ADB shell am force-stop com.refind.app; sleep 1.5

# ---------- seg1: cold start, splash, sign-in takeover, feed stagger ----------
rec_start p3_seg1.mp4 14
$ADB shell am start -n com.refind.app/.MainActivity
sleep 3.6                      # splash plays out (may lag on cold starts)
has_text "登录"
tap_at "signin"
sleep 4.5                      # slow takeover + feed stagger
rec_stop p3_seg1.mp4

# ---------- seg2: feed scroll, Messages band, tab underline ----------
rec_start p3_seg2.mp4 10
sleep 0.6
$ADB shell input swipe 540 1600 540 700 400
sleep 1
$ADB shell input swipe 540 700 540 1600 400
sleep 1
$ADB shell input tap 540 2302  # Messages: brand band + watermark
sleep 2.8
$ADB shell input tap 180 2302  # Home: underline slides back
sleep 1.6
rec_stop p3_seg2.mp4

# ---------- seg3: report wizard with the private-details field ----------
rec_start p3_seg3.mp4 40
tap_text "发布一条报告"          # modal slides up
has_text "我丢了东西"; sleep 0.9
tap_text "我丢了东西"
sleep 0.6
tap_text "继续"
has_text "它是什么"; sleep 0.6
tap_text "水杯"                   # category -> name suggestions expand
has_text "运动水杯"; sleep 0.6
tap_text "运动水杯"               # one-tap name (no IME)
sleep 0.6
tap_text "蓝色"
sleep 0.6
$ADB shell input swipe 540 $((300*6)) 540 $((300*4)) 300; sleep 0.8  # private field is below the fold
tap_below "私密细节" 100 "private:field"
sleep 1.2                         # IME opens
$ADB shell input text 'A%swhite%sMiffy%ssticker%sright%sunder%sthe%scap'
sleep 0.6
$ADB shell input keyevent 4       # dismiss the IME (it covers the footer)
sleep 0.8
tap_text "继续" "step2"
has_text "提交报告"; sleep 0.8
rec_stop p3_seg3.mp4

# ---------- seg4a: submit -> success choreography ----------
find_text "submit" "提交报告"      # cache without tapping (still on step 3)
rec_start p3_seg4a.mp4 8
sleep 1
tap_at "submit"                   # cached: start recording before the tap
sleep 2.8
rec_stop p3_seg4a.mp4

# ---------- seg4b: success -> View match -> engine-scored MatchFound ----------
find_text "viewmatch" "查看匹配"   # on the settled success screen (safe to dump)
rec_start p3_seg4b.mp4 9
sleep 0.6
tap_at "viewmatch"
sleep 4.0                         # cards fly in, ring sweeps to the score, chips pop
rec_stop p3_seg4b.mp4

# ---------- seg5: verification chat generated from the private note ----------
find_text "startchat" "开始验证对话"
rec_start p3_seg5.mp4 14
sleep 0.6
tap_at "startchat"
sleep 3.4                         # system confirm + both questions stagger in
$ADB shell input keyevent 4       # back -> feed (origin kept)
sleep 1.8
rec_stop p3_seg5.mp4

# ---------- seg6: inbox threads, ReFind Team chat, profile stats ----------
rec_start p3_seg6.mp4 18
$ADB shell input tap 540 2302  # Messages inbox
sleep 1.8
tap_text "ReFind Team" "inbox:team"
sleep 2.6
$ADB shell input keyevent 4    # back -> inbox
sleep 1.4
$ADB shell input tap 900 2302  # Profile: stats count up
sleep 2.8
rec_stop p3_seg6.mp4

# ---------- seg7: My Reports stacked card, hierarchy back ----------
rec_start p3_seg7.mp4 12
$ADB shell input tap 540 1236  # My Reports stacked card
sleep 2.2                      # list: seeds + the fresh report
$ADB shell input keyevent 4    # back -> Profile (hierarchy!)
sleep 1.8
rec_stop p3_seg7.mp4

# ---------- seg8: persistence — force-stop, relaunch, everything still there ----------
rec_start p3_seg8.mp4 34
sleep 1.2                      # profile visible, then the process dies
$ADB shell am force-stop com.refind.app
sleep 1.5
$ADB shell input keyevent 3    # launcher (the dead activity leaves no screen)
$ADB shell am start -n com.refind.app/.MainActivity
sleep 3.6                      # cold splash again
has_text "登录"
tap_at "signin"
has_text "发布一条报告"; sleep 1.4
tap_text "我的" "tab:profile"
sleep 1.4
tap_text "我的报告" "myreports:card"
has_text "蓝色水杯"; sleep 1.2
tap_text "蓝色水杯" "myreport:bottle"
has_text "发现潜在匹配"; sleep 2.2     # engine match survived the restart
$ADB shell input keyevent 4    # back -> My Reports
sleep 1.6
rec_stop p3_seg8.mp4

if [ "$MODE" = rehearse ]; then
  echo "== rehearsal done; run 'record' for the recorded pass =="
else
  ls -la $RAW/p3_seg*.mp4
fi
