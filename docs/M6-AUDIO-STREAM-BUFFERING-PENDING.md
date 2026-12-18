# M6 step 472 — audio stream stall begun while paused stands pending

UNVERIFIED-ON-DEVICE.

## Survey

Step 471 stood the seek issued while
paused pending, and named the same
class standing in the buffering rule:
`audioStreamBuffering` ignored a stall
on an unwanted stream outright — no
flag stood — so play pressed before
the stall ended started against it
and read PLAYING through its silence,
the exact word step 467 removed.
Pausing mid-stall cleared the flag
the same way, so play again before
the stall ended did it too. The stall
end on an unwanted stream was also
ignored, so a pending flag could
never have cleared quietly.

## What landed

- `xr/VrParcelMusic.kt`:
  `AudioStreamBuffering` gains
  `PENDING` — a stall begun while
  unwanted (and not ended) stands
  pending; its end clears the flag
  wanted or not, resuming the word
  only on a wanted stream. Section
  521's unwanted-stall pin moved to
  the new words.
- `audio/StreamPlayer.kt`: a pending
  stall sets the `buffering` flag
  without the BUFFERING word (PAUSED
  stands); apply reads BUFFERING when
  play is asked while the flag stands
  and the start stays gated on it;
  pausing no longer clears the flag —
  only the stall's end, the stream
  end, an error or release does. The
  stall-end word flip is gated on the
  want, so a quiet clear never reads
  PLAYING on a paused stream, and
  BUFFERING keeps precedence over
  SEEKING when both stand pending.
  No new status word, nothing told to
  the sim. The port blob SHA moved,
  SEAM divergence recorded.
- Harness section 526
  (`tools/ProbeHarnessAudioStreamBufferingPending.kt`),
  13 checks; sections 521 and 525
  pins moved; the fixed verify.sh
  list gained the file (contents
  edited only, invocation unchanged).

## Still owed

First run on a Quest: that a stall
begun while the parcel media is
paused, then played before it ends,
reads BUFFERING on device until the
stall lands, is a device-run fact.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.

## Landing

To be filled by the follow-up docs
commit once the step lands.
UNVERIFIED-ON-DEVICE.
