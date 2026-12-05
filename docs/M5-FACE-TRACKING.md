# M5 face-tracking evaluation, part 1 — capability probe + core model (landed Dec 5, 2026)

The first M5 chunk: the shell now knows, before any frame runs,
whether face tracking is live — and the core has the 70-weight
model the sampler and the avatar drive will feed on. Nothing here
has seen a live signal yet: no face tracker is created, no weights
are sampled, no face moves (that is steps 2–3). Everything remains
UNVERIFIED-ON-DEVICE until a real Quest Pro runs it.

## Evaluation findings (what the probe had to settle)

1. **The extension is `XR_FB_face_tracking2`, not v1.** The v2 API
   (`openxr.h` 1.1.65, the pin this repo builds against) carries 70
   blendshape weights (`XR_FACE_EXPRESSION2_COUNT_FB = 70`,
   `XrFaceExpression2FB` 0–69, tongue weights included); v1
   (`XR_FB_face_tracking`) carries 63. Meta's current face-tracking
   API for Quest Pro is v2. The shell enables v2 when the runtime
   enumerates it and never enables v1 — a runtime offering only v1
   reports face tracking ABSENT (the probe names v2 in its detail
   rather than silently running the older set). The host test pins
   this: `XR_FB_face_tracking` alone enables nothing.
2. **Visual only, never audio.** The v2 properties struct
   (`XrSystemFaceTrackingProperties2FB`) carries two support flags:
   `supportsVisualFaceTracking` (the face cameras) and
   `supportsAudioFaceTracking` (face motion inferred from the
   microphone). The attach reads only the visual flag. Audio face
   tracking is never enabled, never queried, and the core model
   labels audio-sourced weights (`FaceDataSource.AUDIO`) so a
   future sampler can refuse them — microphone-inferred motion
   must never leak into a camera face.
3. **Quest Pro only.** The face cameras are Pro hardware, the same
   gate as eye tracking (docs/EYE-TRACKING.md hardware table).
   Quest 2/3/3S resolve ABSENT on hardware before any extension
   fact is consulted.
4. **The eye-look weights are not gaze.** The v2 weight set
   includes `EYES_LOOK_*` (the face tracker's guess at where the
   eyes point). The gaze signal stays the eye-gaze interaction
   profile from the M3 path — sampled, clamped ±25°/±15°, and the
   only thing that drives `mEyeLeft` / `mEyeRight` and LookAt. No
   channel in the core model reads the eye-look weights, and
   `FaceExpressionState` has no gaze field at all. A harness check
   pins it: setting only the eye-look weights moves no channel.
   (The lid weights — `EYES_CLOSED_*`, `LID_TIGHTENER_*`,
   `UPPER_LID_RAISER_*` — are face data, not gaze data: blink
   joins the eye-bone drive at step 3, which is what
   EYE-TRACKING.md promised for M5.)

## What the attach does now

1. **Extension selection (native, `xr_session.cpp`).**
   `XR_FB_face_tracking2` joins the pinned capture list, last
   (eye gaze, hand tracking, body tracking, face tracking). Only
   enumerated extensions are enabled; the host test unit-checks
   the rule in both builds (all four in pinned order regardless
   of input order, face alone, v1 alone enables nothing).
2. **Support flag (native).** After `xrGetSystem`, the attach
   chains `XrSystemFaceTrackingProperties2FB` onto
   `XrSystemProperties` only when the extension is enabled, and
   reads `supportsVisualFaceTracking`. Best-effort like the other
   capture facts: a failed query leaves the facts unreported
   (`capture_known` false) and the attach still proceeds.
3. **Wire (JNI).** `nativeAttachRaw()` grew `String[13]` →
   `String[15]`: face enabled [13] + face supported [14], same
   `"1"` / `"0"` / `""` discipline. The Kotlin parser
   (`parseNativeAttach`) expects 15 fields; a 13-field array from
   an older native library degrades to loader-missing, never a
   partial answer (same rule as the 7 → 13 growth).
