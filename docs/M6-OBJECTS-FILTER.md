# M6 step 221 — filter the objects list by kind, hover text, distance or hidden

Step 220 filtered the group-members list; the
objects list already paged (nine rows a page,
step 141, up to 300 rows) but had no filter, so
finding one object meant paging through all of
it. (The Area Search, step 143, is the name /
owner / description search over the properties
store; this is the quick narrow over what the
row already shows.) FILTER lands mirroring step
220, adapted to this panel's real geometry. No
wire, no re-fetch.

## What landed

- The band was NOT free here: the counts header
  held it full width (step 141), SEARCH holds
  the title row's right (step 143) and PREV /
  BACK / NEXT hold the footer. So the band
  splits at its own height: FILTER the left
  third (x 0.0469, w 0.2812 — the friend list's
  FILTER width), the counts header narrowed
  into the right two-thirds (x 0.3438,
  w 0.6093, clipped to that width so it never
  draws over the button), both y 0.6641,
  h 0.0859, clear of the rows above, the footer
  below (y 0.7656), and the status line at
  y 0.935. Neither is broken; the header is
  long text and keeps the wider share. The
  Area Search results' query line keeps the
  shared `headerBand` full width — only the
  objects list's own counts line narrows, into
  its own `countsBand`. FILTER lit while a
  query stands. The rects ride
  `ObjectsPanelLayout` and its own `hitAt`
  gains the Filter arm.
- The pure-Kotlin model (`VrObjects.kt`):
  `objectsFilter(rows, query)` — blank is the
  identity, nearest-first order untouched;
  otherwise trimmed, case-insensitive substring
  of the kind ("Mesh", "Sculpt", "Prim",
  "Object (pcode N)") OR the hover text OR the
  distance the row shows ("12 m") OR the
  "(HIDDEN)" mark a derendered row carries
  (step 150). Each haystack is checked alone,
  never concatenated, so a query cannot match
  across a boundary. The kind words are safe:
  no one of "Mesh" / "Sculpt" / "Prim" /
  "Object" is a substring of another, so
  "prim" never matches a mesh. The local id
  the row shows and the full id behind it are
  ids, never haystacks; the object's name,
  owner and description are not row text (they
  live in the inspector / Area Search), so none
  is a haystack either.
  `objectsFilterTap` / `objectsFilterApply`
  (63 cap) / `objectsFilterStatus`
  (`FILTER "q": N OF M`), `objectsTitle`
  ("OBJECTS (m/t) (p/n)" filtered — matches
  against the listed list, page after it when
  there is more than one; the step-141 shape
  kept unfiltered; the longest form, "OBJECTS
  (300/300) (34/34)", is 25 characters, inside
  the title's 42-character clip at 1024 wide).
  Paging reuses `objectsPageCount/Rows`.
- The keyboard field is `OBJECTS_FILTER` —
  zero form rect, own draft + cursor, label
  FILTER, distinct from the `AREA_SEARCH_*`
  fields (step 143, the search form). Prompt
  "TYPE KIND, HOVER TEXT, DISTANCE OR HIDDEN".
- The activity: filtered list drives page rows,
  page count and row dispatch; a second FILTER
  tap clears and a blank DONE clears the same
  way; the page resets to 0 on apply/clear and
  clamps (written back) against the live list;
  the query clears on open, BACK out of the
  list, panel close and fresh login, and
  STANDS across an inspector visit and an Area
  Search visit, so a filtered list is worked
  object by object. Empty match reads "NO
  MATCHES", never "NO OBJECTS YET". No new
  wire, no trunk change, so no SEAM entry is
  owed.

## Verification

ProbeHarness section 275 (6 checks, harness
3533 total): filter matching (kind / hover
text / shown distance / HIDDEN mark, blank
identity, trimmed case-insensitive, kind words
each matching only their own rows, ids never
haystacks, cross-boundary matches nothing,
order kept); tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); band
thirds clear of the footer with FILTER /
counts-gap / SEARCH / PREV / BACK / NEXT / row
hits, the shared headerBand still full width,
keyboard field zero rect and FILTER label;
filtered title counts, NO MATCHES distinct
from NO OBJECTS YET, FILTER lit vs unlit;
filtered paging and row resolution walking the
matches (twenty objects, three pages
unfiltered, page clamp); a filtered row
opening its own object. No earlier geometry
check broke. UNVERIFIED-ON-DEVICE until a real
Quest runs it.

Next: the objects list now filters and pages.
The group-roles list pages already (nine rows
a page, CREATE full width in the band
y 0.6641, PREV/BACK/NEXT footer — verified)
but has no filter — the next genuinely
workable M6 piece. Still owed: first run on a
Quest; the Asset Blacklist, per-account and
persisted, only if Joe wants it.
