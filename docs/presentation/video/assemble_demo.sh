#!/bin/bash
# Assemble demo.mp4 from the raw segments recorded by record_segments.sh.
# 1. retime.py caps idle gaps per segment (screenrecord is VFR; script waits
#    show up as frozen frames) — animations keep their real speed.
# 2. ffmpeg concat *filter* joins them (the concat demuxer rejects
#    screenrecord's variable timestamps).
set -e
D="$(cd "$(dirname "$0")" && pwd)"
R=$D/raw
# segment:cap-seconds[:extra retime args]
SEGS=(
  "seg1:1.0:--skip-dark --tail 0.8"      # start at the splash, not the launcher
  "seg2:0.9"
  "seg3:0.6"
  "seg4a:1.2"
  "seg4b:1.0"
  "seg5:1.0:--tail 1.6"                  # hold the finished match screen
  "seg6:1.0"
  "seg7:0.9"
  "seg8:0.9"
)
INPUTS=(); FILTER=""; i=0
for spec in "${SEGS[@]}"; do
  IFS=: read -r name cap extra <<< "$spec"
  python3 "$D/retime.py" "$R/$name.mp4" "$R/t_$name.mp4" "$cap" $extra
  INPUTS+=(-i "$R/t_$name.mp4"); FILTER+="[$i:v]fps=30,setsar=1[c$i];"; i=$((i+1))
done
INPUTS+=(-i "$R/seg9.mp4"); FILTER+="[$i:v]fps=30,scale=1080:2400,setsar=1[c$i];"; i=$((i+1))
for ((k=0; k<i; k++)); do FILTER+="[c$k]"; done
FILTER+="concat=n=$i:v=1:a=0[v]"
ffmpeg -loglevel error -y "${INPUTS[@]}" -filter_complex "$FILTER" -map "[v]" \
  -c:v libx264 -crf 20 -pix_fmt yuv420p -movflags +faststart "$D/demo.mp4"
# chapter start times for the deck's video slide
t=0
for spec in "${SEGS[@]}" "seg9"; do
  name=${spec%%:*}; f=$R/t_$name.mp4; [ "$name" = seg9 ] && f=$R/seg9.mp4
  printf "%-6s starts at %5.1fs\n" "$name" "$t"
  t=$(python3 -c "print($t + float('$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$f")'))")
done
echo "total ${t}s"
