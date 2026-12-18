# M6 step 500 — group secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–499 redacted the login, core
login, crossing, region, login-form,
gaze, face, pose, keyboard and IM
types. The group-chat types still
exposed private conversation: a
`GroupLine` (`quest/xr/VrGroupSession.kt`)
printed its text, a `GroupSend` printed
the unsent reply, and the
`GroupPanelState` snapshot
(`quest/xr/VrGroupPanel.kt`) printed its
draft, the filter queries the wearer
typed, and the wrapped message rows.
Any log, status word or bug report
interpolating one leaked a private
conversation. Sessions and the log nest
`GroupLine`, so redacting the line
covers them; `describe()` still renders
the line for the wearer, as before.

## What landed

- `GroupLine` overrides `toString` with
  the text standing `<redacted>`;
  sender, own flag, timestamp and
  sender id stay.
- `GroupSend` overrides `toString` with
  the text standing `<redacted>`;
  session and group ids stay.
- `GroupPanelState` overrides `toString`
  with draft, filter query, log filter
  query and wrapped rows standing
  `<redacted>`; mode, group, counts and
  flags stay.
- The fields themselves are untouched,
  so the session view, composer and
  rasterizer read the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 554, 12 checks: the
line, send and panel words hide their
private text and stand redacted with
sender / ids / mode while the values
still reach their fields; the empty
panel stands redacted; all three
overrides stand in source. No check
claims a message was read on a
headset.
