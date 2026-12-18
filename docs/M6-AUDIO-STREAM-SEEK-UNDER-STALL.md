# M6 step 473 — audio stream seek issued under a stall stands pending

UNVERIFIED-ON-DEVICE.

## Survey

Step 472 gave BUFFERING precedence
over SEEKING when both stand pending,
but the precedence only held one way:
a stall beginning during a seek stood
BUFFERING, yet a seek issued during a
stall flipped the word straight to
SEEKING — `audioStreamSeek` knew
nothing of the stall, so `seekTo` on a
wanted, stalled stream took the SEEKS
arm and overwrote the BUFFERING word
step 467 stood, while the stall (the
reason for the silence) still stood.
The parcel plan seeks whenever the
simulator's playback time moves, so
this needs no wearer action.

## What landed

- `xr/VrParcelMusic.kt`:
  `audioStreamSeek` gains a `buffering`
  input (default false, so the older
  sections' calls stand): a wanted seek
  issued under a standing stall returns
  `PENDING` — the flag, not the SEEKING
  word — the same pending shape step
  471 gave a seek issued while paused.
  Completion is unchanged: it resumes
  to BUFFERING under a standing stall,
  else PLAYING.
- `audio/StreamPlayer.kt`: `seekTo`
  passes the `buffering` flag to the
  rule, so the pending arm sets
  `seeking` and BUFFERING stands. When
  the stall ends first, its RESUMES arm
  cannot flip past the pending seek
  (`!seeking` gate, step 472), and the
  per-frame apply then surfaces SEEKING
  until the seek completes; the start
  stays gated on both flags throughout.
  No new status word, nothing told to
  the sim. The port blob SHA moved,
  SEAM divergence recorded.
- Harness section 527
  (`tools/ProbeHarnessAudioStreamSeekUnderStall.kt`),
  13 checks; section 522's seek-call pin
  moved; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: that a seek
issued while the parcel stream stalls
reads BUFFERING on device until the
stall ends, then SEEKING until the
seek lands, is a device-run fact.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.

## Landing

To be filled in after the push.
UNVERIFIED-ON-DEVICE.
