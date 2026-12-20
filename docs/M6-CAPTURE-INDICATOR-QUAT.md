# M6 step 542 — capture indicator quaternion

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

`planCaptureIndicator` (M5, docs/M5-CAPTURE-INDICATOR.md)
refused a malformed head pose — wrong array sizes, a
non-finite entry — but took the head quaternion exactly as
reported. Two shapes slipped through:

- A zero (or near-zero) quaternion names no rotation. Its
  forward/right/up all collapse toward zero, so both dots
  planned onto the head itself instead of 0.9 m ahead,
  lower-right — a live-capture claim drawn in the wrong
  place, or nowhere readable.
- A non-unit quaternion scales every rotated offset by its
  norm, so the dots sat at the stated metres times that
  norm rather than at the stated metres.

The trunk's `normalizedQuat()` was not the fix on its own:
it falls back to identity for a degenerate quaternion,
which would draw the dots for a head facing +Z that nobody
reported. The indicator must never imply a state it does
not have — the same honesty rule as the dots themselves.

## The change

Shell-owned only (`CaptureIndicator.kt`,
`SyncedWorldScene.kt`); no trunk file touched, no SEAM
entry owed.

- `CAPTURE_INDICATOR_MIN_QUAT_NORM` (1e-6): a head
  quaternion whose norm falls under it is degenerate and
  the plan is null — the frame draws nothing, exactly as
  for any other malformed pose.
- A non-unit quaternion is normalised before the offsets
  are placed, dividing by the largest component first so a
  huge but finite quaternion (1e200) cannot overflow its
  own norm into infinity and be refused for the wrong
  reason.
- The plan carries `headQuatNorm`, the norm as reported,
  redacted in `toString` like the dots (step 518's rule).
  The scene records it as `captureIndicatorHeadQuatNorm`
  and resets it to 0 when no plan stands, the
  highlight-margin record's pattern (step 541).

## Verification

Harness section 596, 8 checks: zero and under-floor
quaternions plan nothing; scaled identity (×2, ×0.25), a
scaled 90° turn, a negated quaternion, and a 1e200
quaternion all place the eye dot exactly where the unit
form does; the plan carries the reported norm redacted;
the scene records and resets it. Fixed `verify.sh` run:
harness PASS, Android compile passed, native exit 127
(NDK gone, standing).

## Still owed

First run on a Quest (Pro for the eye/face dots to light
at all). HOME/reload and Asset Blacklist only if Joe
wants them; DRM preparation not taken.

## Landing

Remote bd0fea100728730264a1897d23381c6ab3764b5f (tree
cc5b74851eac32eac58eb35e6a4b34f201e0844e, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 596, 8 checks, 7066 total; first verify
run failed one older exact-toString check (step 518's),
updated for the new redacted field, rerun PASS.
