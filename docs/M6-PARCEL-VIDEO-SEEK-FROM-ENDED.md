# M6 step 486 — parcel video seek from ended

UNVERIFIED-ON-DEVICE.

## Survey

Step 485 closed the parcel-audio
seek-from-ended gap and named the
parcel-video decoder as its twin.
Survey confirmed the twin real:
`AndroidMediaDecoderSource.seek`
only called `seekTo`, the
completion listener only reported
the ended word once, and
seek-complete only reported the
position. A TIME commanded after a
non-looping parcel video ended
under a standing PLAYING command
(the seek-due rule still emits it,
play still standing) reached a
player in MediaPlayer's
PlaybackCompleted state, which
`seekTo` does not start. The impl
still stood PLAYING on its last
frame and nothing re-applied play,
so the commanded position stood
frozen until some later event
happened to land. The decoder is
shared, so object-media video met
the same freeze; the fix serves
both.

## What landed

- `session/MediaDecoderPlatform.kt`:
  the pure
  `mediaDecoderSeekFromEndedResumes`
  — a seek that began from the
  ended state resumes on
  seek-complete unless the decoder
  stands paused. An ordinary seek
  needs no resume (the playing
  player carries on platform-side)
  and a paused seek stays paused
  for the PLAY that follows, whose
  resume starts it.
- `media/AndroidMediaDecoderSource.kt`:
  per-decoder `ended` (set on every
  completion, unlike the report-once
  flag, so a resumed stream that
  ends again stands ended again)
  and `seekFromEnded` (set in `seek`
  where the end is cleared).
  Seek-complete resumes through the
  pure rule instead of only
  reporting the position; paused, it
  drops the owed resume. Pause
  drops it too; resume clears both
  flags as it starts. A failed
  resume start retires the decoder
  through the existing failure path.
  No vendored or ported file
  touched, so no SEAM divergence.
- Harness section 540
  (`tools/ProbeHarnessParcelVideoSeekFromEnded.kt`),
  13 checks; the fixed verify.sh
  list gained the file (contents
  edited only, invocation
  unchanged).

## Still owed

First run on a Quest: that a TIME
commanded after a non-looping
parcel video ends plays from the
commanded position is a
device-run fact. HOME/reload,
Asset Blacklist and downloads
remain Joe's calls. DRM
preparation remains not taken.

## Landing

Step landed Dec 18, 2026: remote
ee1147b361cb60dc2aa2509b628385ba58fd8d2c,
tree 5aff8b9f21370456101927f48968512a05016965
verified local = remote, sync
gate OK, standing 422 on
ref-create, patch_ref 200, head
re-read separately. Verify: one
run of the fixed verify.sh passed
the harness (6453 total, section
540's 13 checks included) and the
Android compile stage, then the
native stage stopped exit 127 —
the NDK r27c tree is gone from
this VM (disk cleanup; no
download taken, source-only).
This step touches no native code,
so the stages covering it passed;
the native check is owed once an
NDK stands again.
UNVERIFIED-ON-DEVICE.
