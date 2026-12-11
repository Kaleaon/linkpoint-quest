# M6 step 238 — filter the notecard reader by its displayed wrapped lines

Landed Dec 10, 2026. Remote:
7a5568468da6fcc77b0a1ea78e9b679149bb098f.

## Why this step

All four directory searches filter now (place 234,
event 235, group 236, people 237); the notecard reader
(step 176) was the next paging panel without one: a
long card pages nine wrapped lines at a time, and
finding a line meant paging through all of it.
Surveyed the reader's geometry on its own terms: lines
y 48..300 (nine rows at 28 px pitch in the thread
area), footer PREV / BACK / NEXT y 392..436, status
y 478 — so the band at y 340..384 is genuinely free
while the reader shows. No wire, no re-fetch of the
card.

## What landed

- Geometry: FILTER full width (x 0.0469, y 0.6641,
  w 0.9062, h 0.0859) in the free band between the
  lines (ending y 300) and the footer (y 392). FILTER
  draws lit while a query stands. The panel already
  had a status line; it carries the prompt and the
  apply line.
- Model in `VrNotecard.kt`: `notecardFilter` /
  `NotecardFilterTap` / `notecardFilterApply` /
  `notecardFilterStatus`, and `notecardTitle` gains
  the optional filter counts, mirroring the people
  filter's shape. Blank is the identity, the card's
  order untouched; otherwise trimmed,
  case-insensitive substring of each displayed wrapped
  line. The haystack is the wrapped line the panel
  draws, not the card's logical line: a phrase split
  across a wrap boundary does not match, the
  displayed-row rule the other filters keep. Order
  preserved.
- Panel in `VrNotecardPanel.kt`: `Hit.Filter`, the
  free-band rect, the `filterQuery` state field, NO
  MATCHES vs EMPTY NOTECARD, lit FILTER, title counts.
  The renderer owns the wrap, so it derives the match
  counts itself — they can never drift from the lines
  drawn.
- Keyboard field `NOTECARD_FILTER` in
  `LoginFormPixels.kt` (zero rect, own draft + cursor,
  63 cap, prompt "TYPE TEXT"); second FILTER tap or
  blank DONE clears, page resets to 0 on apply/clear.
- Activity: filtered lines drive page count, title
  counts and NEXT dispatch; the page clamp against
  the live matches writes back in the pixels provider,
  so PREV / NEXT step from the page drawn; the query
  STANDS while the fetch is still out (a filter typed
  during LOADING applies to the card when it lands);
  it clears wherever the reader closes (BACK, the
  script / texture / snapshot readers opening over it,
  chat-panel close, fresh login) and on every fresh
  open. Title "NAME (m/t) (p/n)" filtered, prior shape
  unfiltered; status `FILTER "q": N OF M`.
  No new wire, no trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 292 (8 checks, harness 3657 total):
filter matching (blank identity, trimmed
case-insensitive, order kept); a phrase split across
a wrap not matching; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); the free-band
geometry with the other hits exact; the zero-rect
FILTER keyboard field; filtered paging with NEXT
stopping at the last match page; filtered title
counts; NO MATCHES distinct from EMPTY NOTECARD,
FILTER lit. verify.sh exit 0, "M2 verify OK"
(~23.5 min), all eight PASS. Warnings pre-existing.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: the script reader (step 177) is the same reader
shape if it needs it — done at step 239
(docs/M6-SCRIPT-FILTER.md), FILTER centred in its run
band with the badge moved into the gap above it; next
M6 piece is the next run's call, survey first. Still owed: first run on a Quest;
the Asset Blacklist, per-account and persisted, only
if Joe wants it.
