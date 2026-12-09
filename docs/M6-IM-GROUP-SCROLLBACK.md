# M6, step 157 — IM thread + group session scrollback from VR (Dec 9, 2026)

Dec 9, 2026 (remote 39ac75e1). The IM thread view and the group session view
showed only the newest nine lines of their fifty-line logs
(`ImThread.panelLines` / `GroupSession.panelLines`), so a
busy correspondent's or group's earlier lines were
unreachable: the wearer could see the latest line but never
read back what scrolled past. The logs already keep the
lines — the cap drops the oldest past fifty, and the persist
step (154) keeps them across logins — so this step adopts
the step-156 chat view's paging model instead of fetching
anything new. No new wire rides it, no trunk file changes,
so no SEAM entry is owed.

The logs page in eights, page 0 the newest, and the ninth
row of the log area carries the paging row — PREV / NEXT +
the PAGE n/m label — instead of a ninth line. A nine-line
thread or session now shows eight lines plus the row; the
oldest line moves one page turn away, which is the price of
the row and the same trade the chat view already makes.
The thread and session views share the chat view's
renderer, so they draw the same row through the same
`ChatPanelState` fields, each with its own page.

## What landed

- `VrChatScrollback.kt`: `chatPageRows` generalized from
  `List<ChatLine>` to `fun <T> chatPageRows(lines: List<T>,
  page: Int): List<T>` — paging is over the list, not over
  chat lines, so the IM thread pages its `ImLine`s and the
  group session its `GroupLine`s through the same function.
  The page count, the up/down idiom, and the label are
  unchanged from step 156.
- `VrImPanel.kt`: `ImPanelState` gains `page` / `pageCount`
  / `showScrollback` with defaults that leave every other
  caller rendering exactly as before; the THREAD branch
  passes them into the `ChatPanelState` it builds for
  `renderChatPanelPixels`.
- `VrGroupPanel.kt`: `GroupPanelState` gains the same three
  fields; the SESSION branch passes them through.
- The activity (`QuestVrActivity.kt`): `imPage` and
  `groupPage` beside `chatPage`, with the pixels provider
  clamping each against the live thread / session before
  slicing (the ledger's guard) and passing the page slice +
  the paging state, the click dispatch checking
  `ChatPanelLayout.scrollbackItemAt` before `itemAt` in
  both the thread branch (after the PROFILE / FOLLOW /
  TELEPORT rect checks) and the session branch, paging
  `imPage` / `groupPage` via `chatPageUp` / `chatPageDown`
  against the live line counts, and the page resetting to
  the newest on thread / session open (with the read mark —
  including the friends-list row opening a thread), on
  BACK to the thread / session list, on `closeChatPanel`,
  on a fresh login, and on disconnect. `openChatPanel` does
  not reset either page: opening the chat panel is not a
  fresh login, and the thread / session pages already reset
  on their own open. A new line arriving while the wearer
  reads an older page never drags the page back: the slice
  is taken from the live log each frame. `ImThread
  .panelLines()` / `GroupSession.panelLines()` stay as the
  harness-checked "newest nine" helpers — the activity
  just stops using them for the live slice.
- `VrChatPanel.kt`: two now-stale comments corrected — the
  `ChatScrollbackItem` header (the thread / session views
  now draw the same row; the hit is one shared function
  for all three views) and the `ChatPanelState` page-fields
  doc (thread / session pass their own pages through the
  same three fields from step 157).

## What is NOT here

- A jump to the newest page from an older one except
  through PREV: paging back is one tap per page, the
  lists' idiom.
- First run on a Quest.

## Verification

ProbeHarness section 211 (11 checks, harness 2867 total):
the generic paging (`chatPageRows` paging `ImLine` lists
and `GroupLine` lists, eight a page), and for each of the
two views the render (the paging row drawing only past
one page; PREV dimmed on the newest page and NEXT on the
oldest; the page label standing between the paging
buttons on the thread view; at most eight lines on a
scrollback page; and nine lines still drawing when
scrollback is off — the other callers render exactly as
before). The Android compile + NDK compile + host probes
+ M2 verify ride `verify.sh`, as usual. First run on a
Quest is still owed.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — the IM thread and group session views now page
back through their logs like the chat view; the next
genuinely workable M6 piece is the next run's call.
