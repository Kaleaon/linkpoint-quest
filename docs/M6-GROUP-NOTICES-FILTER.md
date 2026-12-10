# M6 step 219 — filter the group-notices list by subject, sender or date

Step 218 filtered the teleport-request list; the
group-notices list already paged (nine rows a
page, step 57, up to 255 summaries) but had no
filter, so finding one notice meant paging
through all of it. FILTER lands mirroring steps
217/218, adapted to this panel's real geometry.
No wire, no re-fetch.

## What landed

- The band was NOT free here: COMPOSE held it
  full width (step 61) and PREV / BACK / NEXT
  hold the footer. So the band splits into
  halves — the detail's ACCEPT / DECLINE
  geometry: FILTER left (x 0.0469, w 0.4297),
  COMPOSE right (x 0.5234, w 0.4297), both
  y 0.625, h 0.1016, clear of the rows above
  (ending y 0.586), the footer below
  (y 0.7656), and the status line at y 0.935.
  Neither button is broken; COMPOSE just narrows.
  FILTER lit while a query stands. The rects ride
  `GroupNoticesPanelLayout` and its own `hitAt`
  gains the Filter arm (this list's layout is its
  own, not the shared IM one).
- The pure-Kotlin model
  (`VrGroupNoticesPanel.kt`):
  `groupNoticesFilter(notices, query)` — blank
  is the identity, the grid's order untouched;
  otherwise trimmed, case-insensitive substring
  of the subject OR the sender's name OR the
  displayed UTC date ("2026-12-07" — the row
  shows it, so "2026-12" narrows to a month).
  Each haystack is checked alone, never
  concatenated, so a query cannot match across
  a boundary. There is no read/unread state on
  a notice, so no state word rides the filter;
  the body is never a haystack (it may not have
  landed, and filtering must not depend on a
  fetch). `groupNoticesFilterTap` /
  `groupNoticesFilterApply` (63 cap) /
  `groupNoticesFilterStatus`
  (`FILTER "q": N OF M`), `groupNoticesTitle`
  ("NOTICES (m/t) (p/n)" filtered, the step-57
  shape kept unfiltered; the longest form,
  "NOTICES (255/255) (29/29)", is 25 characters,
  inside the title's 42-character clip at 1024
  wide). Paging reuses `noticesPageCount/Rows`.
- The keyboard field is `GROUP_NOTICES_FILTER`
  — zero form rect, own draft + cursor, label
  FILTER, distinct from `NOTICE_SUBJECT` /
  `NOTICE_BODY` (step 61, the composer). Prompt
  "TYPE SUBJECT, SENDER OR DATE".
- The activity: filtered list drives page rows,
  page count and row dispatch; a second FILTER
  tap clears and a blank DONE clears the same
  way; the page resets to 0 on apply/clear and
  clamps (written back) against the live list;
  the query clears on open, BACK out of the
  list, panel close, fresh login and the group
  leaving, and STANDS across a detail visit and
  a composer visit, so a filtered queue is
  worked notice by notice. Empty match reads
  "NO MATCHES", never "NO NOTICES YET". No new
  wire, no trunk change, so no SEAM entry is
  owed.

## Verification

ProbeHarness section 273 (6 checks, harness
3521 total): filter matching (subject / sender
/ date, blank identity, trimmed
case-insensitive, body never a haystack,
cross-boundary matches nothing, order kept);
tap toggle + DONE apply (trimmed, blank-clears,
63 cap, status words); band halves clear of the
footer with FILTER / COMPOSE / gap / PREV /
BACK / NEXT / row hits, keyboard field zero
rect and FILTER label; filtered title counts,
NO MATCHES distinct from NO NOTICES YET, FILTER
lit vs unlit; filtered paging and row
resolution walking the matches (twenty notices,
three pages unfiltered, page clamp); a filtered
row opening its own notice. The step-61 COMPOSE
geometry check was updated to the halved band.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: the group-notices list now filters and
pages. The group-members list pages already
(nine rows a page, INVITE full width in the
band, PREV / BACK / NEXT footer) but has no
filter — that landed as step 220
(docs/M6-GROUP-MEMBERS-FILTER.md). Still owed:
first run on a Quest; the Asset Blacklist,
per-account and persisted, only if Joe wants
it.
