# M6 step 550 — stereo frustum planes

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 549 named StereoFrustum's infinite
planes. `StereoFrustum.fromProjection`
(`StereoFrustum.kt`, the rig projection →
Filament asymmetric frustum recovery)
checked every input — size, finiteness,
positive `m[0]`/`m[5]`, `0 < near < far` —
but never the recovery itself:

- A tiny positive `m[0]`/`m[5]` overflowed
  the recovered width/height to Infinity;
  with a zero centre term the planes came
  out `-Infinity`/`Infinity`, and the
  empty-frustum check (`right > left`)
  passed them straight to Filament's
  `setProjection`.
- A huge centre term (`m[2]`/`m[6]`)
  overflowed the centre the same way.
- Finite planes past Float range (a 1e39 m
  width is finite in Double) narrowed to
  Infinity inside Filament; `near`/`far`
  past Float range rode the same call.
- A width/height underflowing to zero was
  only caught indirectly, as an empty
  frustum, with no size verdict of its own.

## The change

Shell-owned only (`StereoFrustum.kt`); no
trunk file touched, no SEAM entry owed.
The recovery arithmetic is unchanged — an
ordinary frustum recovers bit-for-bit as
before — with verdicts on the recovered
values:

- Width and height must be positive and
  finite (no infinite size, no underflow
  to zero).
- Both centres must be finite.
- All four planes must be finite and lie
  inside Float range, and `near`/`far`
  must lie inside Float range too, since
  Filament narrows every one of them.
- A centre term so large it swallows the
  size in the addition (left and right
  collapse to one plane) stays refused as
  the empty frustum it is.

## Verification

Harness section 604, 8 checks: tiny scale
on either axis refused; huge centre term
on either axis refused; finite planes past
Float range refused; near/far past Float
range refused even with small planes;
underflowed size refused; ordinary
recovery exact; large planes inside Float
range still recover; a centre term that
swallows the size is refused.

## Still owed

First run on a Quest. StereoFrame's
degenerate eye pose / FOV are the next
named chunk (`buildFrame`/`eyeFrame` check
finiteness only: a zero eye/head quaternion
and an inverted or past-90° FOV reach the
rig unchecked). HOME/reload and Asset
Blacklist only if Joe wants them; DRM
preparation not taken.

## Landing

Remote b3459e37837c4492f3a5a06c11fc8376be6d4ecb (tree
69baae7599a4753cfefa5f551a99f5ad8235d9e2, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 604, 8 checks, 7130 total; fixed verify.sh
harness PASS + Android compile passed, native exit 127
(NDK gone, standing).
