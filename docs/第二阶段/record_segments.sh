#!/bin/bash
# ReFind demo recording — phase-3 UI (splash, brand bands, hierarchy back).
# Produces raw/seg1..seg9.mp4; final demo.mp4 is assembled with the ffmpeg
# concat *filter* (see assemble_demo.sh) — the concat demuxer chokes on
# screenrecord's variable timestamps.
#
# Wizard: the item name is picked from the category suggestion chips so
# no field takes focus (the IME toolbar would cover the screen).
#
# Hard-won rules from the first reshoot round:
#  * Emulator startup jitter breaks blind tap timing — every pre-recording
#    step waits for its target screen text via uiautomator dump.
#  * screenrecord starting on the wizard success screen yields dead files;
#    start seg4 at the submit step instead.
#  * screenrecord dies when uimode toggles (display reconfig) — record dark
#    mode as screenshot slides and assemble with ffmpeg, never live.
#  * dark-mode toggle rebuilds the activity and resets the in-memory report
#    list, so the dark part runs LAST, on the profile (hard-coded stats).
# Device: Medium_Phone_API_36.1 emulator, 1080x2400, animator scale 1.0.
ADB=~/Library/Android/sdk/platform-tools/adb
RAW=raw
mkdir -p $RAW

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

TAPS=$RAW/.taps; : > $TAPS
tap_text() {  # $1 = on-screen text (exact match preferred); $2 = cache key
  local key=${2:-$1}
  for i in $(seq 1 30); do
    $ADB shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    c=$($ADB shell cat /sdcard/ui.xml 2>/dev/null | python3 -c '
import sys, re
x = sys.stdin.read(); t = sys.argv[1]; hits = []
for m in re.finditer(r"<node [^>]*>", x):
    n = m.group(0)
    vals = [v.group(1) for v in (re.search(r" text=\"([^\"]*)\"", n), re.search(r"content-desc=\"([^\"]*)\"", n)) if v]
    if any(t in v for v in vals):
        b = list(map(int, re.findall(r"\d+", re.search(r"bounds=\"([^\"]*)\"", n).group(1))))
        hits.append((0 if t in vals else 1, (b[0] + b[2]) // 2, (b[1] + b[3]) // 2))
if hits:
    h = sorted(hits)[0]; print(h[1], h[2])
' "$1")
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

# During recording: replay the coordinates found in the rehearsal, so no
# uiautomator dump (heavy) competes with the app while frames are captured.
tap_at() {  # $1 = cache key
  # plain bash lookup: macOS awk mis-compares multibyte (CJK) fields
  local key val c=""
  while IFS=$'\t' read -r key val; do
    [ "$key" = "$1" ] && c=$val
  done < $TAPS
  if [ -z "$c" ]; then echo "no cached tap for: $1"; exit 1; fi
  $ADB shell input tap $c
}

rec_start() {  # $1 = segment file, $2 = time limit seconds
  $ADB shell "screenrecord --bit-rate 14000000 --time-limit $2 /sdcard/$1" &
  REC=$!
  sleep 0.8
}
rec_stop() {
  wait $REC 2>/dev/null
  $ADB pull /sdcard/$1 $RAW/$1 2>&1 | tail -1
  $ADB shell rm /sdcard/$1
}

# ---------- restore: cold start, sign in, submit a report (warm-up) ----------
$ADB shell input keyevent 3; sleep 1
$ADB shell am force-stop com.refind.app; sleep 0.5
$ADB shell am start -n com.refind.app/.MainActivity
has_text "登录"
tap_text "登录"
has_text "发布一条报告"
tap_text "发布一条报告"
has_text "我丢了东西"
tap_text "我丢了东西"; sleep 0.4
tap_text "继续"
has_text "它是什么"; sleep 0.5
tap_text "水杯"
has_text "运动水杯"; sleep 0.4
tap_text "运动水杯"; sleep 0.3
tap_text "蓝色"; sleep 0.3
tap_text "继续" "继续2"
has_text "提交报告"; sleep 0.4
tap_text "提交报告"
has_text "返回首页"; sleep 0.8
tap_text "返回首页"
has_text "发布一条报告"; sleep 1.5
tap_text "运动水杯" "feed:运动水杯"
has_text "正在为你持续匹配"; sleep 0.5
$ADB shell input keyevent 4
has_text "发布一条报告"; sleep 1
tap_text "蓝色水杯" "feed:蓝色水杯"
has_text "发现潜在匹配"; sleep 0.8
tap_text "发现潜在匹配"
has_text "开始验证对话"; sleep 1.5
tap_text "开始验证对话"
sleep 1
# ---------- seg3 tail is covered by seg4 below; force-stop and re-walk for
# the recorded run so seg1 keeps its own clean cold start ----------
$ADB shell am force-stop com.refind.app
sleep 1

# ---------- seg1: cold start, splash, sign-in takeover, feed stagger ----------
rec_start seg1.mp4 11
$ADB shell am start -n com.refind.app/.MainActivity
sleep 3.6                      # splash plays out (may lag on cold starts)
has_text "登录"
$ADB shell input tap 540 1588
sleep 4.5                      # slow takeover + feed stagger
rec_stop seg1.mp4

# ---------- seg2: feed scroll, Messages band, tab underline ----------
rec_start seg2.mp4 10
sleep 0.6
$ADB shell input swipe 540 1600 540 700 400
sleep 1
$ADB shell input swipe 540 700 540 1600 400
sleep 1
$ADB shell input tap 540 2302  # Messages: brand band + watermark
sleep 2.8
$ADB shell input tap 180 2302  # Home: underline slides back
sleep 1.6
rec_stop seg2.mp4

# ---------- seg3: report wizard end to end ----------
# Each tap waits for its target by text (uiautomator) while the screen is
# idle; retime.py later trims those waits, so motion keeps its real speed.
rec_start seg3.mp4 30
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
sleep 0.8
tap_text "继续" "继续2"
has_text "提交报告"; sleep 0.8
rec_stop seg3.mp4

# ---------- seg4a: submit -> success choreography ----------
rec_start seg4a.mp4 6
sleep 1
tap_at "提交报告"                 # cached: start recording before the tap
sleep 2.8
rec_stop seg4a.mp4

# ---------- seg4b: success -> feed -> own report keeps matching ----------
rec_start seg4b.mp4 25
sleep 0.8
tap_text "返回首页"
has_text "发布一条报告"; sleep 1.6
tap_text "运动水杯" "feed:运动水杯"  # the new report on top
has_text "正在为你持续匹配"; sleep 3.4   # pulsing radar
$ADB shell input keyevent 4      # back to feed
has_text "发布一条报告"; sleep 1.2
rec_stop seg4b.mp4

# ---------- seg5: item detail -> potential match -> MatchFound ----------
rec_start seg5.mp4 20
tap_text "蓝色水杯" "feed:蓝色水杯"
has_text "发现潜在匹配"; sleep 1.4
tap_text "发现潜在匹配"
sleep 3.6                        # MatchFound choreography (ring 950ms)
rec_stop seg5.mp4

# ---------- seg6: verification chat stagger, back keeps hierarchy ----------
rec_start seg6.mp4 20
tap_text "开始验证对话"
sleep 3.2                        # bubbles stagger in
$ADB shell input swipe 540 1700 540 900 300
sleep 1.2
$ADB shell input keyevent 4      # back -> item detail (origin kept!)
sleep 1.8
rec_stop seg6.mp4

# ---------- seg7: feed -> inbox chat -> profile stats ----------
rec_start seg7.mp4 14
$ADB shell input keyevent 4    # back -> feed
sleep 1.4
$ADB shell input tap 540 2302  # Messages inbox
sleep 1.6
$ADB shell input tap 540 850   # ReFind Team thread (app-icon avatar)
sleep 2.6
$ADB shell input keyevent 4    # back -> inbox
sleep 1.2
$ADB shell input tap 900 2302  # Profile: stats count up
sleep 2.6
rec_stop seg7.mp4

# ---------- seg8: My Reports hierarchy back (light mode) ----------
rec_start seg8.mp4 12
$ADB shell input tap 540 1236  # My Reports stacked card
sleep 2
$ADB shell input tap 540 500   # first report -> detail
sleep 2
$ADB shell input keyevent 4    # back -> My Reports (hierarchy!)
sleep 1.8
$ADB shell input keyevent 4    # back -> Profile
sleep 1.8
rec_stop seg8.mp4

# ---------- seg9: dark profile as screenshot slides ----------
# uimode toggle kills screenrecord AND resets the report list (in-memory
# mock), so this runs last and stays on the profile (hard-coded stats).
$ADB shell cmd uimode night yes
sleep 2.2
$ADB exec-out screencap -p > $RAW/dark1.png
$ADB shell input swipe 540 1700 540 800 400
sleep 1
$ADB exec-out screencap -p > $RAW/dark2.png
$ADB shell input tap 180 2302  # dark feed
sleep 1.4
$ADB exec-out screencap -p > $RAW/dark3.png
$ADB shell cmd uimode night no
sleep 1.5
for i in 1 2 3; do
  ffmpeg -loglevel error -y -loop 1 -t 2.2 -i $RAW/dark$i.png \
    -vf "fps=30,format=yuv420p" -c:v libx264 $RAW/darkslide$i.mp4
done
printf "file 'darkslide1.mp4'\nfile 'darkslide2.mp4'\nfile 'darkslide3.mp4'\n" > $RAW/darkslides.txt
ffmpeg -loglevel error -y -f concat -safe 0 -i $RAW/darkslides.txt \
  -c:v libx264 -pix_fmt yuv420p $RAW/seg9.mp4

ls -la $RAW/
