# M6, step 37 — the mute-list view + unmute from VR (Dec 6, 2026)

Remote: a17efef8f83165372537acbf9e22c9b08bb58c23 (tree 96785d65729dbad3d38ef3a29ad47a1174a23fd5, parent 530db9b9ab3a3a160ba1eb68e7ac9bd2fa4e928c; 9 files).

A mute made in VR — or on the flat viewer — can now be
undone in VR: the inventory view gains a MUTED button
(bottom-left of BACK, badged with the muted count)
that opens the muted-object list, and a row opens
that object's detail with UNMUTE. The unmute rides
a reliable `RemoveMuteListEntry` (Low 264) to the
simulator, so it stands on the flat viewer too and
across logins. The step-36 doc's "no mute-list view"
is now done: the seed fetch was the other half of
this view — the view lists the seeded set.

## Why the inventory view

The chat view is full — the step-19 doc says so, and
the next view lives inside another view. The mute list
nests inside the inventory view, not the script dialog
view: the dialog view is transient (it only opens while
a dialog is queued), and the wearer most often wants
to unmute when nothing is arriving — the object has
gone quiet, that is the point. The inventory view is
always reachable from chat, and it is already the
wearer's per-account-lists hub in VR (folders,
wearables, animations, gestures, the outfit) — the
mute list, another per-account list the grid keeps,
lives there. BACK from the list returns to the
inventory view; BACK from a detail returns to the
list.

## The model

`VrMuteList.kt` (pure Kotlin, no Android imports):

- `MutedObjectRow`: one muted object — the grid's id,
  the best-known name, and whether the grid holds the
  mute. The identity is the id (the step-35 rule: by
  id, never by name). The name is only a label, from
  the best source the shell has: the seed's entries
  (the mute file carries the name) or the dialog /
  permission request the wearer muted from (the
  entry's `objectName` as the grid sent it). A row
  whose name never arrived reads "Object <first 8
  hex>" — never a blank row, and never an invented
  name passed off as the grid's (the fallback is
  display-only: the unmute wire carries the stored
  name, blank when unknown — the id is the key).
- `listedMuteRows(mutedIds, names, unsyncedIds)`: the
  muted objects in list order — by display name,
  case-insensitive, then by id, so two objects sharing
  a name list deterministically. Names with no muted
  id list nothing: the set is the record, the map is
  only labels.

## The view

`VrMuteListPanel.kt` (pure Kotlin, no Android imports):

- The list reuses the IM thread list's layout
  (`ImPanelLayout`: the rows at y 48..300, BACK at y
  392..436) — one list shape, drawn five times now,
  so the views can never drift. Every row draws
  bright: every row opens a detail. An empty set reads
  "NOTHING MUTED", never a broken panel.
- The detail is its own layout
  (`MuteListDetailLayout`): NAME, ID (the full UUID,
  so two same-named objects stay distinct), and
  STATUS (MUTED, or MUTED — THIS VIEWER ONLY while
  the grid does not hold the mute) in the log's area,
  UNMUTE teal on the composer row (the form's button
  rect, centred), BACK under it on the form's button
  rect.
- The panel is the same quad swapchain, the same panel
  geometry, the same laser + trigger-click pointer as
  the form and the rest — no native change rides this
  step.

## The wire

- `RemoveMuteListEntry` (Low 264): reliable, agent
  data + the muted id + the best-known name (the
  trunk's `Messages.removeMuteListEntry` builder).
  The simulator drops the record, so the unmute
  stands on the flat viewer too and across logins.
- `RegionConnect.unmuteObject(objectId, objectName)`:
  false — and sends nothing — when not CONNECTED or
  with no circuit, the same guard as `muteObject`.

## The activity

- `mutedObjectNames: Map<UUID, String>` — the muted
  objects' best-known names, one volatile write
  swapping the whole map (the same discipline as
  `mutedObjects`): the seed merges its entries' names
  over whatever the VR mutes recorded (the grid's list
  is the record — this runs even when the seed added
  no new ids, so a VR mute recorded under a blank
  name gains its grid name), and a MUTE tap records
  the entry's name. An unmute drops the name with
  the row.
- `unsyncedMuteIds: Set<UUID>` — the muted objects
  whose grid send failed. A failed-sync MUTE tap
  marks its id; a successful one clears it; the seed
  clears the ids it carries (a seeded id is synced by
  definition); a successful unmute drops it. The
  detail's STATUS line reads it.
- `muteListOpen` / `muteListRowId` — the view flags
  (a sub-view of the inventory view: the inventory
  stays open underneath; the pixels provider and the
  click dispatch check this flag first). The rows are
  read from the live set each frame, so an unmute
  landing while the view is open drops its row at
  once, and a detail whose object left the set falls
  back to the list, never a dead view.
- `unmuteMuteListRow(row)`: the detail's UNMUTE tap.
  The grid send goes first and the local record drops
  only when it succeeds — the opposite of a mute
  (step 35 mutes locally even when the send fails,
  because the suppression is local and immediate): a
  failed unmute keeps the mute and names the refusal
  ("NOT CONNECTED"), because the grid would re-seed
  it on the next login anyway and a mute that
  silently returns reads as broken. On success the
  row leaves the set, its name and any unsynced mark
  go with it, the detail closes back to the list, and
  the flat status line's mute note clears when the
  set empties (nothing is muted anymore); otherwise
  it keeps naming the last mute.
- The inventory view's MUTED button opens the list
  (the status clears on open, so a stale result never
  reads as this visit's) and carries the muted count
  as its badge ("MUTED (3)", capped at 99+). It draws
  even at zero — the wearer opens the list to check
  it is empty, not only to unmute.
- A fresh login clears the names, the unsynced marks
  and the view, with the mute set (the step-35 rule:
  a fresh login starts unmuted until the seed lands).
  A region crossing keeps all of it — the record
  belongs to the account, not the region.

## What this step does not do

- No muting of groups or by-name entries — the list
  holds objects and, since step 53
  (docs/M6-MUTE-RESIDENT.md), residents; the seed
  parses the other types but never lists them.
- No Layer 2 — a muted object's pose stream, if it
  ever speaks one, is not filtered here; the mute
  silences its dialogs and permission requests only.
- No mute-list management beyond unmute: there is no
  rename, no per-property mute, no mute-by-name — the
  flat viewer owns those.

## Verification

Host-verified by ProbeHarness section 91 (11 checks,
harness 1466 total): the rows sorting by name
case-insensitively then by id; the blank-name "Object
<hex>" fallback; names with no muted id listing
nothing and the unsynced flag riding the row; an
empty set listing nothing; the list layout (rows hit,
BACK hits, the gap misses, a non-finite UV misses);
the detail layout (UNMUTE hits, BACK hits, the gap
misses); the inventory layout (MUTED hits bottom-left,
BACK and rows still hit); the inventory render
drawing MUTED teal bottom-left with its count badge;
the list render (the empty hint, the detail's UNMUTE
teal); `unmuteObject` sending a reliable
`RemoveMuteListEntry` with the object id + name; and
`unmuteObject` before connect sending nothing.

Everything here is UNVERIFIED-ON-DEVICE until a real
Quest runs it.
