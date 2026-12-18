# M6 step 498 — keyboard secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–497 redacted the login, core
login, crossing, region, login-form,
gaze, face and pose types. The VR
keyboard types still exposed what the
wearer types: `VrKeyboardState`
(`quest/xr/VrKeyboard.kt`) says in its
own doc that the state is never logged,
yet its generated word printed the
value — the login password, the MFA
code, or a media page's mirrored
password. `KeyboardEditResult` printed
the whole edited text the same way, and
`VrKeyboardEdit.Char` printed the typed
character, one password character at a
time. Any log, status word or bug
report interpolating one leaked it.

## What landed

- `VrKeyboardState` overrides `toString`
  with the value standing `<redacted>`;
  field, cursor, shift, symbols, hover,
  status, status error and masked stay.
- `KeyboardEditResult` overrides
  `toString` with the text standing
  `<redacted>`; the cursor stays.
- `VrKeyboardEdit.Char` overrides
  `toString` with the character standing
  `<redacted>`.
- The fields themselves are untouched,
  so typing, masking and the rasterizer
  read the same values as before.
- Shell-owned file only, so no SEAM
  entry is owed.

## Verification

Harness section 552, 12 checks: the
password and MFA keyboard words hide
their values and stand redacted with
the field and cursor while the values
still reach their fields; the edit
result hides its text and stands
redacted with the cursor; the Char edit
hides its character; the empty word
stands redacted; all three overrides
stand in source. No check claims a key
was pressed on a headset.

## Landing

Step landed Dec 18, 2026: remote
b45b6b4c413da8889f3d330d6f3a5b09d0e29120,
tree e466d08207def979911c3b9e9ca51a95c6a2b779
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
first run passed section 552 with one
unrelated connect timing flake (kick
mid-handshake); second run passed the
harness (6597 total, section 552's 12
checks included) and the Android
compile stage, then the native stage
stopped exit 127 — the NDK r27c tree
is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands
again. UNVERIFIED-ON-DEVICE.
