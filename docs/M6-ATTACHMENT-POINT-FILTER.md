# M6 step 224 — filter the attachment-point picker by its displayed label

Step 223 filtered the group-titles picker; the
attachment-point picker already paged (56 rows —
DEFAULT + the trunk's 55 points — nine a page,
seven pages, step 17) but had no filter, so
finding one point meant paging through all of
it. FILTER lands mirroring step 223, adapted to
this panel's real geometry. No wire, no
re-fetch.

## What landed

- The band was wholly free here: the rows end
  at y 0.586 and PREV / BACK / NEXT hold the
  footer at y 0.7656. So FILTER holds the band
  full width (x 0.0469, w 0.9062, y 0.6641,
  h 0.0859), lit while a query stands, like
  the group-titles step. The rect rides
  `AttachmentPickerLayout` and its own `hitAt`
  gains the Filter arm. Unlike step 222 there
  was no shared-hitAt trap: this layout's hit
  test is the picker's own, shared by no other
  panel or mode, so nothing outside the picker
  changes.
- The pure-Kotlin model
  (`VrAttachmentPointPicker.kt`):
  `attachmentPointFilter(rows, query)` — blank
  is the identity, order untouched; otherwise
  trimmed, case-insensitive substring of
  exactly what the row displays: the label —
  "DEFAULT (LAST POINT)" for point 0, the
  point's name, and the "(HUD)" mark riding
  the label on HUD points, so "(HUD)" narrows
  to the eight HUD points and "default" to the
  DEFAULT row. The point id is never a
  haystack. `attachmentPointFilterTap` /
  `attachmentPointFilterApply` (63 cap) /
  `attachmentPointFilterStatus`
  (`FILTER "q": N OF M`), `attachmentPointTitle`
  ("POINT FOR <item> (m/t) (p/n)" filtered —
  matches against the listed list, page after
  it; the step-17 shape kept unfiltered; the
  counts' longest form, "(56/56) (7/7)", is 13
  characters after the item name, inside the
  title's 42-character clip at 1024 wide for
  any item name that fit before). The paging
  helpers gained list forms
  (`attachmentPointPageCount(rows)` /
  `attachmentPointPageRows(rows, page)`) so the
  matches page the same way; the old forms
  delegate.
- The keyboard field is
  `ATTACHMENT_POINT_FILTER` — zero form rect,
  own draft + cursor, label FILTER. Prompt
  "TYPE POINT OR (HUD)".
- The activity: filtered list drives page
  rows, page count, matched count and row
  dispatch (picking a point resolves against
  the filtered page, still wears at the picked
  point id); a second FILTER tap clears and a
  blank DONE clears the same way; the page
  resets to 0 on apply/clear and clamps
  (written back) against the live list; the
  query clears on open, BACK out of the
  picker, the wear (both close through
  `closePointPicker`), panel close and fresh
  login (both blocks), and STANDS across a
  refused wear — the picker has no sub-visit,
  a row tap wears and closes, and a send with
  nowhere to go leaves it open on the narrowed
  list. Empty match reads "NO MATCHES"; the
  fixed 56-row list never empties unfiltered,
  so there was no prior empty text to keep
  ("NO POINTS" is the unreachable guard). No
  new wire, no trunk change, so no SEAM entry
  is owed.

## Verification

ProbeHarness section 278 (6 checks, harness
3551 total): filter matching (label /
"DEFAULT (LAST POINT)" / "(HUD)" narrowing to
the eight HUD points, blank identity, trimmed
case-insensitive, point id never a haystack,
order kept); tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); full-width
band clear of the rows and the footer with
FILTER hits across it and the gap above it no
hit, keyboard field zero rect and FILTER label;
filtered title counts, NO MATCHES distinct from
NO POINTS, FILTER lit vs unlit; filtered paging
and row resolution walking the matches
(fourteen "left" points, two pages filtered,
seven unfiltered, page clamp); a filtered row
wearing at its own point. No earlier geometry
check broke. UNVERIFIED-ON-DEVICE until a real
Quest runs it.

Next: step 225 landed the give-recipient
filter this paragraph named
(docs/M6-GIVE-RECIPIENT-FILTER.md) — FILTER in
the free band narrowing by the displayed
recipient label, in the picker's own
GiveRecipientPanelLayout wrapper so the shared
MoveFolderPanelLayout hit test the move/copy
pickers use stayed untouched. The remaining
unfiltered paging pickers all share the
move-folder shape; the move-folder picker
(step 40) is next, with FILTER gated to the
move mode so the other modes sharing its
renderer keep their exact pixels and hits.
Still owed: first run on a Quest; the Asset
Blacklist, per-account and persisted, only
if Joe wants it.
