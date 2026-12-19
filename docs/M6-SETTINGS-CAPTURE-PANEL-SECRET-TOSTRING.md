# M6 step 523 — settings / capture panel secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–522 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, notes, notecard,
inventory, landmark, teleport-history,
saved-account, radar, mute-list,
object-inspect, pay, transactions,
objects, parcel, estate, media, wear,
outfit, animation, gesture, worn-mesh,
attachment-texture, render-plan,
xr / scene-draw, native-bridge facts /
session, build-config / friends,
group / inventory panel and chat / IM
panel types. This step surveyed the
settings / capture panel types named
next. That area was mostly settled:
the capture settings state, indicator
dot / plan, gaze pose and solved frame
were redacted at steps 495 / 518.
What still leaked there was the audio
settings panel state, printing its
status, music, media and action lines
whole plus its hover, and the panel
pose / layer, printing the head-locked
position and orientation. With that
area otherwise clean, the next
remaining shell area in the same
spirit — the remaining panel states —
carried the rest: the script-question
entry (object and owner names), its
queue and panel state, the sit panel
with the sit camera offsets and the
walk-to-sit seat position nested in
it, the texture preview panel (title
and status), the script reader panel
(title, source text, status and filter
query), and the login field window,
whose shown slice can be the
password's. Judged public and left
alone, on the standing precedents:
`CapturePermissions` and
`VrAudioSettings` (flags and volumes,
the step-514 volume precedent),
`VrAlwaysRun` (one flag), `VrDerender`
(an id set), `VrPanelGeometry`,
`PanelRect` and `Rgb` (fixed geometry
/ palette), `NameplatePixels`
(dimensions; the byte array prints an
identity, never content),
`MediaControlsPanelRow` (fixed state
label and volume), the
script-permission pick lines (fixed
catalogue labels and bits),
`ScriptQuestionAnswer` and `VrSitState`
(ids, pose and stamp), the enums, and
the non-data panel classes. Shell-owned
files only, so no SEAM entry is owed;
no vendored trunk type is touched (the
script run status and texture stand as
presence in their shell wrappers).

## Change

- Twelve new overrides:
  `AudioSettingsPanelState` its status
  lines redacted and hover as presence
  (settings flags / volumes stay);
  `VrPanelPose` / `VrPanelLayer` the
  head-locked pose redacted (size and
  index stay); `ScriptQuestionEntry`
  object and owner names redacted, its
  queue the entries as a redacted count
  and its panel state entry / hover as
  presence, status redacted, pick lines
  as a redacted count; `SitCamera` its
  offsets and `WalkToSitState` its seat
  position redacted, `SitPanelState`
  its hover as presence and status
  redacted; `TexturePreviewPanelState`
  title and status redacted, texture /
  hover as presence; `ScriptPanelState`
  title, status and filter query
  redacted, text / hover / run status
  as presence; `LoginFieldWindow` its
  shown slice redacted.
- Ids, timestamps, counts, modes,
  page, flags and volumes stay. The
  fields themselves are untouched, so
  the panels and wire paths read the
  same values.

## Verification

Harness section 577, 8 checks: every
word hides its values and stands
redacted with counts / kinds / flags
while the values still reach their
fields; a list of the types hides
every value; all twelve overrides
stand in source. No check claims a
settings or panel action ran on a
headset.

## Landing

Step landed Dec 19, 2026: remote
74f0889b03e670b693dd9e3f91636514defb8138,
tree 9a16400e820c9d6a0731119bfcafadc5fec34f1e
verified local = remote, sync gate
OK, standing 422 on ref-create,
patch_ref 200, head re-read
separately. Verify: first fixed
verify.sh run passed section 577 with
one stale login-form override-count
check (updated); second harness all
PASS (6914 checks) + Android compile
passed, native exit 127 (NDK gone).
This step touches no native code.
UNVERIFIED-ON-DEVICE.
