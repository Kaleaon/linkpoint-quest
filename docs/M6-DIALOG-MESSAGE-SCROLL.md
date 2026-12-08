# M6, step 137 — the button dialog's message scrolls (Dec 8, 2026)

Landed Dec 8, 2026 (remote `2d99f2bf1c7c900333433189a11888268fda10b5`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.

The step-29 doc named it a later chunk: a button dialog's
message clipped after five lines, while llDialog caps a
message at 512 bytes and eight lines at the panel's width
covers it — the flat viewer scrolls, this panel did not.
This step is that chunk: UP / DOWN buttons in the message
area's right gutter page the five visible lines through the
wrapped message, so the whole 512 bytes read without the
button grid moving.

## The layout decision

The grid cannot move: four rows of 48 px cells at 56 px
pitch end at y 448, and the status line stands at y 478.
Squeezing the grid to make room for eight message lines
would put the cells under the 48 px tap-target floor, and
the step-116 re-pitch already spent the air between the
field rows — so the message pages in place instead, the
way the flat viewer scrolls. The scroll buttons live in
the message area's right gutter (x 904..976, 72 px wide),
UP beside the first two visible lines (y 76..124) and DOWN
beside the last two (y 156..204), 48 px tall — the grid
cells' height, the tap-target floor. They are text labels,
UP / DOWN, the panel's idiom (PREV / NEXT on the title
picker, IGNORE / MUTE here): the 5×7 font has a `^` but no
down chevron, and a drawn triangle would be a new idiom
for a two-button job. A button past its end draws dimmed
(BUTTON_FILL_BUSY, the offer view's idiom); a hovered live
button wears the hover fill + outline.

The wrap narrows only while the message scrolls. The
message wraps full-width first (77 chars a line at the
default size); when that runs past five lines, it
re-wraps at the gutter-narrowed width (71 chars) so no
text ever runs under the buttons. Narrowing can only add
lines, never remove them, so a message that fits five
lines at full width never pages and renders exactly as
before — the two-pass wrap is one pure function, so the
rasterizer, the hit test and the activity's page clamp all
read the same page count. A textbox dialog never narrows
and never pages: its eight lines already cover the 512-byte
cap (seven lines at full width, worst case).

## What landed

- The pure-Kotlin paging model
  (`app/linkpoint/quest/xr/VrScriptDialogPanel.kt`):
  `dialogMessagePageCount` (five lines a page, at least
  one), `dialogMessagePageLines` (the page's window,
  clamped to the first / last page, so a stale page past
  the end still reads the tail), `dialogMessagePageUp` /
  `dialogMessagePageDown` (no-ops at the ends, the titles
  picker's rule), `dialogMessageTitle` ("SCRIPT DIALOG
  (2/3)" while there is more than one page, the title
  clamped so it can never name a page that does not
  exist), `dialogMessageWrapped` (the two-pass wrap) and
  `dialogMessagePages` (the single source of truth for
  the hit test and the activity's clamp — one for a
  textbox dialog, one for a button dialog whose message
  fits, more when it runs past).
- The layout (`ScriptDialogPanelLayout`): `scrollUpButton`
  / `scrollDownButton` in the message area's right gutter;
  `hitAt` takes the page count (`messagePages`, default 1)
  and returns `ScrollUp` / `ScrollDown` only while the
  message runs past one page — a tap in the gutter on a
  short message is no hit, never a scroll — and the grid
  still hits exactly as before.
- The rasterizer: the title carries the page while there
  is more than one; the message shows the page's five
  lines (eight for a textbox, as before); the scroll
  buttons draw only while the message scrolls. A blank
  message still reads "—".
- `ScriptDialogPanelState` gains `messagePage` (0 for a
  textbox dialog) — the data-class equality carries it,
  so a page turn re-renders through the existing pixel
  cache.
- `QuestVrActivity`: `dialogMessagePage` + the seq it
  belongs to (`dialogMessagePageSeq`, loop-thread only,
  like the draft) — a new dialog resets the page to 0, so
  the wearer always starts at the top of a prompt they
  have not read, and the page clamps to the pages the
  current dialog has; the click dispatch computes the
  pages once (the panel's geometry, `VrPanelGeometry.DEFAULT`
  when the controller is gone) and rides the clamp
  helpers for UP / DOWN. No new wire, no trunk change, so
  no SEAM entry is owed.

## What is NOT here

- No wire change: the dialog arrives and answers exactly
  as step 29's — the scroll is a view over the message the
  grid already sent.
- No scroll on the question view: its permission paragraph
  does not clip — step 138
  (docs/M6-QUESTION-PARAGRAPH-BOUND.md) proved the worst
  case (all fifteen bits) wraps to four lines at the
  DEFAULT panel, so there is nothing to page.
- No message-area tap to page: the buttons are visible,
  like every other action on the panel — a hidden gesture
  would leave the wearer guessing how to turn the page.

## Verification

ProbeHarness section 191 (8 checks, harness 2636 total):
the page count (0 / 1 / 5 lines → 1 page, 6 / 10 → 2,
11 → 3), the windowing (an 8-line fixture's pages 0 / 1,
clamped past both ends), the up / down clamps, the title
("SCRIPT DIALOG" on one page, "SCRIPT DIALOG (2/2)" on
the second, clamped past the end), the two-pass wrap (a
short message stays one page, a 385-char message wraps
to exactly five lines and stays one page, a 512-char
message wraps to eight narrowed lines over two pages
with the two pages' union equal to the wrap — nothing
lost), the textbox never paging (seven full-width lines,
one page, no gutter hit), the hit test (the gutter
buttons hit only past one page, the grid still hits, a
tap on the message text is no hit), and the render (page
1 differs from page 0, DOWN teal on page 0 and dim on
the last page, UP dim on page 0 and teal on page 1).
The Android compile + NDK compile + host probes + M2
verify ride `verify.sh`, as usual. First run on a Quest
is still owed.

## Still owed

- First run on a Quest (a real llDialog with a long
  message, the scroll buttons under a thumb, the title
  naming the page).
- The wearer's own nameplate showing the active group
  (weak — our own plate is not drawn).
- The question view's permission paragraph clipping at
  seven lines — closed by step 138
  (docs/M6-QUESTION-PARAGRAPH-BOUND.md): the worst case
  (all fifteen bits) wraps to four lines at the DEFAULT
  panel, so the cap never engages and there is nothing to
  page.
