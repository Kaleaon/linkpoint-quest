# M6 step 205 — filter a contents list by name or type

A prim can hold far more than the contents view's nine
rows a page, and until now paging was the only way to
find an item in it — COPY/MOVE/DELETE/REFRESH (steps
199-204) all act on a row the wearer first has to
reach. This step adds the search: FILTER, narrowing
the list the grid already sent. It is a filter, not a
directory search, so it is labelled FILTER where the
directory views say SEARCH — no wire, no re-request.

## What landed

- The FILTER button in the contents view's title row,
  top-left, the inspector's CONTENTS geometry
  mirrored; REFRESH (step 204) holds the right. It
  draws lit while a query stands — the arms' lit
  shape — so the wearer sees the list is narrowed
  before paging it.
- The pure-Kotlin model (`VrTaskInventory.kt`):
  `taskContentsFilter(items, query)` — a blank query
  is the identity (whole list, parser's order
  untouched); otherwise the query is trimmed and
  matched case-insensitively as a substring of the
  item's name OR its type label ("script" finds every
  LSL Script whatever it is called), order preserved.
  `taskContentsFilterTap` gates the button:
  `OpenKeyboard` with no query standing, `Clear`
  with one — a second tap stands the filter down,
  the COPY/MOVE/DELETE arms' toggle, so clearing
  never means backspacing a query away.
  `taskContentsFilterApply` is what DONE applies:
  the draft trimmed and capped at 63 (the longest
  item name); a blank DONE clears the same way the
  second tap does. `taskContentsFilterStatus` names
  the query and the match count against the whole
  list (`FILTER "door": 2 OF 40`).
- The keyboard field `TASK_CONTENTS_FILTER`
  (`LoginFormPixels.kt`): no form rect, opened from
  the contents view only, its own draft + cursor —
  the GROUP_SEARCH_NAME / PEOPLE_SEARCH_NAME wiring,
  never sharing state with a directory search.
- The activity: the filtered list drives the page
  rows, the page count, the listed count and —
  critically — row dispatch, so the row the wearer
  sees is the row a tap opens or arms; NEXT pages
  the matches, not the whole list behind the filter.
  Applying or clearing resets to page 0. The query
  clears on contents open, on close and on a fresh
  login — it never carries across objects or
  accounts — and stands across a REFRESH, the new
  list narrowed the same way. Arms and picks stand
  across a filter change; their sends re-resolve by
  item id, so a pick filtered out of sight still
  refuses honestly if it left the object.
- Honest standing indication: the panel state
  carries the query and the whole-list count; the
  title reads matches against total while filtered
  (`CONTENTS (3/40)`, `(0/40)` at zero), and an
  empty match reads "NO MATCHES" — never "NO
  CONTENTS", which stays for a reply that landed
  empty. A narrowed list never reads as the object's
  whole contents.
- No new wire, no trunk change, no SEAM entry owed.

## What is NOT here

- No editing a standing query in place: a second
  FILTER tap clears, then a fresh query is typed.
  The toggle is the arms' idiom; prefill-and-edit is
  a later call if clearing to retype proves annoying
  on device.
- No filter on other lists (friends, groups, mute
  list) — this step is the contents list only. (The
  inventory view got the same shape in step 206 —
  docs/M6-INVENTORY-FILTER.md.)
- The Asset Blacklist, per-account and persisted,
  only if Joe wants it (step-150 doc).

## Verification

Harness section 259 (6 checks, 3437 total;
`verify.sh` one run, exit 0, "M2 verify OK", all six
section-259 PASS lines in the output): the filter
table (blank/whitespace identity, name substring,
trimmed + case-insensitive, type-label match,
no-match empty, order kept); the tap toggle and
DONE apply (trim, blank-clears, 63 cap, status
words); the title-row hit-test clear of REFRESH and
the rows, with the keyboard field's zero rect and
FILTER label; the filtered title counts, NO MATCHES
distinct from NO CONTENTS, FILTER lit vs unlit
rendering; filtered paging and row resolution
walking the matches; the COPY/MOVE/DELETE gates
acting on a filtered row exactly as unfiltered.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: step 206 landed the same shape on the inventory
view (docs/M6-INVENTORY-FILTER.md); after that,
unlisted — the next genuinely workable M6 piece is
the next run's call. Still owed: first run on a
Quest.
