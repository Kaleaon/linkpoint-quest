# M6, step 141 — the objects list from VR (Dec 8, 2026)

Landed Dec 8, 2026 (remote 7dc32b79ef0975464513e811f45a32aa49d3c5f9). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The wearer could see every resident around them (the
radar) and touch any object in front of them (the laser),
but could not list what the region holds: the flat
viewer's Objects screen — every object nearest first,
kind + hover text + distance — had no VR shape. This
step gives it one: the objects list, over the live
snapshot, reached from the radar view — the "what is
around me" view, since the chat view is full and every
face button is bound (A jumps, B flies, X is the radar,
Y is the chat).

## What landed

- The model (`xr/VrObjects.kt`): the pure-Kotlin
  `objectKindLabel` (the flat screen's rule verbatim —
  a mesh sculpt is "Mesh", any other sculpt "Sculpt", a
  plain prim "Prim", anything else "Object (pcode N)") +
  `objectRows` (every non-avatar object in the snapshot,
  nearest first — 3D distances, the flat screen's rule,
  not the radar's horizontal ones — null distances last,
  ties by local id, capped at the flat screen's 300) +
  `objectsCounts` / `objectsHeaderLine` (the flat
  screen's counts line — "128 objects - 3 avatars - 5
  with particles - 12 meshes - 4 sculpts", with " - "
  for the flat screen's " · ", which the panel font
  cannot draw) + `objectsPageCount` / `objectsPageRows`
  / `objectsPageUp` / `objectsPageDown` (nine rows a
  page, a page past either end clamping) +
  `objectRowText` ("Mesh #1234 \"hover text\" - 12 m" —
  the flat headline plus its supporting distance, on
  one line; no hover text reads without the quotes, no
  distance yet without the distance). A row with no
  full id yet still lists (the base's Area Search notes
  the same gap — a terse update before its full one) but
  its `inspectable` is false.
- The view (`xr/VrObjectsPanel.kt`): the landmark
  picker's layout shared by design — nine rows at 28 px
  pitch, PREV / BACK / NEXT in the footer (PREV dimmed
  on the first page, NEXT on the last), the counts line
  centred in the free band between the rows and the
  footer (the landmark picker's NEW LANDMARK band), an
  empty list reading "NO OBJECTS YET". A row with no
  full id draws dim (LABEL_TEXT, the unresolved
  resident's idiom); a row that opens an inspector draws
  bright.
- The button (`xr/VrRadar.kt`): the radar view's
  OBJECTS button — `RadarPanelHit.Objects`, full list
  width below BACK (clear of the plot, which ends at x
  0.4375, and of the status line, which starts at
  0.935). It draws even while the list is empty: the
  wearer opens it to see that, not only to check the
  button is there.
- The wiring (`QuestVrActivity.kt`): the objects branch
  in the pixels provider (before the radar's — the list
  is live from the snapshot each frame, so an object
  rezzing or leaving moves the rows the frame the feed
  says so, and the page clamps on every render) and in
  the click dispatch (before the radar's — a row tap
  opens the inspector for that object's full id, the
  touch path's `openObjectInspect`, same id; a tap on
  a row with no full id refuses "NO OBJECT ID" on the
  view's status line; BACK returns to the radar view).
  The inspector renders over the list (its branch runs
  first, in both the provider and the dispatch), so BACK
  from an inspector opened from a row returns to the
  list — the sub-view discipline, like the profile over
  the thread. The close sites: `closeChatPanel` (the
  flag + the page; the status stands across a panel
  close for the teardown, the step-115 rule),
  `closeRadarPanel` (the view is the radar's sub-view),
  the Exit-VR teardown's status clear, and the
  fresh-login reset. No new wire, no trunk change, so no
  SEAM entry is owed.

## What is NOT here

- The name-filtered Area Search (the base's
  `AreaSearch.kt`, design §14 U-51): this list is the
  flat screen's unfiltered list, not a search — the
  wearer finds an object by distance, not by typing
  its name. The search — the name / owner / description
  filters joined to the properties store, with the
  session asking for properties before searching —
  landed as step 143 (docs/M6-AREA-SEARCH.md); the
  objects view's title row now carries its SEARCH
  button.
- The size on the row: the flat screen's supporting line
  also carries "1.0 × 2.0 × 3.0 m", and the one-line row
  has no room for it — and the inspector (the row's tap
  target) does not show it either. A size line is a
  later chunk if the wearer asks for it.
- The wearer's own nameplate showing the active group:
  weak — our own plate is not drawn.
- M3 Layer 2 / face-driven social cues: still blocked on
  the base gaze→LookAt surface (the base seed diverged
  from linkpoint-base remote main; the sync belongs to the
  base workstream).

## Verification

Host-verified by ProbeHarness section 195 (14 checks,
harness 2672 total): the model (the four kind labels;
avatars dropped and nearest first in 3D; a null distance
last, never first; the 300 cap; the flat counts over the
whole snapshot; the header line; the row text with and
without hover text / distance; the paging clamps); the
hit test (rows, the footer, a row past the list, the
header band and a non-finite probe all missing); the
radar button (OBJECTS hits, BACK and the plot and the
gap below the button still reading as before); and the
render (the size at any panel size; a bright row for an
inspectable object and dim for one with no id, the two
panels differing only there; "NO OBJECTS YET" with the
counts line on an empty list; PREV dimmed on the first
page and NEXT on the last). The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`, as
usual — "M2 verify OK". First run on a Quest still owed.

## Files

- `app/src/main/kotlin/app/linkpoint/quest/xr/VrObjects.kt`
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrObjectsPanel.kt`
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrRadar.kt`
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`
- `tools/ProbeHarness.kt`
- `docs/M6-OBJECTS.md`
- `docs/SCOPE.md` (the step-141 line)
- `hidden_files/verify.sh` (the header note)
