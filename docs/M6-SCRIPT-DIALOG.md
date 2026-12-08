# M6 parity, step 29 — script dialogs (llDialog / llTextBox)

Landed Dec 6, 2026 — remote: 5991888d (UNVERIFIED-ON-DEVICE).

## Why this step

M6 steps 1–28 built the chat, IM, groups, offers, friends,
inventory, teleport, object touch / drag, and radar views. The
flat viewer's next in-world surface is the one scripted
objects use to ask the wearer things: llDialog prompts
(vendors, games, teleport boards, group inviters) and llTextBox
prompts (name entry, passwords, free-text answers). Without it
a scripted object can ask and the wearer can never answer —
the dialog arrives on the circuit and dies unheard. The
vendored trunk already decodes `Incoming.ScriptDialog` (Low
190) and builds `Messages.scriptDialogReply` (Low 191); this
step is the shell half: the queue, the view, and the answer.

## The wire, as the base has it

The shape follows linkpoint-base's `PendingOffer.ScriptDialog`
(base-seed `ViewerSession.onScriptDialog` /
`maybeAutoAnswerScriptDialog` / `respondToScriptDialog`) — the
base is the authority here, and the trunk's docstring is
corrected by it (see below):

- A button dialog (one or more buttons) is answered with
  ScriptDialogReply: the button's index + label on the
  dialog's channel. The simulator delivers the label to the
  script as a listen event on that channel, from the answering
  resident.
- A textbox dialog is a ScriptDialog with **zero buttons** —
  the llTextBox shape. It is answered by chatting the typed
  text on the dialog's channel (chatType 1), never a
  ScriptDialogReply. A blank submission is a real action, not
  an ignore: the wire carries `"true"`, so submitted-blank
  differs from dismissed (the base's Firestorm rule).
- Dismissing a dialog sends nothing — the viewer's ignore
  path (the base's `respondToScriptDialog` dismiss arm).

The trunk's `Incoming.ScriptDialog` docstring says "a label
equal to the text-box marker turns the dialog into a text
box" — there is no such marker. The base treats zero buttons
as the textbox shape, and the model here follows the base:
`ScriptDialogEntry.isTextBox` is `buttons.isEmpty()`. The
trunk docstring is wrong and is not corrected in the trunk
(the vendored files stay byte-identical to their pins); this
doc is the correction's home.

## What landed

- New `app/linkpoint/quest/xr/VrScriptDialog.kt` (pure Kotlin):
  `ScriptDialogEntry` (object id + name, owner name as the
  wire's first + last name joined — blank when the grid sent
  none — message, channel, buttons in wire order, arrival
  sequence; `isTextBox` is zero buttons); `ScriptDialogAnswer`
  (object + channel + button index + label);
  `VrScriptDialogs` (the queue, oldest first, capped at
  eight — a ninth drops the oldest; `current` is the first
  arrival; `dismiss` removes by sequence, so two dialogs from
  the same object on the same channel never remove each other;
  `answerFor` resolves an index to its label, null past the
  end; the buttons cap at twelve, llDialog's own cap, so the
  model and the panel's grid agree); `dialogTextToSend`
  (blank → `"true"`, else verbatim); `wrapDialogMessage`
  (word wrap keeping the message's own line breaks, a word
  longer than the width hard-splits, a blank message wraps to
  one empty line).
- New `app/linkpoint/quest/xr/VrScriptDialogPanel.kt` (pure
  Kotlin): `ScriptDialogPanelState` (the queue's current
  entry, the textbox draft + cursor, hover, status);
  `ScriptDialogPanelLayout` (the one definition the rasterizer
  draws and `hitAt` hit-tests: title at y 20, the FROM line at
  y 48, the message at y 76..300, the button grid — three
  columns × four rows — at y 232..448, the textbox composer +
  SEND on the chat view's rects at y 320..372, IGNORE
  top-right at y 12..44, the status line at y 478);
  `renderScriptDialogPanelPixels` (the message wrapped to the
  panel's width — five lines under the grid, eight under the
  composer; a blank message reads "—"; the buttons teal with
  a hover outline, the label as the script wrote it, an empty
  cell drawing nothing; the textbox composer windowed to the
  cursor with the caret and "TAP TO TYPE" while empty, SEND
  teal even on a blank draft because blank sends "true").
- `LoginFormField.DIALOG` (the VR keyboard's field when it
  types a textbox dialog's draft — the same zero-rect
  discipline as CHAT / IM / GROUP / the teleport fields).
- `RegionConnect`: the `onScriptDialog` listener + the
  `onMessage` dispatch arm + `answerScriptDialog(answer)` (a
  reliable ScriptDialogReply; false — and nothing sent — when
  not CONNECTED or with no circuit). The textbox answer rides
  the existing `sendChat(text, 1, channel)` — no new wire.
- `QuestVrActivity`: the `scriptDialogs` queue (volatile, the
  region scope's swap) + `dialogOpen` (volatile) +
  `dialogOpenedPanel` (whether the dialog summoned a hidden
  panel) + the textbox draft / cursor / status + the pixel
  cache; the pixels provider's dialog branch (after the
  keyboard, before the offer view — the dialog is a layer over
  the other views, and the keyboard still wins while it types
  the draft); the click dispatch's dialog branch first (a
  button answers, the composer opens the keyboard on DIALOG,
  SEND sends the draft on the channel, IGNORE dismisses —
  each removing the dialog from the queue only after the send
  succeeds, except IGNORE, which sends nothing); the keyboard's
  DIALOG edit case + pixels cases; the `onScriptDialog` wiring
  (a dialog arriving opens the view and summons the panel when
  it was hidden); the flat status line's `dialogLine()` (" —
  Dialog: Vendor", plus "(2 waiting)" while more than one
  waits); `closeChatPanel` closing the dialog view with the
  panel; the fresh-login clear (an empty queue, a closed view,
  a dead draft). Answering or dismissing the last queued
  dialog closes the view — and hides the panel again when the
  dialog opened it itself — through `closeDialogViewIfEmpty`.

## Verification

- Full run (bare `bash .../verify.sh`, no redirect, no
  decoration): harness 1370/1370, 0 failures (16 new
  section-83 checks); Android compile clean; NDK compile clean
  (real + stub); host probe 5/5 + 4/4, session 23/23 + 25/25,
  swapchain 17/17 + 18/18, copy 22/22 + 23/23, frame 19/19 +
  20/20, sample 19/19 + 20/20, filament 13/13 + 19/19, quad
  36/36 + 37/37, face 18/18 + 19/19. (A first attempt failed at
  harness compile — the new symbols lacked imports in
  ProbeHarness.kt; fixed, re-ran clean.)

## Still owed

- First run on a Quest (a real llDialog from a scripted
  object, the grid's twelve-button layout against the panel's,
  a real llTextBox round-trip, the panel summoning from a
  hidden panel, the flat status line naming a waiting dialog).
- The dialog's message clips after five lines on a button
  dialog — LANDED as step 137
  (docs/M6-DIALOG-MESSAGE-SCROLL.md): UP / DOWN in the
  message area's right gutter page the five visible lines
  through the wrapped message, so the whole 512-byte message
  reads without the grid moving.
- Script permission requests (`ScriptQuestion`, Low 188 —
  llRequestPermissions) are a separate dialog shape the trunk
  already decodes; they wait for their own step (grant / deny
  both answer with ScriptAnswerYes — denial is a reply carrying
  no permissions, not silence, per the base).
- The queued dialogs are not persisted across a fresh login —
  by design (a new region is a new conversation), so a dialog
  that arrived before a teleport's re-enter is gone after it.
