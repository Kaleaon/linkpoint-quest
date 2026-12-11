# M6 step 232 — page the radar list beyond the nearest nine

Landed Dec 10, 2026. Remote:
e14a8acb19516ce6ae4820cd3b5f012840cf9d13.

## Why this step

The step-231 survey named the radar as the bigger
remaining piece: its list showed only the nearest nine
residents (`radarRowsFor` took nine of the plot's dots),
so in a crowd everyone past the ninth was unreachable
from the radar — no tap-to-IM, no OFFER, no REQUEST —
even though the header counted them. The plot's dots
were capped at sixteen (`RADAR_MAX_DOTS`, the plate
cap), so paging within the dots alone would still have
hidden everyone past the sixteenth.

## What landed

- The list source widened without touching the dot cap:
  `RadarPlot` now carries `residents` — every resident
  the plot carries, nearest first, uncapped — beside
  the capped `dots`. Both plot builders fill it: NEARBY
  from the presence snapshot (whose resident list is
  already uncapped; only its nameplates cap) and REGION
  from the coarse feed's entries. A plot built without
  the wider list defaults `residents` to its dots.
- `radarRowsFor(plot, page)` slices nine rows a page
  over `residents`, clamping a page past either end, so
  residents coming and going under a standing page can
  never strand the wearer past the end.
  `radarPageCount` / `radarPageUp` / `radarPageDown`
  walk the pages and stop at both ends;
  `radarTitle(page, pageCount)` reads "RADAR" on one
  page and "RADAR (p/n)" past that, the other panels'
  idiom.
- PREV / NEXT flank BACK in its row — the free slots
  left and right of BACK under the list, an 8 px gap
  each side, BACK's height, the footer spanning the
  list's width exactly and touching neither the plot,
  RANGE above, nor OBJECTS below. A button past its end
  draws dimmed; a hovered live button wears the hover
  fill and outline.
- The activity's `radarPage` clamps (written back) in
  both the pixels provider and the click dispatch, so
  the rows the hit-test reads are the page slice the
  panel drew — a row tap, OFFER, or REQUEST lands on
  the resident the page shows, never the same slot on
  the first page. The page resets on open, on a RANGE
  flip (a different list stands), on every radar-close
  path (BACK, row tap into a thread, chat toggle,
  panel close), and on fresh login / Exit VR beside
  the range reset. It stands across the OBJECTS and
  SOUND sub-views, which return to the radar.
- No new wire, no trunk change, so no SEAM entry is
  owed.

## Verification

ProbeHarness section 286 (8 checks, harness 3609
total): nearby paging over twenty residents with dots
still capped at sixteen; region paging the same way;
page clamping past either end and on an empty plot;
page walking stopping at both ends; the title page
only past one page; PREV / NEXT geometry flanking
BACK with the other hits unmoved; a paged row / OFFER
/ REQUEST tap landing on the resident the page shows;
PREV / NEXT dimmed past their ends with the title page
drawn. verify.sh run 1 exit 0, "M2 verify OK"
(~21.3 min). UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Next: the radar list now pages; the radar filter LANDED
Dec 10, 2026 as M6 step 233 (docs/M6-RADAR-FILTER.md):
FILTER halves the RANGE band and narrows the list by its
displayed row, dots unfiltered. Still owed: first run on a
Quest; the Asset Blacklist, per-account and persisted,
only if Joe wants it.
