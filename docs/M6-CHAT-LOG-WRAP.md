# M6 step 260 — conversation log lines wrap whole

Landed Dec 11, 2026. Remote:
53e8a13bd7bea4c4cb30fa7cb410ac552897132b.

## Why this step

Survey first: steps 254–259 exhausted detail
page-and-filter, the list filters, and the login
field window; the group powers views and
script-question pick stay passed over (filtering
could hide a granted bit / script-question
semantics), and Asset Blacklist waits on Joe. The
readers (notecard / script / script dialog) and
every detail page wrap their text whole and page
it, but the three conversation logs — nearby
chat, the IM thread, and the group session, one
renderer and one scrollback — clipped each line
to the log area's prefix (77 characters at the
default panel). A long line's tail was unreachable
even while paging the scrollback and filtering
the log: the filter matched the whole line, the
panel showed only its head. This step wraps the
lines and pages the wrapped rows.

## What landed

- Model in `VrChatScrollback.kt`: `ChatLogRow`
  (text + the line it came from) and
  `chatLogWrappedRows`, generic over the line
  list like `chatPageRows`, wrapping each line's
  displayed text with the readers' wrapper
  (`wrapDialogMessage` — own line breaks stand, a
  long word hard-splits). A blank line still owns
  one empty row, so rows and lines never drift.
- `chatLogMaxChars` in `VrChatPanel.kt` — the
  renderer's own log-area math, shared so the
  paging never wraps at a different width than
  the draw (the notecard reader's shape).
- The scrollback pages wrapped rows, eight a
  page, page 0 the newest rows, in all three
  views: the activity's three pixels providers
  wrap the matched lines and pass the page's
  rows (`wrappedRows` on `ChatPanelState`, passed
  through `ImPanelState` / `GroupPanelState`);
  PREV / NEXT count row pages at the same width.
  Filter counts and the FILTER status stay line
  counts — the query narrows lines, the page
  walks rows. A caller passing no rows renders
  clipped exactly as before.
- The profile tap reads the row drawn:
  `ChatPanelLayout.chatRowAt` is `chatLineAt`'s
  row math on wrapped rows, and the row's
  `lineIndex` names its line, so a tap on any
  row of a long chat / group line opens the same
  speaker. The ninth row still never holds a row.
- No new state to clear: rows derive from the
  matched lines at every provider and dispatch
  site; the page and filter resets (open, BACK,
  close, Exit VR, fresh login) stand as they
  were, surveyed across all three views. No new
  wire, no trunk change, so no SEAM entry is
  owed.

## Verification

ProbeHarness section 314 (10 checks, harness 3876
total; no older check re-pinned): short-line
identity with line index kept, a long line's tail
carried with every row fitting, space breaks and
hard-split long words, blank line as one empty
row with width clamping, scrollback paging
wrapped rows newest-first while the filter counts
lines, max-chars at both panel sizes, `chatRowAt`
reading the row drawn (ninth row / past slice /
non-finite null), the chat render drawing the
wrapped tail where the legacy clip cannot, short
lines rendering unchanged, and the IM thread /
group session renders drawing wrapped rows.
Fixed verify.sh exit 0 "M2 verify OK" (~24 min),
all ten PASS, warnings pre-existing (one check
initially under-wrapped its fixture and was fixed
before landing; the rerun was clean).
verify.sh header updated.

Everything here is UNVERIFIED-ON-DEVICE until a
real Quest runs it. Still owed: first run on
Quest; Asset Blacklist only if Joe wants. Next:
next M6 piece next run's call, survey first —
group powers / script-question pick stay passed
over.
