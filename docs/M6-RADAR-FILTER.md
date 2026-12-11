# M6 step 233 — filter the radar list by its displayed row

Landed Dec 10, 2026. Remote:
29f8e82df61e1b23f27a1e0c6d8f77015b6cf022.

## Why this step

Step 232 paged the radar list past the nearest nine and
named the filter as the remaining radar piece: in a crowd,
finding one resident still meant paging through everyone,
nearest first. Steps 226–231 filtered every other paging
list by its displayed row; the radar joins them. No wire,
no re-read of the grid.

## What landed

- Geometry: the radar panel has no free band — rows end
  y 0.6642, RANGE held that band full width, PREV / BACK /
  NEXT hold the footer, OBJECTS sits below. So the RANGE
  band halves with an 8 px gap: FILTER left
  (x 0.4766, w 0.2344), RANGE right (x 0.7188, w 0.2344),
  spanning the list's width exactly. "RANGE: REGION" at
  value type needs 234 of the half's 240 px, so the label
  stays whole. FILTER draws lit while a query stands.
  The panel already had a status line, so no new one is
  owed; it carries the prompt and the apply line.
- Model in `VrRadar.kt`: `radarFilter` / `RadarFilterTap`
  / `radarFilterApply` / `radarFilterStatus` /
  `radarRowText`, mirroring the transactions filter's
  shape. Blank is the identity, nearest-first order
  untouched; otherwise trimmed, case-insensitive substring
  of exactly what the row displays ("NAME - 12 M" — the
  name or the "Resident" fallback, capped as the row caps
  it, and the whole-metre distance), so a name narrows and
  "12 m" narrows too. The agent id is never a haystack.
- The plot's dots stay UNFILTERED — spatial awareness is
  the plot's job, the list is the tap surface the filter
  narrows — and the header still counts everyone in
  range; the title counts carry the filter. Harness-pinned.
- Keyboard field `RADAR_FILTER` (own draft + cursor, zero
  form rect, label FILTER, prompt "TYPE NAME", 63 cap).
- The activity: the filtered residents drive page rows,
  page count and matched count (NEXT walks the filtered
  pages; the page clamps against the live matches and
  writes back, in both the pixels provider and the click
  dispatch, so a row tap / OFFER / REQUEST lands on the
  match the panel drew), a second FILTER tap clears and a
  blank DONE clears the same way, page resets to 0 on
  apply/clear. The query STANDS across a RANGE flip — the
  same residents at another radius, so the same name query
  reads against NEARBY and REGION alike; the page resets
  on the flip as it always has, and the apply line clears
  with the status as it always has on a flip, the lit
  FILTER and title counts carrying the standing query —
  and across the OBJECTS / SOUND sub-views, which return
  to the radar. It clears on open, BACK / X-close, the
  chat-toggle close, a row tap into a thread, panel close,
  fresh login (both blocks) and Exit VR, through
  `clearRadarFilter`. The OFFER / REQUEST arm latches
  stand — the view stays open. Title "RADAR (m/t) (p/n)"
  filtered, prior shape unfiltered; an empty match reads
  "NO MATCHES" in the list, never the plot's "NO
  RESIDENTS NEARBY / IN REGION", which stays the
  nobody-in-range state. Status `FILTER "q": N OF M`.
  No new wire, no trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 287 (8 checks, harness 3617 total):
filter matching (name, distance, Resident fallback,
blank identity, trimmed case-insensitive, order kept, id
never a haystack); tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); the halved band
geometry with the other hits exact; the zero-rect FILTER
keyboard field; filtered paging with a row / OFFER /
REQUEST tap landing on the match shown; filtered title
counts; NO MATCHES distinct from the empty plot, FILTER
lit; dots unfiltered while the list narrows. Two older
RANGE-centre hit probes moved to the RANGE half's centre
(the old centre is the split gap now). verify.sh run 1
exit 0, "M2 verify OK" (~37.3 min under heavy VM load),
all eight PASS. UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Next: the radar pages and filters. Step 234 followed
with the place-search filter (docs/M6-PLACE-FILTER.md).
Still owed: first run on a Quest; the Asset Blacklist,
per-account and persisted, only if Joe wants it.
