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

Step landed Dec 18, 2026: remote and
tree recorded in the follow-up docs
commit. Verify: the harness and the
Android compile stage cover this step;
the native stage stops exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it are the ones that matter; the
native check is owed once an NDK
stands again. UNVERIFIED-ON-DEVICE.
