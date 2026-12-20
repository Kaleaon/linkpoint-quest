# M6 step 551 — stereo frame degenerate eye pose / FOV

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 550 named StereoFrame's degenerate
eye pose / FOV. `StereoFrameDriver`
(`buildFrame` / `eyeFrame`) checked sizes
and finiteness only:

- A zero (or near-zero) head/eye
  quaternion reached the vendored rig,
  whose `rotateVector` maps a zero-norm
  quaternion to identity — an invented
  forward frame nobody reported. The
  head quaternion was not checked at all
  when per-eye poses stood.
- A huge finite quaternion (1e200)
  overflowed the rig's own norm
  (`sqrt(sumOf { it * it })` → Infinity)
  and collapsed to the same identity.
- Head/eye positions past Float range
  narrowed to Infinity in Filament's
  Float `lookAt`.
- FOVs: the rig checks finiteness and a
  non-empty frustum through `tan()`, but
  `tan()` wraps past 90° — a pair of
  past-90° angles (100°/170°) passed the
  non-empty check as a backwards
  frustum, and exactly 90° named no
  plane at all. No upstream check
  covered this: the frame loop's skip is
  the runtime's valid flags only, and
  the native views parser takes the FOV
  numbers as they arrive.

## The change

Shell-owned only (`StereoFrame.kt`); no
trunk file touched, no SEAM entry owed.
Ordinary inputs build bit-for-bit as
before — at ordinary scale the
quaternion passes to the rig untouched
and the rig normalises exactly as it
did.

- Head and eye quaternions go through a
  Double max-component-scaling
  normaliser (the step-543 pattern): a
  norm under the 1e-6 floor (the capture
  indicator's / panel pointer's floor)
  refuses the frame — skipped and
  counted, never identity — and past
  the scale where the rig's norm could
  overflow, the unit form is handed
  over, so 1e200 rotates as reported.
  The head quaternion is refused even
  when per-eye poses stand.
- Head/eye positions and the built
  view (eye / target / up) must be
  finite and inside Float range.
- Each FOV must be finite, ordered
  (left < right, down < up), and every
  angle inside (-90°, 90°). The built
  projection must also recover through
  `StereoFrustum` (step 550), so planes
  past Float range are refused at the
  driver boundary, not in the renderer.

## Verification

Harness section 605, 8 checks: degenerate
head quaternion (fallback and with eye
poses); degenerate eye quaternion; huge
finite quaternions rotate (identity-
direction and +90° about Z); non-unit
above the floor still frames; inverted /
empty FOV refused; past-90° FOV pairs
and exactly 90° refused; non-finite FOV
and past-Float-range head/eye positions
refused; ordinary frame bit-for-bit the
rig's, wide 86° FOV and a 1e30 position
still frame. 7138 checks total.

## Still owed

First run on a Quest. Next named chunk:
the native frame views parser's numbers
(`NativeXrFrame` `num()` —
`toDoubleOrNull` accepts "NaN" /
"Infinity" spellings, so non-finite
pose/FOV values can enter as parsed
facts; the driver now refuses them, but
the parser's own verdict is unexamined).
HOME/reload and Asset Blacklist only if
Joe wants them; DRM preparation not
taken.

## Landing

Remote e59b56c1cc20e8e7df9007be0b81175f5e4c0fcb (tree
24541efbd9add42a80adc782010d2425ea457d20, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 605, 8 checks, 7138 total; fixed verify.sh
harness PASS + Android compile passed, native exit 127
(NDK gone, standing).
