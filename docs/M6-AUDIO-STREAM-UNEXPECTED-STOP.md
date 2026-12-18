# M6 step 470 — audio stream unexpected stop stands errored

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 469 made an errored parcel audio
stream retry when play is asked again.
A fresh survey of the same player found
the one error path that never became
errored: `apply()`'s
`IllegalStateException` catch stood
ERROR ("The player stopped
unexpectedly") but left `prepared` true
and `errored` false. The plan applies
every frame, so each frame re-ran
`start()`/`pause()` against the dead
player, re-fired the error word (a
non-null message always notifies), and
toggling music off and on — step 469's
deliberate remedy — could not reopen
the stream, because the retry rule only
sees an errored stream.

## What landed

- `xr/VrParcelMusic.kt` gains the pure
  rule beside step 469's:
  `audioStreamMayApply(prepared,
  errored)` — apply may touch the player
  only while prepared and unerrored.
- `audio/StreamPlayer.kt`: `apply()`
  gates on the rule, and its
  `IllegalStateException` catch now
  stands the same state the error
  listener stands — `prepared`,
  `buffering` and `seeking` cleared,
  `errored` set — so the stream waits
  quietly and step 469's deliberate
  re-want reopens the same address once.
  No new status word (the MUSIC row
  already says COULD NOT PLAY), no
  automatic retry, and nothing is told
  to the sim. The port blob SHA moved,
  SEAM divergence recorded.
- Harness section 524
  (`tools/ProbeHarnessAudioStreamUnexpectedStop.kt`),
  13 checks; the fixed verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: that an
unexpectedly stopped parcel audio
stream stands COULD NOT PLAY on device
without re-firing, and that toggling
music off and on reopens it, are
device-run facts.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.

## Landing

Step landed Dec 17, 2026: remote
97fa53ebc3159b396ffa490c9bfde9bdc6609eaa,
tree 3f1670160f8aa62ef69d005407adee487b38e102
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the fixed verify.sh passed the harness
(6245 total, section 524's 13 checks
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
