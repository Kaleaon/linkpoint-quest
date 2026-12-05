# Eye tracking for avatars — design (v0.1, Dec 3, 2026)

Joe's founding requirement for linkpoint-quest: **we need the eye
tracking for avatars.** This doc pins what that means, what hardware
can do it, and the privacy rules that are part of the feature.

## Hardware truth (do not blur this)

| Headset | Eye tracking | Face tracking |
|---|---|---|
| Quest Pro | **Yes** — eye-tracking cameras | **Yes** |
| Quest 3 / 3S | No | No |
| Quest 2 | No | No |
| Quest 1 | No | No |

Eye tracking ships for Quest Pro first. On every other Quest the
viewer uses head-gaze (below) and says so in its settings — it never
presents head direction as eye tracking.

## What the gaze drives

1. **The wearer's own avatar, locally:** Bento eye bones
   (`mEyeLeft` / `mEyeRight`) rotated from the combined gaze
   direction, clamped to natural eye rotation (about ±25° horizontal,
   ±15° vertical from head-forward — eyes move less than people
   think, and unclamped gaze reads as a doll). Saccades are passed
   through (they are what makes eyes look alive); a light smoothing
   on fixations only, never a laggy low-pass on everything. Blink /
   lid state joins this when the runtime exposes it (Quest Pro face
   tracking, M5 evaluation).
2. **The avatar as others see it:** the grid's LookAt. Second Life's
   protocol already carries a look-at point for each agent — other
   viewers use it to orient an avatar's head/eyes. The shell turns
   the gaze ray into a world-space LookAt target (ray ∩ scene, or a
   point at a natural focus distance when the ray hits nothing) and
   hands it to the core. **That core surface does not exist yet:**
   a gaze/LookAt verb lands in `linkpoint-base` commonMain first
   (with the protocol's own throttling — LookAt updates are rate-
   limited by the grid, and the core, not the shell, owns that
   rate), then this shell consumes it.
3. **Not the camera.** Gaze never moves the wearer's view. (Eye-
   tracked foveated rendering on Quest Pro is a rendering-side bonus
   the runtime provides; it is not avatar eye tracking and is not
   what this feature is about.)

## Capture path

- OpenXR eye-gaze interaction profile (`/interaction_profiles/ext/eye_gaze_interaction`)
  with `XR_EXT_eye_gaze_interaction`, giving a combined gaze pose
  per frame; Meta's eye-tracking runtime support / permissions are
  used where the standard path needs them on Horizon OS.
- Capability is **detected, not assumed**: the M1 probe reports
  `eye_tracking = present | absent | permission-denied` as three
  distinct states. Absent hardware, a missing extension and a
  refused permission are different facts and the UI says which one
  it is.
- Gaze pose is sampled in the frame loop and consumed immediately
  (bones + LookAt). It is **never buffered to disk, never logged,
  never put in a bug report** — the family diagnostics redactor
  treats gaze as it treats credentials: it does not leave the device
  in any report, in any form.

## Privacy rules (part of the feature — Joe-visible, not buried)

1. **Opt-in, twice over:** the Horizon OS eye-tracking permission
   AND an in-viewer toggle, default **off**. Either one off = no
   capture, at all.
2. **Visible state:** a persistent, glanceable indicator while eye
   tracking is live (in the wrist/panel UI), the same honesty rule
   as a recording light.
3. **Local only:** the only thing that leaves the headset is the
   avatar LookAt the grid protocol already carries for every agent
   — the same data a desktop viewer sends from mouse-look. Raw gaze
   samples, fixation history and calibration data never leave.
4. **Off means off:** disabling stops capture the same frame, drops
   any in-flight sample, and reverts the avatar to head-gaze.
5. **No inference features:** no attention analytics, no "what did
   they look at" history, no gaze-based advertising surface — none
   of that is built, in any milestone.

## Fallback: head-gaze

Without eye tracking (hardware absent or permission off), LookAt
follows the head pose — the avatar looks where its wearer faces.
Eye bones stay neutral/animated by the core's normal idle behaviour.
This is the Quest 2 / 3 / 3S experience and it is a first-class
path, not an error state.

## Open questions for Joe

1. Default for the in-viewer toggle after the OS permission is
   granted: this doc says opt-in default off — confirm or flip.
2. Should LookAt-from-gaze be separately toggleable from local eye
   bones (see my own eyes move vs others see me look)? Cheap to
   split; Joe's call.
3. Quest Pro access: is there a Pro in reach for M3 verification,
   or does M3 land UNVERIFIED-ON-PRO until one is?

## Status (Dec 5, 2026 — docs/M5-CAPTURE-TOGGLE.md)

The in-viewer toggle is built: three toggles (eye bones, eye
LookAt, face) on the login panel's capture view, proposed default
all off, each resolved against the probed capability so an absent
or permission-denied source forces its toggle off. Open questions
#1 and #2 above are still Joe's to rule on — the build
implements the proposal, it does not decide it. The LookAt toggle
has nothing to gate yet (the LookAt half of Layer 1 egress still
waits on the base gaze→LookAt surface), and the persistent
in-world indicator (rule 2 above) is still owed — the capture
view + the Enter VR status message are the indicator while the
panel is up; after login the panel hides and the wearer has no
glanceable capture state in-world yet.
