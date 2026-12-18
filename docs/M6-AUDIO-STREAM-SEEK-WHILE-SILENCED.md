# M6 step 479 — audio stream seek while silenced

UNVERIFIED-ON-DEVICE.

## Survey

Step 478 held a seek asked of a
preparing or errored stream, but
survey found the plan still asking
— and advancing its seek clock —
while no media stream stood at
all. Music off or disconnected
releases the media player (its URL
leaves the plan, the flat rule), so
a position commanded then reached
`seekTo()` with no stream standing
and step 478 dropped it, yet
`parcelMusicPlan` advanced
`lastSeekSeconds` past it because
audio media was present. Turning
music back on, or reconnecting,
never re-asked the position: the
media restarted from the
beginning, out of step with the
parcel, until the simulator
commanded a new time — the same
desync step 478 closed, one level
up.

## What landed

- `xr/VrParcelMusic.kt`: the pure
  rule `parcelMediaSeekDue` — a
  seek is due only while the media
  stream stands (connected, music
  on, audio media present, the same
  condition that keeps its URL in
  the plan), at a distinct time
  past zero. The plan advances its
  seek clock only under the same
  standing, so a position commanded
  while silenced is asked the frame
  the stream stands again, and
  step 478's hold carries it through
  preparing. A stream standing
  paused under the wearer's PAUSE
  still takes the seek, as before.
  No player file touched, so no
  SEAM divergence; the stale
  seek-clock pins in section 532
  and the music-off plan check
  moved with the rule.
- Harness section 533
  (`tools/ProbeHarnessAudioStreamSeekWhileSilenced.kt`),
  13 checks; the fixed verify.sh
  list gained the file (contents
  edited only, invocation
  unchanged).

## Still owed

First run on a Quest: that
toggling music off and on mid-media
lands the audio back at the
parcel's position is a device-run
fact. HOME/reload, Asset Blacklist
and downloads remain Joe's calls.
DRM preparation remains not taken.
