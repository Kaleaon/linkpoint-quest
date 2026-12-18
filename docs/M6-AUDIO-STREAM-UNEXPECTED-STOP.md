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

Pending verification and landing in this
run; this section is completed by the
docs follow-up commit.
UNVERIFIED-ON-DEVICE.
