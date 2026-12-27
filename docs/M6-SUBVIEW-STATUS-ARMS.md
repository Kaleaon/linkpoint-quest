# M6 step 892 — membership sub-view confirms mirror their status lines

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 891's candidate: the same transient family in
remaining root-view switches beyond these — the notices /
membership sub-view status lines across landings that
judge identity but not a standing sub-view, and any
confirm named by a line another surface's landing can
write — for state judging neither identity nor
generation. The membership detail's four sub-views split
cleanly: notices and titles carry no confirm at all
(compose SEND, attachment TAKE / DECLINE and the title
row are one-tap), while members and roles each carry
confirms named only by their one shared status line —
members: the detail's EJECT pending mark and the list's
INVITE arm + draft; roles: the detail's DELETE pending
mark and the RENAME / DESCRIPTION / TITLE drafts, whose
second tap sends. The create-composer and powers-editor
drafts are not arms here: each stands visible in its own
sub-view, whose button is the only confirm tap.

What already stood, now pinned:

- **Every switch clears whole.** Opening a sub-view,
  its BACK, the group-gone fallbacks, panel close and a
  fresh login clear the confirms with the line (steps
  69–76, 151, 876); the membership excursions keep the
  membership naming line and BACK re-shows it (step
  888), and the profile excursion over a member detail
  writes no members status, so BACK re-shows the EJECT
  line as left. Paging and the keyboard typing handlers
  write no status.
- **The landings judge identity.** The invite response
  matches group + invitee, the reply matches the members
  group, the eject reply matches the eject in flight,
  the members caps fetch judges the connect (step 852),
  and the notice-attachment fetch judges folder +
  generation (step 848).

The real set:

- **Neither sub-view's confirms were a radio.** Latching
  INVITE, typing a role edit, or arming DELETE / EJECT
  overwrote the one line while the rest stood lit, so a
  second tap fired unseen. FILTER (list, detail and both
  pickers), entering a member / role detail, the
  role-picker and powers excursions (they share the
  line, unlike the profile excursion), keyboard DONEs,
  and the Everyone refusals likewise overwrote it. A
  role or member who left the store under its detail
  fell back with the pending mark / drafts still
  standing for a reopen.
- **Refused pending confirms stayed pending.** A NOT
  CONNECTED eject or delete overwrote its TAP AGAIN
  line and kept the mark, so reconnecting and tapping
  again fired unseen (the step-889 refused-leave shape).
- **Landings wrote over the naming line, and one judged
  no sub-view.** The invite response / no-match /
  NO ANSWER, the eject outcome and the invite role
  picker landing over a detail opened meanwhile all
  overwrote the line while a confirm could stand. The
  members COULD NOT LOAD landing judged only the
  connect, so it wrote over a closed or switched
  sub-view (and over an armed INVITE); the roles /
  notices / titles load refusals wrote their line even
  when asked from elsewhere — the members pickers, the
  membership detail's title prefetch.

## Fix

- New `disarmMembersArms(keep)` / `disarmRolesArms(keep)`
  drop the confirms sparing the named one (pending
  marks only for EJECT / DELETE, arm staying latched so
  the next tap re-names; in-flight search / sent invite
  / picker and the create / powers drafts stand).
  Entries are a radio; the helpers run whole wherever
  the naming line leaves, and at landings sparing the
  confirm whose keyboard stands
  (`membersArmKeyboardKeep` / `rolesArmKeyboardKeep`).
- A refused eject / delete drops its pending mark; the
  next tap re-names it. A refused edit / invite keeps
  its draft lit, as before — its own line names the
  retry, and any later writer disarms it.
- The four load refusals judge the standing sub-view
  (`groupMembersOpen && membersGroupId == groupId` and
  its siblings) before writing; the members / roles
  ones also disarm, sparing a standing keyboard.

## Verify

Harness section 946 (10 checks, 9973 total): the doc is
referenced; both helpers' shapes (create / powers
drafts excluded); the radio entries; the line-leaving
writers; the landings and load judges; the refused
pending drops; and the stood pins above (switches
clear whole, notices / titles carry no confirm) hold.
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (arm EJECT, tap ROLES, BACK, tap
EJECT — it re-names, nothing ejects; type an invite
name, DONE, open a member, BACK, tap INVITE — keyboard
fresh, nothing searches; arm DELETE, tap RENAME, DONE,
tap DELETE — first tap again; arm EJECT offline, tap
EJECT — NOT CONNECTED, reconnect, tap EJECT — it
re-names; arm INVITE while the member list loads and
fails — INVITE unlit under COULD NOT LOAD).
Candidate: same transient family in remaining root-view
switches beyond these (the search views' join / add
arms across their status writers and landings, and any
confirm named by a line another surface's landing can
write), for state judging neither identity nor
generation. Layer 2 still base-blocked.

## Landing

Remote b5c9c3e686fb7f9303ec8f107e96758ee5c41caf,
tree 1fc9b91d5dc0d6144435a8b0031ee13fe0577e70
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 946, 10 checks, 9973 total; whole
verify.sh run 1 section 946 all 10 PASS with one
stale pin failing (group arms eject pending, now
routed through disarmMembersArms; pin updated);
run 2 section 946 all 10 PASS, no FAIL, harness +
Android compile passed (set -e reached native),
native 127 expected (NDK gone).
Local d18fb007. UNVERIFIED-ON-DEVICE.
