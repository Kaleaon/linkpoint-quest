# M6 step 518 — xr / scene-draw secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–517 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, avatar-notes,
notecard, inventory, landmark,
teleport-history, saved-account,
radar, mute-list, object-inspect, pay,
transactions, objects, parcel, estate,
media, wear, outfit, animation,
gesture, worn-mesh, attachment-texture
and render-plan types. This step
surveyed the xr / scene-draw types
named next. The vendored trunk's
`Vec3` / `Quat` print coordinates, so
every shell type nesting them leaked
pose or position, and the rest leaked
their own values: `SolvedFrame` the
solved pose whole and gaze,
`CaptureSettingsState` the calibration
yaw, hover and status word,
`CaptureIndicatorDot` / `Plan` the
head-locked dot centres,
`PanelRayHit` / `PanelClick` the hit
and click UVs, `PanelLaser` /
`PanelPointerState` / `PanelLaserPlan`
the laser endpoints and hit whole,
`XrControllerSample` the trigger /
grip floats and stick axes,
`XrHandSample` / `XrBodySample` the
joint samples whole, `XrSampleFacts`
the reason and gaze / controllers /
hands / body whole, `StereoHeadPose`
the FOV angles (trunk `XrFov`) and eye
poses, `XrFrameView` /
`XrFrameViewsFacts` the located pose,
FOV and reason, `TouchHand` the stick
axes, `LocomotionIntent` the yaw
offset and move magnitude,
`RigPlacement` the avatar's region
position, and `QuestProbeReport` the
headset model, manufacturer, runtime
word and detail. Any log, status word
or bug report interpolating one of
them leaked where the wearer stands,
where they point and look, and what
headset they wear. Already redacted,
left alone: `GazePose`, `FaceFrame`,
`BoneDrive`, `LocalAvatarPose`, the
resident / nameplate / presence types,
the mute-list seed / result and
`LoginFormState`. Judged public and
left alone: `CapturePermissions`
(flags), `StereoViewport` /
`FrustumPlanes`, `PanelRect` / `Rgb` /
`LoginFormHover` (panel geometry),
`NameplatePixels` (byte-array
identity), `XrSwapchainView` / `Image`,
`StereoEyePose` / `StereoEyeFrame` /
`StereoFrame` (array identities,
viewport, render scale), `XrSamplePose`
and the hand / body joint samples
(array identities and validity flags),
`TouchState` (nests the now-redacted
`TouchHand` and a timestamp), the
enums / layouts, `ArmSide` / `LegSide`
(private joint-id tables), and the
non-data draw classes, which carry no
generated toString. Shell-owned files
only, so no SEAM entry is owed; the
vendored trunk's `Vec3` / `Quat` /
`XrFov` / `XrProbeResult` /
`TrackedPose` / `PoseCalibration`
records are untouched, their shell
wrappers redacted.

## Change

- `SolvedFrame` stands the pose as a
  redacted joint count and the gaze as
  redacted presence; sample time stays.
- `CaptureSettingsState` stands
  calibration and status `<redacted>`
  and hover as redacted presence;
  toggles, capabilities and the error
  flag stay.
- `CaptureIndicatorDot` stands centre,
  rotation and scale `<redacted>`;
  kind stays. `CaptureIndicatorPlan`
  stands the dots as a redacted count.
- `PanelRayHit` stands UV, distance
  and point `<redacted>`; `PanelClick`
  the UV, hand and sample time staying.
- `PanelLaser` stands both endpoints
  `<redacted>`; `PanelPointerState`
  stands hit, laser and last click as
  redacted presence, hovering, hand,
  click count and sample time staying;
  `PanelLaserPlan` stands centre,
  rotation and scale `<redacted>`.
- `XrControllerSample` stands poses,
  trigger / grip floats and stick axes
  `<redacted>`; buttons stay.
- `XrHandSample` / `XrBodySample`
  stand the joints as redacted counts
  (and the wrist orientation
  `<redacted>`); validity flags stay.
- `XrSampleFacts` stands the reason
  and the gaze / controller / hand /
  body sample `<redacted>`; kind,
  result code and timestamp stay.
- `StereoHeadPose` stands position,
  orientation and both FOVs
  `<redacted>` and the eye poses as
  redacted presence; predicted time
  stays.
- `XrFrameView` stands position,
  orientation and FOV `<redacted>`,
  validity flags staying;
  `XrFrameViewsFacts` stands the head
  pose and reason `<redacted>` and the
  views as a redacted count, kind,
  validity flags and result code
  staying.
- `TouchHand` stands the stick axes
  `<redacted>`, buttons staying;
  `LocomotionIntent` stands the yaw
  offset and move magnitude
  `<redacted>`, control flags, flying /
  jump flags and sample time staying.
- `RigPlacement` stands the avatar
  position and frame offset
  `<redacted>`.
- `QuestProbeReport` stands headset
  model, manufacturer, runtime word
  and detail `<redacted>`; the
  eye-tracking capability stays.
- The fields themselves are untouched,
  so sampling, solving, pointing and
  drawing read the same values.

## Verification

Harness section 572, 14 checks: every
word hides its values and stands
redacted with counts / flags while the
values still reach their fields; a
list of the types hides every value;
all twenty overrides stand in source.
No check claims a frame was drawn on
a headset.

## Landing

Step landed Dec 19, 2026: remote
27d8026e6914007c161a9695d0b45236d4dca946,
tree 7221c1dde1ead55d6ddf7e98ca75cced39b002f2
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
the first fixed verify.sh run passed
section 572's 14 checks, with one
unrelated timing flake (connect failed
re-enter) and one stale step-495 check
expecting the old nested-gaze word
(updated to the new redacted-presence
word); the second run passed the
harness whole (6866 total) and the
Android compile stage, then the native
stage stopped exit 127 — the NDK r27c
tree is gone from this VM (disk
cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering it
passed; the native check is owed once
an NDK stands again.
UNVERIFIED-ON-DEVICE.
