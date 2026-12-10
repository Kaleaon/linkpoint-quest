# M6 step 191 — start / stop a script from the reader

Dec 10, 2026 (remote 798524c6e5411e348aab91ef64b36be91be516a7). The step-190 doc's named editor
chunk, first piece: the badge said whether the script runs,
and now the wearer can flip it — a START / STOP button
beside the badge, riding the same answer. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The wire was already vendored, no SEAM entry owed:
  `Messages.setScriptRunning` (Low 244, reliable, agent +
  session + object + item + the running flag) and the
  `Incoming.ScriptRunningReply` decode (Low 245) ride the
  seam the shell already carries — the step-190 correction
  stands, neither Linkpoint-Android nor linkpoint-base
  carries any `ScriptRunning` reference, so no flat-viewer
  surface uses the wire; the builder was already vendored
  and the toggle, the send and the status are new shell
  work on it. No trunk file changed.
- The model (`quest/xr/VrScript.kt`): `scriptRunToggleLabel`
  — "STOP" while the script runs, "START" while it is
  stopped, null with no answer — and `scriptRunToggleTarget`
  — the opposite of the answer, null with no answer. No
  answer, no toggle: a toggle with no known state would be
  a guess at which way to flip, and the reader never
  guesses. The mono bit does not ride the label — the badge
  beside it already names it.
- The panel (`quest/xr/VrScriptPanel.kt`):
  `ScriptPanelHit.RunToggle` + `ScriptPanelLayout
  .runToggleButton` — the NEXT rect's width, in the badge
  band at the right end (y 0.6406, 32 px at 512), clear of
  the centred badge line beside it, of the last text row
  above it, and of the footer below it — and `hitAt` gains
  the answer: the toggle is a hit only while an answer
  stands. The renderer draws the button in the footer's
  button shape, teal while live, only once the grid has
  answered; with no answer there is no button. The label
  is the opposite of the answer, so it flips the frame the
  reply lands. The badge line itself stays read-only: only
  the button beside it is a hit.
- The region connect (`quest/session/RegionConnect.kt`):
  `setScriptRunning(objectId, itemId, running)` — a
  reliable `SetScriptRunning` on the circuit, false (and
  sending nothing) when not CONNECTED or with no circuit.
  The simulator answers with `ScriptRunningReply` on the
  `onScriptRunning` listener, and the badge flips on the
  reply, never on the send.
- The activity wiring (`QuestVrActivity.kt`):
  `toggleScriptRunning` — the opposite of the grid's known
  answer for the open script in the open object, sent
  through the region connect; nothing is sent with no
  script open, no object (an inventory script has nothing
  to start or stop), or no answer yet. A failed send reads
  "NOT CONNECTED" on the reader's status line. On a
  successful send the status reads "STARTING..." /
  "STOPPING..." until the matching reply lands and clears
  it — the reply is the confirmation, never the send — and
  the reply clears only that line: a fetch's own line
  ("COULD NOT LOAD" and the rest) is never wiped by a
  late running answer, the two being independent. The
  dispatch gains the `RunToggle` arm, and the hit test
  rides the live `scriptRunStatus`. A tap before the reply
  lands re-sends the same target — the known state has not
  moved yet — so a double-tap can never flip-flop the
  script. No new volatile: the toggle reads the badge's
  own `scriptRunStatus`, and the badge clears on every
  open and at the five close sites exactly as before.

## What is NOT here

- No reset: `ScriptReset` (Low 246) is the editor chunk's
  next piece, not this step's.
- No toggle for an inventory script: no object runs it, so
  there is nothing to start or stop — the reader draws no
  button at all, never a guessed one.
- No retry on a missing reply: a simulator that never
  answers leaves the reader reading "STARTING..." /
  "STOPPING..." until the wearer reopens the script or
  taps again, the mute seed's best-effort rule. Reopening
  re-asks; a re-tap re-sends the same target.
- No wire change, no trunk file changed: the builder was
  already vendored.
- First run on a Quest.

## Verification

Harness section 245: 7 checks; 3370 checks total, 0 failures,
exit 0, "M2 verify OK". The send (a reliable SetScriptRunning
with agent + session + object + item + the running flag); the
label (STOP while running, START while stopped, null with no
answer) and the target (the opposite of the answer, null with
no answer); the hit (the toggle's centre while an answer
stands, never with no answer); and the render (the teal toggle
beside the badge while running and while stopped, none with no
answer). The first verify run failed the Android compile on one
error — QuestVrActivity.kt used scriptRunToggleTarget without
importing it — fixed by adding the import, no source change
beyond it; the re-run passed clean. The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`, as usual —
the Dec 10, 2026 run: exit 0, "M2 verify OK". The saved verify
log is a partial capture: the tool-result capture truncated the
harness head, so the log holds from mid-harness through the
verdict; the exit code, the verdict line and all seven
section-245 PASS lines are in it.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).
- `ScriptReset` from VR, the editor chunk's next piece.

## Next

Unlisted — a script's source now says whether it runs and
lets the wearer flip it, for the scripts inside objects;
the next genuinely workable M6 piece is the next run's call.
