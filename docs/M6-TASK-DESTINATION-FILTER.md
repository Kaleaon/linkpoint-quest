# M6 step 228 — filter the task move/copy destination picker by its displayed label

Step 227 filtered the copy-folder picker; the
task move/copy destination picker already paged
(the destination folders, nine a page, step 200,
one picker titled MOVE TO or COPY TO by the
pending verb) but had no filter, so finding one
folder among many meant paging through all of
it. FILTER lands mirroring steps 226/227,
adapted to this panel's shared renderer and its
two verbs. No wire, no re-fetch.

## What landed

- The band was wholly free here: the rows end
  at y 0.586 and PREV / BACK / NEXT hold the
  footer at y 0.7656. So FILTER holds the band
  full width (x 0.0469, w 0.9062, y 0.6641,
  h 0.0859), lit while a query stands, like
  the move/copy-folder steps.
- The shared-renderer trap, surveyed first:
  this picker's state, renderer and hit test
  (`MoveFolderPanelState` /
  `renderMoveFolderPanelPixels` /
  `MoveFolderPanelLayout.hitAt` /
  `MoveFolderHit`) are shared with the
  move-folder picker, the copy-folder picker,
  the notice-attachment picker and the profile
  / first-life picture pickers. So the filter
  rides the step-226 gate:
  `MoveFolderPanelState.showFilter` defaults
  off and now only the inventory move, copy
  and task destination pickers set it — with
  the gate off the renderer draws no FILTER,
  no title counts and the mode's own empty
  text, whatever the query fields hold, so the
  notice-attachment and picture modes' pixels
  stay exact (harness-pinned, notice and
  picture shapes). The shared hit test and hit
  type are untouched, and the task picker wraps
  them in its own
  `TaskDestinationFilterPanelLayout` /
  `TaskDestinationFilterHit`: its own FILTER
  rect is checked first and every other hit
  maps from the shared test, so the lists still
  can never drift and the band stays no-hit for
  every other picker. The harness pins that.
- The pure-Kotlin model
  (`VrTaskInventory.kt`):
  `taskDestinationFilter(rows, query)` — blank
  is the identity, sorted order untouched;
  otherwise trimmed, case-insensitive substring
  of exactly what the row displays: the label
  — the name, with the parent riding a shared
  name ("NAME — in PARENT", so "in parent"
  narrows too) and the root reading
  "INVENTORY". The folder id is never a
  haystack. `taskDestinationFilterTap` /
  `taskDestinationFilterApply` (63 cap) /
  `taskDestinationFilterStatus`
  (`FILTER "q": N OF M`),
  `taskDestinationTitle` ("MOVE TO (m/t) (p/n)"
  or "COPY TO (m/t) (p/n)" filtered by the
  pending verb — matches against the listed
  list, page after it; the step-200 shape kept
  unfiltered; the counts' longest realistic
  form, "(255/255) (29/29)", is 18 characters
  after either base, inside the title's
  42-character clip at 1024 wide).
- The keyboard field is
  `TASK_DESTINATION_FILTER` — zero form rect,
  own draft + cursor, label FILTER. Prompt
  "TYPE FOLDER NAME".
- The activity: filtered list drives page
  rows, page count, matched count and row
  dispatch (picking a folder resolves against
  the filtered page, still sends to the picked
  folder id with the pending verb; NEXT walks
  the filtered pages; the page clamps against
  the live list and writes back), a second
  FILTER tap clears and a blank DONE clears
  the same way, page resets to 0 on
  apply/clear. The query clears on open, BACK
  out of the picker, the successful move or
  copy, panel close, fresh login (both blocks)
  and every path that closes the picker (all
  seven `taskCopyFolderOpen = false` sites,
  through `clearTaskDestinationFilter`), and
  STANDS across a refused send (the picker has
  no sub-visit — a row tap sends and closes; a
  refusal from `sendTaskContentsMove` /
  `sendTaskContentsCopy` — ITEM GONE, the perm
  word, OBJECT GONE, NOT CONNECTED — leaves it
  open on the narrowed list, either verb). An
  empty match reads "NO MATCHES", never
  "NO FOLDERS YET", which stays the no-folders
  state. No new wire, no trunk change, so no
  SEAM entry is owed.

## Verification

ProbeHarness section 282 (7 checks, harness
3578 total): filter matching (label / parent
riding the label, "in parent", the root's
"INVENTORY", blank identity, trimmed
case-insensitive, folder id never a haystack,
order kept); tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); full-width
band clear of the rows and the footer with
FILTER hits across it and the gap above it no
hit, the shared hit test pinned unchanged (band
no-hit, footer and rows intact), keyboard field
zero rect and FILTER label; filtered title
counts for both MOVE TO and COPY TO, NO MATCHES
distinct from NO FOLDERS YET, FILTER lit vs
unlit; the notice-attachment and picture modes'
pixels exact with the gate off (notice empty
text and picture title/rows unchanged by a
standing query, gate on differing); filtered
paging and row resolution walking the matches
(fourteen matches, two pages filtered, three
unfiltered, page clamp); a filtered row sending
to its own folder, the root included. No
earlier geometry check broke — the shared hit
test did not change. UNVERIFIED-ON-DEVICE until
a real Quest runs it.

Next: the task destination picker now filters
and pages. The remaining unfiltered paging
pickers sharing the move-folder shape are the
notice-attachment picker (step 62) and the
profile / first-life picture pickers — but
they navigate into folders (a sub-visit: a row
tap opens a folder inside the picker rather
than finishing), so their query-stands/clears
reasoning differs from the no-sub-visit folder
pickers and wants surveying before filtering
them: does the query stand across descending
into a folder (and narrow each folder's
entries), clear on descent, or stand only
within the folder it was typed in — and what
does BACK do to it on the way back up? Still
owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only if
Joe wants it.
