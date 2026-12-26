# M6 step 878 — sub-view arms mirror their BACKs

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 877's candidate: the same transient family in
remaining sub-view switches beyond detail — mute detail,
parcel/estate, sit/lure/request detail arms across row
switch in place — for state judging neither identity nor
generation.

What already stood, now pinned:

- **Mute detail mirrors its BACK** at open, row open,
  detail/list BACK, unmute, panel close and fresh login;
  the list filter standing across a detail visit is the
  documented rule.
- **Lure / teleport-request / friend-request** open, row
  open, detail/list BACK and fresh login clear id, status,
  list filter and message filter; answers judge entry
  identity and answered state; the list filter across a
  detail visit is intentional.
- **Parcel add search/reply** dispatch by query id, kind +
  region + parcel ride the pending search and are re-judged
  at add time; removal and add judge the parcel and region
  underfoot. Covenant/parcel replies judge login
  generation; `markLoading` drops a stale record.
- **Sit** walk target identity is judged (same-target tap
  stops it, far target re-targets), and region change /
  teleport / kick / fresh login / follow / ground toggle
  cancel the walk. The walk standing across BACK and panel
  close is the autopilot working as intended.

The real set:

- **The parcel ADD arm was not in the radio.** Row tap,
  RETURN arm, REFRESH and page change all disarmed removal
  and return but left the ADD arm, draft and in-flight
  search standing — though arming ADD disarms both others.
  Arm ADD, type a name, DONE, tap a row or RETURN, tap ADD:
  the stale draft fired anyway, and the other arm stayed
  live behind the add confirm, so its next tap confirmed
  with no fresh warning. A REFRESH onto a different parcel
  in between re-targeted the typed name onto that parcel's
  list (the arm stores only the list kind).
- **The RETURN confirm judged only the stale snapshot.**
  `parcelReturnArmStale(arm, parcelAccess)` compares the
  arm with the lists it was armed from, so it always passed
  unless a REFRESH replaced them; removal and add judge the
  parcel and region underfoot, RETURN did not. Walking or
  teleporting since arming returned other residents'
  objects from the parcel left behind — cross-region, the
  same local id is a different parcel entirely.
- **Region change left the covenant and parcel views
  standing.** `clearRegionTransientState` closed the
  inspector family (step 871) but not these two: the old
  region's estate and the old parcel's lists rendered as
  this place's, arms and ask clocks included.
- **A near sit left a walk to a different seat running.**
  Same-target tap cancels, far target re-targets, ground
  toggle cancels — but the near path sent the sit and left
  the walk tick steering, which sat the wearer on the far
  seat on arrival, off the near one just taken.
- **Detail-gone fallback left the detail id and status
  standing** (mute, lure, teleport-request, friend): the
  render fell back to the list and cleared the message
  filter, but taps still dispatched on the standing id to
  the detail layout over the list — rows unclickable,
  FILTER opening a keyboard for a gone entry. Reachable
  when the mute seed (or a profile mute) drops a resident's
  lure/request/friend entries under the open detail.
  Answers were inert on a missing entry, so no wrong send;
  recovery was a BACK the list does not show.
- **Parcel page was never clamped in render** (the panel
  clamps locally), so lists shrinking under a later page
  left PREV walking empty pages; and **panel close left the
  lure/request list filters standing**, though BACK and
  fresh open clear them.

## Fix

- Every parcel arm site disarms the other two: row arm,
  RETURN arm, REFRESH and page change clear the ADD flow
  (arm, draft, search, reply) beside removal/return, and
  the add confirm clears removal/return behind it.
- The RETURN confirm judges the parcel and region
  underfoot against the arm, the removal/add rule,
  refusing PARCEL CHANGED and disarming.
- `clearRegionTransientState` closes the covenant and
  parcel-access views with the panel-close set (arms,
  draft, search, page, statuses, ask clocks); the records
  stand and reopen re-asks.
- The near-sit path cancels a standing walk first.
- Detail-gone render fallback clears the detail id and
  status with the message filter (mute, lure, request,
  friend), so list taps route to the list layout; the mute
  UNMUTE-gone path clears its status too.
- Parcel page clamps against the live rows in render,
  written back; panel close clears the lure/request list
  filters with their message filters.

## Verify

Harness section 932 (10 checks, 9835 total): the doc is
referenced; detail-gone fallbacks clear id+status at their
sites; parcel arm sites clear the ADD flow; RETURN judges
the parcel underfoot; region transient closes
covenant/parcel; near sit cancels the walk; parcel page
clamps; panel close clears lure/request list filters.
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (arm ADD ALLOWED, type a name, tap
a row — ADD unlit, draft gone; arm RETURN, walk to
another parcel, tap RETURN — PARCEL CHANGED, nothing
returned; walk to a far seat, touch a near one, SIT —
stays seated; mute a lure's sender under its open detail
— list rows tap through).
Candidate: same transient family in remaining log-detail
switches beyond these (offer/group-invite/chat-invite
detail-gone fallbacks and arms across row switch in
place), for state judging neither identity nor
generation. Layer 2 still base-blocked.

## Landing

Remote 31edfd7f984a29ed86e030ec13dabb6d501e9269,
tree 8d18c265ca43c6db78e97b9b82204cb312ad5667
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 932, 10 checks, 9835 total; whole
verify.sh section 932 all 10 PASS, no FAIL, harness
+ Android compile passed (set -e reached native),
native 127 expected (NDK gone). First verify run
failed one check on a non-unique harness marker;
marker fixed to the step-878 site, re-run clean.
Local 01018f6d. UNVERIFIED-ON-DEVICE.
