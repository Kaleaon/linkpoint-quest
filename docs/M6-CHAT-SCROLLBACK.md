# M6, step 156 — chat log scrollback from VR (Dec 9, 2026)

Dec 9, 2026 (remote 1bef1370). The chat view step 2 built shows
only the newest nine lines of a log capped at fifty
(`VrChatLog.panelLines`), so a busy region's earlier lines
were unreachable: the wearer could see the latest line on
the flat status line but never read back what scrolled past.
The log already keeps the lines — the cap drops the oldest
past fifty, and the persist steps (153/154) keep them
across logins — so this step pages what is already there
instead of fetching anything new. No new wire rides it, no
trunk file changes, so no SEAM entry is owed.

The log pages in eights, page 0 the newest, and the ninth
row of the log area carries the paging row — PREV / NEXT +
the PAGE n/m label — instead of a ninth line. A nine-line
log now shows eight lines plus the row; the oldest line
moves one page turn away, which is the price of the row
and the same trade every other list in the shell already
makes (nine rows plus a footer). The IM thread view and
the group session view share the chat view's renderer but
keep their nine lines and no paging row for now — they
adopt this step's paging in their own steps, the same way
the chat view adopts it here.

## What landed

- `VrChatScrollback.kt`: the pure-Kotlin paging —
  `CHAT_SCROLLBACK_PAGE_LINES` 8, `chatPageCount`
  (at least one, so an empty log still has its newest
  page), `chatPageRows` (page 0 the newest, oldest first
  within the page — a twelve-line log reads page 0 as
  lines 4..11 and page 1 as lines 0..3; a page past
  either end clamps, never reads past the list),
  `chatPageUp` / `chatPageDown` (the ledger's idiom:
  PREV rides pageUp toward the newest page, NEXT rides
  pageDown toward the oldest), and `chatPageLabel`
  ("PAGE 2/6", 1-based for the wearer).
- The paging row on the chat view
  (`VrChatPanel.kt`): `ChatScrollbackItem` PREV / NEXT,
  `scrollPrevButton` / `scrollNextButton` in the log
  area's ninth row (y 272..300 at 512 tall, the
  INVENTORY button's width, PREV left, NEXT right, the
  page label centred between them), `scrollbackItemAt`
  hit-testing the row only while the log spans more than
  one page — a one-page log reads the band as the log
  (read, not pressed) — and checked before `itemAt`,
  which would otherwise read the band as LOG. PREV draws
  dimmed on the newest page and NEXT on the oldest, the
  ledger's rule, so a button that does nothing says so
  before it is tapped. The `ChatPanelState` gains `page`
  / `pageCount` / `showScrollback` with defaults that
  leave every other caller rendering exactly as before.
- The activity (`QuestVrActivity.kt`): `chatPage` with
  the pixels provider clamping it against the live log
  before slicing (the ledger's guard) and passing the
  page slice + the paging state, the click dispatch
  paging on the row's hits, and the page resetting to
  the newest on open (with the read mark), on close, on
  a fresh login, and on disconnect. A new line arriving
  while the wearer reads an older page never drags the
  page back: the slice is taken from the live log each
  frame, so the page's lines may shift by one as lines
  arrive, and the flat status line still names the
  latest line.

## What is NOT here

- Scrollback on the IM thread view or the group session
  view: they share the renderer and keep nine lines with
  no paging row until their own steps adopt this file's
  paging — the model is written for them, the wiring is
  not.
- A jump to the newest page from an older one except
  through PREV: paging back is one tap per page, the
  lists' idiom.
- First run on a Quest.

## Verification

ProbeHarness section 210 (12 checks, harness 2856 total):
the page count (0 / 8 / 9 / 16 / 17 / 50 lines), the
slicing (a twelve-line log's page 0 and page 1, the
empty log, the oldest line absent from page 0), the
clamping (a page past either end, pageUp / pageDown at
the ends), the label (1-based, clamped), the layout
(the row in the log area's ninth row at the INVENTORY
button's width, clear of the composer), the hit test
(the row's centres only while the log spans pages, the
middle gap and the log rows reading null), and the
render (the row drawing only past one page; PREV dimmed
on the newest page and NEXT on the oldest, teal
otherwise; the page label standing between the buttons;
at most eight VALUE_TEXT lines on a scrollback page; and
nine lines still drawing when scrollback is off — the
thread / session views render exactly as before). The
Android compile + NDK compile + host probes + M2 verify
ride `verify.sh`, as usual. First run on a Quest is
still owed.

## Still owed

- First run on a Quest.
- Scrollback on the IM thread view + the group session
  view (their own steps, on this step's model).
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — the chat view now pages back through its log;
the next genuinely workable M6 piece is the next run's
call.
