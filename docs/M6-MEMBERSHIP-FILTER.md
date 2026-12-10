# M6 step 209 — filter the membership list by name or mark

Step 208's named follow-on: the friends list learned
FILTER, and its doc named the remaining list — groups
— as the same shape if one runs long. This is that
call: the grid allows up to 70 groups, so the
membership list pages eight deep and finding one
group meant paging by name. This step adds FILTER,
narrowing the list already held; the list already
paged (step 55), so no paging half is owed. It is a
filter, not a directory search, so it is labelled
FILTER where the directory flow on the same view says
SEARCH — no wire, no re-fetch, and the two never
share state.

## What landed

- The FILTER button top-left in the title row,
  mirroring SEARCH's geometry (192×32 px at x 48..240,
  y 16..48; SEARCH holds x 784..976): the footer is
  full (PREV / BACK / NEXT), so the filter lives
  beside the centred title, never over it. FILTER
  draws lit while a query stands — the arms' lit
  shape.
- The pure-Kotlin model (`VrGroupMembershipPanel.kt`):
  `membershipFilter(rows, query)` — a blank query is
  the identity (whole list, by-name order untouched);
  otherwise the query is trimmed and matched
  case-insensitively as a substring of the row's
  display name OR its mark words — "CHAT" only while
  the session log holds a session for the group,
  "ACTIVE" only while it is the wearer's tag, the
  words the row itself draws (" (CHAT)", " (ACTIVE)").
  Each mark is checked alone, the friends-list state
  word's shape: "chat" never matches a group with no
  session, "active" never matches a group that is not
  the tag, and a group wearing both marks matches
  either word. Order preserved.
  `membershipFilterTap` gates the button:
  `OpenKeyboard` with no query standing, `Clear` with
  one — a second tap stands the filter down, the
  arms' toggle, so clearing never means backspacing a
  query away. `membershipFilterApply` is what DONE
  applies: the draft trimmed and capped at 63 (the
  longest entry name); a blank DONE clears the same
  way the second tap does. `membershipFilterStatus`
  names the query and the match count against the
  whole list (`FILTER "door": 3 OF 40`). Paging rides
  the same model: `membershipRowPageCount` /
  `membershipRowPageRows`, nine rows a page — the
  row-shaped twins of the entry paging, because the
  filter matches on the session / tag marks, so it
  pages rows.
- The keyboard field `MEMBERSHIP_FILTER`
  (`LoginFormPixels.kt`): no form rect, opened from
  the membership-list view only, its own draft +
  cursor — the FRIEND_LIST_FILTER wiring, never
  sharing state with the friends-list filter or the
  group-directory SEARCH.
- The activity: the filtered list drives the page
  rows, the page count, the listed count and —
  critically — row dispatch, so the row the wearer
  sees is the group whose detail opens. NEXT pages
  the matches, not the whole list behind the filter.
  Applying or clearing resets to page 0. The query
  clears on membership-list open, on BACK out of the
  list, on panel close and on a fresh login; it stands
  across a detail visit, the returned-to list narrowed
  the same way with its page clamped against the live
  list (a leave landing under a standing query shrinks
  the matches, never strands the page).
- Honest standing indication: the panel state carries
  the query and the counts; the title keeps its exact
  unfiltered strings (`MEMBERSHIP`, `MEMBERSHIP
  (2/3)`), reads matches against total while filtered
  (`MEMBERSHIP (3/40)`, `(0/40)` at zero, the page
  after it when the matches run past one), and an
  empty match reads "NO MATCHES" — never "NO GROUPS
  YET", which stays for a wearer in no group at all.
  A narrowed list never reads as the whole membership.
- No new wire, no trunk change, no SEAM entry owed.

## What is NOT here

- No editing a standing query in place: a second
  FILTER tap clears, then a fresh query is typed. The
  toggle is the arms' idiom; prefill-and-edit is a
  later call if clearing to retype proves annoying on
  device.
- No filter on any remaining list — contents (step
  205), inventory (step 206), mute (step 207), friends
  (step 208) and now membership all filter; the
  filter shape is complete across the long lists.
  (Step 210 took the one this missed: the IM thread
  list filters now, by name or latest line, with
  paging — docs/M6-IM-FILTER.md.)
- The Asset Blacklist, per-account and persisted, only
  if Joe wants it (step-150 doc).

## Verification

Harness section 263 (6 checks, 3461 total; `verify.sh`
one run, exit 0, "M2 verify OK", all six section-263
PASS lines in the output): the filter table (blank/
whitespace identity, name substring, trimmed +
case-insensitive, mark-word matches with "chat"/
"cha" never matching a group with no session and
"active"/"act" never matching a group that is not
the tag, a both-marks group matching either word,
no-match empty, order kept); the tap toggle and DONE
apply (trim, blank-clears, 63 cap, status words); the
FILTER hit-test top-left mirroring SEARCH with the
footer and rows unmoved, with the keyboard field's
zero rect and FILTER label; the filtered title counts
with the unfiltered strings exact, NO MATCHES
distinct from NO GROUPS YET, FILTER lit vs unlit
rendering; filtered paging and row resolution walking
the matches; a filtered row opening its own detail
exactly as unfiltered.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: unlisted — the next genuinely workable M6 piece
is the next run's call. Still owed: first run on a
Quest.
