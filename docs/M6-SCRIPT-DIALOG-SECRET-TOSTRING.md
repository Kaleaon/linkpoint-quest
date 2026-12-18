# M6 step 503 — script-dialog secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–502 redacted the login,
capture, keyboard, IM, group, chat and
stored-log types. The script-dialog
types still exposed their text: a
`ScriptDialogEntry`
(`quest/xr/VrScriptDialog.kt`) printed
the script's message and its button
labels, a `ScriptDialogAnswer` printed
the chosen label, and a
`ScriptDialogPanelState`
(`quest/xr/VrScriptDialogPanel.kt`)
printed the unsent textbox draft, the
typed message-filter query, and a
status line that can embed that query
(`dialogFilterStatus`). Any log, status
word or bug report interpolating one
of them — or the queue holding the
entries — leaked script content
addressed to the wearer and text the
wearer had typed but not sent.

## What landed

- `ScriptDialogEntry` overrides
  `toString` with the message and the
  button labels standing `<redacted>`
  (the button count stays); object id,
  object / owner names, channel and
  seq stay.
- `ScriptDialogAnswer` overrides
  `toString` with the label standing
  `<redacted>`; object id, channel and
  button index stay.
- `ScriptDialogPanelState` overrides
  `toString` with the draft, filter
  query and status standing
  `<redacted>`; the nested entry stands
  redacted through its own override,
  cursor / page / hover / error flag
  stay.
- The fields themselves are untouched,
  so the panel, the filter and the
  ScriptDialogReply / textbox-chat wire
  read the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 557, 12 checks: all
three words hide their text and stand
redacted with ids / counts while the
values still reach their fields; the
queue word and a list of the types hide
every text; all three overrides stand
in source. No check claims a dialog was
answered on a headset.

## Landing

Step landed Dec 18, 2026: remote
PENDING.
UNVERIFIED-ON-DEVICE.
