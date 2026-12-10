# M6 step 208 — filter the friends list by name or state

Step 207's named follow-on: the mute list learned
FILTER, and its doc named the remaining lists —
friends, groups — as the same shape if one runs long,
with the friends list's SEARCH called out as a
directory search, not a local filter, so its own call.
This is that call: the friends list showed only its
first nine rows at all, with no paging, so friend ten
onward could not be IMed, removed or rights-edited
from VR however the wearer tapped. This step adds both
halves of the same shape: FILTER, narrowing the list
already held, and PREV/NEXT paging over the (filtered)
rows. It is a filter, not a directory search, so it is
labelled FILTER where the directory flow on the same
view says SEARCH — no wire, no re-fetch, and the two
never share state.

## What landed

- The FILTER / PREV / NEXT buttons in the free band
  between the rows (ending y 0.586) and the footer
  (y 0.7656), in thirds — the group-members view's
  profile / roles / eject geometry (y 0.625, h
  0.1016, x 0.0469 / 0.3594 / 0.6719, w 0.2812). The
  title row is occupied (ADD left, SEARCH right) and
  the footer is full (REMOVE / BACK / RIGHTS), so the
  filter and the paging ride the band, and the title
  keeps its centre for its count and page. FILTER
  draws lit while a query stands — the arms' lit
  shape — and PREV / NEXT dim past their end.
- The pure-Kotlin model (`VrFriendListPanel.kt`):
  `friendListFilter(rows, query)` — a blank query is
  the identity (whole list, online-first by-name order
  untouched); otherwise the query is trimmed and
  matched case-insensitively as a substring of the
  row's name OR its state word. `friendStateLabel`
  names the two states — ONLINE / OFFLINE, the row's
  own "(online)" / "(offline)" words — so "online"
  finds every online friend whatever they are called,
  and an unresolved row matches its "Resident"
  fallback too, the text the wearer actually sees.
  The state word is the row's OWN word, checked
  alone: "online" is not a substring of "offline", so
  the query "online" (or "onl") never matches an
  offline row, and "off" never matches an online one —
  a needle both words share ("line") matches both, as
  it should, being in both. Order preserved.
  `friendListFilterTap` gates the button:
  `OpenKeyboard` with no query standing, `Clear` with
  one — a second tap stands the filter down, the
  arms' toggle, so clearing never means backspacing a
  query away. `friendListFilterApply` is what DONE
  applies: the draft trimmed and capped at 63 (the
  longest entry name); a blank DONE clears the same
  way the second tap does. `friendListFilterStatus`
  names the query and the match count against the
  whole list (`FILTER "door": 3 OF 40`). Paging rides
  the same model: `friendListPageCount` /
  `friendListPageRows` / `friendListPageUp` /
  `friendListPageDown`, nine rows a page, the mute
  list's shape.
- The keyboard field `FRIEND_LIST_FILTER`
  (`LoginFormPixels.kt`): no form rect, opened from
  the friends-list view only, its own draft + cursor —
  the MUTE_LIST_FILTER wiring, never sharing state
  with the mute-list filter or the people-directory
  SEARCH.
- The activity: the filtered list drives the page
  rows, the page count, the listed count and —
  critically — row dispatch, so the row the wearer
  sees is the friend whose IM thread opens, whose
  removal arms/confirms, or whose rights editor opens.
  NEXT pages the matches, not the whole list behind
  the filter. Applying or clearing resets to page 0.
  The remove/rights arms stand across a filter change
  — they name a friend by id, never a row index. The
  query clears on friends-list open, on BACK out of
  the list, on a row opening a thread (the list closes
  with it), on panel close and on a fresh login; it
  stands across a rights-editor visit and a removal,
  the returned-to list narrowed the same way with its
  page clamped against the live list.
- Honest standing indication: the panel state carries
  the query, the counts and the page; the title reads
  the count and page (`FRIENDS (40) (2/5)`), matches
  against total while filtered (`FRIENDS (3/40)`,
  `(0/40)` at zero), and an empty match reads
  "NO MATCHES" — never "NO FRIENDS YET", which stays
  for a list with nobody in it. A narrowed list never
  reads as the whole friends list.
- No new wire, no trunk change, no SEAM entry owed.

## What is NOT here

- No editing a standing query in place: a second
  FILTER tap clears, then a fresh query is typed. The
  toggle is the arms' idiom; prefill-and-edit is a
  later call if clearing to retype proves annoying on
  device.
- No filter on the remaining list (groups) — this
  step is the friends list only, after the contents
  list in step 205, the inventory view in step 206
  and the mute list in step 207. The same shape would
  fit the group lists if one runs long in practice.
  (Step 209 took that call: the membership list
  filters now, SEARCH staying the directory search —
  docs/M6-MEMBERSHIP-FILTER.md.)
- The Asset Blacklist, per-account and persisted, only
  if Joe wants it (step-150 doc).

## Verification

Harness section 262 (6 checks, 3455 total; `verify.sh`
one run, exit 0, "M2 verify OK", all six section-262
PASS lines in the output): the filter table (blank/
whitespace identity, name substring, trimmed +
case-insensitive, state-word matches with "online"/
"onl" never matching an offline row and "off" never
matching an online one, "line" matching both,
fallback-name match, no-match empty, order kept); the
tap toggle and DONE apply (trim, blank-clears, 63 cap,
status words); the FILTER / PREV / NEXT hit-test in
the band thirds clear of the rows, title buttons and
footer, with the keyboard field's zero rect and FILTER
label; the filtered title counts, NO MATCHES distinct
from NO FRIENDS YET, FILTER lit vs unlit rendering;
filtered paging and row resolution walking the
matches; a filtered row arming its own removal exactly
as unfiltered. Two older pins moved with the band: the
gap centre (0.5, 0.65) is PREV now, not a miss — the
pin was fixed, not the behaviour.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: unlisted — the next genuinely workable M6 piece
is the next run's call. Still owed: first run on a
Quest.
