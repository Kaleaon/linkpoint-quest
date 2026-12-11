# M6 step 239 — filter the script reader by its displayed wrapped lines

Landed Dec 11, 2026. Remote:
bf87c1f4b04ed572fde173385de53eadc3eae499.

## Why this step

The notecard reader filters now (step 238); the script
reader (step 177) is the same reader shape and was its
named follow-on: a long script pages nine wrapped lines
at a time, and finding a line meant paging through all
of it. Its band is not free the way the notecard's was:
RESET holds the left end (only while the script lives
in an object), START/STOP the right end (only once the
grid has answered), and the centred run badge text
(step 190) held the middle. Surveyed the geometry: text
rows end y 300 at 512, the run band is y 328..360, the
footer starts y 392 — so the 28 px gap between the rows
and the band holds the badge's one 14 px line exactly.
FILTER takes the band's centre and the badge moves up
into that gap; nothing else moves. No wire, no re-fetch
of the script.

## What landed

- Geometry: FILTER centred in the run band (x 0.2891,
  y 0.6406, w 0.4219, h 0.0625 — same y/h as the run
  buttons, 8 px gaps to RESET ending x 288 and the
  toggle starting x 736 at 1024 wide). The badge text
  moved from the band's centre (y 0.66) up into the
  clear gap above it (y 0.60, scale 2), so badge,
  FILTER and the run buttons never overlap; the
  step 190–192 comments in VrScriptPanel.kt say so.
  FILTER draws lit while a query stands, whatever the
  fetch state. RESET / START-STOP behaviour unchanged.
- Model in `VrScript.kt`: `scriptFilter` /
  `ScriptFilterTap` / `scriptFilterApply` /
  `scriptFilterStatus`, and `scriptTitle` gains the
  optional filter counts, mirroring the notecard
  filter's shape. Blank is the identity, the script's
  order untouched; otherwise trimmed,
  case-insensitive substring of each displayed wrapped
  line. The haystack is the wrapped line the panel
  draws, not the script's logical line: a phrase split
  across a wrap boundary does not match, the
  displayed-row rule the other filters keep. Order
  preserved.
- Panel in `VrScriptPanel.kt`: `Hit.Filter`, the
  band-centre rect, the `filterQuery` state field, NO
  MATCHES vs EMPTY SCRIPT, lit FILTER, title counts.
  The renderer owns the wrap, so it derives the match
  counts itself — they can never drift from the lines
  drawn.
- Keyboard field `SCRIPT_FILTER` in
  `LoginFormPixels.kt` (zero rect, own draft + cursor,
  63 cap, prompt "TYPE TEXT"); second FILTER tap or
  blank DONE clears, page resets to 0 on apply/clear.
- Activity: filtered lines drive page count, title
  counts and NEXT dispatch; the page clamp against
  the live matches writes back in the pixels provider,
  so PREV / NEXT step from the page drawn; the query
  STANDS while the fetch is still out (a filter typed
  during LOADING applies to the script when it lands);
  it clears wherever the reader closes (BACK, the
  notecard / texture / snapshot readers opening over
  it, chat-panel close — which Exit VR also rides —
  fresh login) and on every fresh open. Title
  "NAME (m/t) (p/n)" filtered, prior shape
  unfiltered; status `FILTER "q": N OF M`.
  No new wire, no trunk change, so no SEAM entry is owed.

## Verification

ProbeHarness section 293 (8 checks, harness 3665 total):
filter matching (blank identity, trimmed
case-insensitive, order kept); a phrase split across
a wrap not matching; tap toggle + DONE apply (trimmed,
blank-clears, 63 cap, status words); the band-centre
geometry clear of RESET, the toggle and the badge gap,
with the other hits exact; the zero-rect FILTER
keyboard field; filtered paging with NEXT stopping at
the last match page; filtered title counts; NO MATCHES
distinct from EMPTY SCRIPT, FILTER lit. The step-190
badge pixel checks moved to the badge's new gap
(y 307). verify.sh exit 0, "M2 verify OK" (~17.5 min),
all eight PASS; two earlier runs each failed on one
unrelated connect flake with section 293 PASS (the
first also on the three badge checks before they were
re-pinned). Warnings pre-existing.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: both readers filter now; the nearby chat log
followed in step 240 (docs/M6-CHAT-LOG-FILTER.md),
with the IM thread and group session scrollback as
its named follow-on. Still owed: first run on
a Quest; the Asset Blacklist, per-account and
persisted, only if Joe wants it.
