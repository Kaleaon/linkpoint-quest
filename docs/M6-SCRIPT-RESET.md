# M6 step 192 — reset a script from the reader

Dec 10, 2026 (remote 67846943ff850609fa31ae39c20e3adcd8f5f57d). The step-191 doc's named editor
chunk, second piece: the badge said whether the script runs
and the toggle flipped it, and now the wearer can restart
it — a RESET button at the left end of the badge band,
mirroring the toggle at the right. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The wire was already vendored, no SEAM entry owed:
  `Messages.scriptReset` (Low 246, reliable, agent +
  session + object + item) rides the seam the shell
  already carries — the step-190 correction stands,
  neither Linkpoint-Android nor linkpoint-base carries
  any `ScriptRunning` reference, so no flat-viewer
  surface uses the wire; the builder was already vendored
  and the button, the send and the status are new shell
  work on it. No trunk file changed.
- The model (`quest/xr/VrScript.kt`): `scriptResetAvailable`
  — true exactly while the script lives in an object.
  An inventory script has no object running it, so there
  is nothing to reset. A reset needs no known running
  state — unlike the toggle, which must know which way
  to flip — so the button draws as soon as the object
  stands, before the running answer lands.
- The panel (`quest/xr/VrScriptPanel.kt`):
  `ScriptPanelHit.RunReset` + `ScriptPanelLayout
  .runResetButton` — the PREV rect's width, in the badge
  band at the left end (y 0.6406, 32 px at 512), mirroring
  the toggle at the right — clear of the centred badge
  line beside it (the longest badge, "STOPPED (MONO)",
  spans u 0.418..0.582 at 1024 wide), of the last text
  row above it, and of the footer below it — and `hitAt`
  gains the object: the reset is a hit only while an
  object stands, with or without an answer. The renderer
  draws the button in the footer's button shape, teal,
  as soon as the object stands; an inventory script draws
  no button at all, never a guessed one. `ScriptPanelState`
  gains `hasObject`, so the pixel cache re-renders the
  frame the reader opens on an object's script.
- The region connect (`quest/session/RegionConnect.kt`):
  `resetScript(objectId, itemId)` — a reliable
  `ScriptReset` on the circuit, false (and sending
  nothing) when not CONNECTED or with no circuit. There
  is no reply to a reset: the simulator restarts the
  script, and the caller re-asks `GetScriptRunning` for
  the fresh answer, which lands on the `onScriptRunning`
  listener.
- The activity wiring (`QuestVrActivity.kt`):
  `resetScript` — the reset for the open script in the
  open object, sent through the region connect; nothing
  is sent with no script open or no object, and no
  running answer is needed. A failed send reads
  "NOT CONNECTED" on the reader's status line. On a
  successful send the status reads "RESETTING..." until
  the re-asked running answer lands and clears it — the
  reply is the confirmation, never the send — and the
  badge follows the grid's fresh answer. The dispatch
  gains the `RunReset` arm, and the hit test rides
  `scriptResetAvailable(scriptObjectId)`. A tap before
  the reply lands re-sends the reset — the script is
  already restarting — so a double-tap can never
  flip-flop it. No new volatile: the reset reads the
  badge's own `scriptObjectId`, and the badge clears on
  every open and at the five close sites exactly as
  before.

## What is NOT here

- No reset for an inventory script: no object runs it, so
  there is nothing to restart — the reader draws no
  button at all, never a guessed one.
- No reply to a reset: `ScriptReset` carries none, so the
  re-asked running answer is the confirmation. A
  simulator that never answers leaves the reader reading
  "RESETTING..." until the wearer reopens the script or
  taps again, the mute seed's best-effort rule. Reopening
  re-asks; a re-tap re-sends the reset.
- No wire change, no trunk file changed: the builder was
  already vendored.
- First run on a Quest.

## Verification

Harness section 246: 8 checks; 3378 checks total, 0 failures,
exit 0, "M2 verify OK". The send (a reliable ScriptReset
with agent + session + object + item, 64 bytes); the wire
number (Low 246); the availability (true exactly while the
script lives in an object); the hit (the reset's centre
while an object stands, with or without an answer, never
without one); and the render (the teal reset button at the
left end of the badge band while an object stands and an
answer stands, while an object stands even before the
answer lands, none for an inventory script, and the reset
and the toggle together). The verify run passed on its
first complete pass. The Android compile + NDK compile +
host probes + M2 verify ride `verify.sh`, as usual —
the Dec 10, 2026 run: exit 0, "M2 verify OK". The saved
verify log is a partial capture: the tool-result capture
truncated the harness head, so the log holds from
mid-harness through the verdict; the exit code, the
verdict line and all eight section-246 PASS lines are in
it.

## Still owed

- First run on a Quest.
- The Asset Blacklist, per-account and persisted, only if Joe
  wants it (step-150 doc).

## Next

Unlisted — the editor chunk's named pieces are now done
(badge, toggle, reset: a script's source says whether it
runs, lets the wearer flip it, and lets the wearer restart
it, for the scripts inside objects); the next genuinely
workable M6 piece is the next run's call.
