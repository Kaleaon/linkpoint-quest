# M5 face-tracking evaluation, part 4 — the in-viewer capture toggle + live indicator (landed Dec 5, 2026)

The fourth M5 chunk: the wearer can now turn eye tracking and
face tracking on and off from inside the headset — and see what
is actually driving their avatar. Until this step the drives ran
whenever a valid frame existed; now they run only when the wearer
opted in *and* the headset can actually do it. Everything remains
UNVERIFIED-ON-DEVICE until a real Quest (Pro, for the eye/face
paths) runs it.

## What it is

Three separate toggles, one per capture-driven output:

| Toggle | When on | When off |
|---|---|---|
| Eye bones | Gaze rotates `mEyeLeft` / `mEyeRight` | Identity eyes, DEFAULT provenance — head-gaze |
| LookAt | Gaze feeds the grid LookAt other residents see | No gaze LookAt (the LookAt half itself still waits on the base surface — docs/M3-EGRESS-LAYER1.md) |
| Face | Face weights become Bento facial bones | No face bones — the face stays neutral |

The split answers EYE-TRACKING.md open question #2
structurally (bones vs LookAt are separately toggleable — cheap
to split, and now split); Joe still rules on whether the split
stays, and on open question #1 — the default. The default in the
model is **all off** (the doc's proposed opt-in default, Joe to
confirm or flip). A first run, or a build that predates a toggle,
never opts the wearer in: a missing stored key reads as off.

## The model — `core/tracking/CaptureToggles.kt`

Pure Kotlin, no Android imports. `CaptureToggles(eyeBones,
eyeLookAt, face)` with `DEFAULT` (all off) and `ALL_ON` (the
no-policy path existing callers keep). The stored value is the
wearer's preference; `effective(capabilities)` resolves it against
the probed three-state facts — an eye toggle needs eye tracking
PRESENT, the face toggle needs face tracking PRESENT. Absent
hardware, a missing extension, or a refused OS permission forces
that toggle off whatever the wearer stored, so a toggle flipped
on a Quest 2/3/3S stays off with the reason visible. Persistence
is three booleans in SharedPreferences (`capture.eyeBones`,
`capture.eyeLookAt`, `capture.face`) — `toPrefs` / `fromPrefs`
round-trip them, and the model never carries gaze or face data,
so the stored values are safe to persist and to print.
`describe()` is the one-line status summary ("Eye on · LookAt
off · Face off").

## Gating — the same frame the toggle flips

The frame loop reads the effective toggles once per iteration
(`togglesProvider`, null = no policy = ALL_ON) and gates three
places:

1. **The sampler** (`CaptureSampler.sampleFrame(..., captureEye)`):
   eye toggle off drops the gaze in the solver — the solved frame
   carries no gaze, so the drive reverts to head-gaze — and resets
   the gaze OneEuro filters, so a re-enable starts clean instead
   of resuming a stale filtered value. The native sample still
   polls the eye-gaze action as part of the shared per-frame call
   (body + hands ride the same call) — the gaze is dropped before
   it becomes a pose, never consumed, never logged; a native-side
   skip of the action is a follow-up.
2. **The face sample** (`FrameLoop` step 6c): face toggle off
   means the tracker is not read at all this frame, and any
   in-flight face is dropped (`lastFace = null`) — so nothing
   stale can drive the face while the toggle is off. Not counted
   as a sample failure: nothing failed.
3. **The drive** (`LocalAvatarDrive.drive(frame, face, toggles)`):
   eye bones drive only when `eyeBones` is on, face bones merge
   only when `face` is on. The LookAt toggle does not change this
   call — LookAt is grid egress, not a local bone. The default
   `ALL_ON` keeps the old behaviour for callers that predate the
   toggle (and for the harness sections that do); the frame loop
   passes the wearer's effective toggles.

## The in-viewer UI — the capture view on the login panel

The login panel's CAPTURE button (top-right, clear of the centred
title — no existing rect moved) switches the panel to the
capture-settings view: the same quad swapchain, the same panel
geometry, the same laser + trigger-click pointer, the same
view-switching discipline as the VR keyboard (M4 step 5). DONE
returns to the form. The view closes wherever the panel dies
(Enter VR, login success, session teardown) — the toggles stand,
they are stored, not panel state.

