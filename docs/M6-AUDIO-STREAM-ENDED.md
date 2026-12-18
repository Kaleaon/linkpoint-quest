# M6 step 466 — audio stream ended, stands

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 465 reported the VIDEO decoder's
completion. A fresh survey of the other
MediaPlayer in the shell — the parcel
audio `StreamPlayer` (music + audio-only
parcel media) — found its completion
listener standing as PAUSED while the
parcel-music plan is applied every frame.
The next frame's apply saw want-playing
and not playing and started the player
again: a non-looping audio media looped
anyway, against its own loop flag, and
the status flipped straight back to
PLAYING with no word that it had ended.
That is a behaviour bug, not only a
missing report. Music itself always
plans loop=true, so in practice this bit
the audio-only parcel media whose loop
is the command's or the media's own.

## What landed

- `xr/VrParcelMusic.kt` gains the pure
  rule beside the plan it guards:
  `audioStreamEnds(looping)` (completion
  ends only a non-looping stream; a
  looping player never completes, the
  guard states it),
  `audioStreamMayStart(ended,
  wantPlaying)` (an ended stream never
  restarts on a standing want), and
  `audioStreamReplay(ended,
  wasWantPlaying, wantPlaying)` (play
  asked again after not asking is a
  deliberate replay). The MUSIC row's
  status line gains the ENDED word.
- `audio/StreamPlayer.kt` gains
  `StreamStatus.ENDED` and a per-player
  `ended` flag: completion sets both
  instead of PAUSED; `apply()` gates its
  one `start()` on `audioStreamMayStart`;
  `update()` clears the end only on a
  deliberate replay; a seek clears it
  (status ENDED → PAUSED) so playback
  may resume from the seek point; a new
  address or release clears it with the
  player. Playback is not restarted,
  seeked or stopped by the end itself,
  and nothing is told to the sim.
- Harness section 520
  (`tools/ProbeHarnessAudioStreamEnded.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: that a non-looping
audio parcel media reaching its end
stands ENDED on device, and that asking
play again replays it, are device-run
facts. HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.

## Landing

Step landed Dec 17, 2026: remote
f1959b3e46c6e4958a1865ecebc6b446ec15cb15,
tree 350fc3e4d65fa2f690d07a9116e218964998f91f
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the first run failed one check — the
harness's pinned StreamPlayer port blob
SHA, updated with the SEAM divergence
recorded — with section 520's 13 checks
passing; the re-run passed the harness
(6193 total, section 520's 13 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
