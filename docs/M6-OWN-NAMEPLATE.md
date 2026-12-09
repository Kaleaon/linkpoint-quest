# M6 step 142 — the wearer's own nameplate showing the active group

Dec 8, 2026 (remote fd317d6f). The step-56 chunk's other half (the flat status line
half landed as step 136, docs/M6-ACTIVE-GROUP-STATUS.md): "The
active group is not shown on the nameplate or the flat status
line yet: the membership view names it, and the wearer's own
nameplate is a later chunk." The flat line half landed as step
136; this step draws the plate. Still UNVERIFIED-ON-DEVICE:
first run on a Quest.

## What landed

- The pure-Kotlin `OwnNameplate.kt` (`quest/xr/`):
  `ownPlateGroupLabel` (the second line: the selected title
  when the grid gave one, else the group name — or null while
  no tag stands, or while the tag's group is not in the
  membership), `ownNameplateLines` (the name over the group
  label, both capped at `NAMEPLATE_MAX_TEXT_CHARS` — or the
  name alone, null second line, while no tag stands) and
  `ownPlateFor` (the plate above the avatar's anchor,
  `NAMEPLATE_HEIGHT_ABOVE_M` above it, billboarded to face
  the head by the residents' rule, the width following the
  raster's aspect at the fixed `NAMEPLATE_HEIGHT_M`).
- The two-line rasterizer (`NameplatePixels.kt`): `renderNameplatePixels`
  and `nameplatePixelSize` take an optional second line — the
  own plate's group label — drawn centred below the name in
  the same title white, the image growing by the gap
  (`NAMEPLATE_LINE_GAP_PX`, 4) plus one glyph row. A one-line
  plate sizes and draws exactly as before: the second line
  never changes it (the existing "A" raster check pins the
  glyph position).
- The world scene (`SyncedWorldScene.kt`): the own plate is
  planned in `updateAvatar` from the same turned anchor the
  body draws from, so it sits above the body as drawn, and
  merged into the residents' plates in `updateNameplates`,
  keyed by our own agent id — presence never carries it
  (our own avatar is excluded there), so the keys cannot
  collide. The listener's signature stays the residents'
  only: it reports other residents, never our own plate.
  A plate whose text or group line changed rebuilds,
  texture and material instance included; the drawn record
  carries the subText beside the text. `ownNameplateDrawn`
  exposes the state; `nameplatesDrawn` now counts the own
  plate when it draws.
- The region connect (`RegionConnect.kt`): the wearer's own
  display name is resolved once per region, as soon as the
  caps land (`fetchCapsAndEnvironment`, beside the event
  queue start) — a lookup launched at connect would find
  no capability URL yet and no-op, and the presence
  listener only fires when someone is in range, so an empty
  region would never ask for it. The cache marks the id
  asked-for, so a later presence-driven lookup for the same
  id is a no-op.
- The activity (`QuestVrActivity.kt`): the scene's
  `ownNameProvider` (the name cache read for our own id)
  and `ownGroupLabelProvider` (the
  `ownPlateGroupLabel` of the activity's `activeGroup` /
  `groupMembership` / `groupTitles`).

## The group label, and why it is the title here

The flat status line (step 136) names the group, never the
title: "the title (step 134) is which role speaks inside the
group, not the group itself — the line names the group; the
title stays on the membership detail, where its picker
lives." The plate is a different surface: it is the in-world
tag, and the SL name-tag rule is that the tag shows the title
when one is chosen, else the group name — so the plate's
second line is the selected title when the grid gave one, and
the group name otherwise (a blank selected title falls back
to the group name, and a group with no titles list yet falls
back to the group name, never "—"). The two surfaces now
disagree deliberately, each by its own rule, and both are
harness-pinned.

## What is NOT here

- The plate reads from the front only while the wearer faces
  +Z: the billboard rule is the residents' (the plate's +Z
  faces the head, yaw only), and with the head directly
  above the plate that degenerates to facing +Z
  (atan2(0, 0) is 0) — the harness pins the degenerate, and
  the value is weak: a plate floating above the wearer's own
  head is out of view in first person, and other residents'
  viewers draw the wearer's plate from their own presence,
  not from this viewer. The flat line (step 136) is the
  surface that actually tells the wearer their tag stands;
  the plate is the in-world proof of it, visible when the
  wearer looks up at their own body.
- No plate before the first driven frame, and none without
  a region: the plan needs the driven pose's anchor, and
  the merge only runs with a snapshot — before login the
  scene is sky only, as before.
- Other residents' group titles: the simulator sends no
  other avatar's active group in ObjectUpdate, so their
  plates stay one line — only our own tag is known locally.
- The `activeGroup` the label provider reads is the
  loop-thread record (not @Volatile, unlike the membership
  and the titles store): the render thread reads it the
  same way the other scene providers read loop-thread
  state, and the value is an immutable data class, so the
  worst case is a one-frame-stale tag.

No new wire, no trunk file changed, so no SEAM entry is owed.

## Verification

Host-verified by ProbeHarness section 196 (13 checks, harness
2685 total): the label (no tag labels nothing; the selected
title is the group line; a blank selected title falls back to
the group name; no titles list yet falls back to the group
name; a stale tag labels nothing even with a titles list
standing; resolution by id, never by name — a same-named
group's title never stands in); the lines (an unresolved name
reads "Resident" over the group line; both lines cap at
fifteen characters; no group — or a blank group — is one
line); the plan (the centre above the anchor at the fixed
height, the width following the two-line raster aspect, the
name-resolved flag following the name); the billboard (the
head directly above degenerates to facing +Z, the identity
rotation; the head off to one side yaws the plate toward
it); the rasterizer (the two-line plate is 44 + 4 + 28 = 76
px tall at the same width, the second line drawing
title-white glyphs in the lower band while the one-line
plate's bottom padding holds none, and the width following
the wider line). The activity wiring (the two providers, the
caps-time own-name resolve) is covered by the Android
compile, not the harness — the scene draws Filament, so no
render check can pin it.

## Still owed

- First run on a Quest.
- The group mask on the object inspector (no free band left).
- A manual refresh while our own profile is open — landed as
  step 122 (docs/M6-OWN-PROFILE-REFRESH.md).

## Next

Unlisted — the wearer's tag now reads in-world as well as on
the flat line and the membership detail; the next genuinely
workable M6 piece is the next run's call.
