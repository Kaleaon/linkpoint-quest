# M6 step 543 — panel pointer quaternion

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 542 gave the capture indicator the degenerate-
quaternion rule. The panel pointer (`PanelPointer.kt`,
M4 step 3) still took both of its quaternions — the
controller's aim and the panel's orientation — exactly
as reported, refusing only wrong sizes and non-finite
entries. The trunk's `Quat.rotate` maps a zero
quaternion to identity (its cross terms all vanish), so:

- A zero aim quaternion read as a controller pointing
  straight forward (-Z): a hover nobody pointed, and on
  a trigger press a click on whatever field sat under
  that invented ray.
- A zero panel orientation read as an identity-facing
  panel, so the hit UV was computed against a quad
  facing nobody reported.
- A non-unit quaternion on either side distorts the
  rotation itself (the rotate formula assumes unit
  length), so the ray direction and the panel's
  right/up/normal — hence the hit UV — were wrong by
  the scale, not merely rescaled. A huge finite entry
  (1e200) also overflowed the old `toFloat()` path.
- The no-hit laser shared the aim path: a degenerate
  aim drew a forward beam at max length, claiming a
  pointing direction that did not stand.

## The change

Shell-owned only (`PanelPointer.kt`); no trunk file
touched, no SEAM entry owed.

- `PANEL_POINTER_MIN_QUAT_NORM` (1e-6, the capture
  indicator's floor): an aim or panel quaternion under
  it is degenerate and `panelRayHit` returns null — no
  hover, no click, exactly as for any other malformed
  pose.
- A non-unit quaternion is normalised before use,
  dividing by the largest component first so a huge
  but finite quaternion cannot overflow its own norm
  (the step-542 rule).
- `aimDirection` goes through the same helper, so a
  degenerate aim draws no laser instead of an invented
  forward beam.

`placePanelInFrontOfHead` (VrPanel.kt) still takes the
head quaternion as reported — it throws on malformed
sizes by design, so its degenerate case is its own
chunk, not silently folded into this one.

## Verification

Harness section 597, 8 checks: zero and under-floor aim
quaternions hit nothing; a zero panel quaternion hits
nothing; scaled (×2, ×0.25) and negated aims and a
scaled panel hit exactly as the unit forms do; a
scaled pitched turn aims as the unit turn does; huge
finite (1e200) aim and panel quaternions hit as
identity does; a degenerate aim with the trigger held
hovers nothing, draws no laser, and clicks nothing.
Fixed `verify.sh` run: harness PASS, Android compile
passed, native exit 127 (NDK gone, standing).

## Still owed

First run on a Quest. HOME/reload and Asset Blacklist
only if Joe wants them; DRM preparation not taken.

## Landing

Remote e30b87836c5be9a9c1d80f34594d784185adb0b4 (tree
3c9798578f33d4623628f5e94b2ee72fac48ebbd, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 597, 8 checks, 7074 total; first verify
run failed to compile the harness (the new section file
was not yet in verify.sh's compile list), list updated,
rerun PASS + Android compile, native exit 127.
