# M3 — Local avatar drive

Landed Dec 4, 2026 (UNVERIFIED-ON-DEVICE). The solved pose drives
the wearer's own Bento avatar — the pose other residents see in a
mirror / self view, and the pose the world scene will draw the
local avatar with. This is the spec's build-order step 4
(tracking-spec.md): the core pose package (chunk 1), capture
(chunks 3–4) and Layer 1 egress (chunk 2, shell half) already
landed; this chunk is the drive mapping + the frame-loop wiring
that keeps it current per frame.

## What lands here

**`LocalAvatarDrive`** (`app/linkpoint/quest/xr/`, shell-owned,
pure Kotlin) — one stateless function over a `SolvedFrame`:

- **Parent-relative bones.** A Bento rig consumes rotations
  relative to each bone's parent, while a `TrackedPose` carries
  absolute (avatar-local) joint rotations — so every driven bone
  is `parent⁻¹ * joint`. The pelvis is the root: its bone
  rotation is its absolute rotation, and its position is the
  avatar root the scene places the avatar with. The parent table
  is the skeleton itself (TORSO→PELVIS→…→HEAD, collars off the
  chest, shoulders off the collars, hips off the pelvis).
- **Honest absence.** A bone whose joint — or whose parent — is
  absent from the pose is omitted, never filled here. The
  sampler's IK arms have no collar joint (body tracking off),
  so the shoulder bones are honestly omitted while the elbows
  and wrists still drive — the harness checks exactly that.
  A caller that wants a complete skeleton fills the pose first
  (`fillMissing`); the drive never invents a joint.
- **Provenance never upgraded.** A bone's rotation derives from
  two absolute rotations, so it carries the weaker of the
  joint's and the parent's provenance. An elbow solved from a
  tracked wrist under an estimated shoulder stays ESTIMATED.
- **Eye bones from gaze.** `mEyeLeft` / `mEyeRight` rotate from
  the solved gaze yaw/pitch (head space, so head-relative by
  construction), re-clamped here to natural eye rotation
  (±25° yaw, ±15° pitch) so no future feed can over-rotate an
  eye even if it skips the sampler's clamp. No gaze → identity
  eyes, provenance DEFAULT, `eyesTracked = false` — head-gaze,
  never faked.
- **Fingers pass through.** Both hand mappers emit per-joint
  *bend* rotations (relative, what a Bento rig consumes), so
  the drive carries them under their Bento names unchanged,
  provenance intact (TRACKED from hand tracking, IK_SOLVED
  from the controller fallback). The hand's wrist is the same
  joint the arm chain already drives — the arm chain owns the
  wrist bone; the hand pose's wrist orientation is not driven
  twice.

**Wiring** — the frame loop drives every solved frame, right
after the sampler succeeds (`FrameLoop.lastDriven`, `@Volatile`
like `lastSolved`): the activity reads it for the status line
("avatar N bones, eyes tracked / eyes head-gaze") and the world
scene will read it for the local avatar. A drive failure never
fails the frame — it is counted (`framesDriveFailed`,
`lastDriveFailure`) and the previous driven pose stands, the
same discipline as a failed sample.

**Correction found by this chunk** — `HandMapper.fromControllerCurl`
stored `wrist.rotation * bend` for finger bones: the
wrist-relative world rotation, which is neither a relative bend
nor the accumulated world rotation (segments 2–3 did not
accumulate the earlier bends at all). Its own docstring already
promised per-joint bends, and the tracked mapper emits bends —
so the drive's contract (both sources emit the same thing)
was broken at the source. Fixed to store the bend itself; no
harness check asserted the old value (section 22's controller
checks use tip positions + provenance only), and section 28
now checks the bend against a yawed wrist, which separates the
two readings.

## What does NOT ride this path

- **Avatar mesh rendering.** The driven bone map is produced
  and kept current, but nothing draws the local avatar yet —
  the world scene renders prims (and the avatar fallback
  appearance for other avatars); the local avatar's mesh +
  Bento skinning is the follow-up chunk that consumes
  `lastDriven`. The status line reports the bone count so the
  drive is observable before the mesh lands.
- **Grid egress.** This is the *local* drive — what the wearer
  sees of themselves. What other residents see still rides
  Layer 1 (AgentUpdate head/torso, docs/M3-EGRESS-LAYER1.md);
  the full pose stream is Layer 2 (base surface first).
- **Calibration.** The avatar root is the LOCAL origin
  (docs/M3-SAMPLING.md) — the pose's yaw is relative to the
  play-space origin, not calibrated to the wearer's body or the
  avatar's facing. The driven avatar stands where the headset
  thinks forward is until a calibration step lands.

## Verification (host — no runtime, no headset)

- ProbeHarness section 28 (15 checks): rest pose drives all
  identity (21 bones: 19 joints + 2 eyes, pelvis root at
  (0, 0, 0.9)); head yaw 90° with body identity lands on
  `mHead`; body yaw 90° with matching head yaw leaves the
  relative bones quiet and the pelvis carrying the yaw; chest
  pitch 30° bends `mNeck` back −30° relative; the arm chain is
  parent-relative (shoulder 45°, elbow identity, wrist 45°
  from shoulder/elbow/wrist absolutes 45°/45°/90°); eye bones
  follow the gaze (yaw 20° / pitch 10° → the expected forward
  vector, TRACKED); gaze beyond the clamp is clamped to
  ±25°/±15°; no gaze leaves identity DEFAULT eyes
  (head-gaze); fingers pass through with Bento names and
  provenance (TRACKED / IK_SOLVED); the controller finger
  bend is relative (checked against a yawed wrist — the
  correction above); provenance weakens across the parent
  (TRACKED elbow under an ESTIMATED shoulder → ESTIMATED);
  a missing joint or parent omits the bone (no collar → no
  shoulder, but the elbow still drives; no wrist → no wrist);
  an empty pose drives only the two eyes and has no root; the
  frame loop drives one pose per sampled frame (with a gaze
  sample: eyes tracked, elbow + tracked fingers present,
  shoulder honestly omitted); a failing sample leaves the
  driven pose standing (same `drivenAtNs`, frame still
  rendered).
- Harness total: 500 checks (was 485). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 20/20 + 22/22, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 18/18 + 19/19, filament
  6/6 + 10/10, quad 34/34 + 35/35.

## Honest gaps (owed, not hidden)

- **No mesh yet.** The bone map exists and updates per frame;
  no pixels of the wearer's avatar are drawn from it until the
  avatar-mesh chunk lands. The drive is verified against
  canned poses and fakes only.
- **Collar gap.** Without body tracking the sampler emits no
  collar joints, so the shoulder bones are not driven — the
  arms hang from identity collars. Body tracking (or a
  collar estimate from the chest) closes it.
- **Nothing here has seen a live signal.** All of the above
  is host-verified against canned wires and fakes.
  UNVERIFIED-ON-DEVICE until a real Quest runs it.
