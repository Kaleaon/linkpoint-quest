# M6 step 547 — local drive quaternion

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Steps 542–546 gave the capture indicator, the panel
pointer, panel placement, rig placement, and the touch
ray the degenerate-quaternion rule. `LocalAvatarDrive`
(`LocalAvatarDrive.kt`, the solved frame → Bento bone
map the local avatar and its mirror ride) still fed
every joint, parent, and finger rotation through the
trunk's `normalizedQuat`:

- A zero, under-floor, or non-finite joint rotation
  became an invented identity, driven at the joint's
  own provenance — a TRACKED bone nobody reported. The
  same held for a degenerate parent (the relative
  rotation collapsed to identity) and a degenerate
  finger bend, and the pelvis root rotation.
- A huge finite entry (1e30) overflowed the Float norm
  to infinity; every component divided by infinity, so
  the driven bone was a zero quaternion.
- A non-finite gaze yaw/pitch still claimed tracked
  eyes: NaN slipped the clamp into a NaN eye rotation
  that `normalizedQuat` turned into identity at TRACKED
  provenance, and an infinite pitch clamped to the
  natural limit as if measured there.
- A non-finite pelvis position placed the avatar root
  at NaN.

## The change

Shell-owned only (`LocalAvatarDrive.kt`, reusing the
step-543 normaliser and norm floor from
`PanelPointer.kt` — same package, the coupling steps
544–546 already took); no trunk file touched, no SEAM
entry owed.

- A joint, parent, or finger rotation that names no
  rotation (zero / under-floor / non-finite) omits its
  bone, exactly like an absent joint — never filled,
  never invented. The pelvis bone and root rotation
  follow the same rule; a finite pelvis position still
  places the root.
- A non-unit rotation is normalised in Double before
  use, huge finite entries included — never a Float
  norm first, so nothing overflows on its way to the
  bone. A unit rotation drives exactly as before.
- A non-finite gaze drives no eye: identity eyes,
  DEFAULT provenance, `eyesTracked` false — the
  head-gaze fallback, never a faked tracked eye
  (docs/EYE-TRACKING.md). Gaze values are never logged;
  the redacted `toString`s are untouched.
- A non-finite pelvis position places no root
  (`rootPosition` null, the standing absent-root
  signal); the pelvis bone still drives.

## Verification

Harness section 601, 8 checks: a zero pelvis rotation
drives no pelvis bone or root rotation while identity
drives; an under-floor, NaN, or infinite joint rotation
omits the bone; a degenerate parent omits the child
bone; scaled (×2, ×0.25) joint rotations drive as the
unit rotations do; a huge finite (1e30) joint rotation
drives finite, as the unit rotation; a non-finite gaze
is the head-gaze fallback (identity, DEFAULT, not
tracked) while a finite gaze stays tracked; a
degenerate finger bend is omitted and a scaled bend
drives; a non-finite pelvis position places no root
and an empty pose still drives only the eyes.

## Still owed

First run on a Quest. HOME/reload and Asset Blacklist
only if Joe wants them; DRM preparation not taken.

## Landing

Remote f665ce5b1340307690858380dc3979549de285b7 (tree
1eea57e57385ba26514482c92f6ea94084e642b9, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 601, 8 checks, 7106 total; fixed verify.sh
run harness PASS (601 included, no FAIL) + Android compile
passed, native exit 127 (NDK gone, standing).
