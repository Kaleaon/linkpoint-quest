# M6 step 215 — filter the landmark list by name

Steps 207–214 filtered every first-nine list; the
landmark picker already paged (step 21, PREV / NEXT
in the footer, nine rows a page) but had no filter,
so a wearer with hundreds of landmarks still paged
to find one. FILTER lands, mirroring the filter
steps. No wire, no re-fetch.

## What landed

- FILTER full width in the gap between the rows
  (ending y 0.586) and NEW LANDMARK (y 0.6641) —
  x 0.0469, y 0.5938, w 0.9062, h 0.0625. The band
  the other lists split in thirds is already NEW
  LANDMARK's full width here (step 77) and PREV /
  NEXT already sit in the footer, so FILTER takes
  the one free strip at the title-row FILTER height
  (the inventory/mute adaptation), clear of the rows
  above and NEW LANDMARK below. FILTER lit while a
  query stands. The rect rides
  `LandmarkPanelLayout` and the picker's own `hitAt`
  gains the Filter arm, like NEW LANDMARK — no
  shared-layout arm, no rect-first workaround.
- The pure-Kotlin model (`VrLandmarks.kt`):
  `landmarkFilter(entries, query)` — blank is the
  identity, order untouched; otherwise trimmed,
  case-insensitive substring of the landmark's name.
  The entry carries no region or description (the
  destination data lives in the asset, which the
  shell never reads), so the name is the only
  haystack, and the item id is never one (a UUID
  query matches nothing). A blank name matches on
  its row label ("UNNAMED LANDMARK"), the text the
  wearer actually sees. `landmarkFilterTap` /
  `landmarkFilterApply` (63 cap) /
  `landmarkFilterStatus` (`FILTER "q": N OF M`),
  `landmarkPageUp/Down` beside the existing
  `landmarkPageCount/Rows` (paging already existed;
  it is now filter-aware), `landmarkTitle`
  ("LANDMARKS (m/t) (p/n)" filtered, step-21 shape
  unfiltered).
- The keyboard field is `LANDMARK_LIST_FILTER` —
  distinct from `LANDMARK` (step 77, landmark
  creation naming); the two never share state. Zero
  form rect, own draft + cursor, label FILTER.
  Prompt "TYPE LANDMARK NAME".
- The activity: filtered list drives page rows,
  page count, listed count and row dispatch (a
  filtered row teleports to its own item id, never
  the same index into the whole list); second
  FILTER tap or blank DONE clears, page resets to 0
  on apply/clear; query clears on open, BACK out of
  the picker, panel close and fresh login. There is
  no detail visit to stand across: a row tap
  teleports and the picker stays open on the same
  filtered list, page clamped, so a narrowed list
  is worked landmark by landmark.
- Title carries matches against total while
  filtered (`LANDMARKS (3/40)`, `(0/40)` at zero);
  an empty match reads "NO MATCHES", never "NO
  LANDMARKS YET" (and "LOADING..." still wins while
  the folder fetches).
- No new wire, no trunk change, no SEAM entry owed.

## What is NOT here

- No editing a standing query in place: a second
  FILTER tap clears, then a fresh query is typed
  (the arms' idiom, as every filter step).
- No filter by region or description: the entry
  does not carry them, and inventing haystacks the
  shell cannot read would lie.
- The Asset Blacklist, per-account and persisted,
  only if Joe wants it (step-150 doc).

## Verification

Harness section 269 (6 checks, 3497 total;
`verify.sh` exit 0, "M2 verify OK"): the filter
table (blank/whitespace identity, trimmed +
case-insensitive name substring, unnamed-label
match, cross-entry query empty, item-id query
empty, no-match empty, order kept); tap toggle and
DONE apply (trim, blank-clears, 63 cap, status
words); FILTER rect in the gap clear of rows, NEW
LANDMARK and the PREV/BACK/NEXT footer with the
picker's own hit test claiming it, keyboard field
zero rect and FILTER label, distinct from LANDMARK;
filtered title counts, NO MATCHES distinct from NO
LANDMARKS YET, FILTER lit vs unlit; filtered
paging and row resolution walking the matches
(twenty landmarks, three pages unfiltered, page
clamp both ends); a filtered row resolving to its
own item id with same-name rows distinct.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: the landmark picker now filters and pages.
(Step 216 landed the teleport-history picker
filter next — docs/M6-TELEPORT-HISTORY-FILTER.md.)
Still owed: first run on a Quest.
