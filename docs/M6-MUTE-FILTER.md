# M6 step 207 — filter the mute list by name or kind

Step 206's named follow-on: the inventory view learned
FILTER, and its doc named the other lists — friends,
groups, mute list — as the same shape if one runs long.
The mute list was the worst of them: it showed only its
first nine rows at all, with no paging, so entry ten
onward could not be read or unmuted from VR however the
wearer tapped. This step adds both halves of the same
shape: FILTER, narrowing the set already held, and
PREV/NEXT paging over the (filtered) rows. It is a
filter, not a directory search, so it is labelled FILTER
where the directory views say SEARCH — no wire, no
re-fetch.

## What landed

- The FILTER button in the mute list's title row,
  top-left, the inventory view's FILTER geometry; PREV /
  NEXT hold the bottom row either side of BACK, the
  contents view's paging geometry — the bottom corners
  are free here (BACK sits centred, nothing else shares
  its row), so the title keeps the row's centre for its
  count and page. FILTER draws lit while a query stands
  — the arms' lit shape — and PREV / NEXT dim past
  their end.
- The pure-Kotlin model (`VrMuteListPanel.kt`):
  `muteListFilter(rows, query)` — a blank query is the
  identity (whole list, by-name order untouched);
  otherwise the query is trimmed and matched
  case-insensitively as a substring of the row's display
  name OR its kind label. `muteKindLabel` names the
  three kinds — OBJECT / RESIDENT / GROUP, the detail's
  TYPE words — so "resident" finds every muted resident
  whatever they are called, and a nameless row matches
  its fallback name too, the text the wearer actually
  sees. Order preserved. `muteListFilterTap` gates the
  button: `OpenKeyboard` with no query standing,
  `Clear` with one — a second tap stands the filter
  down, the arms' toggle, so clearing never means
  backspacing a query away. `muteListFilterApply` is
  what DONE applies: the draft trimmed and capped at 63
  (the longest entry name); a blank DONE clears the
  same way the second tap does. `muteListFilterStatus`
  names the query and the match count against the whole
  list (`FILTER "door": 3 OF 40`). Paging rides the same
  model: `muteListPageCount` / `muteListPageRows` /
  `muteListPageUp` / `muteListPageDown`, nine rows a
  page, the inventory list's shape.
- The keyboard field `MUTE_LIST_FILTER`
  (`LoginFormPixels.kt`): no form rect, opened from the
  mute-list view only, its own draft + cursor — the
  INVENTORY_FILTER wiring, never sharing state with the
  inventory filter or a directory search.
- The activity: the filtered list drives the page rows,
  the page count, the listed count and — critically —
  row dispatch, so the row the wearer sees is the row
  whose detail opens; the detail lookup itself stays on
  the whole set, so an open detail never falls back
  just because its row filtered out. NEXT pages the
  matches, not the whole list behind the filter.
  Applying or clearing resets to page 0. The query
  clears on mute-list open, on BACK out of the list, on
  panel close and on a fresh login; it stands across a
  detail visit and an unmute, the returned-to list
  narrowed the same way with its page clamped against
  the live set.
- Honest standing indication: the panel state carries
  the query, the counts and the page; the title reads
  the count and page (`MUTED (40) (2/5)`), matches
  against total while filtered (`MUTED (3/40)`,
  `(0/40)` at zero), and an empty match reads
  "NO MATCHES" — never "NOTHING MUTED", which stays for
  a set with nothing in it. A narrowed list never reads
  as the whole mute set.
- No new wire, no trunk change, no SEAM entry owed.

## What is NOT here

- No editing a standing query in place: a second
  FILTER tap clears, then a fresh query is typed. The
  toggle is the arms' idiom; prefill-and-edit is a
  later call if clearing to retype proves annoying on
  device.
- No filter on the remaining lists (friends, groups) —
  this step is the mute list only, after the contents
  list in step 205 and the inventory view in step 206.
  The same shape would fit either if one runs long in
  practice; the friends list already pages nowhere
  either, but its SEARCH flow is a directory search,
  not a local filter, so it is its own call. (Step
  208 took that call: the friends list filters and
  pages now, SEARCH staying the directory search —
  docs/M6-FRIENDS-FILTER.md.)
- The Asset Blacklist, per-account and persisted, only
  if Joe wants it (step-150 doc).

## Verification

Harness section 261 (6 checks, 3449 total; `verify.sh`
one run, exit 0, "M2 verify OK", all six section-261
PASS lines in the output): the filter table (blank/
whitespace identity, name substring, trimmed +
case-insensitive, kind-label matches for all three
kinds, fallback-name match, no-match empty, order
kept); the tap toggle and DONE apply (trim,
blank-clears, 63 cap, status words); the FILTER /
PREV / NEXT hit-test clear of the rows and BACK, with
the keyboard field's zero rect and FILTER label; the
filtered title counts, NO MATCHES distinct from
NOTHING MUTED, FILTER lit vs unlit rendering; filtered
paging and row resolution walking the matches; a
filtered row opening its own detail exactly as
unfiltered.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: unlisted — the next genuinely workable M6 piece
is the next run's call. Still owed: first run on a
Quest.
