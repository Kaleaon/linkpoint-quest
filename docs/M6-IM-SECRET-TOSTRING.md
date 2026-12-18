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

## Landing

Step landed Dec 18, 2026: remote
95c133c89ba15f718286c4a9a45e52b09e174b0f,
tree 0e3ca22cc6158fe0a97cab0be8b1ad3fc203b813
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
first run passed section 553 with one
unrelated connect timing flake
(connect falls back to GetMesh);
second run passed the harness (6609
total, section 553's 12 checks
included) and the Android compile
stage, then the native stage stopped
exit 127 — the NDK r27c tree is gone
from this VM (disk cleanup; no
download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
