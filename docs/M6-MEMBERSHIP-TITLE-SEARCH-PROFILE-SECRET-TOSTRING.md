# M6 step 509 — membership, title, group-search and profile secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–508 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite and group / classified
types. The membership / titles /
group-search and profile picks /
classifieds types still exposed their
text: `MembershipEntry` and
`MembershipRow` printed the name of a
group the wearer is in — listed in
their profile or not — and
`VrMembership` every such group;
`MembershipPanelState` printed a
status plus the typed pay draft and
filter query and the title label
carrying the title they show;
`GroupTitleRow` printed the wearer's
title and `VrGroupTitles` the trunk
choices with theirs;
`GroupTitlePanelState` printed a
status plus the typed filter query;
`GroupSearchSearch` printed the typed
search name and `GroupSearchReply`
the trunk groups it matched;
`GroupSearchPanelState` printed a
status plus the typed filter query;
`VrProfileLists` printed the trunk
pick / classified summaries with their
names; `ProfileEntry` printed the
about / first-life text, birth date
and profile URL, and `VrProfile` the
opened profiles; and
`ProfilePanelState` printed a status,
the pay / about / URL / first-life
drafts, the about filter query, the
wearer's private notes, the picks /
classifieds list names and the open
pick / classified records. Any log,
status word or bug report
interpolating one of them leaked text
addressed to the wearer, text the
wearer had typed or kept private, or
their standing in a group. Judged
public and left alone: the group
search row (public name, member count
and flags only, like the classified
search row) and the id-only arms /
fetches (join, leave, activate, pick /
classified detail fetch, classified
delete).

## What landed

- `MembershipEntry` and
  `MembershipRow` override `toString`
  with the group name standing
  `<redacted>`; id and flags stay.
  `VrMembership` stands its entries as
  a redacted count.
- `MembershipPanelState` overrides
  `toString` with the status, pay
  draft, title label and filter query
  standing `<redacted>` and the rows
  as a redacted count; the open row
  stands redacted through its own
  override, constant button labels /
  counts / pages / flags stay.
- `GroupTitleRow` overrides
  `toString` with the title standing
  `<redacted>`; role id and the
  selected flag stay. `VrGroupTitles`
  stands its trunk choice lists as a
  redacted count — the trunk choice
  type is untouched, so the store
  never prints it.
- `GroupTitlePanelState` overrides
  `toString` with the status and
  filter query standing `<redacted>`
  and the rows as a redacted count;
  group name, counts, pages and flags
  stay.
- `GroupSearchSearch` overrides
  `toString` with the typed name
  standing `<redacted>`;
  `GroupSearchReply` stands the trunk
  results as a redacted count.
- `GroupSearchPanelState` overrides
  `toString` with the status and
  filter query standing `<redacted>`
  and the rows as a redacted count;
  pages and flags stay.
- `VrProfileLists` overrides
  `toString` with the trunk pick /
  classified lists as redacted counts;
  the loading / failed id sets stay.
- `ProfileEntry` overrides `toString`
  with about / first-life text, birth
  date and profile URL standing
  `<redacted>`; ids and flags stay.
  `VrProfile` stands its entries as a
  redacted count; the loading / failed
  id sets stay.
- `ProfilePanelState` overrides
  `toString` with the status, drafts,
  filter query and private notes
  standing `<redacted>`, the list
  names as redacted counts and the
  open pick / classified records and
  picture as redacted presence; the
  entry stands redacted through its
  own override, display / partner /
  creator names and flags stay.
- The fields themselves are untouched,
  so the panels, the filters, the
  composer and the answer wires read
  the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 563, 17 checks: every
word hides its text and stands
redacted with ids / counts while the
values still reach their fields; a
list of the types hides every text;
all fourteen overrides stand in
source. No check claims a group or a
profile was read on a headset.

## Landing

Step landed Dec 18, 2026: remote
3bac8d27f613564257436cd0a8fb40911b1c5395,
tree f5c48f52e8a001e94ce3741fcba16493a951ffcd
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
one run passed the harness (6744 total,
section 563's 17 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
