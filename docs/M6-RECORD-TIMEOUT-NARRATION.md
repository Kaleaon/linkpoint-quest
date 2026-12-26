# M6 step 845 — a record ask expires on its clock, not its narration

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing is sent, an
unanswered ask simply ends when its own window runs out,
as step 91 promised.

## Survey

Step 91 gave record asks a 30 s timeout, but the tick gated
each ask's expiry on the status line *changing*, and
`recordStatusAfterTimeout` only changes a loading narration
("LOADING..." / "REFRESHING..."). Three ways that froze an
ask forever:

- A refresh of a standing record narrates nothing. Notes,
  picks/classifieds lists and pick/classified detail only
  set "LOADING..." when nothing is cached/on show; with a
  record standing, the line stays blank (or whatever it
  read), the clock never expired, `isLoading` / the detail
  fetch stood forever, and the REFRESH guards
  (`!isLoading`, `fetch == null`) wedged shut — no retry
  short of leaving the view.
- Several asks share the one profile status line. The first
  timeout rewrote "LOADING..." to "NO ANSWER"; every sibling
  ask judged after it in the same tick saw a non-narration
  and never fired.
- Any confirmation/instruction/error overwriting the line
  while an ask was out froze that ask the same way. The
  manual balance refresh mirrored all of it on the chat
  line: one chat status overwrote "ASKING BALANCE..." and
  the BALANCE button stayed dimmed for the login.

A wall clock running backwards never aged a stamp either
(the steps 838–844 expiry family rule).

## Fix

- `recordRequestExpired(requestedAtMs, nowMs)` /
  `balanceRefreshExpired(...)`: expiry judged on the clock
  alone — age at/past the 30 s window, or a negative age.
  No request outstanding (stamp 0, the edit arms' re-ask)
  never expires.
- `onRecordRequestTick` gates every ask (profile, notes,
  picks, classifieds, pick detail, classified detail,
  inspector) on its clock; `onBalanceRefreshTick` likewise.
  The status pair still only rewrites a narration, so a
  confirmation standing on the line is never wiped — the
  ask ends silently beside it, marked failed, retryable.
- Landing paths already clear each clock, so a landed ask
  is untouched.

## Verification

Harness section 899, 10 checks
(tools/ProbeHarnessRecordTimeoutNarration.kt): silent
refresh expires, inside-window stands, no-request never
expires, backwards clock expires, narration still reads
NO ANSWER, confirmation never wiped, sibling asks expire
past a NO ANSWER line, balance overwritten/asking cases,
and the activity gates on clocks. `verify.sh` compile
list updated.

## Still owed

First run on a Quest: the 30 s window against real grid
latency, and a standing-record refresh left unanswered
watching REFRESH come back. Layer 2 / face social cues
remain blocked on the linkpoint-base gaze→LookAt surface.

## Landing

Step landed Dec 25, 2026: remote
3d9652d08bb624784e0ef9b8da13358404c89066, tree
e2e9b58cde0439b6095d2a6ca72652f396c0ac39 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200. Verify: whole `verify.sh`
run — harness PASS 9505 / FAIL 0 (section 899 all
10); runtime restart interrupted the Android stage,
rerun standalone from the same script lines passed
(ANDROID_STAGE_OK); native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
