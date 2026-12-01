#!/usr/bin/env bash
# MeshmoreXR Play promo — cut 2, from the 2026-08-27 worn-glasses captures.
#
# WHY A SECOND SCRIPT AND NOT AN EDIT OF build.sh: cut 1 was assembled from
# emulator recordings (which carried audio and a debug version banner). These
# sources are the real glasses: sharper, better lit, no banner, and SILENT —
# the device capture has two data streams where the emulator had AAC. The two
# builds share nothing but the endcard, so keeping cut 1 intact means the
# earlier render stays reproducible.
#
# Sources are 1920x1200 @ 36fps. Kept native: cropping to 16:9 costs 120 rows,
# which is exactly where the callsigns and the status band live.
set -euo pipefail

CAPS="${CAPS:-$HOME/Desktop/meshmore}"
OUT_DIR="$(cd "$(dirname "$0")" && pwd)"
A="$CAPS/Screen_recording_20260827_162720.mp4"   # green theme: JA UI, node cloud
B="$CAPS/Screen_recording_20260827_162851.mp4"   # green theme: floor grid, 1.4s
C="$CAPS/Screen_recording_20260827_163020.mp4"   # magenta theme: the full run
E="$OUT_DIR/endcard.mp4"

for f in "$A" "$B" "$C" "$E"; do [ -f "$f" ] || { echo "missing: $f" >&2; exit 1; }; done

# Beat sheet. Two acts, one theme each; the flip back to green for the
# Japanese beat is deliberate, and doubles as the "nine themes" claim.
#
#   1  B  0.10-1.35   the room, with a grid laid on it
#   2  A  14.0-20.5   the mesh standing on the table, callsigns and range  [hero]
#   3  C  0.60-4.00   LINKED - MESHCORE-B722FE05
#   4  C  18.8-21.0   one node: 2.6KM NW 314, PATH UNKNOWN STALE, + actions  (0.7x)
#   5  C  25.0-31.0   a real conversation, with READ ALOUD / VOICE: ON
#   6  C  45.2-48.6   channels, and the weather people mention on them
#   7  C  57.0-62.0   every node heard, including 180KM STALE
#   8  C  86.2-90.2   the dock: pips lighting under a pointing hand
#   9  C  91.4-93.65  GESTURES, spelled out  (0.65x, then a 1.0s freeze)
#  10  A  5.50-9.50   the whole app in Japanese
#  11  E  endcard
#
# Beats 4 and 9 are retimed on purpose. Both are text the viewer has to READ,
# and in the source both are on screen for barely two seconds:
#
#   Beat 4 - the node card is up 18.8-21.0 and blurs at 21.0. At 0.7x the three
#   lines (name, 2.6KM NW 314, PATH UNKNOWN STALE) get time to land, and since
#   the shot is near-static the slowdown does not read as slow motion.
#
#   Beat 9 - the GESTURES panel is only legible 91.6-93.7, and the head is
#   turning through it the whole time, so the panel is drifting off frame just
#   as it becomes readable. 0.65x plus a one-second freeze on the last frame
#   ends the beat holding the panel still, which is the only way this shot is
#   readable at all. The freeze is why beat 9 is the one cut that stops moving.

ffmpeg -nostdin -y -v warning -stats \
  -i "$A" -i "$B" -i "$C" -i "$E" -f lavfi -t 60 -i anullsrc=r=48000:cl=stereo \
  -filter_complex "
[1:v]trim=0.10:1.35,setpts=PTS-STARTPTS[v1];
[0:v]trim=14.0:20.5,setpts=PTS-STARTPTS[v2];
[2:v]trim=0.60:4.00,setpts=PTS-STARTPTS[v3];
[2:v]trim=18.8:21.0,setpts=(PTS-STARTPTS)/0.7[v4];
[2:v]trim=25.0:31.0,setpts=PTS-STARTPTS[v5];
[2:v]trim=45.2:48.6,setpts=PTS-STARTPTS[v6];
[2:v]trim=57.0:62.0,setpts=PTS-STARTPTS[v7];
[2:v]trim=86.2:90.2,setpts=PTS-STARTPTS[v8];
[2:v]trim=91.4:93.65,setpts=(PTS-STARTPTS)/0.65,
  tpad=stop_mode=clone:stop_duration=1.0[v9];
[0:v]trim=5.50:9.50,setpts=PTS-STARTPTS[v10];
[3:v]setpts=PTS-STARTPTS[v11];
[v1][v2][v3][v4][v5][v6][v7][v8][v9][v10][v11]concat=n=11:v=1:a=0[vc];
[vc]fps=36,format=yuv420p[vout];
[4:a]atrim=0:41.11,asetpts=PTS-STARTPTS[sil];
[3:a]asetpts=PTS-STARTPTS[ea];
[sil][ea]concat=n=2:v=0:a=1,aresample=48000,
  loudnorm=I=-16:TP=-1.5:LRA=11[aout]
" -map "[vout]" -map "[aout]" \
  -c:v libx264 -preset slow -crf 19 -pix_fmt yuv420p -movflags +faststart \
  -c:a aac -b:a 192k -ar 48000 \
  "$OUT_DIR/meshmore-xr-promo-v2.mp4"

# Play takes a YouTube URL, not a file, so the master is what gets uploaded to
# YouTube. This smaller copy exists only to be reviewed in chat.
ffmpeg -nostdin -y -v error -i "$OUT_DIR/meshmore-xr-promo-v2.mp4" \
  -vf scale=1280:-2 -c:v libx264 -preset slow -crf 30 -pix_fmt yuv420p \
  -c:a aac -b:a 96k -movflags +faststart \
  "$OUT_DIR/promo-v2-preview.mp4"

ffprobe -v error -show_entries format=duration,size -of default=noprint_wrappers=1 \
  "$OUT_DIR/meshmore-xr-promo-v2.mp4"
