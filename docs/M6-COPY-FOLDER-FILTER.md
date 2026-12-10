# M6 step 227 — filter the copy-folder picker by its displayed label

Step 226 filtered the move-folder picker; the
copy-folder picker already paged (the destination
folders, nine a page, step 44) but had no filter,
so finding one folder among many meant paging
through all of it. FILTER lands mirroring step
226, adapted to this panel's shared renderer. No
wire, no re-fetch.

## What landed

- The band was wholly free here: the rows end
  at y 0.586 and PREV / BACK / NEXT hold the
  footer at y 0.7656. So FILTER holds the band
  full width (x 0.0469, w 0.9062, y 0.6641,
  h 0.0859), lit while a query stands, like
  the move-folder step.
- The shared-renderer trap, surveyed first:
  this picker's state, renderer and hit test
  (`MoveFolderPanelState` /
  `renderMoveFolderPanelPixels` /
  `MoveFolderPanelLayout.hitAt` /
  `MoveFolderHit`) are shared with the
  move-folder picker, the task move/copy
  destination picker, the notice-attachment
  picker and the profile / first-life picture
  pickers. So the filter rides the step-226
  gate: `MoveFolderPanelState.showFilter`
  defaults off and now only the inventory move
  and copy pickers set it — with the gate off
  the renderer draws no FILTER, no title counts
  and the mode's own empty text, whatever the
  query fields hold, so the task (including its
  COPY TO mode), notice-attachment and picture
  modes' pixels stay exact (harness-pinned,
  task-copy and notice shapes). The shared hit
  test and hit type are untouched, and the copy
  picker wraps them in its own
  `CopyFolderFilterPanelLayout` /
  `CopyFolderFilterHit`: its own FILTER rect
  is checked first and every other hit maps
  from the shared test, so the lists still can
  never drift and the band stays no-hit for
  every other picker. The harness pins that.
- The pure-Kotlin model
  (`VrInventoryCopy.kt`):
  `copyFolderFilter(rows, query)` — blank is
  the identity, sorted order untouched;
  otherwise trimmed, case-insensitive substring
  of exactly what the row displays: the label
  — the name, with the parent riding a shared
  name ("NAME — in PARENT", so "in parent"
  narrows too) and the root reading
  "INVENTORY". The folder id is never a
  haystack. Unlike the move list, the item's
  own folder is listed (`copyFolders` excludes
  nothing — a same-folder copy is a legitimate
  duplicate), and the filter keeps it whenever
  its label matches. `copyFolderFilterTap` /
  `copyFolderFilterApply` (63 cap) /
  `copyFolderFilterStatus`
  (`FILTER "q": N OF M`), `copyFolderTitle`
  ("COPY TO (m/t) (p/n)" filtered — matches
  against the listed list, page after it; the
  step-44 shape kept unfiltered; the counts'
  longest realistic form, "(255/255) (29/29)",
  is 18 characters after "COPY TO", inside the
  title's 42-character clip at 1024 wide).
- The keyboard field is `COPY_FOLDER_FILTER`
  — zero form rect, own draft + cursor, label
  FILTER. Prompt "TYPE FOLDER NAME".
- The activity: filtered list drives page
  rows, page count, matched count and row
  dispatch (picking a folder resolves against
  the filtered page, still copies to the picked
  folder id; NEXT walks the filtered pages;
  the page clamps against the live list and
  writes back), a second FILTER tap clears and
  a blank DONE clears the same way, page
  resets to 0 on apply/clear. The query clears
  on open, BACK out of the picker, the copy,
  panel close, fresh login (both blocks) and
  every inventory path that closes the picker
  (all ten `copyFolderOpen = false` sites,
  through `clearCopyFolderFilter`), and STANDS
  across a refused copy (the picker has no
  sub-visit — a row tap copies and closes, a
  send with nowhere to go leaves it open on
  the narrowed list). An empty match reads
  "NO MATCHES", never "NO FOLDERS YET", which
  stays the no-folders state. No new wire, no
  trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 281 (7 checks, harness
3571 total): filter matching (label / parent
riding the label, "in parent", the root's
"INVENTORY", blank identity, trimmed
case-insensitive, folder id never a haystack,
order kept, the item's own folder kept); tap
toggle + DONE apply (trimmed, blank-clears, 63
cap, status words); full-width band clear of
the rows and the footer with FILTER hits across
it and the gap above it no hit, the shared hit
test pinned unchanged (band no-hit, footer and
rows intact), keyboard field zero rect and
FILTER label; filtered title counts, NO MATCHES
distinct from NO FOLDERS YET, FILTER lit vs
unlit; the other shared modes' pixels exact
with the gate off (task COPY TO title/rows and
notice empty text unchanged by a standing
query, gate on differing); filtered paging and
row resolution walking the matches (fourteen
matches, two pages filtered, three unfiltered,
page clamp); a filtered row copying to its own
folder, the item's own folder included. No
earlier geometry check broke — the shared hit
test did not change. UNVERIFIED-ON-DEVICE until
a real Quest runs it.

Next: the copy-folder picker now filters and
pages. The remaining unfiltered paging pickers
all share the move-folder shape: the task
move/copy destination picker (step 200, one
picker titled MOVE TO or COPY TO by the pending
verb) is next — nine rows a page, PREV / BACK /
NEXT footer, band y 0.6641 wholly free —
narrowing by the displayed folder label; it can
ride the same `showFilter` gate (its own query,
draft and hit wrapper) with the
notice-attachment and picture modes staying
exact. The notice-attachment and picture
pickers navigate into folders (a sub-visit), so
their query-stands reasoning differs and wants
surveying first. Still owed: first run on a
Quest; the Asset Blacklist, per-account and
persisted, only if Joe wants it.