4. **Resolution (Kotlin, `quest/xr/CaptureCapabilities.kt`).**
   `resolveTrackingCapabilities` resolves `faceTracking` through
   the core `resolveCapability` helper: Quest Pro hardware gate,
   `XR_FB_face_tracking2` extension fact, `com.oculus.permission
   .FACE_TRACKING` permission read live at attach. The manifest
   declares the permission + `oculus.software.face_tracking`
   (required=false) — the feature spelling is Meta's
   face-tracking setup spelling, advisory, unverified on-device,
   same honesty as the hand/body spellings (docs/M3-CAPTURE.md).
   The activity shows `face …` in the capture line once attached.

## The core model (`core/tracking/FaceTracking.kt`)

- `FaceExpression`: the 70 blendshapes in the SDK's
  `XrFaceExpression2FB` order (index is the wire index — never
  reorder). `COUNT = 70`.
- `FaceWeights`: one frame's 70 weights (clamped 0..1 at intake;
  wrong-size arrays are null, never a partial face), `isValid`
  from the runtime, `dataSource` (VISUAL / AUDIO), and
  provenance — TRACKED only for a valid frame, DEFAULT otherwise
  (the never-upgrade rule: smoothing caps provenance, a source
  change does not blend at all).
- `FaceExpressionState`: the eight channels the avatar drive will
  consume — brow raise/lower, eyes closed, jaw drop, smile, lip
  pucker, cheek puff, tongue out — each the mean of its left/right
  pair. The full 70-weight vector stays available on
  `FaceWeights` for blendshapes the channels do not cover.
- Weights are consumed immediately and never stored beyond the
  frame that smooths them; they are never logged or reported —
  the same redaction rule as gaze (EYE-TRACKING.md rule 5,
  extended here by design).

## Verification

`hidden_files/verify.sh` — ProbeHarness section 40 (19 checks:
hardware gate, extension + permission names, resolution cases
incl. Quest 3 absent, refused permission, not-enumerated,
enabled-but-unsupported, no-facts, the 70-entry SDK order, clamp
+ wrong-size, invalid-frame provenance, neutral, channel
derivation, the eye-look-is-not-gaze pin, brow averaging,
smoothing provenance cap + source-change refusal, audio
labelling, and the session wiring: attach resolves face PRESENT,
reset clears) + the section-7b wire checks updated to 15 fields
(incl. the old-13-field degrade) + the host session test
(selection rule incl. v1-alone-enables-nothing, failed attach
reports no face facts) + android compile clean + NDK compile
clean (real + stub). The enablement + system-properties query
only run on a live runtime, so no host build can exercise them —
the selection rule is what this VM can prove, and the doc says so.

## Honest gaps (the next chunks)

- **Per-frame sampling is HERE (step 2, landed Dec 5, 2026 —
  docs/M5-FACE-SAMPLING.md).** One visual-only
  `XR_FB_face_tracker2FB` is created at session begin and read
  once per frame at the frame loop's predicted display time; the
  pure-Kotlin `FaceSampler` smooths the 70 weights (invalid
  frames dropped, audio refused), and the frame loop mirrors
  `lastFace`. The capabilities say what *could* be captured;
  now something is captured — but no face moves yet.
- **The avatar drive is HERE (step 3, landed Dec 5, 2026 —
  docs/M5-FACE-DRIVE.md).** Bento facial bones from the weights
  — blink / lid state joining the eye-bone drive (the
  EYE-TRACKING.md promise) — with the same opt-in + indicator +
  off-means-off privacy rules as eye tracking (the drive only
  runs on a valid, visual, TRACKED frame; the in-viewer toggle
  itself is still Joe's open question #1).
- **No in-viewer toggle yet.** The OS permission is read; the
  in-viewer face-tracking toggle (default off, proposed — Joe to
  confirm, same open question as eye tracking) is still owed,
  alongside the privacy re-check before any distribution.
- **Social (the other half of M5) is not started.** Presence,
  nameplates and the face-driven social cues in-world are
  separate chunks after the face pipeline proves out.
