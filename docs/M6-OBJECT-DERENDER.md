# M6 step 150 — derender an object from VR

Dec 8, 2026 (remote 2c5447604c). The base's
derender rule, unbuilt in the Quest shell until now:
hide one object instance for the rest of the login,
from its own inspector, and show it again from the
same place. Still UNVERIFIED-ON-DEVICE: first run
on a Quest.

## What it is

Some objects are in the way — a wall blocking a
view, a prim flickering in front of a panel, a
build the wearer does not want to see right now.
The base lets a viewer hide one instance for the
session (derender), and this shell now does the
same: the inspector's HIDE button hides the object
it shows, the button reads SHOW while it is hidden,
and the objects list marks the hidden row
"(HIDDEN)" and dims it, so the list is the way
back. The hide lands within one 500 ms sync
interval — the world sync stops drawing the id on
its next sync, never at once.

## The base rule

linkpoint-base `ViewerSession` (head `f251ca87`)
keeps a session-only set of object full-ids
(`DerenderStore`, `core/scene/AreaSearch.kt`
lines 131–160):

- `derender` (line 2161) hides one instance for
  the session; `underender` (line 2164) shows it
  again; `isDerendered` (line 2167) answers the
  draw list; `isHidden` (line 2191) is the rule
  the draw list reads.
- The set is cleared on login, survives teleports
  and region crossings within the session, and a
  re-rezzed copy gets a new UUID and is NOT
  derendered — that is what the permanent Asset
  Blacklist is for (`blacklistAsset`, line 2175),
  explicitly not this step: the blacklist is
  per-account and persisted, this set is per-login
  and never written anywhere.
- Design §14 U-51, F289.1 option a,
  Firestorm-faithful: hiding is local — no wire
  rides the tap, the grid keeps sending the object,
  the shell stops drawing it.

## The shell-shaped difference

None in the rule — the shell follows it
field-for-field. The shape is only where the
button lives: the inspector's band below is full
(REFRESH / BUY / PAY), so HIDE / SHOW sits
top-right in the title row, in the friends list's
SEARCH geometry (192×32 px at x 784..976,
y 16..48) — the band's geometry does not move for
it, and no existing hit or render probe breaks.
The filter is id-based with no avatar / pcode
exception, matching the base's `isHidden`, and it
is checked after the avatar counting, so a
derendered avatar still counts as an avatar in the
stats while drawing nothing.

## What landed

- The pure-Kotlin model
  (`quest/xr/VrDerender.kt`): `VrDerender(ids:
  Set<UUID>)` — `EMPTY`, `count`,
  `isDerendered`, `derender`, `underender`,
  `snapshot()`, `clear()` — plus
  `derenderStatusLine(name)` ("HIDDEN <name>" /
  "HIDDEN") and `underenderStatusLine(name)`
  ("SHOWN <name>" / "SHOWN").
- The world sync (`render/WorldSync.kt`):
  `WorldStats` gains `derenderedSkipped: Int = 0`;
  `sync()` gains a `derendered: Set<UUID> =
  emptySet()` parameter (the default keeps every
  existing call compiling); the candidate loop
  skips a listed full id, counting it, before the
  parent / attachment check — so a derendered
  attachment counts as derendered, not as an
  attachment skip. A drawn object derendered
  mid-session drops out of `keep` and is destroyed
  on the next sync. An object with no full id yet
  can never be listed, so it draws.
- The scene (`render/SyncedWorldScene.kt`): the
  constructor gains `derenderedProvider: (() ->
  Set<UUID>)? = null`; `update()` reads it once
  per frame and passes it to the sync.
- The objects list (`quest/xr/VrObjects.kt`):
  `ObjectRow` gains `hidden: Boolean = false`;
  `objectRows(objects, selfPosition, derendered:
  Set<UUID> = emptySet())` marks a row hidden
  when its full id is listed; `objectRowText`
  appends `" (HIDDEN)"` at the end for a hidden
  row. Hiding never removes a row from the list.
- The inspector panel
  (`quest/xr/VrObjectInspectPanel.kt`):
  `ObjectInspectPanelState` gains `hidden:
  Boolean = false`; `ObjectInspectPanelHit` gains
  `Hide`; `ObjectInspectPanelLayout` gains
  `hideButton` in the title row (the SEARCH
  geometry above) and `hitAt` takes `hideVisible:
  Boolean = false`, checked after BACK — the
  button draws only while a record stands, teal
  while idle, the hover fill + outline on hover,
  the label HIDE while the object shows and SHOW
  while it is hidden, so the button always names
  what the tap will do.
- The objects panel (`quest/xr/VrObjectsPanel.kt`):
  a hidden row draws dim (`LABEL_TEXT`, the
  no-id row's rule) instead of bright — the dimming
  names the state, never a dead row, and a tap
  still opens the inspector, whose button then
  reads SHOW.
- The activity (`QuestVrActivity.kt`): a
  `@Volatile private var derendered: VrDerender =
  VrDerender.EMPTY` beside `objectInspect`; the
  fresh-login reset clears it with the login; the
  scene is built with `derenderedProvider = {
  derendered.ids }`; the inspector pixels provider
  passes `hidden = derendered.isDerendered(id)`
  (the data-class equality carries the toggle for
  the pixel cache); the Hide dispatch toggles
  derender / underender for the open entry's id
  and sets the `HIDDEN <name>` / `SHOWN <name>`
  status line; both objects-list call sites pass
  `derendered.ids` to `objectRows(...)`.

## What is NOT here

- No Asset Blacklist: this set is per-login and
  never persisted — a re-rezzed copy (a new UUID)
  is not derendered, and a fresh login starts
  empty. The blacklist is a later chunk, per
  account and persisted, when Joe wants it.
- No marking in Area Search results — landed as step
  171 (docs/M6-AREA-SEARCH-HIDDEN.md): a search hit
  for a derendered object now reads " (HIDDEN)" and
  draws dim, the objects list's rule. A search hit
  for a derendered object still opens its inspector,
  whose button reads SHOW.
- No instant hide: the object drops out of the
  draw list on the next sync, within 500 ms — the
  sync is the only writer of the draw list, and
  this step does not add a second one.
- No hide without a record: the button draws only
  while a record stands, and the dispatch is inert
  while the inspector is still loading — without
  an entry there is no object to hide.

## Verification

Host-verified by ProbeHarness section 204 (18
checks, harness 2793 total): the model —
derender adds and `isDerendered` answers, a
double derender is idempotent, underender removes
and is a no-op for an absent id, `clear`
empties, `snapshot` lists the ids, the status
lines name the object with the blank-name
fallback; the sync — a derendered prim is skipped
and counted in `derenderedSkipped` with nothing
drawn, a drawn prim derendered mid-session is
destroyed on the next sync (version bump), an
underendered object draws again, a derendered
avatar id is skipped too while still counting as
an avatar, an object with no full id draws
normally; the rows — `objectRowText` appends
" (HIDDEN)", `objectRows` marks hidden rows from
the set (a no-id row never hidden), the default
set leaves every row shown; the panels — `hitAt`
reads HIDE on the title-row button only while a
record stands (the rect inside the panel, clear
of BACK / REFRESH / BUY / PAY), the render draws
HIDE while shown and SHOW while hidden (teal
fill in both, the two panels differing only in
the label), the objects render draws a hidden row
dim and a shown row bright. The activity wiring
is covered by the Android compile. No new wire,
no trunk change, so no SEAM entry is owed.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted,
  as the later chunk — only if Joe wants it.

## Next

Unlisted — one object at a time can now be hidden
for the session and shown again from its own
inspector; the next genuinely workable M6 piece is
the next run's call.
