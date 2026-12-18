# M6 step 499 — IM secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–498 redacted the login, core
login, crossing, region, login-form,
gaze, face, pose and keyboard types.
The 1:1 instant-message types still
exposed private conversation: an
`ImLine` (`quest/xr/VrInstantMessage.kt`)
printed its text, an `ImSend` printed
the unsent reply, and the
`ImPanelState` snapshot
(`quest/xr/VrImPanel.kt`) printed its
draft, the filter queries the wearer
typed, and the wrapped message rows.
Any log, status word or bug report
interpolating one leaked a private
conversation. Threads and the log nest
`ImLine`, so redacting the line covers
them; `describe()` still renders the
line for the wearer, as before.

## What landed

- `ImLine` overrides `toString` with
  the text standing `<redacted>`;
  sender, own flag and timestamp stay.
- `ImSend` overrides `toString` with
  the text standing `<redacted>`;
  recipient id and name stay.
- `ImPanelState` overrides `toString`
  with draft, filter query, log filter
  query and wrapped rows standing
  `<redacted>`; mode, peer, counts and
  flags stay.
- The fields themselves are untouched,
  so the thread view, composer and
  rasterizer read the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 553, 12 checks: the
line, send and panel words hide their
private text and stand redacted with
sender / recipient / mode while the
values still reach their fields; the
empty panel stands redacted; all
three overrides stand in source. No
check claims a message was read on a
headset.
