#!/usr/bin/env python3
"""Cap idle gaps in a screenrecord clip.

screenrecord writes variable-frame-rate video: a frame only when the screen
changes. While the recording script waits (uiautomator lookups take 1-2 s
under load) the clip shows a frozen frame. This keeps every frame but caps
how long any single frame stays on screen, so animations play at full speed
and dead air shrinks to a short, deliberate hold.

usage: retime.py in.mp4 out.mp4 CAP_SECONDS [--drop-first N] [--skip-dark] [--tail SECONDS]
"""
import json
import os
import subprocess
import sys
import tempfile


def main() -> None:
    src, dst, cap = sys.argv[1], sys.argv[2], float(sys.argv[3])
    args = sys.argv[4:]
    drop_first = int(args[args.index("--drop-first") + 1]) if "--drop-first" in args else 0
    tail = float(args[args.index("--tail") + 1]) if "--tail" in args else cap

    # screenrecord also emits frames while nothing changes, so first drop
    # near-duplicate frames by content; their time folds into the frame
    # before, and the cap below then shortens that hold.
    work = tempfile.mkdtemp()
    dedup = os.path.join(work, "dedup.mp4")
    subprocess.run(
        ["ffmpeg", "-loglevel", "error", "-y", "-i", src, "-vf", "mpdecimate",
         "-fps_mode", "vfr", "-c:v", "libx264", "-crf", "12", dedup],
        check=True,
    )
    src_name, src = os.path.basename(src), dedup
    probe = subprocess.run(
        ["ffprobe", "-v", "error", "-select_streams", "v:0", "-show_entries",
         "frame=best_effort_timestamp_time", "-of", "json", src],
        capture_output=True, text=True, check=True,
    )
    pts = [float(f["best_effort_timestamp_time"]) for f in json.loads(probe.stdout)["frames"]]

    with tempfile.TemporaryDirectory() as tmp:
        subprocess.run(
            # setpts=N: one output image per decoded frame, in order; the
            # real timing comes from the ffprobe list above.
            ["ffmpeg", "-loglevel", "error", "-i", src, "-vf", "setpts=N/30/TB",
             "-fps_mode", "passthrough", "-enc_time_base", "1:30", "-q:v", "2", os.path.join(tmp, "f%05d.jpg")],
            check=True,
        )
        frames = sorted(f for f in os.listdir(tmp) if f.endswith(".jpg"))
        if len(frames) != len(pts):
            print(f"warning: {len(frames)} images vs {len(pts)} timestamps", file=sys.stderr)
        n = min(len(frames), len(pts))
        if "--skip-dark" in args:
            # Cold-start clips open on the (dark) launcher; start at the
            # app's light splash instead.
            from PIL import Image, ImageStat
            while drop_first < n - 1:
                lum = ImageStat.Stat(Image.open(os.path.join(tmp, frames[drop_first])).convert("L")).mean[0]
                if lum > 180:
                    break
                drop_first += 1
        lines = []
        for i in range(drop_first, n):
            gap = pts[i + 1] - pts[i] if i + 1 < n else tail
            lines.append(f"file '{os.path.join(tmp, frames[i])}'\nduration {min(gap, cap):.4f}\n")
        # concat demuxer ignores the last entry's duration unless repeated
        lines.append(f"file '{os.path.join(tmp, frames[n - 1])}'\n")
        listing = os.path.join(tmp, "list.txt")
        with open(listing, "w") as fh:
            fh.writelines(lines)
        subprocess.run(
            ["ffmpeg", "-loglevel", "error", "-y", "-f", "concat", "-safe", "0", "-i", listing,
             "-vf", "fps=30,format=yuv420p", "-c:v", "libx264", "-crf", "18", dst],
            check=True,
        )
    out = subprocess.run(
        ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", dst],
        capture_output=True, text=True,
    ).stdout.strip()
    print(f"{src_name}: {pts[-1] - pts[0]:.1f}s of distinct frames -> {out}s")
    import shutil
    shutil.rmtree(work, ignore_errors=True)


if __name__ == "__main__":
    main()
