# M6 step 230 — filter both picture pickers by their displayed label

Step 229 filtered the notice-attachment
picker; the profile (step 101) and first-life
(step 100) picture pickers already paged
(nine rows a page over the open folder,
opening at the Textures folder or root) but
had no filter, so finding one texture among
many meant paging through all of it. FILTER
lands in both, mirroring steps 226–229,
adapted to their sub-visit: a folder row
descends instead of finishing, a texture row
picks and sends, and a CLEAR PICTURE row
(step 102) stands first while a picture
stands. No wire, no re-fetch.

## What landed

- The band was wholly free here too: the rows
  end at y 0.586 and PREV / BACK / NEXT hold
  the footer at y 0.7656. So FILTER holds the
  band full width (x 0.0469, w 0.9062,
  y 0.6641, h 0.0859) in both pickers, lit
  while a query stands, like the
  move/copy/task/notice-attach steps.
- One shared model, two separate states — the
  surveyed decision: the two pickers' rows are
  the same `MoveFolderRow`s with the same
  labels, the same layout and the same
  sub-visit, so the filter, tap, apply, status
  and hit wrapper are shared
  (`pictureFilter` / `PictureFilterTap` /
  `pictureFilterApply` / `pictureFilterStatus`
  / `PictureFilterPanelLayout` /
  `PictureFilterHit`, in `VrProfilePicture.kt`
  beside the already-shared CLEAR sentinel;
  `profilePictureTitle` there,
  `firstLifePictureTitle` in
  `VrFirstLifePicture.kt`). What is not shared
  is the standing state: the activity keeps a
  query + draft + cursor per picker on its own
  keyboard field (`PROFILE_PICTURE_FILTER` /
  `FIRST_LIFE_PICTURE_FILTER`, zero form rect,
  label FILTER, prompt "TYPE PICTURE NAME",
  63 cap), so a query typed in one picker can
  never narrow the other.
- The shared-renderer trap, surveyed first:
  state, renderer and hit test
  (`MoveFolderPanelState` /
  `renderMoveFolderPanelPixels` /
  `MoveFolderPanelLayout.hitAt` /
  `MoveFolderHit`) are shared with the move,
  copy, task destination and notice-attachment
  pickers. FILTER rides the step-226 gate:
  `showFilter` defaults off and both picture
  pickers now set it — the last modes to join,
  so every mode sharing the state now sets it
  and the gate is what keeps a mode that does
  not exact. The shared hit test and hit type
  are untouched; the picture pickers wrap them
  in their shared `PictureFilterPanelLayout`,
  checking its own FILTER rect first and
  mapping every other hit from the shared
  test, so the lists still can never drift.
  The harness pins the shared test unchanged.
- `pictureFilter(rows, query)`: blank is the
  identity, listed order untouched; otherwise
  trimmed, case-insensitive substring of
  exactly what the row displays — a folder's
  "NAME /", a texture's "NAME (Texture)", so
  "/" and "(texture)" narrow too. The row id
  is never a haystack.
- The CLEAR row, surveyed and decided: it
  filters by its label like any other row. It
  is a displayed row that counts toward the
  page (step 102), so "clear" finds it and any
  other query hides it until the filter clears
  (second FILTER tap or blank DONE always
  brings it back). Pinning it above every
  filter would make an empty match impossible
  to read as NO MATCHES and the title counts
  dishonest — a pinned row is neither matched
  nor listed content. Harness-pinned both
  ways.
- The activity, per picker: the filtered list
  drives page rows, page count, matched count
  and row dispatch (a folder row still
  descends, a texture row still pictures its
  own asset id, CLEAR still clears; NEXT walks
  the filtered pages; the page clamps against
  the live list and writes back), a second
  FILTER tap clears and a blank DONE clears
  the same way, page resets to 0 on
  apply/clear, apply status
  `FILTER "q": N OF M`. The sub-visit rule
  (step 229's): the query narrows the CURRENT
  folder only and CLEARS on descending (in
  `openProfilePictureFolder` /
  `openFirstLifePictureFolder`, which also
  cover the Textures/root open), on BACK
  (which closes the picker — no
  up-navigation), the successful picture or
  CLEAR pick, panel close, fresh login (both
  blocks) and every path that closes the
  picker (all six `profilePictureOpen = false`
  and all six `firstLifePictureOpen = false`
  sites, through `clearProfilePictureFilter` /
  `clearFirstLifePictureFilter`). A refused
  pick or clear (PICTURE UNCHANGED / NO
  PICTURE / NOT CONNECTED / NO PROFILE LOADED)
  leaves the picker open and the query stands
  across it, on the narrowed list. Titles
  "PROFILE PICTURE (m/t) (p/n)" / "1ST LIFE
  PICTURE (m/t) (p/n)" filtered, prior shape
  unfiltered; an empty match reads
  "NO MATCHES", never "EMPTY FOLDER", which
  stays the nothing-listed state. No new wire,
  no trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 284 (8 checks, harness
3593 total): filter matching (folder/texture/
CLEAR labels, "/" and "(texture)" and "clear"
narrowing, blank identity, trimmed
case-insensitive, row id never a haystack,
order kept); tap toggle + DONE apply
(trimmed, blank-clears, 63 cap, status
words); full-width band clear of the rows and
the footer with FILTER hits across it, the
shared hit test pinned unchanged; each
picker's own zero-rect FILTER keyboard field;
filtered title counts for both pickers, NO
MATCHES distinct from EMPTY FOLDER in both,
FILTER lit; filtered paging and row
resolution walking the matches with CLEAR
hidden by a non-matching query and found by
"clear"; a filtered row keeping its own id,
folder, texture and CLEAR alike. No earlier
geometry check broke — the shared hit test
did not change. UNVERIFIED-ON-DEVICE until a
real Quest runs it.

Next: both picture pickers now filter and
page, so no unfiltered paging picker sharing
the move-folder shape remains — the
move/copy/task/notice-attach/picture filter
run (steps 226–230) is complete. Surveyed
next, the Transactions ledger filtered as
step 231 (docs/M6-TRANSACTIONS-FILTER.md).
Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only
if Joe wants it.
