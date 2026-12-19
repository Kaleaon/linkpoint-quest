# M6 step 505 — teleport invitation secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–504 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog and
friendship types. The teleport
invitation types still exposed their
text: a `TeleportLureEntry`
(`quest/xr/VrTeleportLure.kt`) printed
the lure's private message, a
`TeleportRequestEntry`
(`quest/xr/VrTeleportRequest.kt`)
printed the request's message, a
`TeleportRequestSend` printed the
unsent request message, and both
`LurePanelState`
(`quest/xr/VrTeleportLurePanel.kt`)
and `TeleportRequestPanelState`
(`quest/xr/VrTeleportRequestPanel.kt`)
printed a status line plus the typed
list filter query and the typed
message filter query. Any log, status
word or bug report interpolating one
of them — or either log holding the
entries, or a `LureSend` wrapping a
lure — leaked private text addressed
to the wearer and text the wearer had
typed but not sent.

## What landed

- `TeleportLureEntry` overrides
  `toString` with the text standing
  `<redacted>`; session / sender ids,
  sender name and answer state stay.
  `VrLureLog` and `LureSend` inherit
  the redaction through the entry.
- `TeleportRequestEntry` overrides
  `toString` with the text standing
  `<redacted>`; sender id, sender name
  and answer state stay.
  `VrTeleportRequestLog` inherits the
  redaction through the entry.
- `TeleportRequestSend` overrides
  `toString` with the message standing
  `<redacted>`; the recipient id stays.
- `LurePanelState` and
  `TeleportRequestPanelState` override
  `toString` with the status and both
  filter queries standing `<redacted>`
  and the listed entries as a redacted
  count; the open entry stands
  redacted through its own override,
  mode / counts / pages / hover /
  error flag stay.
- The fields themselves are untouched,
  so the panels, the filters and the
  TeleportLureRequest / dialog-26
  request wire read the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 559, 17 checks: all
five words hide their text and stand
redacted with ids / counts while the
values still reach their fields; both
log words, the lure-send word and a
list of the types hide every text;
all five overrides stand in source.
No check claims an invitation was
answered on a headset.

## Landing

Step landed Dec 18, 2026: remote
PENDING.
UNVERIFIED-ON-DEVICE.
