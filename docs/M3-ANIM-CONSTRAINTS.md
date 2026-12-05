# M3 .anim joint constraints (landed Dec 5, 2026)

The trunk's Phase 1 `.anim` joint-constraint solver, re-vendored
at trunk head `e62cc9fb` ("feat(core): .anim joint constraints —
POINT/PLANE solver, player collection, rig FK apply (Phase 1)",
Dec 4, 2026). Until this trunk commit the constraint was parsed
but unconsumed: `AnimConstraint` was decoded and carried on
`KeyframeAnim`, and a full-tree grep confirmed zero references
outside `AnimDecoder.kt`. Animations that constrain a joint to a
target — a hand reaching for a held object, a foot planted while
the body moves — played with the constraint silently ignored.
The skinned Bento mesh now honours them through
`AvatarRig.computePose`.

## What landed

- **`AnimConstraints.kt` (new, vendored byte-identical)** —
  blob `f1e912a8192983b3c473906b90045badc09671cc`:
  `AnimConstraints.apply` solves live constraints after the first
  forward-kinematics pass, per Second Life's
  `LLKeyframeMotion::applyConstraint` / `applyConstraints`
  (`indra/llcharacter/llkeyframemotion.cpp`): POINT pulls the
  source volume straight at the target point; PLANE projects the
  target onto the plane through the keyframed source position
  whose normal points from the target joint to the target point.
  The chain is the source joint's ancestors (index 0 is the
  source joint's parent, index `chainLength` is the root); the
  chain shears toward the goal, relaxes segment lengths with the
  viewer's verlet step (`JOINT_LENGTH_K = 0.7`, 20 iterations
  max, early exit below `0.0005^2` acceleration), then rotates
  each chain joint root-down with a shortest-arc fixup while the
  end joint keeps its pre-solve world orientation. A
  `chainLength == 0` constraint moves only the source joint's
  local position offset, by `source_to_target * weight` in the
  source joint's parent space. Weight is the constraint's own
  ease-window factor, including the viewer's quirk that
  `easeOutStop == 0` deactivates the constraint for any
  `time > 0`. Skipped, never faked: unknown types, `GROUND`
  targets (there is no ground in avatar-root space), chain
  lengths outside 0..3, unknown volumes, and zero-weight
  constraints. Known deviations from the viewer (stateless
  first cut, documented in the file KDoc): the reachability
  weight applies immediately instead of lerping 0.3/0.1 per
  frame, each frame's intermediate positions start from the
  keyframed pose, the relaxation always runs at most 20
  iterations, first-frame velocities start at zero, any rig
  joint may be a chain joint, and the chainLength-0 move lands
  on the source joint itself (the viewer moves the end joint,
  which needs a parent above `mPelvis` and POS usage this rig
  does not have).
- **`AnimationPlayer.kt` (re-vendored)** — blob
  `7581e381954b35f1c8977b0c728b59b4f3e5db40`: `BlendedPose`
  gains `constraints: List<AnimConstraints
  .ConstraintApplication>`, collected by `evaluate` from the
  live animations with each one's sample time. Empty when no
  live animation carries one.
- **`AvatarRig.kt` (re-vendored)** — blob
  `2fa5a99efefe67e829a2494c35cd87c52f84f810`:
  `computePose` refactors its FK pass into a local `runFk`
  (the local offsets are computed once, since the solver needs
  the same values the FK pass uses), then — only when the
  blended pose carries constraints — solves them and re-runs
  FK with the solved rotations and position offsets. No
  constraints, no second pass: the unconstrained pose is
  byte-for-byte the pose the previous rig produced (the
  re-vendored rig check pins that the factored halves compose
  back to the same pose).
- **The vendored `AnimDecoder.kt` did not move.** Its trunk-main
  blob is still `336fa52da6ab9d5bfa3926b8ef1e0bffdbec950c` —
  the decoder already read constraint records at the old pin;
  the solver is what was missing, not the parse.

## What it changes on screen

Nothing until an animation with constraints plays — the
procedural locomotion pose and plain `.anim` tracks are
untouched. When one does play (the trunk's `AnimConstraintsTest`
end-to-end case pins it: a left hand constrained at the chest),
the hand ends measurably closer to its target, deterministically
— the same input pose solves to the same output pose every
frame, so the skinned mesh does not jitter between solves.

## What is NOT here yet

- Layer 2 (the Linkpoint↔Linkpoint pose stream) — still blocked
  on the base gaze→LookAt surface (linkpoint-base remote main
  still `f251ca87`, no gaze→LookAt surface yet).
- First run on a Quest.

## Verification

`hidden_files/verify.sh`, exit 0, "M2 verify OK":

- Harness **883 checks, 0 failures** (was 870; +12 solver
  checks, section 50 — the trunk's `AnimConstraintsTest`
  ported: the ease-window weight + the `easeOutStop == 0`
  quirk, the shortest-arc quarter turn + parallel/opposite
  cases, the chain constraint rotating the root while the end
  joint keeps its world orientation, the chainLength-0 exact
  delta + its parent-space conversion, the unreachable target
  applying nothing, the six invalid constraints skipped, the
  decoder reading one 86-byte constraint record, the player
  collecting live constraints with their sample time, and
  `computePose` moving a constrained hand toward its target
  deterministically — +1 new blob-sha check for
  `AnimConstraints.kt`).
- Android compile clean (the pre-existing warnings only:
  deprecated PixelBufferDescriptor, unnecessary `!!` / `?.`).
- NDK compile clean (real + stub).
- Host probe 5/5 stub + 4/4 real; host session 23/23 stub +
  25/25 real; host swapchain 17/17 stub + 18/18 real; host copy
  22/22 stub + 23/23 real; host frame 19/19 stub + 20/20 real;
  host sample 19/19 stub + 20/20 real; host filament 13/13 stub
  + 19/19 real; host quad 36/36 stub + 37/37 real; host face
  18/18 stub + 19/19 real.
- One failure between verify runs, not a regression: the first
  run's harness reported 882 passed / 1 failure on the
  pre-existing M2 check "connect failed re-enter reports the
  crossing failure" (a 200 ms handshake timeout under load
  average 5.69–8.78 on the 1.5-CPU cell, with a sibling
  TeleFlip kotlinc build running) — my change touches nothing
  that check exercises (`RegionConnect` / `FakeRegionCircuit`
  are untouched; the failure is the same timing-flake shape
  the M4 avatar-turn run saw on its 6 s caps-poll budget). The
  full verify was re-run whole, no source change, and passed
  883/883. The re-run was invoked with its output redirected
  to `hidden_files/verify-2026-12-05-m3-anim-constraints.log`
  (the Dec 5 face-tracking run's noted deviation — run plain
  next time).
- No SDK downloaded; disk 59 GB free (above the 55 GB floor) —
  source-only work. Gradle never invoked. Nothing has run on a
  Quest.

## UNVERIFIED-ON-DEVICE

Nothing here has run on a Quest. The solver is
harness-verified (pure decisions) + compile-verified (the rig
calls); the first headset run still has to show a constrained
animation (a hand reaching, a foot planting) landing where the
solver says it should.
