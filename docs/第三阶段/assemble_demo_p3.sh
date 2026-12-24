#!/bin/bash
# Assemble demo_p3.mp4 from the phase-3 raw segments (record_segments_p3.sh).
# Same pipeline as assemble_demo.sh:
# 1. retime.py caps idle gaps per segment (screenrecord is VFR; script waits
#    show up as frozen frames) — animations keep their real speed. Note the
#    cap also applies to the final frame, so deliberate end-holds are added
#    here with tpad instead of retime's --tail (min(gap, cap) defeats it).
# 2. ffmpeg concat *filter* joins them (the concat demuxer rejects
#    screenrecord's variable timestamps).
# The dark-mode segment is last round's raw/seg9.mp4 screenshot slides,
# reused as-is (uimode toggles kill screenrecord; slides are the fix).
set -e
D="$(cd "$(dirname "$0")" && pwd)"
R=$D/raw
# segment:cap-seconds[:extra retime args]   cap = max seconds any single
# frame stays on screen (this includes the last frame's hold).
SEGS=(
  "p3_seg1:0.7:--skip-dark"   # start at the splash, not the launcher
  "p3_seg2:0.5"
  "p3_seg3:0.38"              # wizard incl. private-details typing
  "p3_seg4a:1.0"              # submit -> success choreography
  "p3_seg4b:0.9"              # ring sweeps to the score, chips pop
  "p3_seg5:0.8"               # verification chat with generated questions
  "p3_seg6:0.55"
  "p3_seg7:0.7"
  "p3_seg8:0.48"              # force-stop -> relaunch: data survived
)
INPUTS=(); FILTER=""; i=0
for spec in "${SEGS[@]}"; do
  IFS=: read -r name cap extra <<< "$spec"
  python3 "$D/retime.py" "$R/$name.mp4" "$R/t_$name.mp4" "$cap" $extra
  INPUTS+=(-i "$R/t_$name.mp4")
  # hold the finished match screen ~1.6s total before cutting to the chat
  pad=""; [ "$name" = p3_seg4b ] && pad=",tpad=stop_mode=clone:stop_duration=0.7"
  FILTER+="[$i:v]fps=30,setsar=1$pad[c$i];"; i=$((i+1))
done
INPUTS+=(-i "$R/seg9.mp4"); FILTER+="[$i:v]fps=30,scale=1080:2400,setsar=1[c$i];"; i=$((i+1))
for ((k=0; k<i; k++)); do FILTER+="[c$k]"; done
FILTER+="concat=n=$i:v=1:a=0[v]"
ffmpeg -loglevel error -y "${INPUTS[@]}" -filter_complex "$FILTER" -map "[v]" \
  -c:v libx264 -crf 20 -pix_fmt yuv420p -movflags +faststart "$D/demo_p3.mp4"
# chapter start times for the deck's video slide
t=0
for spec in "${SEGS[@]}" "seg9"; do
  name=${spec%%:*}; f=$R/t_$name.mp4; [ "$name" = seg9 ] && f=$R/seg9.mp4
  [ "$name" = p3_seg4b ] && extra=0.7 || extra=0
  printf "%-8s starts at %5.1fs\n" "$name" "$t"
  t=$(python3 -c "print($t + float('$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$f")') + $extra)")
done
echo "total ${t}s"
