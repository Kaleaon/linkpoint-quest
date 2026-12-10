# M6 step 206 — filter the inventory view by name or type

Step 205's named follow-on: the contents list learned
FILTER, and inventory folders run just as long — worse,
the inventory view showed only a folder's first nine
entries at all, with no paging, so entry ten onward was
unreachable however the wearer tapped. This step adds
both halves of the same shape: FILTER, narrowing the
folder already loaded, and PREV/NEXT paging over the
(filtered) entries. It is a filter, not a directory
search, so it is labelled FILTER where the directory
views say SEARCH — no wire, no re-fetch.

## What landed

- The FILTER button in the inventory view's title row,
  top-left, the contents view's FILTER geometry; PREV /
  NEXT hold the title row's right (NEXT on the contents
  view's REFRESH rect, PREV left of it at the same
  size) because the bottom corners the contents view
  pages from hold MUTED / DELETE here, and the arm band
  is full. FILTER draws lit while a query stands — the
  arms' lit shape — and PREV / NEXT dim past their end.
- The pure-Kotlin model (`VrInventoryPanel.kt`):
  `inventoryFilter(entries, query)` — a blank query is
  the identity (whole folder, subfolders-first-then-
  items order untouched); otherwise the query is
  trimmed and matched case-insensitively as a substring
  of the entry's name OR its type label. An item
  matches its asset-type label ("script" finds every
  Script whatever it is called); a folder matches its
  name or "Folder" — the trunk's asset-type-8 label,
  the same word its blank name falls back to — so
  "folder" finds every subfolder. Order preserved.
  `inventoryFilterTap` gates the button: `OpenKeyboard`
  with no query standing, `Clear` with one — a second
  tap stands the filter down, the arms' toggle, so
  clearing never means backspacing a query away.
  `inventoryFilterApply` is what DONE applies: the
  draft trimmed and capped at 63 (the longest entry
  name); a blank DONE clears the same way the second
  tap does. `inventoryFilterStatus` names the query
  and the match count against the whole folder
  (`FILTER "door": 3 OF 40`). Paging rides the same
  model: `inventoryPageCount` / `inventoryPageRows` /
  `inventoryPageUp` / `inventoryPageDown`, nine rows a
  page, the contents list's shape.
- The keyboard field `INVENTORY_FILTER`
  (`LoginFormPixels.kt`): no form rect, opened from
  the inventory view only, its own draft + cursor —
  the TASK_CONTENTS_FILTER wiring, never sharing state
  with the contents filter or a directory search.
- The activity: the filtered list drives the page
  rows, the page count, the listed count and —
  critically — row dispatch, so the row the wearer
  sees is the row a tap opens, wears or arms;
  DELETE / MOVE / COPY / GIVE / RENAME picks resolve
  against the filtered page, their sends re-resolving
  by id as before. NEXT pages the matches, not the
  whole folder behind the filter. Applying or
  clearing resets to page 0. The query clears on
  inventory open, on folder navigation (a query typed
  in one folder never silently narrows another), on
  close and on a fresh login; it stands across a fetch
  landing, the filled-in folder narrowed the same way.
  Arms and picks stand across a filter change.
- Honest standing indication: the panel state carries
  the query, the counts and the page; the title reads
  the folder name with its count and page
  (`OBJECTS (40) (2/5)`), matches against total while
  filtered (`OBJECTS (3/40)`, `(0/40)` at zero), and
  an empty match reads "NO MATCHES" — never "EMPTY
  FOLDER", which stays for a folder that loaded with
  nothing. A narrowed list never reads as the folder's
  whole contents.
- No new wire, no trunk change, no SEAM entry owed.

## What is NOT here

- No editing a standing query in place: a second
  FILTER tap clears, then a fresh query is typed.
  The toggle is the arms' idiom; prefill-and-edit is
  a later call if clearing to retype proves annoying
  on device.
- No filter on other lists (friends, groups) — this
  step is the inventory view only, after the contents
  list in step 205. The mute list took the same shape
  in step 207 (docs/M6-MUTE-FILTER.md); the same would
  fit the rest if one runs long in practice.
- The Asset Blacklist, per-account and persisted,
  only if Joe wants it (step-150 doc).

## Verification

Harness section 260 (6 checks, 3443 total; `verify.sh`
three attempts under heavy VM load: first failed
exactly one unrelated timing check — "connect auto
re-enters on a region crossing" — with all six
section-260 PASS lines in the output, second was cut
by a runtime restart during the harness compile, third
exit 0, "M2 verify OK", all six section-260 PASS lines
in the output): the filter table (blank/whitespace
identity, name substring, trimmed + case-insensitive,
type-label match, folder name and "folder" matches,
no-match empty, order kept); the tap toggle and DONE
apply (trim, blank-clears, 63 cap, status words); the
title-row hit-test clear of the rows and band, with
the keyboard field's zero rect and FILTER label; the
filtered title counts, NO MATCHES distinct from EMPTY
FOLDER, FILTER lit vs unlit rendering; filtered
paging and row resolution walking the matches; the
DELETE arm marking and confirming on a filtered row
exactly as unfiltered.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: the mute list took the same shape in step 207
(docs/M6-MUTE-FILTER.md). Still owed: first run on a
Quest.
