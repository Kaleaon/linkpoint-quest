# M6 step 876 — form lines pair their flag, group opens mirror their BACKs

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 875's candidate: the same transient family in
non-blank status assignments set without their flag, and
arms across group/membership detail switch beyond
group-pay — state judging neither identity nor
generation.

What already stood, now pinned:

- **All 837 non-blank `*Status` assignments** in the
  activity pair their `*StatusError` flag in the same
  statement block (scanned statement-aware over all 62
  flag names; the 11 sites a line-scan flags all pair
  after a multi-line `if`/`when`/branch). The three
  flag-less lines (`muteStatus`, `touchStatus`,
  `scriptRunStatus`) render neutral, never red.
- **Leave, eject, role-delete and group-join arms store
  their target**; their labels and taps judge it, and a
  tap for another target re-arms instead of confirming.
- **`openGroupRoles` and `openGroupTitles` mirror their
  BACKs** (arms, drafts, pickers, filters, status).

The real set:

- **The login form's line is a TextView, not a `*Status`
  field**, so the status scans never saw it: 4 of its 9
  assignments set no `formStatusError`. A failed crossing
  and a kick — error lines — rendered non-red on the flag
  login success left false; the teleport-arrival and
  region-connected lines set no flag either, so a standing
  true would have drawn them red.
- **Group opens did not mirror their BACKs.**
  `openGroupMembers` left the eject arm, role picker and
  invite flow standing; `openGroupNotices` left the
  composer and attachment picker open (the keyed draft
  itself stands, step 874).
- **The leave pending mark stood across a detail
  switch**: membership row-open and the group-gone
  fallback cleared the group-pay arm (step 874) but not
  the leave mark, though detail BACK always cleared it.
- **The group-pay arm stood over the list after a leave
  reply** dropped the open detail — armed for a group
  the wearer no longer belongs to.
- **The eject pending mark stood when its member left
  the store** under the detail/picker (4 fallbacks),
  though detail BACK cleared it.

## Fix

- Every `loginStatusView.text` assignment now pairs
  `formStatusError`: failed crossing `change is
  RegionChange.Failed`, kick true, arrival and connected
  false — 9 lines, 9 flags.
- `openGroupMembers` disarms eject, closes the role
  picker and clears the invite flow; `openGroupNotices`
  closes composer and attachment picker with their
  status lines. Opening mirrors BACK, like
  `openProfile` (step 875).
- Row-open and the group-gone fallback clear the leave
  pending mark beside the group-pay disarm; a leave
  reply for the open detail disarms group-pay with its
  drafts; the four member-gone fallbacks clear the eject
  pending mark.

## Verify

Harness section 930 (10 checks, 9815 total): the doc is
referenced; form lines and flags count equal with the
crossing/kick/arrival/connected pairings named; members/
notices/roles opens mirror their BACKs; leave-pending,
pay-on-leave and eject-pending clears counted at their
sites. Whole verify.sh: harness + Android compile pass,
native 127 expected (NDK gone).

Next: first Quest run (cross and fail / get kicked —
the form line draws red; arrive by teleport — not red;
arm LEAVE, group leaves under detail, open another
group — LEAVE not lit, first tap arms; arm group PAY,
leave the group — no pay stands over the list).
Candidate: same transient family in remaining detail
switches beyond group/profile (inventory folder/item,
object inspect contents, classified/place/event detail
arms and drafts across row switch in place), for state
judging neither identity nor generation.
Layer 2 still base-blocked.

## Landing

Remote 49ae211433d8296f3e61495bc0ac3d24cb745652,
tree e4d67c2700478625a7391cd183b85f93c7f84a8e
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 930, 10 checks, 9815 total; whole
verify.sh section 930 all 10 PASS, no FAIL, harness
+ Android compile passed (set -e reached native),
native 127 expected (NDK gone). Local cde02b4c.
UNVERIFIED-ON-DEVICE.
