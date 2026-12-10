# M6 step 223 — filter the group-titles picker by its displayed text

Step 222 filtered the group-roles list; the
group-titles picker already paged (nine rows a
page, step 134) but had no filter, so finding
one title meant paging through all of it.
FILTER lands mirroring step 222, adapted to
this panel's real geometry. No wire, no
re-fetch.

## What landed

- The band was wholly free here: the rows end
  at y 0.586 and PREV / BACK / NEXT hold the
  footer at y 0.7656. So FILTER holds the band
  full width (x 0.0469, w 0.9062, y 0.6641,
  h 0.0859), lit while a query stands, like
  the landmark and teleport-history steps. The
  rect rides `GroupTitlePanelLayout` and its
  own `hitAt` gains the Filter arm. Unlike
  step 222 there was no shared-hitAt trap:
  this layout's hit test is the picker's own,
  shared by no other panel or mode, so nothing
  outside the picker changes.
- The pure-Kotlin model (`VrGroupTitles.kt`):
  `groupTitlesFilter(rows, query)` — blank is
  the identity, order untouched; otherwise
  trimmed, case-insensitive substring of
  exactly what the row displays: the shown
  title text — the title itself, or
  "(NO TITLE)" for a blank one, the words the
  row prints in its place — OR the shown mark
  "(TITLE)", present only on the title
  currently shown. Each haystack is checked
  alone, never concatenated (the row line as a
  whole is not a haystack), so a query cannot
  match across the boundary between the title
  text and the mark; "(TITLE)" narrows to the
  shown row alone (it is not a substring of
  "(NO TITLE)"), "(NO TITLE)" to the blank
  choices, and a bare "title" matches both.
  The role id is never a haystack.
  `groupTitlesFilterTap` /
  `groupTitlesFilterApply` (63 cap) /
  `groupTitlesFilterStatus`
  (`FILTER "q": N OF M`), `groupTitlesTitle`
  ("TITLES FOR <group> (m/t) (p/n)" filtered —
  matches against the listed list, page after
  it; the step-134 shape kept unfiltered; the
  counts' longest realistic form,
  "(255/255) (29/29)", is 18 characters after
  the group name, inside the title's
  42-character clip at 1024 wide for any group
  name that fit before).
- The keyboard field is `GROUP_TITLES_FILTER`
  — zero form rect, own draft + cursor, label
  FILTER, distinct from `ROLE_TITLE` (step 75,
  the role's title edit). Prompt "TYPE TITLE
  OR (TITLE)".
- The activity: filtered list drives page
  rows, page count, matched count and row
  dispatch (picking a title resolves against
  the filtered page, still set by role id); a
  second FILTER tap clears and a blank DONE
  clears the same way; the page resets to 0
  on apply/clear and clamps (written back)
  against the live list; the query clears on
  open, BACK out of the picker, panel close,
  fresh login (both blocks), group-gone and
  group-leave fallbacks, and STANDS across
  setting a title — the picker has no
  sub-visit, a row tap sets and stays — so a
  filtered picker is worked title by title.
  Empty match reads "NO MATCHES", never "NO
  TITLES YET", and "LOADING..." is unchanged
  while no list has arrived. No new wire, no
  trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 277 (6 checks, harness
3545 total): filter matching (title text /
"(NO TITLE)" / shown mark, blank identity,
trimmed case-insensitive, "(TITLE)" matching
the shown row alone and not "(NO TITLE)",
role id never a haystack, cross-boundary
matches nothing, order kept); tap toggle +
DONE apply (trimmed, blank-clears, 63 cap,
status words); full-width band clear of the
rows and the footer with FILTER hits across
it and the gap above it no hit, keyboard
field zero rect and FILTER label; filtered
title counts, NO MATCHES distinct from NO
TITLES YET and from LOADING..., FILTER lit
vs unlit; filtered paging and row resolution
walking the matches (twenty titles, three
pages unfiltered, page clamp); a filtered
row setting its own title. The earlier
step-134 picker geometry check was updated to
the seated FILTER. UNVERIFIED-ON-DEVICE until
a real Quest runs it.

Next: the group-titles picker now filters and
pages. The attachment-point picker (step 17,
VrAttachmentPointPicker) pages already — 56
rows (DEFAULT + 55 points), seven pages,
PREV / BACK / NEXT footer, the band y 0.6641
wholly free — but has no filter, so a
full-width FILTER fits the free band like
this step, narrowing by the displayed point
label (the "(HUD)" mark rides the label):
the next genuinely workable M6 piece. Still
owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only
if Joe wants it.
