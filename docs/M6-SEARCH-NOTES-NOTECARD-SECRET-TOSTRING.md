# M6 step 510 — search, avatar-notes and notecard secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–509 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search and
profile types. The people / place /
event / area search, avatar-notes and
notecard types still exposed their
text: `PeopleSearchSearch`,
`PlaceSearchSearch` and
`EventSearchSearch` printed the typed
search text and their replies the trunk
results; `PeopleSearchRow` printed the
name beside its friend flag — the
wearer's standing with that resident;
each search panel printed a status plus
the typed filter queries (place and
event also the detail filter);
`AreaSearchQuery` printed the typed
name / owner / description and
`AreaSearchHit` an object's name and
hover text; `AreaSearchFormState`
printed its typed fields and status and
`AreaSearchResultsState` its header,
status and filter query; `VrAvatarNotes`
printed the wearer's private notes on
residents; and `NotecardPanelState`
printed a notecard's title and text
plus a status and filter query. Any
log, status word or bug report
interpolating one of them leaked text
the wearer had typed, kept private, or
been handed. Judged public and left
alone: the place / event rows and
details (public names, dates and flags
only, like the group search row). The
own-profile drafts were already covered
by step 509's profile panel.

## What landed

- The three search asks override
  `toString` with the typed text
  standing `<redacted>`; the three
  replies stand their trunk results as
  redacted counts. Query ids, times,
  browse and status stay.
- `PeopleSearchRow` overrides `toString`
  with the display name standing
  `<redacted>`; id and flags stay.
- The three search panels override
  `toString` with the status and typed
  filter queries standing `<redacted>`,
  rows as a redacted count and the open
  detail (place / event) as redacted
  presence; pages, counts and flags stay.
- `AreaSearchQuery` overrides `toString`
  with name / owner / description
  standing `<redacted>`;
  `AreaSearchHit` with name and hover
  text standing `<redacted>`; ids, kind
  and flags stay.
- `AreaSearchFormState` overrides
  `toString` with the typed fields and
  status standing `<redacted>`;
  `AreaSearchResultsState` with header,
  status and filter query standing
  `<redacted>` and rows as a count.
- `VrAvatarNotes` stands its entries as
  a redacted count; the loading / failed
  id sets stay.
- `NotecardPanelState` overrides
  `toString` with title, text, status
  and filter query standing
  `<redacted>`; page and flags stay.
- The fields themselves are untouched,
  so the panels, the filters and the
  search wires read the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 564, 18 checks: every
word hides its text and stands
redacted with ids / counts while the
values still reach their fields; a
list of the types hides every text;
all sixteen overrides stand in source.
No check claims a search, a note or a
notecard was read on a headset.

## Landing

Step landed Dec 18, 2026: remote
8185454e7223d96fe727235628cb093538a38e65,
tree 9ecd552bb968158c809ab0aa05f1adbb05d7181f
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
one run passed the harness (6762 total,
section 564's 18 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again.
UNVERIFIED-ON-DEVICE.
