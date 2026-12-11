# M6 step 241 — filter the IM thread and group session scrollback by their displayed lines

Landed Dec 11, 2026. Remote:
ef7fa6d67aa9d23b6fead462dbb7e6c9c13368b9.

## Why this step

Step 240's named follow-on. The nearby chat log
filters; the other two conversation views share its
renderer and its scrollback row, and their logs hold
fifty lines apiece paging eight at a time — finding a
line in a thread or a session meant paging through
all of it. Both views land in one step: they share
the renderer, and the only real work per view is its
own query state and its clear sites.

Geometry is step 240's, unchanged: FILTER in the
scrollback row's centre band left half (x 0.2891,
y 0.5313, w 0.2031, h 0.0547), the label — counts
and page, "(3/50) PAGE 1/1" — centred in the band's
right half, FILTER lit while its query stands, and a
standing filter keeps the row drawn even when the
matches fit one page, so the lit FILTER that clears
it never vanishes. A one-page thread or session
draws no row and offers no filter — all of it is
already on show. No wire, no re-fetch of anything.

Clear semantics were surveyed per view, and the rule
is that a query never leaks across conversations:
each view's query STANDS across a profile visit, as
new lines arrive, and through the keyboard
round-trip; it CLEARS on BACK from the thread /
session and from the list, on every fresh open of a
thread / session (the IM list row, the friends row
and the radar row for a thread; the session list row
for a session — even reopening the same conversation
starts whole, the scrollback page's own rule), when
a session closes under it (a mute, tapped in the
session or seeded from the grid), wherever the chat
panel closes (Exit VR rides that close), on a fresh
panel open, and on a fresh login. The fresh-open
clear also covers the asynchronous closes — a leave
landing, a thread vanishing under the view — whose
next open can never inherit the old query.

## What landed

- Model in `VrChatScrollback.kt`: `imLogFilter` /
  `ImLogFilterTap` / `imLogFilterApply` /
  `imLogFilterStatus` and the `groupLogFilter` set,
  `IM_LOG_FILTER_MAX_LENGTH` and
  `GROUP_LOG_FILTER_MAX_LENGTH` 63. Blank is the
  identity, the log's order untouched; otherwise
  trimmed, case-insensitive substring of each line's
  displayed text (`ImLine.describe()` /
  `GroupLine.describe()` — sender and text as drawn).
  The peer, sender, session and group ids are never
  haystacks, and neither is the group's name. Order
  preserved, newest last, so the scrollback pages the
  matches newest-first exactly as it pages the log.
- Panels: `ImPanelState` / `GroupPanelState` gain
  `logFilterQuery` / `logMatchedCount` /
  `logTotalCount` — named apart from the lists'
  `filterQuery` (steps 210–211), so the two queries
  per view never share a value — and both renderers
  pass `showLogFilter = true` through to the shared
  chat rasterizer. NO MATCHES vs the empty hint, lit
  FILTER, the counts in the row label: the chat
  view's drawing, unchanged.
- Keyboard fields `IM_LOG_FILTER` and
  `GROUP_LOG_FILTER` in `LoginFormPixels.kt` (zero
  rect, own draft + cursor each, 63 cap, prompt
  "TYPE TEXT"); second FILTER tap or blank DONE
  clears, page resets to 0 (the newest matches) on
  apply/clear.
- Activity: each view's matches drive its rows, page
  count, PREV / NEXT dispatch and — the session
  view's — the line-tap slice (the thread view has
  no line tap; its log is read, not pressed), with
  the page clamp written back in the pixels provider;
  clears at the sites above. Status
  `FILTER "q": N OF M` on each view's own status
  line. No new wire, no trunk change, so no SEAM
  entry is owed.

## Verification

ProbeHarness section 295 (11 checks, harness 3684
total): both filters' matching (blank identity,
trimmed case-insensitive, order kept, ids never
haystacks); tap toggle + DONE apply for both
(trimmed, blank-clears, 63 caps, status words); the
two filters independent, panel-state queries apart
from the lists'; the shared row geometry and hits,
row standing while a filter stands at one page; the
zero-rect keyboard fields; filtered paging
newest-first for both, NEXT stopping at the oldest
match page, the group line tap reading the filtered
slice with its profile id; the label counts; NO
MATCHES distinct from the empty hint in both views,
FILTER lit. verify.sh exit 0, "M2 verify OK"
(~23.9 min) on run 3, all eleven PASS; runs 1–2 each
failed on one unrelated connect flake (texture
fetcher, then region-crossing re-enter) with section
295 all PASS. Warnings pre-existing.
UNVERIFIED-ON-DEVICE until a real Quest runs it.

Next: all three conversation views filter; the next
M6 piece is the next run's call, survey first. Still
owed: first run on a Quest; the Asset Blacklist,
per-account and persisted, only if Joe wants it.
