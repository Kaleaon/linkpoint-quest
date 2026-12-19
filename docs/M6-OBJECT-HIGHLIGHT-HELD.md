# M6 step 528 — held highlight colour

UNVERIFIED-ON-DEVICE.

## Survey

The step-25 touch-highlight doc
(docs/M6-OBJECT-HIGHLIGHT.md) named
this as its later step: hover and
hold wore the same teal, so the
outline said which object the
pointer was on, not whether it was
grabbed — the status line and the
shortened laser carried the grab
state, nothing on the object itself
did. The plan already carried
`held` (`ObjectHighlightPlan.held`,
mirrored as the scene's
`highlightHeld`); only the
appearance ignored it. Shell-owned
files only, so no SEAM entry is
owed; no vendored trunk type is
touched.

## Change

- `HIGHLIGHT_HELD_APPEARANCE` in
  `WorldSync.kt`: amber, opaque —
  the face indicator's colour, the
  shell's existing "this one is
  live" amber, distinct from the
  laser teal at a glance.
- `highlightAppearanceFor(held)`:
  amber while held, the laser's
  teal (`HIGHLIGHT_APPEARANCE`,
  unchanged) on hover.
- The world scene rebuilds the
  twelve edge entities when the
  plan's held state flips (not only
  when the edge count changes), in
  the other colour; transforms
  still update per frame, and
  clearing the plan still drops the
  outline and resets `highlightHeld`.
  Neither colour is fullbright —
  the step-25 on-device question
  (teal against a bright sky) is
  unchanged and still owed.

## Verification

Harness section 582, 8 checks:
hover is the laser teal, held is
the indicator amber, the two differ,
both opaque and neither fullbright,
a held flip rebuilds the edges, the
rebuild picks its material by held
state, and clearing still drops
the outline. No check claims an
outline drew on a headset.

## Landing

Step landed Dec 19, 2026: remote
038f7a884403a13b6c8046518c55e26876f55fc0,
tree 2ec7e286e2f933bd8dd20137ef775443467587bc
verified local = remote, sync gate OK,
standing 422 on ref-create,
patch_ref 200, head re-read
separately. Verify: first fixed
verify.sh run passed section 582
(8 checks) with one unrelated
failure — the timing-polled
GetMesh-fallback connect check,
the flake its sibling check's
comment documents; a rerun was
SIGTERM-killed during harness
compile, so no clean full run or
Android compile stands for this
step yet.
