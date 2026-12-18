# M6 step 501 — chat secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–500 redacted the login, core
login, crossing, region, login-form,
gaze, face, pose, keyboard, IM and
group types. The nearby-chat types still
exposed their text: a `ChatLine`
(`quest/xr/VrChat.kt`) printed it —
whispers included — a `ChatSend`
printed the unsent line (a whisper or a
script-channel command as readily as a
say), and the `ChatPanelState` snapshot
(`quest/xr/VrChatPanel.kt`) printed its
draft, the filter query the wearer
typed, and the wrapped message rows.
Any log, status word or bug report
interpolating one leaked that text.
The log nests `ChatLine`, so redacting
the line covers it; `describe()` still
renders the line for the wearer, as
before.

## What landed

- `ChatLine` overrides `toString` with
  the text standing `<redacted>`;
  sender, kind, own flag, timestamp and
  sender id stay.
- `ChatSend` overrides `toString` with
  the text standing `<redacted>`; kind,
  chat type and channel stay.
- `ChatPanelState` overrides `toString`
  with draft, filter query and wrapped
  rows standing `<redacted>`; counts
  and flags stay.
- The fields themselves are untouched,
  so the chat view, composer and
  rasterizer read the same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 555, 12 checks: the
line, send and panel words hide their
text and stand redacted with sender /
kind / channel / cursor while the
values still reach their fields; the
empty panel stands redacted; all three
overrides stand in source. No check
claims a message was read on a
headset.

## Landing

Step landed Dec 18, 2026: remote
f279f1f92c270e1187014448fafe132a08d1aee5,
tree f038544bf9275b8313d5f50480f534a46c8e36e1
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
first run passed section 555 with one
unrelated connect timing flake
(TeleportStart/Progress/Failed/Local
listeners); second run passed the
harness (6633 total, section 555's 12
checks included) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree
is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
