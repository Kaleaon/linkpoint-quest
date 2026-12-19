# M6 step 529 — held laser colour

UNVERIFIED-ON-DEVICE.

## Survey

Step 528 turned the held touch
outline amber
(docs/M6-OBJECT-HIGHLIGHT-HELD.md),
but the beam ending on that outline
stayed the panel teal — beam and
outline disagreed about whether the
object was grabbed, and the wearer's
eye follows the beam. The scene
already receives the grab state on
the highlight plan
(`ObjectHighlightPlan.held`); the
laser path ignored it. Shell-owned
files only, so no SEAM entry is
owed; no vendored trunk type is
touched.

## Change

- `laserAppearanceFor(held)` in
  `WorldSync.kt`: the held outline's
  amber (`HIGHLIGHT_HELD_APPEARANCE`,
  shared, not a second amber) while
  a grab is held, the panel teal
  (`LASER_APPEARANCE`, unchanged)
  otherwise.
- The world scene reads held from
  the highlight plan each frame and
  rebuilds the beam entity when it
  flips, recording the drawn state
  as `laserHeld`; clearing the beam
  resets it. While a panel is up
  the highlight plan clears, so a
  panel laser never reads held —
  the panel pointer keeps its teal.

## Verification

Harness section 583, 8 checks:
hover/panel teal, held is the
outline's own amber, the two
differ, both opaque, the beam reads
held from the highlight plan, a
flip rebuilds it in the picked
material, the drawn state is
recorded, and clearing resets it.
No check claims a beam drew on a
headset.

## Landing

Step landed Dec 19, 2026: remote
a389f0f9a9a0baf426a4266a8462a2caab2de534,
tree d16bfb67ca20e13a36d89b45044d3fb0ae204628
verified local = remote, sync gate
OK, standing 422 on ref-create,
patch_ref 200. Verify: first fixed
verify.sh run passed section 583
with the known GetMesh-fallback
timing flake; rerun harness all
PASS + Android compile passed,
native exit 127 (NDK gone). The
step-528 clean verify also stands:
harness all PASS + Android compile
in the fixed run before this step.
