# M6 step 216 — filter the teleport-history picker by region/coordinate label

Step 215 filtered the landmark picker; the
teleport-history picker already paged (step 60,
PREV / NEXT in the footer, nine rows a page, cap
20) but had no filter, so a wearer at the cap
still paged to find one arrival. FILTER lands,
mirroring step 215. No wire, no re-fetch.

## What landed

- FILTER full width in the gap between the rows
  (the thread area ends y 0.586) and the footer
  (y 0.7656) — x 0.0469, y 0.5938, w 0.9062,
  h 0.0625, the landmark picker's rect. PREV /
  BACK / NEXT / SAVE already hold the footer, so
  FILTER takes the free strip at the title-row
  FILTER height, clear of the rows above, the
  footer below, and the status line at y 0.935.
  FILTER lit while a query stands. The rect rides
  `TeleportHistoryPanelLayout` and the picker's
  own `hitAt` gains the Filter arm, like SAVE —
  no shared-layout arm.
- The pure-Kotlin model (`VrTeleportHistory.kt`):
  `teleportHistoryFilter(entries, query)` — blank
  is the identity, newest-first order untouched;
  otherwise trimmed, case-insensitive substring
  of the row label — region and coordinates
  exactly as the wearer sees them ("Ahern - 128,
  128, 30"), so a region name narrows and a
  coordinate fragment narrows too. The arrival
  time is never a haystack: the row does not show
  it, and a date or epoch query matches nothing.
  `teleportHistoryFilterTap` /
  `teleportHistoryFilterApply` (63 cap) /
  `teleportHistoryFilterStatus`
  (`FILTER "q": N OF M`),
  `teleportHistoryPageUp/Down` beside the
  existing `teleportHistoryPageCount/Rows`
  (paging already existed; it is now
  filter-aware), `teleportHistoryTitle`
  ("TELEPORT HISTORY (m/t) (p/n)" filtered,
  step-60 shape unfiltered; the longest form,
  "(20/20) (3/3)", is 30 characters, inside the
  title's 42-character clip at 1024 wide).
- The keyboard field is `TELEPORT_HISTORY_FILTER`
  — zero form rect, own draft + cursor, label
  FILTER. Prompt "TYPE REGION NAME".
- The activity: filtered list drives page rows,
  page count, listed count and row dispatch (a
  filtered row refills its own destination, never
  the same index into the whole history); second
  FILTER tap or blank DONE clears, page resets
  to 0 on apply/clear; query clears on open,
  BACK out of the picker, row tap (which closes
  the picker), panel close and fresh login.
- SAVE still exports the whole history while a
  filter stands, and its dim guard now reads the
  whole-log `totalCount`, never the page slice —
  an empty match page must not dim it (the
  step-213 discipline).
- Title carries matches against total while
  filtered (`TELEPORT HISTORY (3/20)`, `(0/20)`
  at zero); an empty match reads "NO MATCHES",
  never "NO TELEPORTS YET".
- No new wire, no trunk change, no SEAM entry
  owed.

## What is NOT here

- No editing a standing query in place: a second
  FILTER tap clears, then a fresh query is typed
  (the arms' idiom, as every filter step).
- No filter by arrival date: the row does not
  show the time, and matching on a haystack the
  wearer cannot see would lie.
- The Asset Blacklist, per-account and persisted,
  only if Joe wants it (step-150 doc).

## Verification

Harness section 270 (6 checks, 3503 total;
`verify.sh` exit 0 on the first run, "M2 verify
OK", no flake): the filter table
(blank/whitespace identity, trimmed +
case-insensitive region and coordinate substring
on the label, date and epoch queries empty,
no-match empty, order kept); tap toggle and DONE
apply (trim, blank-clears, 63 cap, status
words); FILTER rect in the gap clear of rows and
the PREV/BACK/NEXT/SAVE footer with the picker's
own hit test claiming it, keyboard field zero
rect and FILTER label; filtered title counts, NO
MATCHES distinct from NO TELEPORTS YET with SAVE
staying lit on the whole-log count, FILTER lit
vs unlit; filtered paging and row resolution
walking the matches (twenty arrivals, three
pages unfiltered, page clamp both ends); a
filtered row refilling its own destination with
same-region rows distinct.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: the teleport-history picker now filters
and pages. (Step 217 landed the teleport-lure
list filter next — docs/M6-TELEPORT-LURE-FILTER.md.)
Still owed: first run on a Quest.
