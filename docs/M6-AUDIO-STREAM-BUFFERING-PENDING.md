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

Step landed Dec 17, 2026: remote
c3d5a49e0685d8b397aa940035afbf324351fd99,
tree 47a3ef118de23fbc241fa8b69f034fb368deb739 verified
local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
first run failed two stale pins
(section 522's guard, section 526's
word count); re-run of the fixed
verify.sh passed the harness (6271
total, section 526's 13 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again.
UNVERIFIED-ON-DEVICE.
