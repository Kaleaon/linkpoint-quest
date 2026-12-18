# M6 step 476 — audio stream open failure releases

UNVERIFIED-ON-DEVICE.

## Survey

Steps 466–475 gated the parcel audio
player's listeners and state, but
survey found `open()`'s own failure
path leaking the player it created.
The catch stood `player = null` and
ERROR without releasing the fresh
`MediaPlayer`, so `setDataSource` or
`prepareAsync` throwing — a malformed
or unreachable address — left a native
player unreachable: nothing held a
reference `release()` could reach.
Every failed address, and every
step-469 deliberate retry of a bad
address, leaked another. The catch
also left `prepared` / `buffering` /
`seeking` standing, unlike the error
listener's state.

## What landed

- `xr/VrParcelMusic.kt`: the pure
  rule `audioStreamOpenFailureReleases`
  — a failed open releases exactly
  when a player was created before
  the failure; a constructor failure
  created nothing to release.
- `audio/StreamPlayer.kt`: `open()`
  remembers the created player
  outside the try; the catch asks
  the rule and, when a player stands,
  resets and releases it before
  standing the error listener's state
  (`prepared` / `buffering` /
  `seeking` cleared, `errored` set)
  and the ERROR word. No new status
  word, nothing told to the sim. The
  port blob SHA moved, SEAM
  divergence recorded.
- Harness section 530
  (`tools/ProbeHarnessAudioStreamOpenFailureRelease.kt`),
  13 checks; the section 523/524
  error-state pins moved; the fixed
  verify.sh list
  gained the file (contents edited
  only, invocation unchanged).

## Still owed

First run on a Quest: that a bad
parcel stream address reads COULD NOT
PLAY without leaking a player across
retries is a device-run fact.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls. DRM
preparation remains not taken.
