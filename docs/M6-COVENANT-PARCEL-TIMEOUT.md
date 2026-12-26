# M6 step 846 — covenant and parcel-access asks get a clock

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing is sent, an
unanswered ask simply ends when its window runs out.

## Survey

Step 845's candidate, verified in code: the estate
covenant ask (step 354) and the parcel-access lists ask
(step 355) carried no timeout clock at all. Both
`markLoading` and then wait — the record asks' clocks
(`profileRequestedAtMs` and kin) never covered them, and
no `RequestedAtMs` field existed for either. An
unanswered ask therefore stood loading for the login:

- Covenant: the panel reads LOADING... (or a standing
  record under REFRESHING...) forever, and REFRESH is
  guarded on `!loading`, so there is no retry short of
  leaving and reopening the view — which re-asks into
  the same wedge if the grid stays silent.
- Parcel access: one unanswered list stands in
  `pending` forever, so `loading` never clears — and
  REFRESH, row taps (removal) and both ADD buttons all
  guard on it. The whole view wedges, including over a
  list that did land.

## Fix

- `VrEstateCovenant.expireAskIfTimedOut(requestedAtMs,
  nowMs)` / `VrParcelAccess.expireAskIfTimedOut(...)`:
  past the record window (step 845's
  `recordRequestExpired` — 30 s, backwards clock
  included) a still-loading ask marks failed. A
  standing covenant record / landed access list is
  kept on show; a late reply still lands whole.
  Inside the window, with no ask outstanding, or once
  answered, nothing changes.
- The activity carries `covenantRequestedAtMs` /
  `parcelAccessRequestedAtMs`, set when the ask
  actually goes out, cleared on a send with nowhere to
  go, on landing (parcel: only once both lists landed
  — one alone leaves the other out), on a fresh login,
  and by the tick.
- `onRecordRequestTick` ages both asks out whether or
  not the view is open (a closed view's narration
  rewrite clears on reopen; the failed mark is what
  un-wedges it). The status pair still only rewrites a
  loading narration, so a REMOVE SENT / ADD SENT
  confirmation standing over the re-ask is never
  wiped — step 845's rule.

## Verification

Harness section 900, 10 checks
(tools/ProbeHarnessCovenantParcelTimeout.kt): first ask
expires, inside-window stands, standing record kept, no
clock / answered never expires, backwards clock,
both-pending expiry, landed list stands with a late
reply still landing, narration vs confirmation, and
the activity carrying both clocks. `verify.sh` compile
list updated.

## Still owed

First run on a Quest: an unanswered covenant/access ask
watching REFRESH come back at 30 s. Layer 2 / face
social cues remain blocked on the linkpoint-base
gaze→LookAt surface.

## Landing

Step landed Dec 25, 2026: remote
0c50d3cb7eecd3a6b8ea19d80b61bbd4357fcfd8, tree
abe3a1b992a94449450b473c3606fb8395c93087 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness PASS
(section 900 all 10, 9515 total), Android compile
passed, native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