`CaptureSettings.kt` (pure Kotlin, mirrors `VrKeyboard.kt`):
`CaptureSettingsLayout` owns the three row rects + DONE in panel
fractions (the single source of truth for the pixels and the hit
test); `CaptureSettingsState` carries the stored toggles + the
probed capabilities + hover + status; `toggleEyeBones` /
`toggleEyeLookAt` / `toggleFace` flip one toggle — or return the
toggles unchanged when the capability is not PRESENT, so a press
on a row the headset cannot do is a refusal, never a silent on.
The rasterizer draws each row as checkbox + label + description
("MY EYES MOVE MY AVATAR" / "OTHERS SEE WHERE I LOOK" / "MY FACE
MOVES MY AVATAR") + the state at the right edge: ON in teal, OFF
plain, NO HEADSET / NO PERMISSION when the row cannot be turned
on (an unavailable row draws the outline only, so it reads as
dead). A refused press puts the reason on the view's status line
("NOT AVAILABLE ON THIS HEADSET" / "ENABLE IT IN HORIZON OS
SETTINGS"); a flip confirms ("EYE BONES ON") and persists
immediately (SharedPreferences, booleans only).

The activity (`QuestVrActivity`) loads the stored toggles at
startup, hands the frame loop `togglesProvider = {
effectiveCaptureToggles() }`, and routes panel clicks: CAPTURE
opens the view, rows flip, DONE closes. The keyboard and the
capture view are mutually exclusive — opening one closes the
other.

## The live indicator

Two places, both honest about the toggle:

- **In VR, the capture view itself** — it shows each toggle's
  stored state next to its capability, every time it is opened.
- **The Enter VR status message** — "Face live." now means the
  face sampler exists *and* the face toggle is effectively on; a
  sampler with the toggle off reads "Face off (toggle).", and the
  line closes with the toggle summary ("Toggles: Eye off ·
  LookAt off · Face off."). The flat status view always shows
  what is actually driving the avatar.

Still owed: a persistent in-world indicator after login (the panel
hides on login — "the world is the UI then" — so the wearer has no
glanceable capture state in-world yet). That needs a world HUD
element and is the follow-up; the panel view + status message are
the indicator while the panel is up.

## Privacy — the same family as eye tracking

- Off means off (EYE-TRACKING.md rule 4): a flip takes effect the
  same frame at all three gates — the gaze is dropped in the
  solver, the face tracker is not read, the in-flight face is
  dropped, and the avatar reverts to head-gaze / neutral face.
- The toggles are three booleans — no gaze or face data is ever
  persisted, logged, or reported. The status line carries states
  only.
- A toggle on a headset without the hardware, or with the OS
  permission refused, stays off and says why — the viewer never
  presents a capture source it does not have.

## Verification (host — no runtime, no headset)

- ProbeHarness section 43 (27 checks): the proposed default is
  all off; ALL_ON is all on; effective gates each toggle on
  absent / permission-denied capabilities and keeps all three on
  when both are PRESENT; prefs round-trip both ways and missing
  keys default to off; describe names the three states; the drive
  leaves identity DEFAULT eyes when the eye toggle is off and
  drives them when it is on; the face toggle off drives no face
  bones even with a face frame; the LookAt toggle off does not
  change the local eye drive; the sampler drops the gaze when the
  eye toggle is off (body still solves) and keeps it when on;
  re-enabling after off starts the gaze filter clean (60° gaze
  clamps to 25° on the first frame back); the frame loop flips
  off mid-run (face dropped, eyes reverted, same frame) and back
  on (driving resumes); the capture layout rects are inside the
  panel and do not overlap; itemAt hits each row centre and DONE
  and misses the gaps / title / hint / edges; toggle flips are
  refused without PRESENT and the three toggles are separate; the
  unavailable reason names the state; the rasterizer returns
  width×height×4 RGBA at any size, draws the title, wears the
  teal X on an ON row and the box fill on an OFF row, names the
  reason on an unavailable row and draws no box fill there; the
  form's fieldAt hits the CAPTURE button and the form draws it
  teal.
- Android compile clean + NDK compile clean (real + stub).

## Honest gaps (owed, not hidden)

- **The default is still Joe's call.** All off is the proposal
  (SCOPE.md open question #1, shared with eye tracking); until
  he rules, the viewer ships opt-in.
- **The LookAt toggle has nothing to gate yet.** The LookAt half
  of Layer 1 egress is still blocked on the base gaze→LookAt
  surface (linkpoint-base remote main unchanged at `f251ca87`);
  the toggle is stored, resolved, and shown — when the LookAt
  half lands, it consults `effective().eyeLookAt`.
- **No persistent in-world indicator after login.** The panel
  hides on login; the capture state is glanceable only while the
  panel is up (capture view + Enter VR status message). A world
  HUD element is the follow-up.
- **The native sample no longer polls the eye-gaze action**
  when both eye toggles are off — the native-side skip landed
  Dec 5, 2026 (docs/M5-EYE-GAZE-SKIP.md): the gaze is skipped
  at the locate, not merely dropped in the solver.
- **Social (the other half of M5) is not started.** Presence,
  nameplates and the face-driven social cues in-world are
  separate chunks after the capture pipeline proves out.
- **Nothing here has seen a live signal.** All of the above is
  host-verified against canned wires and fakes.
  UNVERIFIED-ON-DEVICE until a real Quest (Pro, for the eye/face
  paths) runs it.
