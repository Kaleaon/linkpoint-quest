# M6 step 855 — a log export's status belongs to its ask

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale status landing simply drops instead of writing.

## Survey

Step 854's candidate verified. The seven log exports —
chat, IM, group, offer, friend, group-invite, teleport
history — all share one shape: the snapshot text and file
name are captured at the tap, the file is written on the
region scope (Dispatchers.IO), and SAVED / EXPORT FAILED
(plus the error flag) lands on the UI thread afterwards,
judged on nothing. The file write is the wearer's ask
either way, but the status could land on a surface that
no longer belongs to that ask:

- A newer export on the same surface: the slow first
  write lands last and overwrites the newer answer —
  including standing EXPORT FAILED (error flag set) over
  a SAVED, or the reverse. The synchronous answers are
  part of the same race: a NOTHING TO SAVE or
  unavailable-dir EXPORT FAILED at the second tap could
  be overwritten by the first write still in flight.
- A switched conversation (IM / group): the status names
  the old thread's / session's file on the new one's
  status line, whose status the switch had just cleared.
- A fresh login: it clears the export statuses (chat /
  IM / group / offer / friend / group-invite), yet the
  old login's landing still stood its SAVED — naming the
  old account's file — in the new login.

## Fix

- `logExportLandingStands` (xr/VrChatExport.kt): the
  captured per-surface generation is still current AND
  the owner still stands — the captured login session is
  still the activity's, and for IM / group the captured
  conversation is still open. A stale landing drops
  whole.
- One generation per surface in the activity, bumped at
  every export tap before any synchronous answer, so a
  synchronous NOTHING TO SAVE / EXPORT FAILED also
  retires an older in-flight landing. For IM / group the
  bump sits after the vanished-thread / vanished-session
  return, which writes no status.
- The judge runs inside the UI-thread landing, before
  the status / error-flag writes and the render — the
  same thread where generation bumps, conversation
  switches, and fresh logins happen, so nothing
  interleaves between judge and write.
- The file write itself is not judged: the snapshot the
  wearer asked for is written either way; only its
  narration is retired when the surface has moved on.

## Verify

Harness section 909 (`tools/ProbeHarnessExportLanding.kt`),
10 checks: the predicate's four corners, all seven
exports judge before their SAVED write and drop via
`return@runOnUiThread`, one generation declared and
bumped per surface, IM / group judge their conversation,
every export captures and judges its login session, the
synchronous answers bump first, and the file write stands
before the judge. Whole `verify.sh` results and remote
shas in the session note. UNVERIFIED-ON-DEVICE.

## Next

First Quest run: double-tap SAVE on a log, switch IM
thread mid-export, re-login mid-export — the status line
keeps the newest ask's answer. Candidate: the
remaining `runOnUiThread` landings in the activity (131
call sites; balance refresh already judges its landing)
— survey for any still judging neither identity nor
generation.
Layer 2 still base-blocked.

## Landing

Step landed Dec 26, 2026: remote
6f2cdf64d3523e4f5022de86bde9ff3410d497a5, tree
a79fedab09a5e7f918ce545486b9f81c129e7e27 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 909
all 10 PASS (9605 total, FAIL 0), Android compile
stage passed (reached native), native 127 expected
(NDK gone). UNVERIFIED-ON-DEVICE.
