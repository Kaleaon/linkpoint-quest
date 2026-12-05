# M5 face-tracking evaluation, part 6 — the native-side eye-gaze action skip (landed Dec 5, 2026)

The sixth M5 chunk: when the wearer has no eye consumer on —
both eye toggles off — the native sampler now skips the eye-gaze
action entirely. Until this step the native sample still polled
the eye-gaze action on every frame and the Kotlin solver dropped
the gaze afterwards; the gaze was never consumed, never logged,
but it was still read from the runtime. Now off means the runtime
is never even asked. Everything remains UNVERIFIED-ON-DEVICE
until a real Quest (Pro, for the eye path) runs it.

## What it is

One boolean rides the whole sample path, from the frame loop down
to the native locate:

- `CaptureToggles.capturesEye` — the eye-capture gate, derived in
  the model so the rule lives in one place: true when **either**
  eye toggle is on. The local eye-bone drive needs the gaze, and
  the grid LookAt egress needs it too (when its half lands —
  docs/M3-EGRESS-LAYER1.md); both off means no consumer, so no
  capture. The drive still gates the eye bones on `eyeBones`
  alone: a LookAt-only gaze never moves the local eyes.
- The frame loop passes `toggles.capturesEye` as `captureEye` to
  `CaptureSampler.sampleFrame` (step 6b, read once per iteration
  with the rest of the toggles, so a flip takes effect the same
  frame).
- The sampler passes it to `NativeXrSample.sample(displayTimeNs,
  sampleEye)`, which passes it through the bridge to
  `nativeSampleRaw(displayTimeNs, sampleEye)`.
- The native `sample_xr_capture(display_time_ns, sample_eye)`
  skips the `locate_action_pose` for the gaze when `sample_eye`
  is false. The gaze fields stay at their default — invalid,
  zeros — so the JNI wire is still exactly 377 fields and the
  Kotlin parser needs no special case: a skipped gaze parses as
  an invalid gaze, which the solver already treats as head-gaze.
  The action-set sync still runs (the controllers ride the same
  call); only the gaze locate is skipped. The controllers, hands
  and body sample exactly as before.

The default at every layer is true: `XrSampleBridge.sample`
defaults `sampleEye` to true, and the sampler's `captureEye`
defaults to true, so a caller that predates the gate samples the
eye exactly as before.

## The two gaze paths, kept straight

| Toggles | Native sample | Solved frame | Local eyes |
|---|---|---|---|
| Eye bones on | gaze located | gaze carried | driven |
| LookAt on, bones off | gaze located | gaze carried | identity (drive gates on `eyeBones`) |
| Both off | **action skipped** | no gaze | identity |

The middle row is the reason the gate is an OR, not the eye-bones
toggle alone: when the LookAt half lands, it consumes the solved
frame's gaze, and it must not have to wait for the wearer to turn
their eye bones on to be seen looking. Until then the row is
observable only as "gaze sampled, eyes identity" — the harness
checks exactly that.

## Privacy — the same family as eye tracking

- Off means off (EYE-TRACKING.md rule 4), now at the source: a
  flip takes effect the same frame at the native locate, not just
  in the solver. No gaze data is read, held, logged, or reported
  while both eye toggles are off.
- The gate is one boolean carried through the existing sample call
  — no gaze data crosses the JNI boundary in either direction when
  it is off (the wire's gaze fields are invalid zeros).
- The in-world capture indicator (docs/M5-CAPTURE-INDICATOR.md)
  stays dark when the gaze is skipped: eye live needs the eye
  toggle on *and* a real gaze in the solved frame.

## Verification (host — no runtime, no headset)

- ProbeHarness section 45 (13 checks): `capturesEye` is true
  when either eye toggle is on and false when both are off; the
  bridge defaults to sampling the eye and passes `sampleEye`
  through both ways; sampling without a created capture errors
  without calling the bridge; the sampler passes `captureEye`
  through to the native sample (false → no gaze, true → gaze
  stands); a skipped gaze still solves the body (pelvis TRACKED
  at the sampled height); a skipped-gaze wire parses to an invalid
  gaze with the controllers still live; the frame loop skips the
  native gaze action with both eye toggles off, samples it with
  eye bones on, samples it with LookAt on alone while the eyes
  stay identity, skips it the same frame the toggles flip off
  mid-run, and the indicator stays dark when the gaze is skipped.
- Host sample test (stub + real): the `sampleEye=false` call
  answers the same error / LoaderMissing as `true` without a
  created capture — the flag changes nothing on the error path.
  The skip itself is only observable on a live session, which
  the Kotlin harness checks through the fake bridge.
- Android compile clean + NDK compile clean (real + stub).

## Honest gaps (owed, not hidden)

- **Social (the other half of M5) is not started.** Presence,
  nameplates and the face-driven social cues in-world are the
  next chunks after the capture pipeline proves out.
- **The LookAt half of Layer 1 egress is still blocked** on the
  base gaze→LookAt surface (linkpoint-base remote main unchanged
  at `f251ca87`); the LookAt toggle is stored, resolved, shown,
  and now captures the gaze — when the LookAt half lands, it
  consumes the solved frame's gaze.
- **Nothing here has seen a live signal.** All of the above is
  host-verified against canned wires and fakes.
  UNVERIFIED-ON-DEVICE until a real Quest (Pro, for the eye
  path) runs it.
