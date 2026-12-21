# linkpoint-quest — Scope and first work queue (Dec 3, 2026)

## In scope for M1 (scaffold + login)

- [x] Repo founded: `Kaleaon/linkpoint-quest` (public), founding README + ARCHITECTURE / EYE-TRACKING / SCOPE docs.
- [x] Localhost port assigned for this work in the family port registry (18780, Dec 3, 2026) — no ephemeral ports, ever.
- [x] Android VR activity skeleton: OpenXR session probe reporting headset model + eye-tracking capability (present / absent / permission-denied), flat fallback panel, login form calling the shared core login flow. Landed Dec 3, 2026 (docs/M1-SKELETON.md) — probe + panel + form + real core-login binding done (TrunkCoreLogin over vendored LoginClient.login, verified against canned XML-RPC responses; no real grid login attempted yet); the native OpenXR loader is the outstanding M1 step.
- [x] Native OpenXR loader probe (M1 loader step, landed Dec 3, 2026 — docs/NATIVE-LOADER.md): real JNI probe (`xrEnumerateInstanceExtensionProperties` + `xrCreateInstance` + HMD system, OpenXR SDK 1.1.65) feeding `extensionPresent` / `permissionGranted` from one probe call; honest stub without the SDK; NDK compile-checked + host-tested against a stock loader with no runtime. M1 is complete except for first-run-on-hardware verification.
- [x] Consume the trunk XR seam (XrCameraRig / XrSession) — verified: the seam lives in the Linkpoint-Android trunk (not linkpoint-base); vendored byte-identical and SHA-pinned in docs/SEAM.md (trunk head 11b5e5d2).

## M2 stereo in-world (in progress)

- [x] Stereo frame driver (landed Dec 3, 2026 — docs/M2-STEREO.md):
  pure-Kotlin `StereoFrameDriver` turning the runtime's head pose +
  per-eye poses/FOVs into per-eye `lookAt` + projection + viewport
  frames via the vendored `XrCameraRig`, gated on SESSION_RUNNING,
  LEFT-then-RIGHT, dynamic render scale (1.0/0.75/0.5, 1/72 s
  budget), `StereoEyeRenderer` as the Filament plug point.
  Finding: the trunk has NO Filament XR frame contract file to
  consume (checked at trunk main e5839404) — the driver is
  shell-owned on the two vendored seam files.
- [x] Native session attach (landed Dec 3, 2026 — docs/M2-SESSION-ATTACH.md):
  `xrCreateSession` + Vulkan binding — instance with
  `XR_KHR_vulkan_enable2` only, Vulkan instance/device through the
  loader's enable2 helpers (`xrGetInstanceProcAddr`, never loader
  exports), first graphics queue family, `xrBeginSession` on
  `PRIMARY_STEREO`, detach destroys in reverse order. Wired behind
  the trunk graph in `QuestVrSession` (failed attach leaves READY,
  failed native begin never claims SESSION_RUNNING) and into the
  activity as an "Enter VR" / "Exit VR" button. Finding: the
  eye-gaze extension is deliberately not enabled at this instance —
  M3 extends the enabled list at attach time.
- [x] Swapchain (landed Dec 3, 2026 — docs/M2-SWAPCHAIN.md): one
  swapchain per `PRIMARY_STEREO` view (runtime-recommended size +
  sample count, format picked from the runtime's list — R8G8B8A8_SRGB
  then B8G8R8A8_SRGB then first offer), acquire / wait (bounded 1 s)
  / release around the driver's per-eye renders via the
  `SwapchainEyeImages` hook (`SwapchainEyeImagesAdapter`: view 0
  LEFT, view 1 RIGHT; a failed wait releases so the next acquire is
  not wedged). Created between attach and begin in the activity's
  Enter VR flow; a failed create detaches and leaves READY for a
  clean retry; the session cleanup destroys swapchains first so
  none outlives its session. Images stay native (Kotlin sees counts
  + indices) for the Filament renderer step to import.
- [x] Filament renderer implementing `StereoEyeRenderer`, hooked to the flat world's scene (landed Dec 3, 2026 — docs/M2-FILAMENT.md): `FilamentStereoRenderer` (Vulkan engine, headless swapchain, one camera + view per eye from the driver's `EyeView` + projection via `StereoFrustum`, offscreen render targets, LEFT-opens/RIGHT-closes frame discipline), `FilamentWorldScene` seam + `SkyboxWorldScene` (the trunk `Lighting` sky, nothing else — the world sync lands behind the same seam next), native image-handle plumbing (`xr_swapchain_image_handle` + JNI + Kotlin, 0 when none), Filament **1.81.0** (the trunk's current pin, read off remote main). Finding: Filament 1.81.0 documents NO Vulkan path for rendering into a runtime-owned `VkImage` (`importTexture` is OpenGL/Metal only; `setExternalImage` takes an `AHardwareBuffer`, not a `VkImage`) — so the renderer draws into its own targets and a native copy step (next M2 item) lands the pixels; the headset shows nothing yet. Wired into the activity (Enter VR: attach → swapchains → renderer → begin; failed renderer create detaches for a clean retry; Exit VR destroys it).
- [x] Native copy from the offscreen targets into the acquired swapchain images (landed Dec 3, 2026 — docs/M2-COPY.md): host-staging read-back — Filament `readPixels` per eye into a direct `ByteBuffer` after `render()` inside the frame, Fence wait (FLUSH, 100 ms) after `endFrame`, native upload into the acquired swapchain image on the XR session's Vulkan device (staging buffer + `vkCmdCopyBufferToImage`, UNDEFINED → TRANSFER_DST_OPTIMAL → copy → COLOR_ATTACHMENT_OPTIMAL), formats R8G8B8A8_SRGB (43, direct memcpy) + B8G8R8A8_SRGB (50, R↔B swizzle). The driver's `renderFrameWithCopy` acquires LEFT → renders LEFT → acquires RIGHT → renders RIGHT → copies → releases RIGHT then LEFT; one eye's copy failure never hides the other. Finding: `readPixels` is Filament's debugging read-back ("will impact performance significantly") — this is an interim path; the zero-copy follow-up is Filament on the XR session's Vulkan device. The headset still shows nothing until the frame loop drives this path.
- [x] Frame loop (landed Dec 3, 2026 — docs/M2-FRAME-LOOP.md):
  `xrWaitFrame` / `xrBeginFrame` / `xrLocateViews` (+
  `xrLocateSpace` for the head pose) / `xrEndFrame` driving the
  renderer through the driver, on the loop's own thread. LOCAL +
  VIEW reference spaces created per VR session; `xrPollEvent`
  drain stops the loop on STOPPING / EXITING / LOSS_PENDING;
  empty frames (no layers) for `shouldRender == false`, skipped
  and failed frames; the projection layer carries the located
  views' poses + FOVs and the acquired image indices (recorded
  by an adapter, released before the end per spec). A renderer
  or copy throw ends the frame empty and the loop continues —
  one bad frame never kills VR. The headset should now show the
  sky scene — first run on a Quest still unverified.
- [x] World sync behind `FilamentWorldScene` (landed Dec 4, 2026 — docs/M2-WORLD-SYNC.md): the trunk `WorldRenderer.syncObjects` discipline as pure `WorldSync` (snapshot → keep-set diff, signature rebuilds, 128 m / 1000 objects / 40 builds per sync, 500 ms re-sync) applied by `SyncedWorldScene` (prim geometry via vendored `Geometry` + `PrimVolume`, faces via the shell-owned `WorldMaterials` with the trunk's `face()` contract, environment sky + relight on change). Vendored byte-identical at trunk head e5839404: the scene types (`PrimVolume`, `Objects`, `Math`, `TextureEntry`, `LightParams`, `Particles`, `ObjectMedia`, `MediaPlayback`, `DynamicPrimEffects`, `Llsd`, `LlsdBinary`) + `Geometry` + `prim` / `prim_blend` `.filamat` assets (pins in docs/SEAM.md). Mesh/sculpt objects count as pending / skipped (no fetchers yet), attachments are counted and skipped, faces start untextured, avatars draw as the trunk's placeholder prim. Two verification fixes: the seam's head position is the rig's `DoubleArray` (the sync works in the scene types' floats), and Filament 1.81.0's `Scene` removes by `remove(int)` — there is no `removeEntity` (the trunk's head `destroyDrawn` calls `remove` the same way). No session feed yet, so the scene draws the sky until a snapshot provider lands — that feed is the next M2 chunk, then terrain.
- [x] Session feed — `ViewerSession` → `WorldSnapshot` provider (landed Dec 4, 2026 — docs/M2-SESSION-FEED.md): shell-owned `ViewerSession` (created from a successful login, owns the trunk `SceneStore`, exposes the `WorldSnapshotProvider` the renderer pulls) wired into the activity (login creates the session; Enter VR passes its provider to `SyncedWorldScene`; before login the provider is null and the scene draws the sky). Vendored byte-identical at trunk head e5839404: `SceneStore` + `ObjectDecoder` + `AvatarAppearance` + `GltfMaterial` (material overrides) + `AttachmentPoint` + the wire layer `Wire` (`Msg` / `WireReader` / `WireWriter` / `PacketCodec`) + `Circuit` (`Received` + the UDP circuit) + `Messages` (message builders incl. `Outgoing` / `completePingCheck`) — the full closure the store's `process(Received)` path needs (pins in docs/SEAM.md). The provider resolves each object's world transform through the store (linkset parents composed); broken chains are left out until the parent arrives, never drawn parent-relative. No circuit is opened yet — the region connect / handshake that drives `Circuit` is the next M2 chunk — so the store only changes when a feed calls `process`; the scene still draws the sky on-device until then. One verification fix: `WorldSnapshotProvider` moved from `SyncedWorldScene.kt` (Android sources) into pure `WorldSync.kt` so the harness can compile the session.
- [x] Region connect (landed Dec 4, 2026 — docs/M2-REGION-CONNECT.md): login reply → region handshake → `Circuit` → live `Received` flow into the session. Shell-owned `RegionConnect` (trunk `enterSimulator` discipline at head e5839404, read-only reference — see docs/SEAM.md): `UseCircuitCode` → `CompleteAgentMovement` → idle `AgentUpdate`, 30 s handshake wait, `RegionHandshake` answered with `RegionHandshakeReply` + `AgentThrottle`, `AgentMovementComplete` completes the connect (then `AgentUpdate` + `AgentWearablesRequest`), 1 s idle AgentUpdate loop following our avatar, 5 s / 60 s watchdog. Object messages feed the session with full-requests for announced ids; `CrossedRegion` is recorded (auto re-enter is the next chunk). `CoreLoginResult.LoggedIn` now carries the reply's region facts; the activity connects on its IO scope right after login.
- [x] Caps environment fetch: the seed capability → environment sample into `ViewerSession.applyEnvironment` (landed Dec 4, 2026 — docs/M2-ENVIRONMENT.md): vendored byte-identical at trunk head `6d1e7a7f` (`Environment` + `RegionEnvironment` + `Amblit` + `DynamicSH` + `Caps` — the trunk moved since the `e5839404` pin; mixed pin recorded in SEAM.md); shell-owned `EnvironmentFetch` (seed POST with the wanted caps as LLSD, `ExtEnvironment` GET `?parcelid=-1` with the LLSD Accept header, sampled at the connect time, water height from the RegionHandshake); `WorldEnvironment.fromSample` maps the trunk's `EnvironmentRenderer.update` (light direction / `lightDiffuse` / raw sky ambient / tone-mapped horizon sky); wired into `RegionConnect` after CONNECTED (fire-and-forget, disconnect cancels, CONNECTED-guarded apply; a null fetch leaves the sky alone). Finding: the trunk's env package grew — `EnvSample.ambientColor` is now the RAW sky ambient (not the cloud-shadow-raised `sunAmbient`), the no-cycle fallback is the built-in default (the WindLight wall-clock estimate is gone), and `Windlight.kt` + the XML presets are deliberately NOT vendored.
- [x] CrossedRegion auto re-enter: `pendingCrossing` → fresh `RegionConnect.connect` on the neighbour (landed Dec 4, 2026 — docs/M2-REGION-CROSSING.md): the trunk's `onMessage` → `enterSimulator` discipline (head `e5839404`): the crossing is recorded + counted, the old region's objects are forgotten before the new circuit starts, and the re-enter runs with the same session / agent / circuit code on the neighbour's host / port / seed capability, starting at the crossing's position; chained crossings re-enter again, a failed re-enter ends the connection with the trunk's wording, and a disconnect cancels an in-flight re-enter. No child-circuit promotion (the shell holds none) and no fallback to the old region (its circuit is closed before the new handshake) — both are documented deviations. The activity's status line follows crossings now (follow-up landed Dec 5, 2026 — docs/M2-REGION-CROSSING.md): each re-enter reports its new region (or its failure) through `RegionConnect.onRegionChanged`, and the activity rewrites the flat status line from `regionChangeStatusText` and refreshes the form snapshot, so the VR panel follows too.
- [x] Zero-copy path: Filament on the XR session's Vulkan device (replaces the host-staging copy). Part 1 landed Dec 4, 2026 — docs/M2-ZEROCOPY.md: the native `XrVulkanPlatform` (`VulkanPlatform` subclass + `VulkanSharedContext` from the session's Vulkan handles) mapping Filament's swapchain calls onto the XR swapchains (createSwapChain takes the `XrSwapchain` handle, acquire = acquire + bounded wait, present = empty queue submit on `finishedDrawing` then release, `transitionSwapChainImageLayoutForPresent` off so images stay `COLOR_ATTACHMENT_OPTIMAL` at release). Findings: Filament 1.81.0's released include tree does NOT ship `bluevk/BlueVK.h` (3-line shim in `app/src/main/cpp/filament-shim/` supplies the Vulkan types; no `bluevk::` symbol is referenced); the filament-android AAR ships no C++ static libs, so the Gradle link comes from the extracted android-native tgz via `FILAMENT_NATIVE_DIR` in CMakeLists.txt (stub builds honestly without it). Part 1 creates the platform best-effort (the copy path still renders). Part 2 landed Dec 4, 2026 — docs/M2-ZEROCOPY-PART2.md: the Filament Engine is created on the platform (`Engine::create(VULKAN, platform, &sharedContext)` from the JNI copy — the single-copy rule: the Engine must come from `libfilament-jni.so`, never a second statically-linked Filament copy, because the Java renderer creates entities through the JNI copy's `utils::EntityManager` singleton), one Filament `SwapChain` per XR swapchain (`engine->createSwapChain((void*)xrSwapchain, 0)`, wrapped in Kotlin with `SwapChain.wrap`), and the renderer renders straight into the XR images (per-eye `beginFrame(eyeSwapChain)` → `render(view)` → `endFrame`; the acquired index is read off the platform after the eye renders and handed to `xrEndFrame`). The Java API offers no public custom-platform path in 1.81.0 (`Engine.Builder` has no `platform()`; the wrap is reflection over the private `Engine(long, Config)` constructor, which fails loudly if Filament changes it). Any zero-copy failure falls back to the copy renderer and never aborts Enter VR. The Gradle build now passes both native dirs from gradle properties (`-PfilamentNativeDir=` / `-PfilamentJniDir=`); unset means the stubs. UNVERIFIED-ON-DEVICE: nothing here has run on a Quest — the live-session shared context, the Engine-on-platform render, and the render-target layout are first-run-on-hardware items.
- [x] VR panels (quad layers) for the login form (landed Dec 4, 2026 — docs/M2-VR-PANELS.md): the login form's VR presence is an OpenXR quad layer (`XrCompositionLayerQuad`) submitted with the projection layer on rendered frames — native quad swapchain (format picked from the runtime's list, COLOR_ATTACHMENT + TRANSFER_DST usage) with a one-call acquire + wait + fill + release, pure-Kotlin panel model (`VrPanelGeometry` 1024×512 px / 0.9 m × 0.45 m / 1.2 m out, `placePanelInFrontOfHead` — orientation IS the head orientation, the quad's +Z front face points back at the wearer — `VrPanelController` show / hide), placeholder pixels (dark gradient + teal border + "LINKPOINT" / "LOGIN" in a 5×7 font), quad layer in `endFrame` after the projection layer (back-to-front order), session + activity wiring (best-effort create on Enter VR, shown while the login form is up, hidden on login success, never shown when entering VR after login). Host-verified by ProbeHarness section 27 + the host quad test (stub + real). The Vulkan fill path and the quad layer in a live `xrEndFrame` are first-run-on-hardware items. NOT in this step: the live login form's pixels (View → texture — the follow-up), panel interaction (M4 Touch), a world-locked panel (this one follows the head).
- [x] Rig placement (landed Dec 6, 2026 — docs/M2-RIG-PLACEMENT.md): the frame loop fed the raw LOCAL head pose (Y-up, −Z forward, tracking-origin) into `StereoHeadPose`, whose contract is SL world — so the camera sat near the LOCAL origin while the objects stood at region coordinates, ~180 m away for a typical spawn, past the 128 m draw distance, and the world culled to sky, with a 90° orientation error on top. Pure-Kotlin `RigPlacement` (the avatar's region feet from `RegionConnect.cameraPosition` + the frame offset, snap-turn + calibration — the torso yaw cancels out, so no solved pose is needed) places the render camera, the panel pointer's laser, and the capture indicator dots into region space; the panel quad layer, the pointer, and the capture sampler stay LOCAL, and a null or unplaceable placement falls back to the verbatim LOCAL pose. The calibration doc was corrected with it: the local avatar's *bones* stay raw while its *entity rotation* carries the whole frame offset. Host-verified by ProbeHarness section 76 (15 checks, harness 1286 total). Still owed: first run on a Quest.
- [ ] First run on a Quest.

- [x] Design pinned: docs/EYE-TRACKING.md — Quest Pro first, Bento eye bones + grid LookAt, privacy rules (double opt-in, local-only, never logged/reported), head-gaze fallback for Quest 2/3/3S.
- [ ] Base work (lands in linkpoint-base first): gaze → LookAt core surface with grid-rate throttling owned by the core.
- [ ] Shell work: OpenXR eye-gaze capture, clamp/smoothing, eye-bone drive — the indicator + toggles landed Dec 5, 2026 as the M5 capture toggle (docs/M5-CAPTURE-TOGGLE.md), shared with face tracking; the LookAt half still waits on the base surface.

## M3 full tracked avatar (Joe's order, Dec 4, 2026)

Joe: "build it out and everything. and we need proper arm, body,
etc tracking, and sending those poses back to grid so others see
them" — spec: the quest goal's `files/tracking-spec.md`, design:
docs/TRACKING.md. Eye tracking (above) is one capture source of
this milestone, under the same privacy family.

- [x] Core pose package (landed Dec 4, 2026 — docs/TRACKING.md):
  pure-Kotlin `app.linkpoint.core.tracking` — `TrackedPose` +
  joint/provenance model (TRACKED / IK_SOLVED / ESTIMATED /
  DEFAULT, never upgraded — blends weaken, IK from an estimated
  target caps at ESTIMATED, skeleton filling forces DEFAULT),
  three-state capability types for body / hand / controller /
  eye sources (`resolveCapability`, mirroring the eye-tracking
  probe), analytic two-bone IK (`TwoBoneIk` + `ArmIkSolver`:
  shoulder from the torso, wrist target, elbow pole, honest
  reach clamping), the torso estimator (pelvis / chest / body
  yaw from head pose + avatar shape: lagged yaw follow with
  untwist, crouch from head height, stance legs through the
  same IK), and the hand-joint mapper (26-joint XR hand
  tracking → Bento finger bones + tips; controller
  trigger/grip curl fallback via template FK, IK_SOLVED).
  Host-verified by ProbeHarness section 22 (IK reach/clamp,
  torso crouch/yaw, provenance never-upgrade, finger extremes).
  Capture and egress are NOT in this chunk — nothing here has
  seen a live signal or a device.
- [x] Capture seams at session attach (landed Dec 4, 2026 —
  docs/M3-CAPTURE.md): the attach instance enables the capture
  extensions the runtime offers — eye gaze
  (`XR_EXT_eye_gaze_interaction`), hand tracking
  (`XR_EXT_hand_tracking`), body tracking (`XR_FB_body_tracking`)
  — reads each one's system-properties support flag, and resolves
  the three-state capabilities (`TrackingCapabilities`) from the
  headset model + attach facts + OS permissions (read live at
  attach). Controllers stay ABSENT-unknown until the action-set
  chunk probes the Touch interaction profile. The JNI attach wire
  grew `String[7]` → `String[13]` for the six capture flags.
  Host-verified by ProbeHarness section 23 + the host session
  test (selection rule unit-checked; a failed attach reports no
  capture facts). The enablement + support query only run on a
  live runtime — nothing here has seen a live signal.
- [x] Per-frame capture sampling (landed Dec 4, 2026 —
  docs/M3-SAMPLING.md): action sets / hand trackers / eye-gaze
  + body spaces feeding the core solver per frame, with One-Euro
  gaze filtering (yaw ±25° / pitch ±15°, wrap-aware); body-tracked
  joints pass through with retargeting, flagged TRACKED;
  controllers probed via the Touch interaction profile (created →
  PRESENT, failed → ABSENT). Host-verified by ProbeHarness
  section 24 + the host sample test (stub + real). The live path
  (action sets, hand trackers, body tracker against a running
  session) has seen no runtime — nothing here has seen a live
  signal.
- [ ] Grid egress Layer 1: RegionConnect's AgentUpdate path
  extended with the solved head/torso at grid rate; LookAt
  rides the base gaze→LookAt surface (linkpoint-base first,
  still owed, shared with eye tracking). Shell half landed
  Dec 4, 2026 — docs/M3-EGRESS-LAYER1.md: `PoseAgentUpdate`
  (torso yaw → body rotation, head joint relative to the
  body, w-positive wire quats, 2 s freshness, idle fallback)
  + `RegionConnect` pose source (`frameLoop?.lastSolved`) +
  harness section 25. LookAt half BLOCKED: the base tree
  this job can reach (`base-seed`) is diverged from
  linkpoint-base remote main `f251ca87` (no remote
  configured, local queue unpushed) — syncing base belongs
  to the linkpoint-base workstream; see the doc.
- [x] Local avatar drive (landed Dec 4, 2026 —
  docs/M3-LOCAL-DRIVE.md): the solved pose drives the wearer's
  own Bento avatar — `LocalAvatarDrive` maps each solved frame
  to parent-relative bone rotations (`parent⁻¹ * joint`, pelvis
  as the root), gaze eye bones (`mEyeLeft` / `mEyeRight`,
  re-clamped ±25°/±15°, head-gaze identity when there is no
  gaze, never faked), and finger bends passed through with
  Bento names and provenance intact; a bone whose joint or
  parent is absent is omitted, never filled (the sampler's IK
  arms have no collar joint, so the shoulder bones are honestly
  omitted while elbows and wrists still drive). Wired into the
  frame loop (`FrameLoop.lastDriven`, `@Volatile`; a drive
  failure never fails the frame) with a status-line readout.
  The drive also fixed `HandMapper.fromControllerCurl`, which
  stored `wrist.rotation * bend` for finger bones instead of
  the per-joint bend its docstring promised. The avatar mesh
  that draws the driven bones landed as the next two chunks
  (docs/M3-AVATAR-PROXY.md, docs/M3-AVATAR-MESH.md). Then
  Layer 2 (Linkpoint↔Linkpoint pose stream, base surface
  first) — stock viewers do not see Layer 2 and the UI must
  not imply they do.
- [x] Avatar mesh rendering, first chunk (landed Dec 4, 2026 —
  docs/M3-AVATAR-PROXY.md): forward kinematics over the driven
  Bento bones (`AvatarKinematics` — the canonical parent table
  moved here from the drive, joint world transforms the skinned
  mesh will consume as bone matrices, honest absence with the
  missing-link-identity rule so an elbow still drives without
  a collar) + the pose proxy the world scene draws from
  `FrameLoop.lastDriven` (one unit-cube entity per joint/limb,
  avatar placeholder appearance, anchored so the FK head lands
  on the rig head position). Host-verified by ProbeHarness
  section 29. The skinned Bento mesh itself is the next chunk —
  it needs the avatar's mesh asset fetched from the grid (no
  fetcher in the shell yet) and Filament skinning over the FK
  transforms from this chunk.
- [x] Skinned Bento mesh, part 1 (landed Dec 4, 2026 —
  docs/M3-AVATAR-MESH.md): the wearer's system body, GPU-skinned
  from the driven pose — the trunk's procedural `AvatarBodyMesh`
  + `AvatarRig` skeleton (157 joints, `MeshSkinner` palette →
  `setBonesAsMatrices`), bridged from the driven bone map by
  `AvatarPoseBridge` (pelvis at sole height + crouch delta,
  shape scale on the entity transform, anchor lands the skinned
  head on the rig head) and drawn by `SkinnedAvatarMesh` in the
  world scene, replacing the proxy while it draws. Host-verified
  by ProbeHarness section 30 (536 checks total). The system body
  needs NO grid fetch — it is procedural. Still owed: the worn
  mesh-attachment fetch (now landed — see below), baked textures
  (now landed — docs/M3-BAKED-TEXTURES.md; all four faces wore
  the placeholder skin tone meanwhile), and first-run-on-Quest
  proof that the prim material actually skins.
- [x] Worn mesh-attachment fetch (landed Dec 4, 2026 —
  docs/M3-MESH-FETCH.md): the trunk's `MeshFetcher` /
  `AssetFetcher` (vendored byte-identical at trunk head
  `b5d51ec9` with its J2k closure) over the region's GetMesh2
  capability (GetMesh fallback), the caps map stored once per
  connect on `RegionConnect` (one seed POST serves the caps
  store + the environment fetch), and the shell-owned
  `WornMeshAttachments` resolver (worn mesh attachments →
  fetch entries + driven-pose anchors + `readyAttachmentIds`
  for BoM auto-hide), ticked once per frame from the world
  scene. Host-verified by ProbeHarness section 31. Drawing the
  ready attachments (upload + anchor + skinning) is the next
  chunk — fetched meshes are not on screen yet.
- [x] Draw ready worn-mesh attachments + BoM auto-hide (landed
  Dec 5, 2026 — docs/M3-MESH-DRAW.md): the pure `WornMeshDrawPlan`
  (READY + decoded + anchor only, placed at the driven-pose
  anchor scaled by the bridged height scale) + the Filament
  `WornMeshDraw` (one entity per READY entry, rigged faces via
  `Geometry.uploadRigged` + per-frame `MeshSkinner.palette` →
  `setBonesAsMatrices` over the mesh's own skin) + BoM auto-hide
  (`WornMeshState.hiddenClassicSlots` from the trunk's official
  rule, gated on ready ids; `SkinnedAvatarMesh` rebuilds without
  the covered faces). The trunk `AvatarRig` re-vendor at
  `b5d51ec9` rides this chunk (the CI #65 procedural-pose
  factoring — `proceduralLocalRotations` +
  `proceduralPelvisOffsetZ` — behaviour-identical, harness-checked).
  Host-verified by ProbeHarness section 32. Still owed: baked
  textures (now landed — see below), Layer 2, first run on a Quest.
- [x] Baked textures (landed Dec 5, 2026 —
  docs/M3-BAKED-TEXTURES.md): the wearer's four baked
  appearance textures (head / upper / lower / eyes) resolved
  from the `AvatarAppearance` state + the avatar object's
  TextureEntry (classic fallback for legacy sims) and fetched
  through the trunk's `TextureFetcher` over the region's
  GetTexture capability, uploaded to Filament through the
  trunk's `GpuTextures` (eight uploads a frame plus a 4 MiB
  per-frame byte cap, preview mip +
  in-place promotion), and applied to the four system-body
  faces — the placeholder skin tone is only the
  before-they-land state. `IMG_INVISIBLE` hides its face;
  a re-bake rebuilds the body on the new id. The material
  instances are caller-owned now (`WorldMaterials
  .unsharedFace`), so a promoted or evicted texture never
  leaves a face bound to a dead texture. Host-verified by
  ProbeHarness section 33. Still owed: Layer 2, first run on
  a Quest.
- [x] Attachment-face textures (landed Dec 5, 2026 —
  docs/M3-ATTACHMENT-TEXTURES.md): each ready worn-mesh
  attachment's faces resolved from the attachment object's
  TextureEntry through `AvatarAppearanceResolver
  .resolveTexture` (BoM sentinels → the baked UUIDs, shared
  with the baked body faces so the texture downloads once),
  fetched through the trunk's `TextureFetcher` over
  GetTexture, uploaded through the same `GpuTextures`, and
  applied per face with the entry's own appearance — one
  caller-owned material instance per face, rebuilt when the
  face map or the uploaded textures change; `IMG_INVISIBLE`
  hides the face instead of drawing it. Host-verified by
  ProbeHarness section 34. Still owed: Layer 2, first run
  on a Quest.
- [x] `.anim` joint constraints (landed Dec 5, 2026 —
  docs/M3-ANIM-CONSTRAINTS.md): the trunk's Phase 1 solver
  re-vendored at trunk head `e62cc9fb` (`AnimConstraints.kt`
  new, `AnimationPlayer.kt` + `AvatarRig.kt` re-vendored) —
  POINT / PLANE chains, the chainLength-0 positional move,
  and the ease-window weight with the `easeOutStop == 0`
  quirk, solved after `computePose`'s first FK pass and
  re-run, so a constrained hand now lands on its target
  instead of the constraint playing silently ignored.
  Host-verified by ProbeHarness section 50 (883 checks
  total). Still owed: Layer 2, first run on a Quest.
- [x] Render core (landed Dec 5, 2026 —
  docs/M3-RENDER-CORE.md): the trunk's 3D-backend-selector
  re-vendor at trunk head `98b61e9e` — `Geometry.kt` +
  `GpuTextures.kt` re-vendored byte-identical with the new
  `NativeBufferPool.kt` (`TextureUploadBudget` included):
  `packVertices` reuses pooled scratch slabs instead of
  allocating five direct buffers per mesh/skin update, the
  upload budget is now 8 uploads + 4 MiB per frame (first
  upload of a frame always admitted), and the renderer
  releases the pooled slabs at teardown. Host-verified by
  ProbeHarness section 51 (7 checks, 890 total). Still owed:
  Layer 2, first run on a Quest.
- [x] Pose calibration (landed Dec 5, 2026 —
  docs/M3-CALIBRATION.md): the pure-Kotlin `PoseCalibration`
  model (the offset that brings the wearer's facing at tap
  time to zero) + the calibration parameter on the posed
  AgentUpdate builder (body yaw only — the head-relative
  rotation is invariant under it) + the `calibrationSource`
  on `RegionConnect` + the CALIBRATE row on the
  capture-settings view (face forward, then tap; NO HEAD
  TRACKING YET with no solved frame; cleared on Exit VR,
  never persisted). Host-verified by ProbeHarness section 52
  (12 checks, 902 total). Still owed: Layer 2, first run on
  a Quest.
- [ ] Layer 3 (stock-viewer procedural animation assets):
  later, Joe's call after Layer 2 works, with the
  bandwidth/latency cost documented first.
- [ ] Simulator / device verification: SpatialSim for the
  functional flow, a real Quest for truth — nothing in M3 is
  claimed on-device until then.

## M4 Touch / locomotion

Started Dec 5, 2026 — Layer 2 is blocked on the base surface
(linkpoint-base remote main unchanged at `f251ca87`, no
gaze→LookAt surface yet) and Layer 3 is Joe's call after Layer
2, so M4 is the next genuinely workable step.

- [x] Touch input + thumbstick locomotion, step 1 (landed
  Dec 5, 2026 — docs/M4-TOUCH-LOCOMOTION.md): the native
  sampler's Touch actions (thumbstick axes + face buttons, 17
  bindings with fallback to the original 8) + the sample wire's
  6-field touch tail (371 → 377) + the pure-Kotlin
  `TouchLocomotion` model (dead zone, run threshold, snap turn
  30° with cooldown + re-arm, fly toggle, jump latch) riding the
  region connect's AgentUpdate control flags + the snap-turn yaw
  offset on the posed body yaw. Host-verified by ProbeHarness
  section 35. Still owed: applying the snap-turn offset to the
  local avatar mesh, panel interaction (laser pointer + click),
  first run on a Quest.
- [x] Snap-turn offset on the local avatar mesh (landed
  Dec 5, 2026 — docs/M4-TOUCH-LOCOMOTION.md, step 2): the
  `AvatarTurn` seam turns the system body, the worn-mesh
  attachments, and the pose proxy about the tracked head's
  vertical line, so the mesh head stays pinned to the tracked
  head while the body turns beneath it — the same offset the
  grid already sees. Host-verified by ProbeHarness section 36
  (14 checks, harness 622 total). Still owed: panel
  interaction (laser pointer + click), first run on a Quest.
- [x] Panel interaction: laser pointer + click (landed
  Dec 5, 2026 — docs/M4-TOUCH-LOCOMOTION.md, step 3): the
  pure-Kotlin `PanelPointer` (the ray–quad hit in panel UV
  from the controllers' aim poses, the trigger's press edge
  as a click with hysteresis, the nearer hand pointing on a
  tie the right) stepped by the capture sampler while the
  login panel is up, mirrored by the frame loop, with the
  laser beam drawn in the world scene as one thin teal box
  and the hover / click reported on the status line. A click
  was an event, not an action, until the View → texture chunk
  wired it to the form's fields. Host-verified by
  ProbeHarness section 37 (20 checks, harness 642 total).
  Still owed: first run on a Quest.
- [x] The live login form's pixels — View → texture (landed
  Dec 5, 2026 — docs/M4-TOUCH-LOCOMOTION.md, step 4): the
  pure-Kotlin `LoginFormPixels` rasterizer draws the live
  form (fields, focus ring, hover highlight, checkboxes,
  LOG IN button, status line) into RGBA8 from the activity's
  UI-thread snapshot, the native quad fill uploads caller
  pixels, the controller falls back to the placeholder when
  the pixel path fails, and the frame loop delivers panel
  clicks to the form's fields (focus the field, toggle the
  checkbox, log in). The panel shows the form now; the
  placeholder is only the fallback. Host-verified by
  ProbeHarness section 38 (20 checks, harness 662 total).
  Still owed: a VR keyboard, first run on a Quest.
- [x] The VR keyboard (landed Dec 5, 2026 —
  docs/M4-TOUCH-LOCOMOTION.md, step 5): the pure-Kotlin
  `VrKeyboard` model (layout + one-shot shift + backspace +
  DONE) and its rasterizer share the panel palette + 5×7 font
  with the form (the drawing helpers now live in
  `PanelPixels.kt`); tapping a text field switches the panel to
  the keyboard view on the same quad swapchain, DONE returns to
  the form, and key presses edit the focused field's real
  EditText (at the end — the cursor moves there). The keyboard
  covers letters, digits, space, ".", "-", "_", "@"; other
  symbols still need the flat form. Host-verified by
  ProbeHarness section 39 (21 checks, harness 683 total).
  Still owed: first run on a Quest.
- [x] The VR keyboard's full symbol set (landed Dec 5, 2026 —
  docs/M4-TOUCH-LOCOMOTION.md, step 6): the SYM / ABC symbols
  page carrying the 28 punctuation marks the letters page lacks
  (including "~") plus the digits 1–9 — every printable ASCII
  character is now a key on one page or the other (0 stays on
  the letters page's digit row) — and the 32 punctuation glyphs
  the shared 5×7 font grew (`PanelPixels.kt` + the native
  `xr_quad.cpp` kFont, kept in sync), so the ".", "-", "_", "@"
  keys finally draw labels instead of blank keys. A page flip
  neither uses nor clears shift; the ABC toggle wears the teal
  fill while the symbols page is up. Host-verified by
  ProbeHarness section 48 (22 checks, harness 853 total).
- [x] Mid-field editing (landed Dec 5, 2026 —
  docs/M4-TOUCH-LOCOMOTION.md, step 7): the "<" / ">" cursor
  keys on the bottom row of both pages (SPACE narrows to three
  columns), characters insert at the cursor, DEL deletes the
  character before it, and the value box draws a caret at the
  cursor — windowed so it stays visible on a long value — with
  the snapshot carrying each field's caret from its EditText.
  Host-verified by ProbeHarness section 49 (17 checks, harness
  870 total). Still owed: first run on a Quest.
- [ ] First run on a Quest.

## M5 social + face-tracking evaluation

Started Dec 5, 2026 — M4 is complete except first run on a Quest,
Layer 2 is still blocked on the base surface (linkpoint-base
remote main unchanged at `f251ca87`, no gaze→LookAt surface yet)
and Layer 3 is Joe's call after Layer 2, so M5 is the next
genuinely workable step. Face tracking is evaluated under the same
privacy rules as eye tracking (docs/EYE-TRACKING.md): OS
permission + in-viewer opt-in (default off proposed, Joe to
confirm), on-device only, never logged/reported, off stops
capture the same frame.

- [x] Face-tracking evaluation, part 1 — capability probe + core
  model (landed Dec 5, 2026 — docs/M5-FACE-TRACKING.md): the
  attach instance enables `XR_FB_face_tracking2` (the v2
  70-weight API; v1 is never enabled) when the runtime enumerates
  it, reads the *visual* support flag only (audio face tracking
  is never enabled or queried), and resolves the three-state face
  capability (Quest Pro only) through the same resolver as the
  other capture sources; the JNI attach wire grew `String[13]` →
  `String[15]`; the pure-Kotlin `FaceTracking` model carries the
  70 `XrFaceExpression2FB` weights in SDK order, the eight
  expression channels the drive will consume, and the honesty
  rule that the eye-look weights are not gaze (no channel reads
  them). Host-verified by ProbeHarness section 40 (19 checks,
  harness 703 total). Still owed: first run on a Quest Pro.
- [x] Per-frame face sampling (step 2, landed Dec 5, 2026 —
  docs/M5-FACE-SAMPLING.md): one visual-only
  `XR_FB_face_tracker2FB` created at session begin, read once per
  frame at the frame loop's predicted display time, the 70 weights
  + 2 confidences over a 78-field JNI wire, the pure-Kotlin
  `FaceSampler` smoothing them (invalid frames dropped, audio
  refused) and the frame loop mirroring `lastFace`; session +
  activity wiring best-effort, so a headset without face cameras
  builds no sampler and reports no error. Host-verified by
  ProbeHarness section 41 (22 checks, harness 725 total) + the
  host face test (stub + real). Still owed: first run on a
  Quest Pro.
- [x] Avatar face drive (step 3, landed Dec 5, 2026 —
  docs/M5-FACE-DRIVE.md): the pure-Kotlin `FaceDrive` maps the
  smoothed face frame into Bento facial bones (brows, lids —
  blink joining the eye-bone drive — jaw, lips, cheeks, chin,
  nose, tongue; max angles are starting values to tune
  on-device), confidence-gated per region, refused for invalid /
  audio / DEFAULT frames, merged into the local avatar drive and
  the frame loop drives it the same frame it was sampled — so
  the skinned system body wears the face through the bridge.
  Host-verified by ProbeHarness section 42 (21 checks, harness
  746 total). Still owed: first run on a Quest Pro.
- [x] In-viewer capture toggle + live indicator (step 4, landed
  Dec 5, 2026 — docs/M5-CAPTURE-TOGGLE.md): the pure-Kotlin
  `CaptureToggles` model (eye bones / eye LookAt / face, proposed
  default all off, resolved against the probed three-state
  capabilities so an absent or permission-denied source forces
  its toggle off) gates the drive, the sampler (gaze dropped +
  filters reset on disable) and the frame loop (face tracker not
  read, in-flight face dropped) the same frame it flips; the
  capture view on the login panel (CAPTURE button, same quad
  swapchain + pointer as the VR keyboard, DONE returns) flips
  and persists the three toggles with refusal reasons, and the
  Enter VR status message reports "Face live." only when the
  face toggle is effectively on plus the toggle summary.
  Host-verified by ProbeHarness section 43 (27 checks, harness
  773 total). Still owed: the persistent in-world indicator after
  login (now landed — see below), the native-side eye-gaze action
  skip (now landed — see below), first run on a Quest Pro.
- [x] Persistent in-world capture indicator (step 5, landed
  Dec 5, 2026 — docs/M5-CAPTURE-INDICATOR.md): the pure-Kotlin
  `CaptureIndicator` plan — two head-locked dots in the
  lower-right of the view (teal eye, amber face, 12 mm at 0.9 m)
  drawn only for sources actually live this frame (eye live =
  toggle on + a real gaze in the solved frame; face live =
  toggle on + a face frame standing) — mirrored by the frame
  loop (new step 6e) and drawn by the world scene after login,
  with the flat status line naming the same state. Host-verified
  by ProbeHarness section 44 (13 checks, harness 786 total).
  Still owed: first run on a Quest Pro.
- [x] Native-side eye-gaze action skip (step 6, landed Dec 5,
  2026 — docs/M5-EYE-GAZE-SKIP.md): `CaptureToggles
  .capturesEye` (either eye toggle on) rides the sample path
  from the frame loop to the native locate — when both eye
  toggles are off the native sample skips the eye-gaze action
  entirely, so no gaze data is read from the runtime at all;
  the wire stays 377 fields (the gaze fields arrive as invalid
  zeros) and the controllers / hands / body sample exactly as
  before. LookAt on alone still samples the gaze while the
  local eyes stay identity. Host-verified by ProbeHarness
  section 45 (13 checks, harness 799 total). Still owed: the
  social half, first run on a Quest Pro.
- [x] Social, part 1 — presence + nameplates (landed Dec 5, 2026 —
  docs/M5-SOCIAL.md): the pure-Kotlin `ResidentPresence` from the
  session feed's snapshot (other avatars in range, nearest first,
  our own avatar never plated, names unresolved until the
  GetDisplayNames lookup lands — plates read "Resident"
  meanwhile), the `NameplatePixels` rasterizer sharing the panel
  5×7 font, and the world scene drawing one billboarded textured
  quad per plate (single-face geometry, fullbright, caller-owned
  material instance) + the flat status line naming the count.
  Host-verified by ProbeHarness section 46 (16 checks, harness
  815 total). Part 2 landed Dec 5, 2026 (docs/M5-SOCIAL.md) —
  the GetDisplayNames lookup: the region's capability URL over
  the caps map the connect stores (asked for explicitly — not
  in the trunk's WANTED list), the pure LLSD request / reply
  shape, and the per-region `DisplayNameCache` the activity's
  presence listener drives and the scene's names provider
  reads, so plates read real names once the lookup answers
  (unanswered ids stay "Resident", never invented). Host-verified
  by ProbeHarness section 47 (16 checks, harness 831 total).
  Still owed: the face-driven social cues for others (Layer 2),
  first run on a Quest Pro.
- [ ] Social, part 2 — face-driven social cues for other residents
  (over the Layer 2 pose stream) + the GetDisplayNames lookup.
- [ ] First run on a Quest Pro.

## M6 parity with the flat viewer

Started Dec 5, 2026 — M1–M5 are complete except first run on
a Quest (Pro, for the eye/face paths), Layer 2 is still
blocked on the base surface (linkpoint-base remote main
unchanged at `f251ca87`, no gaze→LookAt surface yet) and Layer
3 is Joe's call after Layer 2, so M6 is the next genuinely
workable step: the flat viewer's in-world features, rebuilt
for VR one at a time. Step 22 was an M2 follow-up, not a
flat-viewer feature: the rig placement the object-touch step
needs (the frame loop was feeding the raw LOCAL head pose to
the SL-world camera, so the world culled to sky) — see the M2
section, docs/M2-RIG-PLACEMENT.md.

- [x] In-world chat, step 1 — receive + log + send (landed
  Dec 5, 2026 — docs/M6-CHAT.md): the pure-Kotlin `VrChat`
  log (`VrChatLog` + `ChatLine` + `ChatKind` + `ChatSend`,
  capped at 50 lines, own-echo dedup, "/me" as EMOTE, blank
  sender as "Resident", unknown chatType as SAY) fed by the
  region connect's `onChat` listener from the vendored trunk's
  `Incoming.ChatFromSimulator` decode, the `sendChat` path on
  the circuit (reliable `ChatFromViewer`, channel 0, false
  when not CONNECTED), and the latest line on the flat status
  line. Host-verified by ProbeHarness section 55 (20 checks,
  harness 942 total). Still owed: instant messages, first run
  on a Quest.
- [x] In-world chat, step 2 — panel view + composer (landed
  Dec 5, 2026 — docs/M6-CHAT.md): the pure-Kotlin `VrChatPanel`
  (newest 9 lines, composer + SEND + DONE, "NO CHAT YET" when
  empty, SEND dimmed on a blank draft) toggled by the Y button
  after login (held Y never re-fires; Menu left to Horizon OS,
  X unbound), the composer opening the VR keyboard on the CHAT
  field (zero rect, never a form hit), SEND parsing via
  `ChatSend.parse` through `RegionConnect.sendChat`, the draft
  standing across close and clearing on login success / Exit
  VR, opening the panel marking the log read and the flat
  status line now showing the unread count. Host-verified by
  ProbeHarness section 56 (15 checks, harness 957 total).
- [x] Instant messages, step 3 — receive + log + send (landed
  Dec 5, 2026 — docs/M6-CHAT.md): the pure-Kotlin
  `VrInstantMessage` log (`VrImLog` + `ImThread` + `ImLine` +
  `ImSend`, one thread per correspondent, capped at 50 lines per
  thread, only dialog 0 logged — group sessions, offers and
  typing notices are not 1:1 chat, blank sender as "Resident"
  with upgrade when named, own-send logged at once with relay
  -echo dedup, a message sent from another viewer landing in
  the recipient's thread as own) fed by the region connect's
  `onInstantMessage` listener from the vendored trunk's
  `Incoming.InstantMessage` decode, the `sendInstantMessage`
  path on the circuit (reliable `ImprovedInstantMessage`,
  dialog 0, the deterministic XOR session id, false when not
  CONNECTED), and the latest IM on the flat status line with the
  total unread count. Host-verified by ProbeHarness section 57
  (19 checks, harness 976 total). Still owed: first run on a
  Quest.
- [x] Instant messages, step 4 — thread view + reply composer
  (landed Dec 5, 2026 — docs/M6-CHAT.md): the pure-Kotlin
  `VrImPanel` (thread list + one thread's log + composer on the
  same quad panel, latest thread first then newest-created
  first, newest 9 threads / 9 lines, unread rows bright and
  read rows dim, "NO IMS YET" when empty) reached from the chat
  view's IMS button (badged with the total unread count), the
  thread's composer opening the VR keyboard on the IM field
  (zero rect, never a form hit), SEND parsing via `ImSend.parse`
  through `RegionConnect.sendInstantMessage`, the draft standing
  across close and clearing on login success / Exit VR, opening
  a thread marking it read and lines arriving while it is open
  marked read at once. Host-verified by ProbeHarness section 58
  (19 checks, harness 995 total). Still owed: first run on a
  Quest.
- [x] Group sessions, step 5 — receive + log + send (landed
  Dec 5, 2026 — docs/M6-CHAT.md): the pure-Kotlin `VrGroupLog`
  (one session per group conversation, keyed by the wire session
  id, the group recorded from the toAgentId, capped at 50 lines
  per session, blank sender as "Resident", own-send logged at
  once with relay-echo dedup, a message sent from another viewer
  landing in the session as own, the group's name blank until
  the grid gives it — "Group chat" as the display label meanwhile)
  fed by the region connect's `onGroupMessage` listener (dialog
  17 only; the 1:1 listener hears it too and its log is the
  filter), the `sendGroupMessage` path on the circuit (reliable
  `ImprovedInstantMessage`, dialog 17, the group session id as
  the IM session id and the group id as the toAgentId, carried
  separately, false when not CONNECTED), and the latest group
  line on the flat status line with the total unread count.
  Host-verified by ProbeHarness section 59 (20 checks, harness
  1015 total). Still owed: the group view + reply composer,
  the group-name resolution, first run on a Quest.
- [x] Group sessions, step 6 — session view + reply composer +
  group-name resolution (landed Dec 5, 2026 —
  docs/M6-CHAT.md): the pure-Kotlin `VrGroupPanel` (session
  list + one session's log + composer on the same quad panel,
  latest session first then newest-created first, newest 9
  sessions / 9 lines, unread rows bright and read rows dim,
  "NO GROUPS YET" when empty) reached from the chat view's
  GROUPS button (top-left, badged with the total unread count),
  the session's composer opening the VR keyboard on the GROUP
  field (zero rect, never a form hit), SEND parsing via
  `GroupSend.parse` through `RegionConnect.sendGroupMessage`,
  the draft standing across close and clearing on login success
  / Exit VR, opening a session marking it read and lines
  arriving while it is open marked read at once — and the
  group-name resolution: the region connect's
  `onAgentGroupData` listener (the vendored trunk's
  AgentGroupDataUpdate decode) naming the sessions from the
  wearer's group list, by group id, applied only when the list
  is ours. Host-verified by ProbeHarness section 60 (18
  checks, harness 1033 total). Still owed: first run on a
  Quest.
- [x] Typing notices, step 7 — presence in the IM thread view
  (landed Dec 5, 2026 — docs/M6-CHAT.md): the pure-Kotlin
  `VrTyping` presence (dialogs 41/42, 15 s expiry, a repeat
  start refreshes, a real message from the peer clears it
  through `clearFor`) fed by the region connect's `onTyping`
  listener (the 1:1 log ignores dialogs 41/42, the typing
  presence ignores everything else), the IM list row reading
  "(typing)" while the peer types and the open thread showing
  "… is typing..." teal on its status line (hidden while a
  send status is showing), the presence pruned with the frame
  time in the pixels provider and cleared on each fresh login.
  Host-verified by ProbeHarness section 61 (16 checks, harness
  1049 total). Still owed: first run on a Quest.
- [x] Inventory offers, step 8 — receive + log + accept/decline
  (landed Dec 5, 2026 — docs/M6-CHAT.md): the pure-Kotlin
  `VrInventoryOffer` log (`VrOfferLog` + `InventoryOfferEntry`
  + `OfferSend`, one entry per offer keyed by the wire session
  id, capped at 20 entries, blank sender as "Resident" with
  upgrade on a re-offer, blank item name falling back to the
  trunk's asset-type label, a re-offer of an answered session
  ignored so the answer stands) fed by the region connect's
  `onInventoryOffer` listener (dialogs 4/9; the 1:1 listener
  hears them too and its log is the filter), the
  `answerInventoryOffer` path on the circuit (reliable
  `ImprovedInstantMessage`, dialog 5/6 for a resident offer,
  10/11 for a task offer, on the offer's session id, the
  offer's own binary bucket echoed back, false when not
  CONNECTED), and the latest offer on the flat status line with
  the unanswered count. Host-verified by ProbeHarness section
  62 (17 checks, harness 1066 total). Still owed: first run on
  a Quest.
- [x] The offer view + ACCEPT / DECLINE buttons, step 9
  (landed Dec 5, 2026 — docs/M6-CHAT.md): the pure-Kotlin
  `VrOfferPanel` (the offer list + one offer's details —
  FROM / ITEM / TYPE / STATUS — with ACCEPT and DECLINE on
  the same quad panel, reached from the chat view's OFFERS
  button, badged with the unanswered count), the answer riding
  the region connect's `answerInventoryOffer` path (the entry
  marked only after the send succeeds, an answered offer's
  buttons dimmed and inert so answering twice can never give
  the item twice), and the unanswered count clearing offer by
  offer as the wearer answers. Host-verified by ProbeHarness
  section 63 (11 checks, harness 1077 total). Still owed:
  first run on a Quest.
- [x] Friendship offers, step 10 — receive + log +
  accept/decline (landed Dec 5, 2026 — docs/M6-CHAT.md): the
  pure-Kotlin `VrFriendLog` (one entry per offer, keyed by the
  wire session id — the transaction id the answer rides — capped
  at 20, blank sender as "Resident" with upgrade, a re-offer of
  an answered session ignored so the answer stands) fed by the
  region connect's `onFriendshipOffer` listener (dialog 38
  only), the `answerFriendshipOffer` path on the circuit
  (reliable AcceptFriendship 297 carrying the calling-card
  folder — zero UUID until the inventory skeleton lands — or
  DeclineFriendship 298, false when not CONNECTED), and the
  latest offer on the flat status line with the unanswered
  count. The answer is not an ImprovedInstantMessage: dialogs
  39/40 are what the grid sends the offerer. Host-verified by
  ProbeHarness section 64 (17 checks, harness 1094 total).
  Still owed: the friend view + ACCEPT / DECLINE buttons (now
  landed — see below), first run on a Quest.
- [x] The friend view + ACCEPT / DECLINE buttons, step 11
  (landed Dec 5, 2026 — docs/M6-CHAT.md): the pure-Kotlin
  `VrFriendPanel` (the friend list + one request's details —
  FROM / MESSAGE / STATUS — with ACCEPT and DECLINE on the
  same quad panel, reached from the chat view's FRIENDS button,
  badged with the unanswered count), the answer riding the
  region connect's `answerFriendshipOffer` path (the entry
  marked only after the send succeeds, an answered request's
  buttons dimmed and inert so answering twice can never
  befriend twice), and the unanswered count clearing request
  by request as the wearer answers. Host-verified by
  ProbeHarness section 65 (11 checks, harness 1105 total).
  Still owed: first run on a Quest.
- [x] The inventory skeleton, step 12 (landed Dec 5, 2026 —
  docs/M6-INVENTORY.md): the login reply's inventory root +
  system folders kept as the pure-Kotlin `VrInventory`
  (wrapping the trunk's `InventoryState`), the calling-card
  folder resolved by the flat viewer's chain (the folder with
  `typeDefault == 2`, then the inventory root, then the zero
  UUID), carried from the reply through `CoreLoginResult
  .LoggedIn` + `TrunkCoreLogin` into the activity — so an
  accepted friendship offer now files the calling card in the
  real folder instead of the zero UUID. Host-verified by
  ProbeHarness section 66 (11 checks, harness 1116 total).
  Still owed: folder contents (FetchInventoryDescendents2),
  an inventory view in VR, first run on a Quest.
- [x] Folder contents, step 13 (landed Dec 5, 2026 —
  docs/M6-INVENTORY.md): the pure-Kotlin `InventoryFetch`
  client over the region's FetchInventoryDescendents2
  capability (the flat viewer's `ViewerSession
  .fetchInventoryFolder` wire, never re-derived — one LLSD
  POST per folder, the reply's `categories` + `items` parsed
  field-for-field the trunk's way, items sorted by name, a
  zero `asset_id` reading as null, a malformed reply yielding
  fewer contents instead of a crash), the `VrInventory
  .withContents` merge (the trunk's wholesale rule — a
  re-fetch replaces the folder's contents and the folder joins
  `loaded`), the region connect's `fetchInventoryFolder` path
  (throwing `IOException` when not connected or when the
  region does not offer the capability), and the activity
  loading the root folder's contents once per login (after
  the caps map lands, bounded 15 s; best-effort — a failed
  fetch leaves the skeleton standing and the inventory view
  retries on open). Host-verified by ProbeHarness section 67
  (17 checks, harness 1133 total). Still owed: an inventory
  view in VR, first run on a Quest.
- [x] Inventory view in VR, step 14 (landed Dec 5, 2026 —
  docs/M6-INVENTORY.md): the pure-Kotlin `VrInventoryPanel`
  (one folder's entries on the same quad panel — subfolders
  first, sorted by name, then items, sorted by name; a folder
  row reads "NAME /" and draws bright, an item row reads
  "NAME (TYPE)" and draws dim, items read-only for now —
  wearing is a later step), reached from the chat view's
  INVENTORY button (bottom row, left of DONE — the top row is
  full), opening folders through `RegionConnect
  .fetchInventoryFolder` on demand with "LOADING..." while a
  fetch is in flight and "COULD NOT LOAD" on a failed one,
  BACK walking back up to the parent folder or the chat view
  from the root. Host-verified by ProbeHarness section 68
  (13 checks, harness 1146 total). Still owed: wearing items
  from the view, first run on a Quest.
- [x] Wear items from the inventory view, step 15 (landed
  Dec 5, 2026 — docs/M6-INVENTORY.md): the pure-Kotlin
  `VrWear` model (`wearKindOf` — an object is attachable by
  its inventory type `invType == 6`, mesh included; clothing
  / body parts are the later wearables flow; anything else
  unwearable — plus the worn set, this login's record only,
  item id → attachment point) + the region connect's
  `wearAttachment` (reliable RezSingleAttachmentFromInv, Low
  395, at the item's default point 0) / `detachAttachment`
  (reliable DetachAttachmentIntoInv, Low 397, by item id) +
  the activity's `wearItem` tap (wear → "WEARING <name>",
  tap again → "DETACHED <name>", clothing → "WEARABLES
  LATER", anything else → "NOT WEARABLE", no circuit →
  "NOT CONNECTED") + the worn " (WORN)" row mark. The worn
  mesh follows through the existing WornMeshAttachments
  resolver when the grid's appearance update lands. Host-
  verified by ProbeHarness section 69 (14 checks, harness
  1160 total). Still owed: wearing clothing / body parts
  (the wearables flow — landed as step 16 above), an
  attachment-point picker (landed as step 17 above),
  detaching attachments worn before this login, first run on
  a Quest.
- [x] Wear clothing / body parts via the wearables flow, step
  16 (landed Dec 6, 2026 — docs/M6-INVENTORY.md): the
  inbound AgentWearablesUpdate parse ported field-for-field
  from linkpoint-base into the vendored trunk (`Msg
  .AgentWearablesUpdate` Low 382 + `WearableEntry` +
  `Incoming.AgentWearablesUpdate` + its decode arm — the two
  vendored files now diverge from the android trunk's pinned
  blobs by exactly this port, docs/SEAM.md records the new
  blob SHAs) + the pure-Kotlin `VrWearables` model (the full
  worn set as item id → wearable type code, serial-guarded
  wholesale replace, the full set out on every
  AgentIsNowWearing, stable order) + the region connect's
  `onWearables` listener + `sendWearables` (reliable
  AgentIsNowWearing, Low 383) + the activity's toggle tap
  (wear → "WEARING <name>", tap again → "REMOVED <name>",
  no slot → "NO SLOT", no circuit → "NOT CONNECTED") + the
  worn-row union (`wear` + `wearables`). The grid's echo
  replaces the set wholesale, so the row mark follows the
  grid. Host-verified by ProbeHarness section 70 (15 checks,
  harness 1175 total). Still owed: an attachment-point
  picker, detaching attachments worn before this login,
  first run on a Quest.
- [x] Attachment-point picker, step 17 (landed Dec 6, 2026 —
  docs/M6-INVENTORY.md): the pure-Kotlin picker model
  (DEFAULT first, then every point in the trunk's 55-point
  table by id, HUD points marked "(HUD)", paged at nine rows
  — 7 pages) + the footer hit test (PREV / BACK / NEXT
  around the list layout's BACK) + the picker renderer
  (bright rows, dimmed PREV / NEXT past either end, the
  title carrying the page) + the activity's wear at the
  picked point (`wearItemAtPoint` through the step-15
  `wearAttachment`, no new wire — the worn map already
  carried the point). The tap on an unworn attachable
  object opens the picker instead of rezzing at the default
  point; DEFAULT is the old one-tap wear; a tap on a worn
  attachment still detaches it from its row, so moving one
  is detach, tap again, pick the new point. Host-verified
  by ProbeHarness section 71 (16 checks, harness 1191
  total). Still owed: detaching attachments worn before
  this login, first run on a Quest.
- [x] Detaching attachments worn before this login, step 18
  (landed Dec 6, 2026 — docs/M6-INVENTORY.md): the
  Current Outfit Folder route — the base's ViewerSession
  doc names the item id as coming "from the inventory
  (invType 17)", and the viewer headers say no item
  inventory type 17 names a worn attachment (asset-type
  17 is a WAV sound; old folder-type 17 is the
  Attachments folder, which the skeleton does not carry)
  — the route that yields the ids is the COF at folder
  type 46, whose link items (asset type 24) carry the worn
  item's id in `asset_id`. The pure-Kotlin `VrOutfit`
  model (links to objects resolve to worn attachment ids;
  links to wearables, targetless links, and direct items
  contribute nothing) + the activity's `loadOutfit` (one
  FetchInventoryDescendents2 POST per login, best-effort,
  never merged into the browsable inventory, so a tap can
  never send a link id as an item id) + the worn-row union
  now covering three sets (`wear` + `wearables` +
  `outfit`) + the tap detaching a COF-worn attachment
  from its row by the resolved id. Host-verified by
  ProbeHarness section 72 (16 checks, harness 1207
  total). Still owed: first run on a Quest.
- [x] Teleport, step 19 (landed Dec 6, 2026 —
  docs/M6-TELEPORT.md): the pure-Kotlin `TeleportForm`
  (region + X / Y / Z, parsed with the base's 128 / 128 / 30
  defaults and 0..256 / 0..4096 ranges — an unparseable form
  sends nothing, with the refusal naming the field) + the
  region-name lookup (`lookupRegionHandle`: MapNameRequest →
  MapBlockReply, the handle the base's way — the first
  case-insensitive match, `((block.x * 256L) shl 32) or
  (block.y * 256L)`) + `teleportTo` / `teleportHome` (reliable
  TeleportLocationRequest / TeleportLandmarkRequest, false when
  not CONNECTED) + the TeleportStart / TeleportProgress /
  TeleportFailed / TeleportLocal listeners (TeleportLocal moves
  the camera + sends an AgentUpdate at once) + the teleport
  view on the quad panel (the four fields on the VR keyboard,
  TELEPORT + HOME, BACK in the chat DONE's spot), reached from
  the chat view's TELEPORT button (bottom row, right of DONE —
  the step-19 doc called it the last free slot; step 106 took
  the right-hand gap between DONE and TELEPORT for BALANCE, so
  the left-hand gap is the last free slot now) + the last result on the
  flat status line. Host-verified by ProbeHarness section 73
  (29 checks, harness 1236 total). Still owed: first run on a Quest.
- [x] Event queue + TeleportFinish arrival, step 20 (landed Dec 6,
  2026 — docs/M6-EVENT-QUEUE.md): the vendored trunk `EventQueue`
  long-polls the region's `EventQueueGet` capability once the caps
  land (before the environment fetch, on its own job, so a region
  with no ExtEnvironment still brings its arrivals back), a
  TeleportFinish re-enters on the destination through the
  CrossedRegion machinery with the event's circuit code (the
  base's rule — `Info` as a list or a bare map, SimIP binary or
  string, SimPort required, CircuitCode defaulting to the current
  circuit's, Location / LookAt as 3-number arrays or the region
  default), reporting through `onTeleportArrived` (never counted
  or reported as a crossing; a failed arrival reports through
  `onRegionChanged.Failed` as "Teleport arrival failed: …"), the
  queue restarting on the new region's caps, and the teleport
  view's fresh-login hint + the send-time status following
  `eventQueueRunning` — `ARRIVED IN <region>` with the queue,
  the fresh-login warning without it. Host-verified by
  ProbeHarness section 74 (17 checks, harness 1253 total). Still
  owed: first run on a Quest.
- [x] Landmark teleport, step 21 (landed Dec 6, 2026 —
  docs/M6-TELEPORT.md): the pure-Kotlin `VrLandmarks` model (the
  Landmarks folder, `typeDefault == 3`, resolved from the inventory
  skeleton; its asset-type-3 items, sorted by name; a blank name
  reads "UNNAMED LANDMARK") + the landmark picker view on the quad
  panel (nine rows a page, PREV / BACK / NEXT, "LOADING..." while
  the folder loads, "NO LANDMARKS YET" when empty) + the region
  connect's `teleportLandmark` (reliable TeleportLandmarkRequest
  carrying the row's inventory item id — the base's rule, see
  docs/M6-TELEPORT.md — false when not CONNECTED) + the teleport
  view's LANDMARKS button (the action row is now thirds) + the
  activity's open / fetch / send + the shared teleport status
  routing (`setTeleportStatus` writes to the view that is open, so
  a landmark teleport's arrival lands on the picker while it is
  open). Host-verified by ProbeHarness section 75 (18 checks,
  harness 1271 total). Still owed: first run on a Quest.
- [x] Object touch, step 23 (landed Dec 6, 2026 —
  docs/M6-OBJECT-TOUCH.md): the pure-Kotlin `VrObjectTouch`
  model (the aim ray against snapshot prims as oriented boxes,
  slab test in object-local space, the entry face or the exit
  face from inside, face numbers in the SL wiki box order, the
  face's texture transform applied to the st coordinates, the
  nearer hand wins with a tie to the right, a trigger edge
  while hovering fires one tap and re-arms on release, the
  laser ends at the hit or at 3 m when nothing is hit) + the
  frame loop's step 6b3 (steps the touch only while no panel
  is up, idles it while one is) + the region connect's
  `touchObject` (reliable ObjectGrab then ObjectDeGrab with
  the hit's local id, face, object-local point and st — the
  grab+degrab wire the vendored trunk already carried, false
  when not CONNECTED) + the activity's touch status line
  ("TOUCHED <localId> face <n>" or "NOT CONNECTED", cleared
  on a fresh login) and the touch laser in place of the panel
  laser while no panel is up. Host-verified by ProbeHarness
  section 77 (19 checks, harness 1305 total). **Superseded
  in part by step 24 (Dec 6, 2026):** the tap state machine
  (`ObjectTouch`) + `RegionConnect.touchObject` are retired —
  the press edge now grabs and holds through the drag
  (section 78); section 77 keeps the pick checks (11). Still
  owed: first run on a Quest.
- [x] Grab-and-hold / drag, step 24 (landed Dec 6, 2026 —
  docs/M6-OBJECT-DRAG.md): the pure-Kotlin `VrObjectDrag`
  model (the press edge grabs and holds, the release degrabs,
  the moves in between ride ObjectGrabUpdate on the grab
  plane — fixed at grab time through the grab point, normal
  the aim ray's direction then — one update per frame at most
  and only once the grab point moved 1 cm, `timeSinceLast`
  capped at 100 ms; a panel opening cancels the hold; a hold
  with no updates is a tap) + the vendored trunk's
  `objectGrabUpdate` builder (Low 118, ported field-for-field
  from linkpoint-base — the android trunk carries no builder
  for it) and the real grab offset on `objectGrab` + the
  region connect's `grabObject` / `updateGrabbedObject` /
  `releaseGrabbedObject` (false when not CONNECTED; the update
  also false when the grab never carried a full id) + the
  frame loop's step 6b3 rewritten for the drag (the laser
  follows the drag point while held) + the activity's
  `onObjectDrag` ("GRABBED" / "MOVED" / "TOUCHED" / "NOT
  CONNECTED" on the status line). Host-verified by
  ProbeHarness section 78 (18 checks, harness 1315 total).
  Still owed: first run on a Quest.
- [x] Touch highlight on the struck object, step 25 (landed
  Dec 6, 2026 — docs/M6-OBJECT-HIGHLIGHT.md): the
  pure-Kotlin `VrObjectHighlight` model (the struck object's
  oriented bounding box as its twelve edges — thin boxes
  sharing the unit cube in the laser's teal, the box expanded
  by a 15 mm margin so the edges sit outside the faces —
  planned from the drag state + snapshot each frame, so it
  follows a dragged object as the sim moves it) + the frame
  loop's `lastObjectHighlight` (mirrored in step 6b3, cleared
  when a panel opens) + the world scene drawing the twelve
  edges in `updateAvatar` (built once, transforms updated per
  frame, removed when the plan clears). Host-verified by
  ProbeHarness section 79 (8 checks, harness 1323 total).
  Still owed: first run on a Quest.
- [x] Ground-plane modifier drag, step 26 (landed
  Dec 6, 2026 — docs/M6-GROUND-DRAG.md): the held hand's
  grip (squeeze) swaps the drag plane to the ground plane —
  the horizontal plane through the grab point, normal region
  +Z — live mid-hold, with the trigger's hysteresis (engage
  0.75, release 0.25) and a silent re-anchor on the switch
  so the object never teleports; releasing the grip returns
  to the viewer-facing plane + the frame loop passing the
  controllers' grip values through step 6b3 + the touch
  status line reading "ground plane" while held on it.
  Host-verified by ProbeHarness section 80 (6 checks,
  harness 1329 total). Still owed: first run on a Quest.
- [x] Radar panel, step 27 (landed
  Dec 6, 2026 — docs/M6-RADAR.md): the flat viewer's radar
  rebuilt for the VR panel — a north-up plot of the nearby
  residents inside the 32 m presence range (the wearer as a
  white dot at the centre, range rings at half and full
  range, distances horizontal so a resident's height never
  moves their dot) + a tap-to-IM list beside it (a row opens
  that resident's thread, created empty when they have never
  messaged) + the X button (left primary, the free face
  button) toggling it open and closed. Host-verified by
  ProbeHarness section 81 (14 checks, harness 1343 total).
  Still owed: first run on a Quest.
- [x] The whole-region radar, step 28 — the coarse nearby
  feed (landed Dec 6, 2026 —
  docs/M6-COARSE-NEARBY.md): the simulator's
  `CoarseLocationUpdate` (already decoded by the vendored
  trunk — no wire change) as the radar's second list — the
  pure-Kotlin `VrCoarseNearby` model (`CoarseNearbyEntry` /
  `CoarseYou` / `coarseNearbyFor` / `coarseRadarPlotFor`, our
  own slot by `youIndex`, Z in 4 m steps, distances
  horizontal like the nearby plot) + the region connect's
  `onCoarseLocations` listener (driving the same
  GetDisplayNames lookup the presence listener drives, so
  a resident past the snapshot's 32 m still gets a name)
  + the RANGE button on the radar panel flipping the plot
  between NEARBY (the snapshot's 32 m, wearer-centred,
  ringed) and REGION (the flat radar's 256 m square at
  absolute coords, no rings, the wearer at their coarse
  slot's spot). Host-verified by ProbeHarness section 82
  (11 checks, harness 1354 total). Still owed: first run
  on a Quest.
- [x] Script dialogs, step 29 (landed
  Dec 6, 2026 — docs/M6-SCRIPT-DIALOG.md): the scripted
  objects' llDialog / llTextBox surface — the pure-Kotlin
  `VrScriptDialogs` queue (oldest first, capped at eight,
  dismiss by arrival sequence, buttons capped at twelve,
  zero buttons read as a textbox) + the
  `ScriptDialogPanel` view (the message wrapped, the button
  grid three columns × four rows, the textbox composer +
  SEND on the chat view's rects, IGNORE top-right) + the
  region connect's `onScriptDialog` listener and
  `answerScriptDialog` (a reliable ScriptDialogReply with
  the button's index + label on the dialog's channel; a
  textbox answer chats the text on the channel, blank
  sending "true") + the activity wiring (a dialog arriving
  opens the view and summons a hidden panel; answering or
  dismissing the last queued dialog closes the view and
  hides the panel again when the dialog opened it). The
  trunk's `Incoming.ScriptDialog` docstring wrongly claims
  a text-box marker label — the base treats zero buttons
  as the textbox shape, and the model follows the base;
  the correction lives in docs/M6-SCRIPT-DIALOG.md, the
  vendored trunk files staying byte-identical. Host-verified
  by ProbeHarness section 83 (16 checks, harness 1370
  total). Still owed: first run on a Quest.
- [x] Script permission requests, step 30 (landed
  Dec 6, 2026 — docs/M6-SCRIPT-QUESTION.md): an object's
  llRequestPermissions prompt as a first-in-first-out queue
  — the pure-Kotlin `VrScriptQuestions` model
  (`ScriptQuestionEntry` / `ScriptQuestionAnswer`, the
  corrected fifteen-bit LSL label table — the trunk's
  `permissionLabels` mislabels 0x100 / 0x4000 / 0x8000 and
  omits five bits, so the shell carries its own — GRANT
  carrying the full requested set, DENY carrying zero, both
  riding ScriptAnswerYes so a denial is a reply, not
  silence) + the `ScriptQuestionPanel` view (the object, the
  requested permissions as a wrapped paragraph before the
  buttons, GRANT / DENY on the offer detail's answer row —
  no IGNORE, a denial IS the answer) + the region connect's
  `onScriptQuestion` listener and `answerScriptQuestion`
  (reliable ScriptAnswerYes) + the activity wiring (the
  queue, the view layering behind the dialog view, the
  flat status line's question line). Host-verified by
  ProbeHarness section 84 (10 checks, harness 1380 total).
  Still owed: first run on a Quest.
- [x] Sit down / stand up, step 31 (landed
  Dec 6, 2026 — docs/M6-SIT.md): the base's sit verbs (U-55)
  rebuilt for VR — sit on the ground / stand up as one-pulse
  AgentUpdate control flags (SIT_ON_GROUND / STAND_UP, riding
  exactly one update each — the simulator latches the
  transition on receipt, a lost unreliable packet means the
  sit did not happen, so a tap re-sends the pulse) + sit on
  an object as a reliable AgentRequestSit carrying the last
  grabbed object's full id + the pure-Kotlin `VrSitState`
  model (the requested pose + the touched target, the toggle
  SIT ON GROUND / STAND UP, the state line) + the `SitPanel`
  view (the pose as a state line, the toggle, SIT ON OBJECT
  dimmed while nothing is touched, BACK) as a sub-view of
  the teleport view — the teleport action row is quarters now
  (TELEPORT / HOME / LANDMARKS / SIT), the chat view being
  full — + the activity wiring (the grab recording the sit
  target, the flat status line's sit line). Host-verified by
  ProbeHarness section 85 (11 checks, harness 1391 total).
  Still owed: first run on a Quest.
- [x] The AvatarAnimation echo, step 32 (landed
  Dec 6, 2026 — docs/M6-SIT.md): the simulator's answer to
  a sit — the active animation set for our own avatar over
  `AvatarAnimation` (High 20), classified through the trunk's
  `AvatarAnimations` table (SIT_GROUND ids confirm sitting on
  the ground, SIT ids sitting on an object, any other set
  standing, an empty set confirming nothing) + the
  pure-Kotlin `VrSitState` confirmation (`confirmedPose` /
  `confirmedAtMs` / `withEcho` / `confirmationLine` — WAITING
  FOR THE GRID / CONFIRMED BY THE GRID / GRID SAYS ..., a new
  request clearing the old confirmation) + the confirmation
  line under the sit view's state line + the region connect's
  `onAvatarAnimation` listener + the activity wiring (our own
  avatar only, the flat status line reading the confirmed
  pose when one stands). Host-verified by ProbeHarness
  section 86 (9 checks, harness 1400 total). Still owed:
  first run on a Quest.
- [x] Play / stop our own inventory animations, step 33
  (landed Dec 6, 2026 — docs/M6-ANIMATIONS.md): the
  pure-Kotlin `VrAnimations` model (the Animations folder,
  `typeDefault == 20`, and its asset-type-20 items, sorted
  by name) + the region connect's `playAnimation` (reliable
  `AgentAnimation`, High 5, carrying the item's asset id,
  never the item id) + the activity's `toggleAnimation`
  (a tap plays, a tap on one the echo already reports
  active stops; the status names the request, the row's
  " (PLAYING)" mark follows the echo) + the inventory
  view's animation branch in `wearItem` (an animation never
  answers "NOT WEARABLE"). Host-verified by ProbeHarness
  section 87 (11 checks, harness 1411 total). Still owed:
  first run on a Quest.
- [x] Activate / deactivate our own inventory gestures, step 34
  (landed Dec 6, 2026 — docs/M6-GESTURES.md): the
  pure-Kotlin `VrGestures` model (the Gestures folder,
  `typeDefault == 21`, and its asset-type-21 items, sorted
  by name) + the region connect's `activateGesture` /
  `deactivateGesture` (reliable `ActivateGestures`, Low 316,
  carrying the item id and the asset id / `DeactivateGestures`,
  Low 317, carrying the item id) + the activity's
  `toggleGesture` (a tap activates, a tap on one this login
  already activated deactivates; the status names the
  request, the row's " (ACTIVE)" mark follows this login's
  own record — the grid sends no gesture-active echo) + the
  inventory view's gesture branch in `wearItem` (a gesture
  never answers "NOT WEARABLE"). Host-verified by
  ProbeHarness section 88 (11 checks, harness 1422 total).
  Still owed: first run on a Quest.
- [x] Mute objects from script dialogs / permission
  requests, step 35 (landed Dec 6, 2026 —
  docs/M6-MUTE.md): the pure-Kotlin `VrMute` model (the
  muted object ids this login, by object id — a dialog's
  `objectId`, a request's `taskId`) + the region connect's
  `muteObject` (reliable `UpdateMuteListEntry`, Low 263,
  muteType 2, so the grid records the mute) + the MUTE
  button on both views (top row, the same rect on each)
  + the listeners dropping a muted object's arrivals
  before they enqueue + `withoutObject` dropping the
  entries it already sent from both queues. Muting from
  the permission view denies the current request first
  (a reply, not silence); muting from the dialog view
  dismisses without answering (the ignore path). The
  local set clears on a fresh login; the grid seed fetch
  (`MuteListRequest` → Xfer) and a mute-list view
  (unmute from VR) are the named follow-ups. Host-verified
  by ProbeHarness section 89 (13 checks, harness 1435
  total). Still owed: first run on a Quest.
- [x] The grid mute-list seed fetch, step 36 (landed
  Dec 6, 2026 — docs/M6-MUTE-SEED.md): the
  pure-Kotlin `MuteListFetch` state machine (one
  request → one answer → at most one Xfer download:
  `MuteListRequest` carrying the cached CRC →
  `UseCachedMuteList` seeds from the cache,
  `MuteListUpdate` starts an `LL_PATH_CACHE` Xfer
  download confirmed packet by packet,
  `GenericMessage "emptymutelist"` seeds empty) +
  the region connect sending the request once per
  connect (a re-enter re-requests with the cached
  CRC) and saving each completed list to the
  SharedPreferences cache store + the activity
  merging the seed into this login's mute set
  (`VrMute.withSeeded` — a merge, never a replace)
  and dropping the queued entries the newly-seeded
  objects already sent. Only object-type entries
  suppress; resident / group / by-name entries are
  parsed and cached but never seed. Host-verified
  by ProbeHarness section 90 (20 checks, harness
  1454 total). Still owed: first run on a Quest.
- [x] The mute-list view + unmute from VR, step 37
  (landed Dec 6, 2026 — docs/M6-MUTE-LIST.md): the
  pure-Kotlin `MutedObjectRow` / `listedMuteRows`
  (one row per muted object, by name, the grid's
  name or an "Object <hex>" fallback, the unsynced
  flag riding the row) + the list + detail views on
  the same quad panel (the list reusing the IM thread
  list's layout, the detail carrying NAME / ID /
  STATUS with UNMUTE on the composer row), reached
  from the inventory view's MUTED button (bottom-left
  of BACK, badged with the muted count — the chat
  view is full, and the inventory view is the
  wearer's per-account-lists hub) + the region
  connect's `unmuteObject` (reliable
  `RemoveMuteListEntry`, Low 264, the object id +
  the best-known name) + the activity's name map and
  unsynced set, the send-first unmute (a failed send
  keeps the mute — the grid would re-seed it on the
  next login anyway), and the fresh-login clear.
  Host-verified by ProbeHarness section 91 (11
  checks, harness 1466 total). Still owed: first run
  on a Quest.
- [x] Delete inventory items from VR, step 38
  (landed Dec 6, 2026 — docs/M6-INVENTORY.md): the
  pure-Kotlin `InventoryDelete` arm (DELETE latches it,
  a tap on an item row marks it pending, a second tap on
  the same row confirms, a tap on a different row
  re-targets, a folder tap or BACK clears the pending
  mark, closing the view or a fresh login disarms it)
  + `VrInventory.withoutItem` (drops the item from its
  folder's list, an unknown id changes nothing) + the
  region connect's `removeInventoryItem` (reliable
  `RemoveInventoryItem`, Low 270 — the flat viewer's own
  delete route, already in the vendored trunk) + the
  activity's send-first delete (the local record drops
  only when the send returns true, from the folder's
  items and every worn / active / playing set) + the
  DELETE button on the inventory view's bottom row,
  right of BACK (the mirror of MUTED), lit while armed,
  with the pending row reading " (DELETE?)".
  Host-verified by ProbeHarness section 92 (12
  checks, harness 1478 total). Still owed: first run
  on a Quest.
- [x] The friends list view, step 39 (landed Dec 6,
  2026 — docs/M6-FRIENDS-LIST.md): the pure-Kotlin
  `VrFriends` (the login reply's buddy list — ids +
  rights, no names — merged with the simulator's
  OnlineNotification / OfflineNotification, Low
  322/323, through the region connect's
  `onOnlineStatus` listener; a friend reads offline
  until a notice names them, a stranger's notice is
  ignored) + `CoreLoginResult.LoggedIn.buddies`
  (threaded from the trunk's `LoginResult` the step-12
  way) + the friends list view on the same quad panel
  (the list reusing the IM thread list's layout, rows
  online first then by name, names from the region's
  GetDisplayNames lookup, "Resident" until resolved),
  reached from the IM list's FRIENDS button
  (bottom-left of BACK, badged with the online count —
  the chat view is full, and the IM view is where a
  friend becomes a conversation) + a row opening that
  friend's IM thread (created empty when they have
  never messaged). Host-verified by ProbeHarness
  section 93 (14 checks, harness 1492 total). Still
  owed: first run on a Quest.
- [x] Move inventory items from VR, step 40 (landed Dec 6,
  2026 — docs/M6-INVENTORY.md): the pure-Kotlin
  `InventoryMove` arm (MOVE latches it, a tap on an item
  row picks it up, a tap on a different row re-targets, a
  folder tap or BACK clears the picked mark, closing the
  view or a fresh login disarms it — arming MOVE disarms
  DELETE and vice versa, so a row tap is never both) +
  the move-folder picker (`moveFolders`, every folder the
  shell knows sorted by name, never the item's own
  folder, duplicate names disambiguated by the parent)
  + `VrInventory.withMoved` (the item's local record
  moves, sorted by name — only into a fetched folder, so
  an unfetched destination never reads as a partial list)
  + the region connect's `moveInventoryItem` (reliable
  `MoveInventoryItem`, Low 268 — the flat viewer's own
  move route) + the activity's send-first move (the
  local record moves only when the send returns true) +
  the MOVE button in the band between the rows and the
  bottom row (the bottom row is full), lit while armed,
  with the picked row reading " (MOVE?)" + the picker
  view (title "MOVE TO", PREV / BACK / NEXT). The
  trunk's `moveInventoryItem` builder sent Stamp=true;
  the template, linkpoint-base and LibreMetaverse all
  send false, so this step corrects that one bool
  (docs/SEAM.md). Host-verified by ProbeHarness section
  94 (19 checks, harness 1509 total). Still owed: first
  run on a Quest.
- [x] Rename inventory items from VR, step 41 (landed Dec 6,
  2026 — docs/M6-INVENTORY.md): the pure-Kotlin
  `InventoryRename` arm (RENAME latches it, a tap on an
  item row opens the VR keyboard prefilled with that
  item's name, DONE returns with the draft standing, a tap
  on RENAME applies it — a blank draft or one equal to the
  current name is refused, and the draft never exceeds the
  63-character name cap) + the region connect's
  `renameInventoryItem` (reliable `UpdateInventoryItem`,
  Low 266 — the flat viewer's own rename route, ported
  field-for-field from linkpoint-base with the golden CRC
  1469473303) + the fetch now carrying the full item
  record (permissions / sale info / flags / creation date,
  the base's U-22 shape) so the whole-record write returns
  the item unchanged apart from its name + `VrInventory
  .withRenamed` (the local record renames, re-sorted by
  name) + the RENAME button in the band left of MOVE, lit
  while armed, with the pending row reading " (RENAME?)".
  The trunk's `InventoryItem` carried only the identity
  fields and the trunk had no 266 builder, so both are
  ported / extended here (docs/SEAM.md). Host-verified by
  ProbeHarness section 95 (17 checks, harness 1528 total).
  Still owed: first run on a Quest.
- [x] Create a new inventory folder from VR, step 42 (landed Dec 6,
  2026 — docs/M6-INVENTORY.md): the pure-Kotlin
  `InventoryFolderCreate` arm (NEW FOLDER latches it, the VR
  keyboard takes the folder's name, DONE returns with the draft
  standing, a tap on NEW FOLDER applies it — a blank draft is
  refused, and the draft never exceeds the 63-character name
  cap) + the region connect's `createInventoryFolder` (reliable
  `CreateInventoryFolder`, Low 273 — the flat viewer's own
  create route, the base's `UdpInventoryDataSource.createFolder`,
  already in the vendored trunk) + `VrInventory.withFolder`
  (the local record gains the folder under the open folder,
  type -1, version 0, unfetched until opened) + the NEW FOLDER
  button in the band right of MOVE, lit while armed — and the
  DELETE/MOVE/RENAME/NEW FOLDER four-way radio. Host-verified
  by ProbeHarness section 96 (14 checks, harness 1542 total).
  Still owed: first run on a Quest.
- [x] Rename inventory folders from VR, step 43 (landed Dec 6,
  2026 — docs/M6-INVENTORY.md): the step-41 rename arm
  extended to folder rows (a tap on a folder row while RENAME
  is latched opens the VR keyboard prefilled with the folder's
  name, DONE returns with the draft standing, a tap on RENAME
  applies it — a system folder or the inventory root is
  refused with the reason, never offered the keyboard) + the
  region connect's `renameInventoryFolder` (reliable
  `UpdateInventoryFolder`, Low 274 — the flat viewer's own
  folder-rename route, already in the vendored trunk,
  field-for-field with linkpoint-base's, so no SEAM entry is
  owed) + `VrInventory.withRenamedFolder` (the local record
  renames, re-sorted by name) + the pending folder row reading
  " (RENAME?)". Host-verified by ProbeHarness section 97 (12
  checks, harness 1554 total). Still owed: first run on a
  Quest.
- [x] Copy inventory items from VR, step 44 (landed Dec 6,
  2026 — docs/M6-INVENTORY.md): the pure-Kotlin
  `InventoryCopy` arm (COPY latches it, a tap on an item
  row picks it up, a tap on a folder in the picker sends
  the copy — the picker reuses the move-folder picker shape
  with a "COPY TO" title, and the item's own folder is a row
  in it, because a copy there is a legitimate duplicate) +
  the region connect's `copyInventoryItem` (reliable
  `CopyInventoryItem`, Low 269 — the flat viewer's own copy
  route, ported field-for-field from linkpoint-base, docs/
  SEAM.md) + the activity's send-first copy (no local echo —
  the copy's new id comes from the grid, so the destination
  folder is re-fetched after a successful send) + the COPY
  button in the band right of MOVE (the band held four
  arms at this step: RENAME / MOVE / COPY / NEW FOLDER —
  five since step 45, with GIVE), lit while
  armed, with the picked row reading " (COPY?)". Host-verified
  by ProbeHarness section 98 (15 checks, harness 1569 total).
  Still owed: first run on a Quest.
- [x] Give inventory items to another resident from VR, step 45
  (landed Dec 6, 2026 — docs/M6-INVENTORY.md): the pure-Kotlin
  `InventoryGive` arm (GIVE latches it, a tap on an item row
  picks it up, a tap on a resident in the picker sends the
  gift — the picker reuses the move-folder picker layout and
  hit test with a "GIVE TO" title, and the rows are the nearby
  residents, nearest first) + the region connect's
  `giveInventoryItem` (reliable ImprovedInstantMessage, dialog
  4 — the grid's own inventory-offer shape, the flat viewer
  having no give UI of its own, so no SEAM divergence) + the
  activity's send-first give (no local echo — only the grid
  knows whether the item stays or leaves, so the item's folder
  is re-fetched after a successful send) + the GIVE button in
  the band right of COPY (the band holds five arms now: RENAME
  / MOVE / COPY / GIVE / NEW FOLDER), lit while armed, with the
  picked row reading " (GIVE?)". Host-verified by ProbeHarness
  section 99 (16 checks, harness 1585 total). Still owed: first
  run on a Quest.
- [x] The resident profile view from VR, step 46 (landed Dec 6,
  2026 — docs/M6-PROFILE.md): the pure-Kotlin `VrProfile`
  cache (one `ProfileEntry` per resident — about, born-on,
  partner id, profile URL, image id — from the trunk's
  `Incoming.AvatarProperties`, the display name resolving live
  through the display-name cache, "Resident" while unresolved)
  + the region connect's `requestProfile` (reliable
  `AvatarPropertiesRequest`, Low 169 — the trunk's builder) +
  the `onProfile` listener (the trunk's `AvatarProperties`
  decode, Low 171 — already vendored, so no SEAM entry is owed)
  + the profile view on the same quad panel (NAME / BORN /
  PARTNER / ABOUT wrapped to four lines / URL, "-" for a blank
  field, no partner for a zero partner id, "LOADING..." while
  the request is in flight, "COULD NOT LOAD" on a failure)
  reached from the IM thread view's PROFILE button (top-right,
  the chat view's IMS rect, which the thread view hides) + the
  activity's `openProfile` (a cached profile re-asks on
  reopen — step 85; a failed profile retries on reopen). Host-verified
  by ProbeHarness section 100 (18 checks, harness 1603 total).
  Still owed: first run on a Quest.
- [x] Teleport lures: offer + answer, step 47 (landed Dec 6,
  2026 — docs/M6-TELEPORT-LURE.md): the pure-Kotlin `VrLureLog`
  (one `TeleportLureEntry` per lure — session id, sender, text,
  answer state — dialog 22 only, self ignored, blank sender as
  "Resident", cap 20, `listedLures` latest first) + `LureSend`
  (accept builds the reliable `TeleportLureRequest`, Low 71,
  flags 0; decline builds nothing — the flat viewer's rule) +
  the region connect's `onTeleportLure` listener (dialogs 23/24
  ignored, as the flat viewer ignores them) + `offerTeleport`
  (reliable `StartLure`, Low 70, the flat "Join me" message,
  refusing self) + `answerTeleportLure` + the lure view on the
  same quad panel (the list + one lure's detail with ACCEPT /
  DECLINE on the offer detail's answer row) as a sub-view of the
  teleport view, reached from its LURES button (full width in
  the free band between the action row and the hint, badged
  with the unanswered count) + the profile view's OFFER TELEPORT
  button (composer row, live whenever the view is up) + the
  activity's volatile `lureLog` / `lureOpen` sub-view /
  `offerTeleportFromProfile` / `answerLure` (an accept also
  writes "ACCEPTED — TELEPORTING..." to the teleport status) /
  `lureLine` on the flat status line + the fresh-login clear.
  Host-verified by ProbeHarness section 101 (29 checks,
  harness 1632 total). Still owed: first run on a Quest.
- [x] The wearer's L$ balance, step 48 (landed Dec 6, 2026 —
  docs/M6-BALANCE.md): the pure-Kotlin `VrBalance` record
  (null until the first successful MoneyBalanceReply lands, a
  failed reply never wiping a balance already seen, "L$ 1234"
  / "L$ —" in the flat viewer's exact strings) + the region
  connect's `requestMoneyBalance` (reliable MoneyBalanceRequest,
  Low 313, asked once per connect like the flat viewer — a
  re-enter re-requests) + the `onMoneyBalance` listener (the
  trunk's `Incoming.MoneyBalance` decode, Low 314) + the
  activity's volatile `balance` + `balanceLine()` on the flat
  status line + the fresh-login clear. A payment notice rides
  the same reply shape — its balance field updates the number,
  the notice itself not surfaced yet. Host-verified by
  ProbeHarness section 102 (12 checks, harness 1644 total).
  Still owed: first run on a Quest.
- [x] Pay L$ to a resident from VR, step 49 (landed Dec 6, 2026
  — docs/M6-PAY.md): the pure-Kotlin `VrPay` model
  (`validatePayAmount` — the trunk's `PaymentValidator`, the
  flat viewer's pay floater's rule — blank is EmptyAmount, a
  non-digit / zero / negative / decimal / overflowing draft is
  InvalidAmount, an unknown balance is BalanceUnavailable,
  more than the balance is InsufficientBalance, and the peer
  being ourselves is SelfTransferNotAllowed, in the validator's
  own order — + `payRefusal` + `payApplyLine` +
  `classifyPayNotice` + `payNoticeLine`) + the region
  connect's `payResident` (reliable `MoneyTransferRequest`,
  Low 311, TRANS_GIFT 5001, flags byte 0 — the trunk builder's
  own gift shape, so no SEAM entry is owed; sent exactly once,
  never retried; paying yourself is NOT refused on the wire —
  the base's `transferMoney` allows it, the self-refusal lives
  in UI validation only) + the profile view's PAY button (the
  composer row halved with OFFER TELEPORT; first tap arms +
  opens the VR keyboard on the new PAY_AMOUNT field, second
  tap validates + sends; PAY reads "PAY L$ <draft>" while
  armed, lit while armed; closing the profile disarms + clears
  the draft) + the activity's volatile `pendingPayment` /
  `paymentNotice` + `payFromProfile` (one payment at a time —
  "PAYMENT IN FLIGHT" while one is pending; "NOT CONNECTED"
  stays armed) + the `onMoneyBalance` extension classifying
  each reply (a type-0 reply with no TransactionInfo block is
  a plain balance answer, never a payment; a pending match
  confirms or fails; an inbound gift to us reads "L$ 50 FROM
  Pyn") + `payLine()` on the flat status line + the
  fresh-login clear. Host-verified by ProbeHarness section
  103 (17 checks, harness 1661 total). Still owed: first run
  on a Quest.
- [x] Remove a friend from VR, step 50 (landed Dec 6, 2026
  — docs/M6-FRIENDS-LIST.md): the pure-Kotlin `FriendRemove`
  arm (REMOVE latches it, a tap on a friend row marks them
  pending, a second tap on the same friend confirms, a tap
  on a different friend re-targets — the step-38 delete arm's
  shape, for friends) + `VrFriends.withoutFriend` + the
  region connect's `removeFriend` (reliable
  `TerminateFriendship`, Low 300 — the builder + the
  `FriendshipTerminated` decode ported field-for-field from
  linkpoint-base, docs/SEAM.md) + the region connect's
  `onFriendshipTerminated` listener (the other side's
  termination drops the friend from the list, clears a
  pending removal of the same friend, and names them on the
  flat status line — " — Pyn removed you") + the friends
  list view's REMOVE button (the IM list's FRIENDS rect,
  bottom-left of BACK, teal and lit while armed, the pending
  row reading " (REMOVE?)") + the activity's send-first
  remove (the local record drops only when the send returns
  true; "NOT CONNECTED" on a failed send, "NOT A FRIEND"
  when the id is not on the list) + the fresh-login disarm.
  Host-verified by ProbeHarness section 104 (9 checks,
  harness 1670 total). Still owed: first run on a Quest.
- [x] Group invitations, step 51 (landed Dec 6, 2026 —
  docs/M6-GROUP-INVITES.md): the pure-Kotlin `VrGroupInviteLog`
  (one entry per invitation — the log key, the group id, the
  inviting member's name, the message text, the membership fee,
  the role id, the transaction id or null offline, the offline
  flag — fed by the region connect's `onGroupInvite` listener,
  dialog 3 only, a bucket shorter than 4 bytes dropped, an
  offline invitation keyed by the group id) + the invite view on
  the same quad panel (the list + one invitation's FROM /
  MESSAGE / FEE / STATUS with ACCEPT and DECLINE, reached from
  the group view's INVITES button, bottom-left of BACK, badged
  with the unanswered count) + the region connect's
  `answerGroupInvite` (a reliable ImprovedInstantMessage, dialog
  35 accept / 36 decline, the flat viewer's literal "name" /
  "message" quirk, on the invitation's session id — the trunk's
  `instantMessage` builder, byte-identical to linkpoint-base's,
  so no SEAM entry is owed) + `answerOfflineGroupInvite` (the
  `{group}` LLSD POST to the AcceptGroupInvite /
  DeclineGroupInvite capability, the base's offline half — true
  on 2xx with `success` not false, false with no cap / non-2xx /
  `success: false`, never throwing) + the activity's
  `answerGroupInvite` (the online sync send, the offline POST on
  the region scope with the buttons dimmed while it is in flight
  and "NOT SENT" when it never lands) + `groupInviteLine()` on
  the flat status line. Host-verified by ProbeHarness section
  105 (25 checks, harness 1695 total). Still owed: first run on
  a Quest.
- [x] Group-profile lookup for invite rows, step 52 (landed Dec 6,
  2026 — docs/M6-GROUP-PROFILE.md): the pure-Kotlin
  `VrGroupProfiles` cache (the resolved group names by group id
  + the ids already asked for, one request per group per login,
  a blank-name reply caching nothing while the id stays
  asked-for, a send with nowhere to go retrying on the next
  open) + the region connect's `requestGroupProfile` (a reliable
  GroupProfileRequest, Low 351 — the trunk's builder,
  byte-identical to linkpoint-base's, so no SEAM entry is owed)
  + `onGroupProfile` (the trunk's GroupProfileReply decode, Low
  352, including the optional trailing OwnerRole) + the invite
  detail's GROUP line (the resolved name, "..." until the lookup
  answers) and the list rows' name prefix, asked for on arrival,
  on list open, and on detail open, named on the flat status
  line too. Host-verified by ProbeHarness section 106 (16
  checks, harness 1711 total). Still owed: first run on a Quest.
- [x] Resident mute from VR, step 53 (landed Dec 6, 2026 —
  docs/M6-MUTE-RESIDENT.md): the object mute's resident half —
  the pure-Kotlin `VrMute` gains the resident set (`MUTE_TYPE_RESIDENT`
  = 1) beside the object set + the region connect's `muteResident` /
  `unmuteResident` (reliable UpdateMuteListEntry / RemoveMuteListEntry,
  Low 263 / 264 — the trunk builders, so no SEAM entry is owed) + the
  seed's `residentIds` from the file's type-1 entries + the activity's
  listener filters (a muted resident's IMs, group lines, inventory
  offers, friendship offers, teleport lures and typing notices never
  enqueue; own messages never muted) + MUTE on the profile view's
  composer row (thirds now — OFFER TELEPORT / MUTE / PAY, "MUTED"
  dimmed while muted) + `withoutResident` on the lure / friend / offer
  logs (queued entries drop on mute, the latest re-pointing) + the
  mute-list view listing residents beside objects (TYPE line on the
  detail, "MUTED" as the list title, UNMUTE dispatching by kind) +
  the inventory MUTED badge counting both sets. Group invitations are
  NOT filtered: the invitation carries the inviter's name only, never
  their id (the wire's from-agent id is the group id), so there is no
  id to match. Host-verified by ProbeHarness section 107 (18 checks,
  harness 1729 total). Still owed: first run on a Quest.
- [x] Leave a group from VR, step 54 (landed Dec 6, 2026 —
  docs/M6-GROUP-LEAVE.md): LEAVE on the group session view's
  top-right rect (the IMS button's rect, free there — the
  session view hides IMS), mirroring PROFILE on the IM
  thread view — the pure-Kotlin `GroupLeave` arm (two taps
  to end the membership, the confirm by group id, never by
  name) + `VrGroupLog.withoutSession` / `sessionForGroup` /
  `withoutGroup` (a leave ends every session of the group,
  the latest re-pointing) + the region connect's
  `leaveGroup` (reliable LeaveGroupRequest, Low 347) + the
  `onLeaveGroupReply` listener (the session drops only when
  the grid answers success; a refusal reads "CANNOT LEAVE
  - <name>" and the session stays) + the activity's
  `leaveGroup` helper ("LEAVING <name>" on the send,
  "NOT CONNECTED" on a failed one) + the "Left <name>"
  notice on the flat status line. The vendored trunk
  carried 393/394 for the LeaveGroup numbers — corrected
  this step to the template's 347/348 (linkpoint-base's
  consecutive 340–352 group block + Lumiya's
  SLMessageFactory keys, docs/SEAM.md records the move).
  Host-verified by ProbeHarness section 108 (10 checks,
  harness 1739 total). Still owed: first run on a Quest.
- [x] The group membership list view, step 55 (landed Dec 7,
  2026 — docs/M6-GROUP-MEMBERSHIP.md): the wearer's whole
  group list from AgentGroupDataUpdate, so a group with no
  session can be left from VR at last — the pure-Kotlin
  `VrMembership` (sorted by display name, case-insensitive,
  later duplicate wins, blank name falls back to "Group
  chat"; the list is the grid's latest list, wholesale,
  paged at nine rows) + `VrGroupMembershipPanel` (the list
  with PREV / BACK / NEXT and a "(CHAT)" mark on groups
  with a session, and one group's detail — NAME / ID /
  SESSION — with LEAVE on the composer row) + the group
  list view's MEMBERSHIP button (bottom-right of BACK,
  mirroring INVITES) + the activity's `groupMembership`
  volatile, the `onAgentGroupData` wholesale replace, the
  fresh-login clear, and the leave reply dropping the
  membership with the session (the step-54 confirm-by-reply
  rule, shared GroupLeave arm, status mirrored onto the
  membership view). No SEAM entry is owed — the leave wire
  is step 54's. Host-verified by ProbeHarness section 109
  (9 checks, harness 1748 total). Still owed: first run
  on a Quest.
- [x] Activate a group from VR, step 56 (landed Dec 7,
  2026 — docs/M6-GROUP-ACTIVATE.md): the group tag — the
  pure-Kotlin `GroupActivate` record (the tag by id, the
  zero UUID clearing it, Lumiya's deactivation) + the
  region connect's `activateGroup` (reliable
  `ActivateGroup`, Low 368 — the trunk builder, already
  vendored byte-identical to linkpoint-base's, so no SEAM
  entry is owed) + the membership detail's composer row
  split into ACTIVATE / LEAVE halves (the offer detail's
  answer-row shape) with a fourth detail line "ACTIVE:
  YES / NO" and " (ACTIVE)" on the list rows + the
  activity's `activeGroup` volatile, the fresh-login
  clear, and the leave reply dropping the tag with the
  membership. Host-verified by ProbeHarness section 110
  (4 checks, harness 1752 total). Still owed: first run
  on a Quest.
- [x] Group notices from VR, step 57 (landed Dec 7,
  2026 — docs/M6-GROUP-NOTICES.md): the pure-Kotlin
  `VrGroupNotices` store (the list per group from
  `GroupNoticesListReply`, Low 59, wholesale — the base's
  `groupStore` shape — + the full notices by id from the
  dialog-32 pushes and dialog-37 answers, the first copy
  kept, the latest push named on the flat status line) +
  the region connect's `requestGroupNotices` (reliable
  `GroupNoticesListRequest`, Low 58) /
  `requestGroupNotice` (reliable `GroupNoticeRequest`,
  Low 60) + the `onGroupNoticesList` / `onGroupNotice`
  listeners (the 1:1 log ignores dialogs 32/37) + the
  notices view on the same quad panel (the list paged at
  nine rows, one notice's detail with SUBJECT / FROM /
  DATE / ATTACHMENT + the body wrapped, "LOADING..."
  while the answer is out) reached from the membership
  detail's NOTICES button — the composer row is thirds
  now, ACTIVATE / NOTICES / LEAVE — + the activity's
  `groupNotices` volatile, the per-group / per-notice
  request dedup, the fresh-login clear, and the leave
  reply closing the view with the detail. No SEAM entry
  is owed — the builders + decode + payload parser were
  already vendored, byte-identical to linkpoint-base's.
  Host-verified by ProbeHarness section 111 (18 checks,
  harness 1770 total). Still owed: first run on a Quest.
- [x] Take a group notice's attachment into inventory from
  VR, step 58 (landed Dec 7, 2026 —
  docs/M6-NOTICE-ATTACHMENT.md): the pure-Kotlin
  `NoticeAttachmentSend` (a reliable ImprovedInstantMessage
  to the notice's group on the notice's id — dialog 33 with
  the destination folder's id in the bucket on accept, 34
  with an empty bucket on decline — the base's
  `respondToGroupNoticeAttachment` shape, U-24) +
  `noticeAttachmentDestination` (the base's legacy
  type-folder rule: the root's child folder carrying the
  attachment's asset type, else any folder carrying it,
  else the root; null with no inventory) + the store's
  `answeredAttachments` (an answer moves once, cleared on
  a fresh login) + the region connect's
  `answerNoticeAttachment` (false — and sending nothing —
  when not CONNECTED, with no circuit, or on an accept
  with no destination) + the notice detail's ACCEPT /
  DECLINE on the offer detail's answer row (teal while
  unanswered, dimmed once answered, absent when the notice
  carries no attachment) + the activity's
  `answerNoticeAttachment` ("TAKEN <name>" / "DECLINED
  <name>" on the view's status line, "NO INVENTORY" when
  there is nowhere to file into, "NOT CONNECTED" on a
  failed send, and the destination folder re-fetched after
  a successful accept so the item joins the local model
  from the grid's reply). No SEAM entry is owed — the
  dialog constants (33/34) and the `instantMessage` /
  `uuidBytes` builders were already vendored, byte-identical
  to linkpoint-base's. Host-verified by ProbeHarness
  section 112 (7 checks, harness 1777 total). Still owed:
  first run on a Quest.
- [x] Pay L$ to a group from VR, step 59 (landed Dec 7, 2026 —
  docs/M6-PAY-GROUP.md): the pure-Kotlin group gift — the
  membership detail's PAY button on the composer row's
  third quarter (the row is quarters now — ACTIVATE /
  NOTICES / PAY / LEAVE) + the region connect's `payGroup`
  (reliable MoneyTransferRequest, Low 311, TRANS_GIFT
  5001 with the DEST_GROUP flag — the base's
  `ViewerSession.payGroup`) + the trunk's
  `moneyTransferRequest` gaining the flags byte (default
  0, the resident gift — the base's parameter order, so
  docs/SEAM.md records the divergence) + the
  `PendingPayment` / `PayNotice` isGroup carry so the
  confirmation line names the group from the membership
  list + the group-shaped validation (no self check — a
  group id is never the wearer) + the GROUP_PAY_AMOUNT
  keyboard field, separate state from the resident one.
  Host-verified by ProbeHarness section 113 (12 checks,
  harness 1789 total). Still owed: first run on a Quest.
- [x] Teleport history from VR, step 60 (landed Dec 7, 2026 —
  docs/M6-TELEPORT-HISTORY.md): the pure-Kotlin
  `TeleportHistory` — the login's arrived-at destinations,
  newest first, cap 20, recorded only at the arrival
  (TeleportLocal for a same-region move, the TeleportFinish
  re-enter for a cross-region one), never at the send, so
  a failed lookup or a failed teleport can never pollute
  the list — + the HISTORY button on the teleport view
  (full width, teal, in the free band between the
  cross-region hint and BACK, badged with the recorded
  count) + the history picker (the landmark picker's
  layout, nine rows a page; a row tap refills the form
  and returns to it, "FILLED IN <region>" on the form's
  status line, never teleporting by itself) + the
  fresh-login clear. No SEAM entry is owed — no trunk
  file changed, no new wire. Host-verified by
  ProbeHarness section 114 (12 checks, harness 1801
  total). Still owed: first run on a Quest.
- [x] Send a group notice from VR, step 61 (landed Dec 7, 2026 —
  docs/M6-GROUP-NOTICE-SEND.md): the pure-Kotlin notice
  composer — SUBJECT + MESSAGE on the VR keyboard
  (NOTICE_SUBJECT / NOTICE_BODY), the packed notice
  previewing as the grid will receive it — + the COMPOSE
  button on the notices list (full width, in the free band
  between the rows and the footer) + the region connect's
  `sendGroupNotice` (a reliable ImprovedInstantMessage to
  the group, dialog 32, the text packed as subject|body,
  the session id the zero UUID, an empty bucket — the
  base's `sendGroupNotice` shape, via the already-vendored
  `instantMessage` builder, so no SEAM entry is owed) +
  the list re-fetched after a send, so the new notice
  joins it from the grid's reply. No attachment rides this
  step — text only, the picker is a named later chunk.
  Host-verified by ProbeHarness section 115 (12 checks,
  harness 1813 total). Still owed: first run on a Quest.
- [x] Attach an inventory item to a group notice from VR,
  step 62 (landed Dec 7, 2026 —
  docs/M6-GROUP-NOTICE-ATTACH.md): the pure-Kotlin
  `NoticeAttachment` pick (the item's id by tap, never by
  name) + the item picker over the move-folder picker's
  shape (a folder row opens it, fetching on demand, an
  item row attaches it) + the composer's ATTACH band
  ("ATTACH ITEM", or "ATTACHED: <name>" + CLEAR while one
  stands) + the region connect's `sendGroupNotice`
  carrying the base's `{item_id, owner_id}` bucket — the
  same dialog-32 send, only the bucket changes, so no SEAM
  entry is owed. Host-verified by ProbeHarness section 116
  (13 checks, harness 1826 total). Still owed: first run
  on a Quest.
- [x] Mute a group from VR, step 63 (landed Dec 7, 2026 —
  docs/M6-MUTE-GROUP.md): the pure-Kotlin `VrMute` group
  set (muteType 3, the same wire as the object / resident
  halves) + the region connect's `muteGroup` /
  `unmuteGroup` + the seed's group ids from type-3 entries
  + the MUTE button on the group session view's FRIENDS
  rect (one tap, the resident rule — the session and its
  notices drop at once, the membership stays) + the
  group-message / notice-list / notice filters + the
  mute-list view listing groups beside objects and
  residents, with unmute by kind. Group invitations are
  NOT filtered (no inviter id; the log keys on the
  transaction id) and there is no MUTE button on the
  membership detail (its composer row is quarters-full).
  Host-verified by ProbeHarness section 117 (17 checks,
  harness 1843 total). Still owed: first run on a Quest.
- [x] Group-notice accept toggle from VR, step 64 (landed Dec 7,
  2026 — docs/M6-GROUP-NOTICE-TOGGLE.md): the pure-Kotlin
  `MembershipEntry.acceptNotices` carried from the grid's
  AgentGroupDataUpdate + `VrMembership.withAcceptNotices` (the
  record following the send, like the tag, the grid's next
  update confirming it) + the region connect's
  `setGroupAcceptNotices` (a reliable SetGroupAcceptNotices,
  Low 370, ported field-for-field from linkpoint-base — the
  vendored trunk carried no 370 id, docs/SEAM.md — the
  listing flag riding as true, the grid default, because the
  shell holds no per-group listInProfile) + the NOTICES
  toggle on the membership detail (full width in the free
  band below the four detail lines, "NOTICES: ON" teal
  while on, "NOTICES: OFF" dim while off, one tap, the
  leave arm untouched). Host-verified by ProbeHarness
  section 118 (9 checks, harness 1852 total). Still owed:
  first run on a Quest.
- [x] The real profile-listing flag on the notices toggle from VR, step 65 (landed Dec 7,
  2026 — docs/M6-GROUP-LISTING.md): the pure-Kotlin
  `groupListingFromEvent` (the caps AgentGroupDataUpdate
  event's parallel NewGroupData block, read the base's
  way — group id to flag, by index; an OpenSim event
  with no NewGroupData yields an empty map, never a
  false) + `MembershipEntry.listInProfile` (null while
  the event never carried it) + `VrMembership
  .withListInProfile` (the merge, only into members) +
  `fromGroupData` carrying each group's flag forward
  across the UDP rebuild (the base's "keep the value
  the caps feed gave us" rule) + the region connect's
  `onGroupListing` listener on the event queue's
  AgentGroupDataUpdate arm + `setGroupAcceptNotices`
  carrying the stored flag instead of a hardcoded true.
  The step-64 doc's "AvatarGroupsReply fetch" naming
  was imprecise — the base's reply decode yields one
  reply-wide bool, not a flag per group, so no reply
  fetch could have carried it; the caps event the shell
  already polls does. Host-verified by ProbeHarness
  section 119 (10 checks, harness 1862 total). Still owed:
  first run on a Quest.
- [x] A group's member list, read from VR, step 66 (landed Dec 7,
  2026 — docs/M6-GROUP-MEMBERS.md): the pure-Kotlin
  `VrGroupMembers` store (the members per group from
  GroupMembersReply, wholesale per reply, sorted by
  display name then id, unresolved names reading
  Resident until the lookup answers) + the region
  connect's `requestGroupMembers` (a reliable
  GroupMembersRequest, Low 366, the fresh request id)
  / the GroupMembersReply decode (Low 367) + the
  MEMBERS button on the membership detail (full width
  in the free band between the notices toggle and the
  composer row) + the members view (nine rows a page,
  a row tap opens the member detail — NAME / TITLE /
  CONTRIBUTION / OWNER / STATUS) + the leave arm and
  the fresh-login clear closing the view. A group over
  255 members reads as a partial list, the title naming
  the grid's total; the GroupMemberData capability
  path and the member-to-profile jump are named later
  chunks. Host-verified by ProbeHarness section 120
  (18 checks, harness 1880 total). Still owed: first
  run on a Quest.
- [x] The member-to-profile jump from VR, step 67 (landed Dec 7,
  2026 — docs/M6-MEMBER-PROFILE.md): the PROFILE button
  on the member detail (full width in the composer band
  between the details and BACK) opening the step-46
  profile view for that member's id — OFFER TELEPORT,
  MUTE and PAY for the member from their detail, BACK
  returning to the member — + the profile branch moved
  above the members branch in the pixel provider and
  the click dispatch, so the profile sits over the
  members view like over the IM thread, and the detail
  dispatch resolving the open member from the listed
  join so a member who left the store falls back to the
  list instead of opening a stale profile. No new wire,
  no new model, no SEAM entry owed. Host-verified by
  ProbeHarness section 121 (3 checks, harness 1883
  total). Still owed: first run on a Quest.
- [x] The GroupMemberData capability path from VR, step 68
  (landed Dec 7, 2026 — docs/M6-GROUP-MEMBER-DATA.md):
  the pure-Kotlin `GroupMemberData` — the base's
  `GroupCapsProtocol` request body + reply parse, ported
  field-for-field, the reply's `member_count` kept beside
  the list and `last_login` read as a date, never as the
  parser's type name — + the region connect's
  `fetchGroupMembersViaCaps` (the base's 60 s LLSD POST,
  null on any failure) over the region's GroupMemberData
  capability, preferred over the UDP GroupMembersRequest,
  which stays the fallback — + the activity asking over
  the capability when the region offers it + the member
  row's three-state status (Online / last seen <date> /
  Offline) so a caps-path member is never shown offline
  for having logged in this morning. No trunk file
  changed, no SEAM entry owed. Host-verified by
  ProbeHarness section 122 (14 checks, harness 1897
  total). Still owed: first run on a Quest.
- [x] Eject a group member from VR, step 69 (landed Dec 7,
  2026 — docs/M6-GROUP-MEMBER-EJECT.md): the pure-Kotlin
  `MemberEject` arm (two taps on EJECT on the member
  detail's composer-row right half, PROFILE on the left —
  the step-49 halved-composer-row idiom, the step-54 leave
  arm's shape per member, confirm by group id + member id,
  never by name) + `VrGroupMembers.withoutMember` (the
  member drops and the grid's total counts down by one on a
  successful reply) + the region connect's
  `ejectGroupMember` (a reliable EjectGroupMemberRequest,
  Low 345, refusing our own id — the step-47 lure's
  self-refusal — and false with no circuit) + the
  `onGroupMemberEjected` listener (the member drops only
  when the grid's EjectGroupMemberReply, Low 346, answers
  success; a refusal names itself and the member stays;
  the detail closes back to the list on success). The
  vendored trunk carried neither 345 nor 346 — the numbers
  sit in the template's 340–352 group block and the wiki's
  layout matches the base's builder field-for-field —
  ported this step, docs/SEAM.md (new blob SHAs
  `32254f1e…` / `b2428a2b…`). Host-verified by
  ProbeHarness section 123 (10 checks, harness 1907
  total). Still owed: first run on a Quest.
- [x] A group's roles, read from VR, step 70 (landed Dec 7,
  2026 — docs/M6-GROUP-ROLES.md): the pure-Kotlin
  `VrGroupRoles` store (the roles per group from
  GroupRoleDataReply, wholesale per reply, sorted by name
  then id, the description wrapped to two lines with "..."
  on the cut) + the region connect's `requestGroupRoles`
  (a reliable GroupRoleDataRequest, Low 371, the fresh
  request id) / the GroupRoleDataReply decode (Low 372) +
  the ROLES button on the membership detail (the right half
  of the MEMBERS band, MEMBERS on the left — the step-49
  halved-row idiom) + the roles view (nine rows a page, a
  row tap opens the role detail — NAME / TITLE /
  DESCRIPTION / MEMBERS) + the leave arm and the
  fresh-login clear closing the view. The vendored trunk
  carried neither 371 nor 372 — the numbers follow
  SetGroupAcceptNotices (370) in the template's group run
  and Lumiya's SLMessageFactory keys prove them (-0xfe8d /
  -0xfe8c, calibrated against GroupProfileRequest -0xfea1 =
  351) — ported this step, docs/SEAM.md (new blob SHAs
  `4231f645…` / `9a1c5bf7…` / `aa5dea76…`). Host-verified by
  ProbeHarness section 124 (19 checks, harness 1926
  total). Still owed: first run on a Quest.
- [x] A role's named powers, read from VR, step 71 (landed
  Dec 7, 2026 — docs/M6-GROUP-POWERS.md): the pure-Kotlin
  `VrGroupPowers` table (the 47 single-bit powers from
  Lumiya's `SLGroupInfo`, verbatim — bits 1..45, 47 and
  48; the composite `GP_LAND_RETURN` is the three return
  bits, not a table entry) + the wiki's ability names and
  sections (Chat / Notices the model's own headings, the
  proposals under Accounting, `GP_LAND_ADMIN` as "Eject
  and freeze Residents on parcels" by the cluster-count
  calibration) + the powers view (the role detail's POWERS
  button — full width, teal, badged with the named count,
  the teleport HISTORY button's shape — opening a paged,
  read-only list: section headers dim, powers bright, an
  unknown-bits line naming bits 0, 46 and anything above
  48 instead of inventing names for them) + the activity
  wiring (the open role from the listed join, the fresh-
  login clear and the leave close taking the view with
  them). No new wire — the mask rides the
  `GroupRoleDataReply` role step 70 already carried.
  Host-verified by ProbeHarness section 125 (16 checks,
  harness 1942 total). Still owed: first run on a Quest.
- [x] Assign roles to a group member from VR, step 72
  (landed Dec 7, 2026 — docs/M6-GROUP-ROLE-ASSIGN.md): the
  pure-Kotlin `VrRoleAssignments` record (this login's adds
  and removes, the toggle, the "(IN ROLE)" row mark — the
  grid sends no reply and no wire reports the roles a
  member already holds, so the mark is this login's own
  record) + the region connect's `assignGroupRole` (a
  reliable GroupRoleChanges, Low 342, one change at a time)
  + the member detail's ROLES button (the composer band is
  thirds now — PROFILE / ROLES / EJECT) opening the role
  picker for that member (nine roles a page, a tap toggling
  the member in or out of the role, "LOADING..." / "NO
  ROLES YET" / the marked rows) + the leave arm and the
  fresh-login clear closing the view and the record. The
  vendored trunk carried no 342 id and no builder — the
  number sits in the template's 340–352 group block and
  Lumiya's decompiled GroupRoleChanges carries the same
  two blocks — ported this step, docs/SEAM.md (new blob
  SHAs `c37e7bf2…` / `b4bd3fd3…`). Host-verified by
  ProbeHarness section 126 (15 checks, harness 1957
  total). Still owed: first run on a Quest.
- [x] Rename + delete group roles from VR, step 73
  (landed Dec 7, 2026 — docs/M6-GROUP-ROLE-EDIT.md): the
  pure-Kotlin `VrGroupRoleEdit` model (`ROLE_NAME_MAX_LENGTH`
  254, the Everyone role refused by id — the zero UUID,
  never by name — the `RoleDelete` two-tap arm) +
  `VrGroupRoles.withRenamed` / `withoutRole` (the record
  following the send) + the region connect's
  `renameGroupRole` (a reliable GroupRoleUpdate, Low 378,
  RC_UPDATE_ALL (3) carrying the role's whole record
  beside the new name) / `deleteGroupRole` (RC_DELETE (5),
  empty strings, zero powers) + the role detail's RENAME /
  DELETE halved row (RENAME opens the VR keyboard prefilled
  with the role's name, DONE leaves the draft standing, a
  second RENAME tap applies it; RENAME lights exactly while
  a sendable draft stands). The 378 number is proven three
  ways — the template, the SL viewer's `LLRoleChangeType`
  0..5, Lumiya's decompiled `GroupRoleUpdate` — ported this
  step, docs/SEAM.md (new blob SHAs `f5b3539e…` /
  `13fbe621…`). Host-verified by ProbeHarness section 127
  (13 checks, harness 1970 total). Still owed: first run
  on a Quest. Next: role creation (step 74) — it needs a
  powers decision the rename never faces and reuses the
  step-71 powers picker; `MAX_ROLES = 10` (incl. Everyone)
  is its constraint.
- [x] Create group roles from VR, step 74
  (landed Dec 7, 2026 — docs/M6-GROUP-ROLE-CREATE.md): the
  pure-Kotlin `VrGroupRoleCreate` model (`GROUP_MAX_ROLES`
  10, Everyone included; the `RoleCreatePowers` draft
  starting at zero powers; the toggleable picker over the
  step-71 table — all 47 named powers under their 13
  section headers, 60 lines, 7 pages) + `VrGroupRoles
  .withCreated` (the record following the send) + the
  region connect's `createGroupRole` (a reliable
  GroupRoleUpdate, Low 378, RC_CREATE (4) with a fresh
  random id, the typed name, empty description and title,
  and the picked powers mask — the zero UUID refused
  without sending) + the list's CREATE ROLE button (full
  width in the free band between the rows and the footer,
  dimmed while the list loads or the group holds ten
  roles) + the composer (a name box on the VR keyboard's
  new ROLE_CREATE_NAME field, POWERS (n) opening the
  picker, CREATE lit exactly while a sendable draft
  stands, the draft standing across BACK). No new wire —
  the builder is step 73's, so no SEAM entry is owed.
  Host-verified by ProbeHarness section 128 (12 checks,
  harness 1982 total). Still owed: first run on a Quest.
  Next: edit a role's description / title (step 75) — the
  step-74 doc's named later chunk: the create carries
  empty strings for both, and the rename edits the name
  only.
- [x] Edit a group role's description / title from VR,
  step 75 (landed Dec 7, 2026 —
  docs/M6-GROUP-ROLE-DESC-TITLE.md): the pure-Kotlin
  `validateRoleDescription` / `validateRoleTitle`
  (`ROLE_DESCRIPTION_MAX_LENGTH` / `ROLE_TITLE_MAX_LENGTH`
  254, the wire's Variable 1 cap; Everyone refused, an
  unchanged draft refused, a too-long draft refused — a
  blank draft clears the field, a real edit, where a blank
  name is refused) + `VrGroupRoles.withEditedDescription`
  / `withEditedTitle` (the record following the send, no
  re-sort) + the region connect's
  `editGroupRoleDescription` / `editGroupRoleTitle` (a
  reliable GroupRoleUpdate, Low 378, RC_UPDATE_ALL
  carrying the role's whole record with the one changed
  field — the rename's rule, the step-73 builder reused,
  so no SEAM entry is owed) + the role detail's
  DESCRIPTION / TITLE halved row (each opening the VR
  keyboard prefilled with the role's current text on the
  new ROLE_DESCRIPTION / ROLE_TITLE fields, lit exactly
  while a sendable draft stands, both dimmed for the
  Everyone role). Host-verified by ProbeHarness section
  129 (9 checks, harness 1991 total). Still owed: first
  run on a Quest. Next: edit a live role's powers (the
  step-75 doc's named later chunk: powers are read on the
  POWERS view and picked on the create picker, never yet
  changed on a live role).
- [x] Edit a live role's powers from VR, step 76 (landed
  Dec 7, 2026 — docs/M6-GROUP-ROLE-POWERS-EDIT.md): the
  pure-Kotlin `RolePowersDraft` (the create picker's shape,
  seeded from the live role's mask instead of zero) +
  `validateRolePowers` (an unchanged mask refused, a zero
  mask allowed — a role may hold no powers; the Everyone
  role NOT refused, its powers editable per the stock
  viewer's role-properties panel, where its name,
  description and title are not) +
  `VrGroupRoles.withEditedPowers` (the record following the
  send, no re-sort) + the region connect's
  `editGroupRolePowers` (a reliable GroupRoleUpdate, Low
  378, RC_UPDATE_ALL carrying the role's whole record with
  the new mask — the rename's rule, the step-73 builder
  reused, so no SEAM entry is owed) + the powers view's
  EDIT POWERS button (full width in the free band between
  the rows and the footer, live for the Everyone role too)
  opening the POWERS_EDIT mode (the step-74 pick lines with
  "[X] " / "[ ] " marks, APPLY in the same free band, lit
  exactly while the draft differs from the role's mask).
  Host-verified by ProbeHarness section 130 (9 checks,
  harness 2000 total). Still owed: first run on a Quest.
  Next: unlisted — the group-roles surface is complete
  through editing (list, detail, powers read, assign,
  rename, delete, create, description / title edit, powers
  edit); the next genuinely workable M6 piece is the next
  run's call.
- [x] Create a landmark at the wearer's current position from
  VR, step 77 (landed Dec 7, 2026 —
  docs/M6-LANDMARK-CREATE.md): the landmark picker's NEW
  LANDMARK button (full width in the free band between the
  rows and the footer, teal, lit while the create arm is
  latched) + the pure-Kotlin `LandmarkCreate` arm
  (`toggleArmed` / `disarm` / `EMPTY`) + `validateLandmarkName`
  (refuses only a blank name; duplicate names allowed — the
  grid permits them) + the region connect's `createLandmark`
  (a reliable CreateInventoryItem, Low 305, Type = AT_LANDMARK
  (3), InvType = IT_LANDMARK (3), TransactionID zero, the
  next-owner mask 0x7FFFFFFF, description empty — the
  simulator builds the landmark from where the agent stands)
  + the VR keyboard prefilled with the current region name
  (the stock viewer's default), a first tap arming the
  create and a second applying it, a blank draft re-opening
  the keyboard, a row tap while armed abandoning the create,
  BACK / panel close / fresh login disarming and clearing the
  draft, and no local echo — the new id is sim-assigned, so a
  successful send re-fetches the Landmarks folder (the
  step-44 copy rule). Host-verified by ProbeHarness section
  131 (7 checks, harness 2007 total). Still owed: first run
  on a Quest. Next: unlisted — the landmark surface now
  gains create alongside list and teleport; the next genuinely
  workable M6 piece is the next run's call.
- [x] Send typing notices from VR, step 78 (landed Dec 7, 2026 —
  docs/M6-TYPING-SEND.md): the pure-Kotlin `VrTypingSend` episode
  (`TypingTarget` OneToOne / Group + `TypingSendAction` None / Start / Stop / Restart, one start per episode, a restart across targets, nothing sent with no target) + the region connect's `sendTyping` / `sendSessionTyping` (a reliable ImprovedInstantMessage, dialog 41 StartTyping / 42 StopTyping, the literal text "typing" — the base's `ViewerSession.sendTyping` / `sendSessionTyping`, F247.1, the official viewer's `LLIMModel::sendTypingState` shape, via the already-vendored `Messages.instantMessage` builder, so no SEAM entry is owed) + the activity announcing our typing when the VR keyboard opens on an IM or group composer and stopping it on every keyboard close (DONE, chat-panel close, Exit VR, fresh panel, entering the world), the new episode adopted only when the start went out, the end adopted regardless, and a fresh login starting with nothing started. The step-7 correction: typing in group sessions DOES exist on the send side — the base carries `sendSessionTyping` beside `sendTyping` — and `VrTyping.kt`'s "NOT in this step" paragraph now points here. Host-verified by ProbeHarness section 132 (11 checks, harness 2018 total). Still owed: first run on a Quest.
  Next: unlisted — the typing surface is now two-way (receive step 7, send step 78); the next genuinely workable M6 piece is the next run's call.
- [x] A custom teleport-lure message from VR, step 79 (landed Dec 7, 2026 — docs/M6-TELEPORT-LURE.md): the pure-Kotlin `lureMessageToSend` (a blank draft sends "Join me", over-long drafts truncate to the wire's 254-char `str1` cap) + the `LURE_MESSAGE` keyboard field (no form rect, label "MESSAGE") + the profile view's lure arm (the first OFFER TELEPORT tap latches + opens the keyboard prefilled with "Join me", DONE names the message to send, the second tap sends the StartLure with the draft; the arm disarms on BACK / panel close / fresh login) + the OFFER TELEPORT button lit while armed. No wire change — the send path already took the message as a parameter. Host-verified by ProbeHarness section 133 (8 checks, harness 2026 total). Still owed: first run on a Quest. Next: unlisted — the lure surface now gains a custom message alongside offer + answer; the next genuinely workable M6 piece is the next run's call.
- [x] Offer friendship from VR, step 80 (landed Dec 7, 2026 — docs/M6-FRIEND-OFFER.md): the pure-Kotlin `friendRequestMessageToSend` (a blank draft sends "Would you like to be my friend?", over-long drafts truncate to the typed-message 254-char cap) + the `FriendRequestSend` (a reliable ImprovedInstantMessage, dialog 38, with a fresh random IM session id, never the 1:1 thread's) + `friendshipAnswerOf` (dialog 39 accepted / 40 declined, anything else null) + `VrFriends.withAcceptedFriend` (an accept joins the accepter online with see-online both ways, the base's dialog-39 rule) + the region connect's `offerFriendship` / `onFriendshipAnswer` listener + the `FRIEND_MESSAGE` keyboard field (no form rect, label "MESSAGE") + the profile view's friend-request arm (the first ADD FRIEND tap latches + opens the keyboard prefilled with the default, DONE names the message to send, the second tap sends the offer; "ALREADY FRIENDS" for a friend, "CANNOT ADD YOURSELF" for ourselves; the arm disarms on BACK / panel close / fresh login) + the composer row quarters now (OFFER TELEPORT / MUTE / PAY / ADD FRIEND, labels stepped down one size). No SEAM entry is owed — the `instantMessage` builder was already vendored, byte-identical to linkpoint-base's. Host-verified by ProbeHarness section 134 (14 checks, harness 2040 total). Still owed: first run on a Quest. Next: unlisted — the friendship surface is now two-way (receive steps 10/11, offer step 80, remove step 50); the next genuinely workable M6 piece is the next run's call.
- [x] Inspect a touched object from VR, step 81 (landed Dec 7, 2026 — docs/M6-OBJECT-INSPECT.md): a tap (a short hold, never a drag) opens the inspector for the object the grab recorded — the pure-Kotlin `VrObjectInspect` cache (`ObjectInspectEntry` + `objectInspectEntryOf` + the `ObjectPermBits` table, MOVE 0x80000 / MODIFY 0x4000 / COPY 0x8000 / TRANSFER 0x2000 from the SL wiki, `permWords` in the wiki's PERM_ALL order, `inspectPermsLine` reading the owner mask, `inspectSaleLine` naming the price or NOT FOR SALE) + the `ObjectInspectPanel` view (NAME / DESCRIPTION wrapped to two lines / OWNER / GROUP / PERMS / SALE, BACK its only hit, LOADING... / COULD NOT LOAD) + the region connect's `requestObjectProperties` (a reliable RequestObjectPropertiesFamily, Medium 5, flags 0) / `onObjectPropertiesFamily` listener (the builder and the decode already vendored, byte-identical to linkpoint-base's, so no SEAM entry is owed) + the activity's tap hook (the release with zero updates opens it, guarded by the sit target's local id so a stale target never opens the wrong inspector; the view summons the panel, BACK closes it, closing the chat panel closes it too). The owner and group names resolve live through the display-name and group-name caches. Host-verified by ProbeHarness section 135 (14 checks, harness 2054 total). Still owed: first run on a Quest. Next: unlisted — the inspector now answers what a touched object is; the next genuinely workable M6 piece is the next run's call.
- [x] The sale-type word on the object inspector, step 83 (landed Dec 7, 2026 — docs/M6-OBJECT-INSPECT-SALE-TYPE.md): the pure-Kotlin `saleTypeWord` (1 ORIGINAL / 2 COPY / 3 CONTENTS, null for 0 and for any undefined code — verified three ways before it was rendered: the SL wiki's ObjectProperties Sale Type table FS_NOT / FS_ORIGINAL / FS_COPY / FS_CONTENTS, linkpoint-base's SALE_TYPE_NAMES "not" / "orig" / "copy" / "cntn" in wire order from llsaleinfo.cpp's FOR_SALE_NAMES, and the vendored trunk's ObjectInspectInfo.saleTypeLabel) + `inspectSaleLine` reading "SALE: L$ <price> (<word>)" while the grid lists the object and "SALE: NOT FOR SALE" otherwise, following the trunk's isForSale rule (saleType in 1..3) so an undefined code reads NOT FOR SALE instead of a price with no word — a tightening of the step-81 rule, which listed anything but 0. No layout change — the word sits inside the SALE row; no new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 137 (3 checks, harness 2061 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered (no free band left) and the inspector refresh landed as step 84; the next genuinely workable M6 piece is the next run's call.
- [x] The inspector refresh on reopen, step 84 (landed Dec 7, 2026 — docs/M6-OBJECT-INSPECT-REFRESH.md): a cached entry re-asks when the wearer taps the object again — the same plain RequestObjectPropertiesFamily (Medium 5, flags 0) the first inspect sends, the reply replacing the cached record — with the old record staying on the panel while the refresh is in flight or after one that went nowhere (a failed refresh keeps the record, the status line naming the miss); the status line reads "REFRESHING..." on a refresh and "LOADING..." on a first inspect; LOADING... / COULD NOT LOAD are first-inspect states now. No new wire, no trunk change, no layout change, so no SEAM entry is owed. Host-verified by ProbeHarness section 138 (3 checks, harness 2064 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered (no free band left) and a manual refresh while the inspector is open landed as step 89; the next genuinely workable M6 piece is the next run's call.
- [x] The profile refresh on reopen, step 85 (landed Dec 7, 2026 — docs/M6-PROFILE-REFRESH.md): a cached profile re-asks when the wearer opens it again — the same plain AvatarPropertiesRequest (Low 169, reliable) the first open sends, the reply replacing the cached record — with the old record staying on the panel while the refresh is in flight or after one that went nowhere (a failed refresh keeps the record, the status line naming the miss); the status line reads "REFRESHING..." on a refresh and "LOADING..." on a first open; LOADING... / COULD NOT LOAD are first-open states now. No new wire, no trunk change, no layout change, so no SEAM entry is owed. Host-verified by ProbeHarness section 139 (3 checks, harness 2067 total). Still owed: first run on a Quest. Next: unlisted — the profile picture and editing our own profile stay later chunks, and a manual refresh while the profile is open is a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Edit our own profile's about text from VR, step 86 (landed Dec 7, 2026 — docs/M6-OWN-PROFILE-EDIT.md): the pure-Kotlin `VrOwnProfileEdit` model (`OWN_PROFILE_ABOUT_MAX_LENGTH` 4096, the update's str2 cap; `allowPublishOf` / `maturePublishOf` reading the reply's Flags word, bit 0 allow / bit 1 mature, the way Lumiya's own about-edit fragment reads them; `validateOwnAbout` refusing only an unchanged draft, a blank draft clearing the field) + the region connect's `updateOwnProfileAbout` (a reliable AvatarPropertiesUpdate, Low 174, carrying the cached entry's whole record back — image id, first-life image id, first-life about text, profile URL, publish flags — with only the about text new; the trunk's builder verified field-for-field against Lumiya's PackPayload, so no SEAM entry is owed for it) + the `PROFILE_ABOUT` keyboard field + the profile view's EDIT ABOUT button (full width in the free band between BACK and the status line, drawn only while the open profile is our own — reached through the member detail's PROFILE button, the one path that opens our own profile) + the activity's own-about arm (first tap latches + opens the keyboard prefilled, DONE leaves the draft standing, second tap sends; "ABOUT SAVED" + a re-ask of the profile on success, the dataserver sending no reply to an update) — and the trunk's `Incoming.AvatarProperties` decode now carrying the reply's FLImageID + FLAboutText, ported field-for-field from linkpoint-base (the android trunk discards them), docs/SEAM.md. Host-verified by ProbeHarness section 140 (9 checks, harness 2076 total). Still owed: first run on a Quest. Next: unlisted — the profile picture stays a later chunk, editing the first-life text / profile URL / publish flags from VR stays a later chunk, and a manual refresh while the profile is open is a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Edit our own profile's URL from VR, step 87 (landed Dec 7, 2026 — docs/M6-OWN-PROFILE-URL.md): the pure-Kotlin `VrOwnProfileEdit` model grows `OWN_PROFILE_URL_MAX_LENGTH` 254 (the update's ProfileURL is a Variable 1 field, 254 in the builder) + `validateOwnUrl` (refusing only an unchanged draft — "URL UNCHANGED"; a blank draft clears the URL; the comparison is exact, a trailing slash is a different URL) + the region connect's `updateOwnProfileUrl` (a reliable AvatarPropertiesUpdate, Low 174, carrying the cached entry's whole record back — image id, first-life image id, about text, first-life about text, publish flags — with only the profile URL new; the trunk's builder already carried the URL as str1, verified field-for-field against Lumiya's PackPayload in step 86, so no SEAM entry is owed) + the `PROFILE_URL` keyboard field (no form rect, label "URL") + the profile view's edit band, now halved (EDIT ABOUT left, EDIT URL right, the composer's 24 px gap between them, drawn only while the open profile is our own) + the activity's own-URL arm (first tap latches + opens the keyboard prefilled, DONE leaves the draft standing, second tap sends; "URL SAVED" + a re-ask of the profile on success) — and the two edit arms are a two-way radio: latching one disarms the other, so a standing draft can never fire while the wearer types the other field. Host-verified by ProbeHarness section 141 (6 checks, harness 2082 total). Still owed: first run on a Quest. Next: unlisted — the profile picture stays a later chunk, editing the first-life text / publish flags from VR stays a later chunk, and a manual refresh while the profile is open is a later chunk's layout decision (the edit band is full now, two halves); the next genuinely workable M6 piece is the next run's call.
- [x] Friend rights from VR, step 88 (landed Dec 7, 2026 — docs/M6-FRIEND-RIGHTS.md): the pure-Kotlin `FriendRightsDraft` model (the three rights as bits — SEE ONLINE 1, SEE ON MAP 2, MODIFY OBJECTS 4, ALL 7 — `friendRightLabel` / `friendRightsWords`, `toggle` refusing an unnamed bit, `differs` exactly while the draft stands off the stored given, `reseed` taking the echo's truth) + `VrFriends.withFriendRightsChanged` (the base's `applyFriendRights` rule — a block naming a friend sets that friend's `rightsGiven`, a block naming us sets the granter's `rightsHas`, strangers ignored) + the friend-rights editor (NAME row, three toggle rows, a read-only "THEY GRANT US" line, APPLY on the `friendsButton` rect lit exactly while the draft differs, BACK centred) + the friends list's RIGHTS button (bottom-right of BACK, the membership mirror rect, teal, lit while armed) + the region connect's `setFriendRights` (a reliable GrantUserRights, Low 320, refusing unknown bits outside ALL) / the `onFriendRightsChanged` listener + the activity wiring (RIGHTS arm + row tap opens the editor; REMOVE and RIGHTS are a two-way radio; an unchanged draft refuses "RIGHTS UNCHANGED", a send with nowhere to go says "NOT CONNECTED" and leaves the draft standing, a successful send closes the editor and says "RIGHTS SENT"; the echo re-seeds an open editor or closes it when its friend left the list) — and the wire's `grantUserRights` (Low 320, 53-byte body) + `Incoming.FriendRightsChanged` + its decode arm (Low 321), ported field-for-field from linkpoint-base (the vendored trunk carried the 320 id but no builder and no 321 id), docs/SEAM.md. Host-verified by ProbeHarness section 142 (13 checks, harness 2095 total). Still owed: first run on a Quest. Next: unlisted — adding friends from VR stays a later chunk (needs the wire + the flat viewer's dialog shape), a rights line on the list itself stays a later chunk, and friend request / offer flows naming the rights they ask for stays a later chunk; the next genuinely workable M6 piece is the next run's call.
- [x] The manual refresh on the object inspector while it is open, step 89 (landed Dec 7, 2026 — docs/M6-OBJECT-INSPECT-MANUAL-REFRESH.md): a REFRESH button full width in the free band between BACK and the status line — the profile view's edit-band geometry — re-sending the same plain RequestObjectPropertiesFamily (Medium 5, flags 0) the first inspect sends, so a sale or a perm change after the first inspect shows at once without closing and re-tapping, and a failed first inspect retries from the same button; the reopen refresh's body now rides one extracted `refreshObjectInspect` both paths share, and a tap while a request is in flight is inert — the button dimmed then, the invite view's in-flight guard. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 143 (6 checks, harness 2101 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, buying the object from the inspector stays a later chunk (no buy wire verified), and clearing the status line on landing landed as step 90; the next genuinely workable M6 piece is the next run's call.
- [x] The status line clears when the record lands, step 90 (landed Dec 7, 2026 — docs/M6-STATUS-CLEAR-ON-LANDING.md): the reply's listener clears the loading narration ("LOADING..." / "REFRESHING...") on the open profile's or inspector's status line, so a blank line beside a record on show is the idle signal; a confirmation, an instruction, or an error stands, and a reply for another subject clears nothing — the pure-Kotlin `recordStatusAfterLanding` + the two consts the request sites share. No new wire, no trunk change, no layout change, so no SEAM entry is owed. Host-verified by ProbeHarness section 144 (9 checks, harness 2110 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, buying the object from the inspector stays a later chunk (no buy wire verified), and timing out a request that never lands landed as step 91; the next genuinely workable M6 piece is the next run's call.
- [x] Time out a record request that never lands, step 91 (landed Dec 7, 2026 — docs/M6-RECORD-TIMEOUT.md): the frame loop's per-frame tick ages out a pending profile or inspector request past 30 s — the region connect's handshake wait is the family's slow-grid bound — and the line reads "NO ANSWER", an error, with the entry marked failed so the panel's body reads COULD NOT LOAD and a reopen retries; a reply landing late still clears the line, the aged-out narration being the same request's narration — the pure-Kotlin `recordStatusAfterTimeout` + the `onFrameTick` hook on the frame loop + the `profileRequestedAtMs` / `inspectRequestedAtMs` clocks set at the send sites and cleared on landing and on every close. No new wire, no trunk change, no layout change, so no SEAM entry is owed. Host-verified by ProbeHarness section 145 (9 checks, harness 2119 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, buying the object from the inspector stays a later chunk (no buy wire verified), and retrying a timed-out profile without closing the view landed as step 93; the next genuinely workable M6 piece is the next run's call.
- [x] Re-send the typing start while the episode is live, step 92 (landed Dec 7, 2026 — docs/M6-TYPING-RESEND.md): step 78 sent one start per episode and never refreshed it, so the peer's 15-second expiry could clear the presence mid-episode while the wearer was still typing — the episode now carries when its last start went out, and the frame loop's per-frame tick re-sends the same dialog-41 start to the same target once the 10-second interval elapses, inside the expiry with 5 s of margin, refreshing the clock only when the re-send went out; a failed re-send stays due and the next tick retries it. No new wire, no trunk change, no layout change, so no SEAM entry is owed. Host-verified by ProbeHarness section 146 (11 checks, harness 2130 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, buying the object from the inspector stays a later chunk (no buy wire verified), and retrying a timed-out profile without closing the view landed as step 93; the next genuinely workable M6 piece is the next run's call.
- [x] Retry a timed-out profile without closing the view, step 93 (landed Dec 7, 2026 — docs/M6-PROFILE-RETRY.md): the pure-Kotlin `profileRetryVisible` (true exactly while the profile has no record and has failed — the COULD NOT LOAD state) + the RETRY button full width in the edit band (the inspector's REFRESH geometry, drawn in place of the edit halves, which need a record to edit) + `ProfilePanelLayout.hitAt` taking the retry rule (checked before the edit halves while it shows) + the activity's extracted `refreshProfile` (the `openProfile` request body, the inspector's `refreshObjectInspect` shape) riding the RETRY dispatch with the in-flight guard. No new wire, no trunk change, no SEAM entry is owed. Host-verified by ProbeHarness section 147 (8 checks, harness 2138 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, buying the object from the inspector stays a later chunk (no buy wire verified), and a manual refresh while the profile is open with a record on show landed as step 94; the next genuinely workable M6 piece is the next run's call.
- [x] A manual refresh while the profile is open with a record on show, step 94 (landed Dec 7, 2026 — docs/M6-PROFILE-MANUAL-REFRESH.md): the pure-Kotlin `profileRefreshVisible` (true exactly while a peer's profile has a record on show) + the REFRESH button full width in the edit band (the inspector's REFRESH geometry, on the same rect RETRY rides — the two never drawing together, and the edit halves staying for our own profile) + `ProfilePanelLayout.hitAt` taking the refresh rule (checked before the edit halves while it shows) + the activity's `refreshProfile` (the step-93 extraction) riding the REFRESH dispatch with the in-flight guard. No new wire, no trunk change, no SEAM entry is owed. Host-verified by ProbeHarness section 148 (8 checks, harness 2146 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, buying the object from the inspector stays a later chunk (the vendored trunk carries an objectBuy builder, Low 102, unverified field-for-field — no base source verifies it), and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Buy the object from the inspector, step 95 (landed Dec 7, 2026 — docs/M6-OBJECT-BUY.md): the pure-Kotlin `VrObjectBuy` (`PendingBuy`, `BuyNotice`, `classifyBuyNotice`, `buyNoticeLine`, `buyVisible`, `buyLabel`, `validateBuy`, `buyRefusal`, `ObjectBuyArm` / `ObjectBuyTap`) + the region connect's `buyObject` (a reliable ObjectBuy, Low 102 — the trunk's already-vendored builder, verified field-for-field against Lumiya's `ObjectBuy.java` PackPayload this step: header short -1, byte 0, byte 102; AgentData AgentID / SessionID / GroupID / CategoryID; one ObjectData block, count 1, ObjectLocalID U32, SaleType U8, SalePrice S32; 74 body bytes) + the inspector band halving into REFRESH left / BUY right while the grid lists the object (saleType in 1..3), REFRESH keeping full width while unlisted + the activity's `buyFromInspect` two-tap arm (first tap arms, second validates with the trunk's `PaymentValidator` and sends, the local id resolving fresh from the live world snapshot, "OBJECT GONE" sending nothing, one purchase in flight at a time) + the onMoneyBalance buy-first classification (type OBJECT_SALE 5000 + source ourselves + destination the pending owner + amount the pending price; a gift in flight never blocks a buy, a sale TO us surfacing as a received payment). No trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 149 (18 checks, harness 2164 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] The profile picture, step 96 (landed Dec 7, 2026 — docs/M6-PROFILE-PICTURE.md): the pure-Kotlin `VrProfilePictures` cache (decoded pictures by asset id, `withPicture` / `markFailed` / `clearFailed`) + `profilePictureVisible` (the box shows exactly while a record stands) + `profileFieldMaxChars` (the field rows narrow to the box's left edge: 64 chars with it, 77 without, at the default panel size) + `blitTextureData` (the decoded level-0 RGBA8 into the panel buffer, rows flipped, nearest-neighbour, src-over alpha) + the picture box (the top-right 152×152 square, its bottom clear of the ABOUT area) + the activity's per-frame fetch tick in the profile pixels provider (the entry's image id over GetTexture through the trunk's `TextureFetcher`, the baked-texture shape; a failed fetch marks the picture failed, and `refreshProfile` clears the failure so a re-ask retries it). No trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 150 (16 checks, harness 2180 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, the first-life picture landed as step 97, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] The first-life picture + first-life about as a tab on the profile view, step 97 (landed Dec 7, 2026 — docs/M6-PROFILE-FIRST-LIFE.md): the pure-Kotlin `profilePictureIdFor` (the first-life picture's id while the first-life tab shows, the profile picture's id otherwise, null for a zero id on either tab or no record) + `profileFirstLifeVisible` (the toggle shows exactly while a record stands) + the 1ST LIFE toggle in the title row (192x32 px, x 48..240, y 16..48 — left of the centred PROFILE title and far left of the picture box, lit while the tab shows) + the ABOUT block swapping to the first-life about text (labelled "1ST LIFE:", same four-line cap and wrap) + the picture box reading the tab's id for its NO PICTURE rule (a profile picture but no first-life picture reads NO PICTURE on the first-life tab, not LOADING forever) + the edit halves hiding while the tab shows (they rewrite the profile about and URL, never the first-life text) + the activity's `profileShowFirstLife` flag (the fetch tick riding the same TextureFetcher through the tab's id, the failure clearing on a profile re-ask, the flag resetting on every close and open so a reopened profile always opens on the profile tab). No trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 151 (9 checks, harness 2189 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, editing the first-life text from VR landed as step 98, editing the first-life picture stays a later chunk, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Edit our own first-life about text from VR, step 98 (landed Dec 7, 2026 — docs/M6-OWN-PROFILE-FIRST-LIFE.md): the pure-Kotlin `validateOwnFirstLifeAbout` + `OWN_PROFILE_FIRST_LIFE_ABOUT_MAX_LENGTH` 254 (the first-life about is a Variable 1 field, the profile about Variable 2 at 4096) + the region connect's `updateOwnProfileFirstLifeAbout` (a reliable AvatarPropertiesUpdate, Low 174, the cached entry's whole record back with only the first-life about new) + the EDIT 1ST LIFE button full width in the edit band while our own first-life tab shows (the halves hide there, so the band is free) + the FIRST_LIFE_ABOUT keyboard field + the activity's own first-life-about arm (the edit arms a three-way radio now, the arm standing across a tab flip and clearing with the profile at all three close sites). No trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 152 (7 checks, harness 2196 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, editing the first-life picture from VR stays a later chunk, the publish flags landed as step 99, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Publish-flags toggles on our own profile from VR, step 99 (landed Dec 7, 2026 — docs/M6-OWN-PROFILE-PUBLISH-FLAGS.md): the pure-Kotlin flag helpers (`flagsWithAllowPublish` / `flagsWithMaturePublish` composing one bit at a time, the other standing; `publishToggleLabel` / `matureToggleLabel` reading the flag's state in words; `profilePublishTogglesVisible` showing the toggles exactly on our own record — bit 0 allow-publish, bit 1 mature-publish, the step-86 bits from Lumiya's about-edit fragment) + the region connect's `updateOwnProfilePublishFlags` (a reliable AvatarPropertiesUpdate, Low 174, the cached entry's whole record back with only the two publish booleans new) + the PUBLISH / MATURE buttons flanking BACK on the profile view's BACK row (teal idle, dimmed while a request is in flight, on both tabs, the flags being the profile's, not the tab's) + the activity's `toggleOwnProfilePublishFlag` (guards own profile + record present, inert while loading, "NOT CONNECTED" on a failed send, the cached flags updated in place + a re-ask on success) — and a step-98 wiring bug fixed here: the profile dispatch never passed `editFirstLifeVisible` to `hitAt`, so EDIT 1ST LIFE drew but could never fire live; it computes and passes it now. No trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 153 (8 checks, harness 2204 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, editing the first-life picture from VR stays a later chunk, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Edit our own first-life picture from VR, step 100 (landed Dec 7, 2026 — docs/M6-OWN-PROFILE-FIRST-LIFE-PICTURE.md): the pure-Kotlin `VrFirstLifePicture` model (the texture picker over the move-folder picker's shape, opening at the Textures system folder — `TEXTURES_FOLDER_TYPE` 0, `FT_TEXTURE`, the folder type mirroring the asset type — listing only folders and textures, a texture with no asset id never appearing; `firstLifePictureTap` resolving Folder / Picture / Unknown, the picture by asset id, never by name; `validateFirstLifePicture` refusing only the picture the grid already shows, "PICTURE UNCHANGED") + the region connect's `updateOwnProfileFirstLifePicture` (a reliable AvatarPropertiesUpdate, Low 174, the cached entry's whole record back with only the first-life picture new, the picked texture's asset id) + the picture box opening the picker on our own first-life tab (the stock viewer's own affordance — tap the picture to change it — with the hover outline while it is tappable, a peer's box never wearing it — the profile tab's box opens the profile picture picker instead, step 101) + the activity's picker state (open at Textures when the skeleton knows it, root otherwise; "NO INVENTORY" when login carried none; the pick updating the cached `flImageId` in place + "PICTURE SAVED" + a re-ask on success; clearing at all three close sites). No trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 154 (10 checks, harness 2214 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, editing the profile picture (`imageId`) landed as step 101, clearing the first-life picture stays a later chunk, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Edit our own profile picture from VR, step 101 (landed Dec 7, 2026 — docs/M6-OWN-PROFILE-PICTURE.md): the profile-picture edit model in the step-96 file (`VrProfilePicture.kt`) — the first-life picture picker's shape on the profile picture, opening at the Textures system folder, only folders and textures listing, the pick by asset id (`profilePictureRows` / `ProfilePictureTap` / `profilePictureTap` / `validateProfilePicture` refusing only the picture the grid already shows, "PICTURE UNCHANGED") + the region connect's `updateOwnProfilePicture` (a reliable AvatarPropertiesUpdate, Low 174, the whole record back with only the profile picture new) + the picture box opening the picker on our own profile tab — the two tabs' visibility rules disjoint by tab, one `ProfilePanelHit.Picture`, the hover outline while either picker is one tap away — + the activity's picker state, pixels-provider and click-dispatch branches, `openProfilePicturePicker` / `openProfilePictureFolder` / `setProfilePictureFromPicker`, and the clearing at all three close sites. No trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 155 (10 checks, harness 2224 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, clearing either picture landed as step 102, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Clear our own profile picture / first-life picture from VR, step 102 (landed Dec 7, 2026 — docs/M6-OWN-PROFILE-PICTURE-CLEAR.md): the shared clear row (`CLEAR_PICTURE_ROW_ID`, the all-ones UUID, + `CLEAR_PICTURE_ROW_LABEL` "CLEAR PICTURE" + `validateClearProfilePicture` / `validateClearFirstLifePicture` refusing only a profile with no picture, "NO PICTURE") standing first in each picture picker while the open profile pictures one — the picker's own action, not a folder's content, counting toward the nine rows a page — + `ProfilePictureTap.Clear` / `FirstLifePictureTap.Clear` resolving the sentinel before any inventory lookup + the region connect's `clearOwnProfilePicture` / `clearOwnFirstLifePicture` (a reliable AvatarPropertiesUpdate, Low 174, the whole record back with only the one picture zeroed) + the activity's per-tab clear-visible helpers (one rule each for the pixels provider, the NEXT page count and the row dispatch, so rendered and tapped rows never disagree) + the clear helpers (the pick's one-tap shape: the refusal on the picker's status line, the in-flight guard, the cached picture id zeroed in place, "PICTURE CLEARED", then the profile re-ask). No trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 156 (11 checks, harness 2235 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] A friends-rights line on the friends list itself, step 103 (landed Dec 8, 2026 — docs/M6-FRIEND-RIGHTS-LINE.md): the step-88 named later chunk — each row reads the name with "(online)" / "(offline)" and the rights we grant that friend as words through the step-88 `friendRightsWords` ("NONE" when the set grants nothing, an unnamed bit drawing no word), the row following the ChangeUserRights echo the same way the editor does, the pending-removal mark still reading after the rights. `FriendRow` carries `rightsGiven` from the entry through `listedFriends`; the list render needs no layout or hit-test change, and the activity needed no change — its rows already come from `listedFriends`. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 157 (5 checks, harness 2240 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Offer friendship by typing a name from VR, step 104 (landed Dec 8, 2026 — docs/M6-FRIEND-ADD-BY-NAME.md): the step-80 named later chunk — the friends list's ADD button in its title row opens the VR keyboard for the name (FRIEND_ADD_NAME, label "NAME", zero rect, 63-char cap), DONE returns with the draft standing, and the second ADD tap resolves it — from the display-name cache at once when exactly one id carries the name, else over a people-directory search (DirFindQuery, Low 31, flags PEOPLE = 1, 15 s timeout, "NO ANSWER" past it, a late reply dropped by query id) — and offers with the flat viewer's default message through the step-80 dialog-38 send; already a friend refuses "ALREADY FRIENDS", ourselves "CANNOT ADD YOURSELF", a send with nowhere to go "NOT CONNECTED" and stays armed, and closing the list clears the flow. The trunk's directory numbers were phantoms (a DirPeopleQuery at Low 36 stole DirPeopleReply's number and shifted the run +1, proven three ways in the step doc), so Wire.kt + Messages.kt are corrected to the true run (FindQuery 31, PlacesQuery 33, PlacesReply 35, PeopleReply 36, EventsReply 37, GroupsReply 38, ClassifiedQuery 39, ClassifiedReply 41, AvatarClassifiedReply 42, ClassifiedInfo 43/44/45, ClassifiedDelete 46) with the phantom dirPeopleQuery / dirEventsQuery / dirGroupsQuery builders deleted. Host-verified by ProbeHarness section 158 (19 checks, harness 2259 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] The friend request / offer flows naming the rights they ask for, step 105 (landed Dec 8, 2026 — docs/M6-FRIEND-OFFER-RIGHTS.md): the steps-80/88 named later chunk — a dialog-38 offer carries no rights on the wire, so the naming is the UI surfacing the grid's creation rule (a fresh friendship starts with SEE ONLINE granted both ways, read off the base's `ViewerSession.onInstantMessage` dialog-39 arm before any code was written): the pure-Kotlin `FRESH_FRIENDSHIP_RIGHTS` (SEE ONLINE, bit 1) + `freshFriendshipRightsWords` + `friendOfferRightsLine` ("RIGHTS: SEE ONLINE") + `friendRequestSentLine` ("REQUEST SENT - SEE ONLINE ON ACCEPT") + `friendRequestArmedLine` ("REQUEST: <message> - SEE ONLINE ON ACCEPT") — the inbound offer detail gains the RIGHTS line as its fourth detail row (no layout change), the profile arm's keyboard DONE status names the message and the right before the second tap sends the offer, and both send confirmations (profile arm + by-name flow) read the sent line; the hyphen is the panel font's "-" (the font has no em-dash). No wire change, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 159 (12 checks, harness 2271 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] A manual L$ balance refresh from VR, step 106 (landed Dec 8, 2026 — docs/M6-BALANCE-REFRESH.md): the step-48 owed item — the chat view's BALANCE button in the right-hand gap between DONE and TELEPORT (0.6172..0.7188 × 0.7656..0.8516, label at line type, dimmed while a refresh is out) sending the same MoneyBalanceRequest the connect sends once per connect (the base's `refreshBalance()`), narrating "ASKING BALANCE..." on the chat view's status line until a successful reply lands — the balance is fresh then — or 30 s pass ("NO ANSWER", the record timeout's discipline); a failed reply answers nothing, one refresh at a time, and closing the panel does not cancel the grid's request. The pure-Kotlin `BALANCE_STATUS_ASKING` / `BALANCE_STATUS_NO_ANSWER` / `BALANCE_REFRESH_TIMEOUT_MS` + `balanceRefreshStatusAfterLanding` / `balanceRefreshStatusAfterTimeout` + the activity's `balanceRequestedAtMs` clock, `refreshBalanceFromChat()`, `onBalanceRefreshTick()` on the frame loop, and the `onMoneyBalance` listener clearing the narration on a successful reply. No wire change, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 160 (15 checks, harness 2286 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] A memo on the resident payment from VR, step 107 (landed Dec 8, 2026 — docs/M6-PAY-MEMO.md): the step-106 doc's owed item — the base's `payResident` takes a description and the trunk's `moneyTransferRequest` writes it, but the pay flow sent ""; DONE on the amount now chains to the memo keyboard (PAY_MEMO, label "MEMO", zero rect — DONE on an empty memo sends none), and the second PAY tap sends amount + memo through the same Low 311 TRANS_GIFT 5001 wire with the description filled in; the apply line names the memo ("PAY L$ 50 TO Pyn - Thanks!", a blank memo reading exactly as before), the amount is re-validated on DONE on the memo, and the memo draft clears with the amount draft on send, on arming, on profile close, on inspector close, and on a fresh login. No wire change, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 161 (11 checks, harness 2297 total). Still owed: first run on a Quest. Next: unlisted — the group gift's memo landed as step 108, the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] A memo on the group payment from VR, step 108 (landed Dec 8, 2026 — docs/M6-PAY-GROUP-MEMO.md): the step-107 doc's named later chunk — the membership detail's pay arm types a memo after the amount (DONE on a valid group amount chains to the new GROUP_PAY_MEMO keyboard field, label "MEMO", zero rect; DONE on an empty memo sends none, and DONE there returns with the payment to apply — the amount re-validated there — while a refused amount still returns at once), and the second PAY tap sends amount + memo through the same Low 311 TRANS_GIFT 5001 wire with the DEST_GROUP flag, the description filled in instead of empty; the memo model is shared (`payMemoToSend` + the memoed `payApplyLine` are the resident step's, unchanged — no new model function), the DONE tail's chain target is now the arm's memo field, and the memo draft clears with the amount draft on send, on arming, on BACK from the detail, on closing the membership view, on a region change, and on a fresh login. No wire change, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 162 (6 checks, harness 2303 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Pay an object from the inspector, step 109 (landed Dec 8, 2026 — docs/M6-OBJECT-PAY.md): the pay-price wire verified against the official viewer's `llfloaterpay.cpp` before it was ridden (RequestPayPrice Low 161, one ObjectData, ObjectID, 16 body bytes; PayPriceReply Low 162, ObjectData ObjectID + DefaultPayPrice S32 + variable ButtonData PayButton S32; the default-price semantics — -1 hides, -2 shows unprefilled, positive prefills — read the trunk's `ObjectPayPrice` way) + the new pure-Kotlin `VrObjectPay` (`PendingObjectPayment`, `ObjectPayNotice`, `classifyObjectPayNotice`, `payObjectVisible`, `validateObjectPay`, `objectPayRefusal`, `objectPayAmountToSend`, `objectPayApplyLine`, `objectPayPriceOf`) + the new `VrObjectPayPanel` (PAY title, TO line, up to 4 preset quarters, CUSTOM row, SEND band, BACK) + the region connect's `requestObjectPayPrice` / `payObject` (a reliable MoneyTransferRequest, TRANS_PAY_OBJECT 5008, flags 0, description the object name — base + official viewer agree; the newer Android trunk's empty description is a deviation) + the inspector band thirding into REFRESH / BUY / PAY while both show, halves while PAY shows alone + the activity's `payFromInspectObject` two-tap arm (preset select/deselect-toggle, CUSTOM keyboard on PAY_OBJECT_AMOUNT, the draft prefilled with the suggested amount, DONE validates → apply line or refusal, no memo chain — the description is the fixed object name) + the onMoneyBalance object-pay classification (type 5008 + source ourselves + dest the pending object + amount; viewer-derived like the buy's, no base source carries an object-pay confirmation) + the refresh re-asking the pay price alongside the properties. The -2 preset discrepancy is noted honestly (the viewer hides a ≤ 0 slot, the trunk resolves -2 to 1/5/10/20; the grid's bytes for an unset price are unverified). No trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 163 (29 checks, harness 2332 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] The everyone + next-owner permission lines on the object inspector, step 82 (landed Dec 7, 2026 — docs/M6-OBJECT-INSPECT-PERMS.md): the pure-Kotlin `inspectEveryoneLine` / `inspectNextOwnerLine` (the everyone / next-owner mask's words through the same `permWords` the PERMS line rides, the wiki's PERM_ALL order, "NONE" on an empty mask) + the two rows on the inspector panel (`everyoneRow` at y 0.6172, `nextOwnerRow` at y 0.6797, in the free band between SALE and BACK at the log's 32 px pitch — the view now reads NAME / DESCRIPTION / OWNER / GROUP / PERMS / SALE / EVERYONE / NEXT OWNER, BACK still the only hit). No new wire, no new model field, no trunk change — the step-81 record already carried both masks, so no SEAM entry is owed. Host-verified by ProbeHarness section 136 (4 checks, harness 2058 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered (no free band left), the sale-type word landed as step 83 and the inspector refresh as step 84; the next genuinely workable M6 piece is the next run's call.
- [x] An object paying us, named, step 110 (landed Dec 8, 2026 — docs/M6-OBJECT-PAYS-US.md): a MoneyBalanceReply of type OBJECT_PAYS (5009 — the base's `MoneyTransactionType.OBJECT_PAYS`) carries an object id as its source, and the old Received branch resolved every source through the display-name cache, so a tip jar paying the wearer back read "L$ 50 FROM Resident" + the pure-Kotlin `TRANSACTION_TYPE_OBJECT_PAYS` + `PayNotice.Received` gaining `isObject`, set exactly when the reply's type is 5009 + `payNoticeLine`'s object resolver defaulting to `objectPaySourceName` ("Object <first 8 hex>", the mute list's fallback) + the activity's `payLine()` naming the object from the live inspect cache and the onMoneyBalance Received branch asking the grid for the object's properties when no cached name stands (the inspector's own request; the reply merges into the same cache, so the line renames itself once it lands; the step-91 clock is not set — background name resolution, not a watched view). No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 164 (8 checks, harness 2340 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] A group dividend, named, step 111 (landed Dec 8, 2026 — docs/M6-GROUP-DIVIDEND.md): a MoneyBalanceReply of type GROUP_DIVIDEND (6004 — the base's `MoneyTransactionType.GROUP_DIVIDEND`) carries a group id as its source, and the old Received branch resolved every source through the display-name cache, so a dividend from the wearer's group read "L$ 50 FROM Resident" + the pure-Kotlin `TRANSACTION_TYPE_GROUP_DIVIDEND` + `PayNotice.Received` gaining `isGroupDividend`, set exactly when the reply's type is 6004 + `payNoticeLine`'s group resolver defaulting to `groupDividendSourceName` ("Group <first 8 hex>", the object fallback's discipline) + the activity's `groupDividendName` (the live membership first, the group-profile cache second) and the onMoneyBalance Received branch asking the dataserver for the group's profile when neither names it (the step-52 request, deduped one per group per login; the reply merges into the same cache, so the line renames itself once it lands; the step-91 clock is not set — background name resolution, not a watched view) + the membership detail naming a dividend through the same chain. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 165 (8 checks, harness 2348 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Offer a teleport from a radar row, step 112 (landed Dec 8, 2026 — docs/M6-RADAR-OFFER.md): the step-47 doc's named later chunk — each radar list row carries an OFFER button on its right end, latching the shared lure arm for that resident (the profile arm's two-tap shape: first tap opens the VR keyboard for the message, second tap sends the StartLure with the draft) + the pure-Kotlin RadarOfferAction / radarOfferAction (latch unless the arm stands for this resident from this view) + the lure arm generalized with a target, a target name and a source flag, so a message typed for one resident never rides to another + the DONE status naming the resident and the message from the radar, the message alone from the profile + the armed row's OFFER button lit, the profile arm never lighting a radar row + the arm now disarming wherever its view closes (radar BACK / X, a row tap opening a thread, the chat toggle, Exit VR — the last also closing the pre-existing hole where a profile-latched arm survived Exit VR) + the name text capped to the name area so it never paints under the button. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 166 (5 checks, harness 2353 total). Still owed: first run on a Quest. Next: unlisted — the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] The profile view goes with the panel on Exit VR, step 113 (landed Dec 8, 2026 — docs/M6-PROFILE-EXIT-VR.md): the step-112 note's named gap — the Exit-VR teardown reset the views and the drafts but never the arms, so a latched PAY / ADD FRIEND / EDIT ABOUT / EDIT URL / EDIT 1ST LIFE draft could fire by surprise on re-entry, the profile redrawing whenever profileOpen stands with no imOpen gate — + the teardown now mirroring the profile-close block: the view closes (profileOpen, peer, status, the step-91 clock, the first-life tab) and its whole arm family clears with it (pay, lure, friend-request, own-about, own-URL, own-first-life) plus the two picture pickers (steps 100 + 101); the close-site audit showed the own-about / own-URL / own-first-life arms ride the same hole the note named only for pay + friend-request; a payment already sent is untouched, its confirmation still landing on the flat status line + the arm docs + the profileOpen doc carrying the Exit VR note. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 167 (2 checks, harness 2355 total). Still owed: first run on a Quest. Next: unlisted — the other sub-views' flags still survive Exit VR (dialog, question, inspector, offer, friend, invites, notices, members, roles, membership, friends list, mute list, pickers, inventory, lure) with the group-pay, friend-add, buy and object-pay arms on their own views; the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] The chat-panel views go with the panel on Exit VR, step 114 (landed Dec 8, 2026 — docs/M6-CHAT-PANEL-EXIT-VR.md): the step-113 note's named gap — the Exit-VR teardown duplicated only part of closeChatPanel's list, so the dialog, question, inspector, offer, friend, friends-list, group-invite, inventory, lure and picker views survived Exit VR — + the teardown now calling closeChatPanel instead of duplicating it, so every view on the panel closes on Exit VR and a view added to closeChatPanel closes with it, so the two sites can never drift again; the drafts and statuses closeChatPanel keeps across a panel close die here too (the dialog draft + cursor, the dialog / question / offer / friend statuses with their error flags), the queues standing and a sent answer / payment / purchase / object payment untouched. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 168 (2 checks, harness 2357 total). Still owed: first run on a Quest. Next: unlisted — the views neither the teardown nor closeChatPanel closes still survive Exit VR (object-pay, group-notice, notice composer + attachment picker, group-members, group-roles with powers view / powers editor / role create, membership, mute list) with the group-pay and object-pay arms on their own views; the group mask stays unrendered, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] The rest of the panel views go with the panel on Exit VR, step 115 (landed Dec 8, 2026 — docs/M6-REST-EXIT-VR.md): the step-114 note's named gap — the object-pay view, the mute list, the membership list with its leave arm, the notices view with its composer and attachment picker, the members view with its role-assign picker, and the roles view with its powers view, powers editor, role create and its delete / rename / description / title arms each gain their own close block in closeChatPanel, in this step's shape, view by view, and the teardown clears the statuses closeChatPanel keeps across a panel close (membership / notices / members / roles / mute-list, each naming a send that already landed or failed) plus the group-pay arm and the role-create draft, while the notice composer's drafts stand across Exit VR by the step-61 doc's explicit rule and a payment already sent stays untouched. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 169 (3 checks, harness 2360 total). Still owed: first run on a Quest. Next: unlisted — the group mask is step 116, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] The group permission line on the object inspector, step 116 (landed Dec 8, 2026 — docs/M6-OBJECT-INSPECT-GROUP-PERMS.md): the pure-Kotlin `inspectGroupLine` (the group mask's words through the same `permWords` the PERMS line rides — the wiki's PERM_ALL order — reading "GROUP PERMS: NONE" when it grants nothing) + the GROUP PERMS row on the inspector panel (`groupPermsRow` at y 0.6484375, 332 px) — and the layout decision the step-82 doc owed: the field rows re-pitch from the log's 32 px pitch to the renderer's 28 px line pitch (0.0546875), every field row moving while BACK / REFRESH / BUY / PAY / the status line stand exactly where they were, the text 14 px tall in a 28 px pitch, the row fractions exact dyadic values so the pitch chain is exact. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 170 (3 checks, harness 2363 total). Still owed: first run on a Quest. Next: unlisted — the group mask is rendered now, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Group directory search from VR, step 117 (landed Dec 8, 2026 — docs/M6-GROUP-SEARCH.md): the step-104 doc's named later chunk — the pure-Kotlin VrGroupSearch (35-char cap per the SL wiki maximum group name, 15 s timeout, DirFindFlags.GROUPS = 16, the two-tap GroupSearchJoin arm, the row text with the grid's member count and the (MEMBER) / (JOIN?) / (JOINING) marks, nine rows a page) + the VrGroupSearchPanel search view over the membership list (title with the page, SEARCHING... / NO GROUPS FOUND, member and joining rows dim) + the membership list's SEARCH button top-right in the title row (the friends-list ADD geometry mirrored) + the trunk port of JoinGroupRequest (Low 343) + JoinGroupReply (Low 344) into Wire.kt / Messages.kt (the vendored trunk carried neither id; the base's ViewerSession.joinGroup sends exactly this, and the grid answers a successful join with a system line only, so the membership gains the group on the next list) + RegionConnect.searchGroupsByName (the people search's builder, only the flags differ) + RegionConnect.joinGroup + the GROUP_SEARCH_NAME keyboard field + the activity's search flow (SEARCH arm + keyboard + second-tap send, row-tap join arm, onGroupSearchTick applying the reply by query id, onGroupJoined naming the outcome). Host-verified by ProbeHarness section 171 (26 checks, harness 2389 total). Still owed: first run on a Quest. Next: step 118 lands the events leg (docs/M6-EVENT-SEARCH.md); places directory search stays owed, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
- [x] Events directory search from VR, step 118 (landed Dec 8, 2026 — docs/M6-EVENT-SEARCH.md): the step-104 doc's named later chunk, second of the three — the pure-Kotlin VrEventSearch (64-char shell cap, 15 s timeout, DirFindFlags DATE_EVENTS = 32 plus all maturities, the packed "u|0|<text>" the base's searchEvents sends, the maturity word PG/MATURE/ADULT, the row text with the grid's date string, the detail lines NAME/DATE/HOST/MATURITY, nine rows a page) + the VrEventSearchPanel search view over the teleport view (title with the page, SEARCHING... / NO EVENTS FOUND, the detail on a row tap with BACK alone in the footer) + the teleport view's EVENTS button top-right in the title row (the membership SEARCH geometry mirrored) + RegionConnect.searchEventsByName (the people/group search's builder, only the flags and the packed text differ) + the EVENT_SEARCH_NAME keyboard field + the activity's search flow (EVENTS arm + keyboard + second-tap send, row-tap detail with the host resolving through the display-name cache, onEventSearchTick applying the reply by query id). No new wire: the dirFindQuery builder and the DirEventsReply decode were already vendored, so no SEAM entry is owed. Corrects the step-117 doc's claim: places ride DirPlacesQuery (Low 33), not DirFindQuery, and EVENTS = 8 is the pre-1.21 form. Host-verified by ProbeHarness section 172 (22 checks, harness 2411 total). Still owed: first run on a Quest. Next: unlisted — places directory search stays owed, and a manual refresh while our own profile is open stays a later chunk's layout decision; the next genuinely workable M6 piece is the next run's call.
2028:- [x] Places directory search from VR, step 119 (landed Dec 8, 2026 — docs/M6-PLACE-SEARCH.md): the step-104 doc's named later chunk, last of the three — the pure-Kotlin VrPlaceSearch (64-char shell cap, 15 s timeout, DirFindFlags DWELL_SORT = 1024 plus all maturities = 117441536, category ANY = -1, empty SimName, the row text with the grid's dwell, the detail lines NAME/FOR SALE/AUCTION/DWELL, nine rows a page) + the VrPlaceSearchPanel search view over the teleport view (title with the page, SEARCHING... / NO PLACES FOUND, the detail on a row tap with BACK alone in the footer) + the teleport view's PLACES button top-left in the title row (the EVENTS geometry mirrored) + RegionConnect.searchPlacesByName (a reliable DirPlacesQuery, Low 33, the base's searchPlaces shape) + the PLACE_SEARCH_NAME keyboard field + the activity's search flow (PLACES arm + keyboard + second-tap send, row-tap detail, onPlaceSearchTick applying the reply by query id). No new wire: the dirPlacesQuery builder and the DirPlacesReply decode were already vendored, so no SEAM entry is owed. The directory-search trio the step-104 doc owed is done (people step 104, groups step 117, events step 118, places step 119). Host-verified by ProbeHarness section 173 (22 checks, harness 2433 total). Still owed: first run on a Quest. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Teleport to a place from its search row, step 120 (landed Dec 8, 2026 — docs/M6-PLACE-TELEPORT.md): the step-119 doc's named later chunk — the pure-Kotlin VrPlaceTeleport (PLACE_TELEPORT_TIMEOUT_MS 15 s, placeTeleportTimedOut, placeTeleportTarget — the region handle + local position off the reply's globals, the base's handle rule) + the TELEPORT button on the place detail (the teleport view's HISTORY geometry, full width in the free band at y 340..384, dimmed while the ask is out) + the trunk port of ParcelInfoRequest (Low 54) + ParcelInfoReply (Low 55) into Wire.kt / Messages.kt (the vendored trunk carried neither id; the template + wiki + linkpoint-agy prove 54/55 — SEAM entry owed) + RegionConnect.requestParcelInfo + onParcelInfo + the activity's teleportFromPlace / onPlaceTeleportTick + setTeleportStatus routing to the place view while it is open. Host-verified by ProbeHarness section 174 (13 checks, harness 2446 total). Still owed: first run on a Quest. Next: unlisted — the place teleport closes the step-119 doc's named later chunk; the next genuinely workable M6 piece is the next run's call.
- [x] Teleport to an event from its search row, step 121 (landed Dec 8, 2026 — docs/M6-EVENT-TELEPORT.md): the step-118 doc's named later chunk — the pure-Kotlin VrEventTeleport (EVENT_TELEPORT_TIMEOUT_MS 15 s, eventTeleportTimedOut, eventTeleportTarget — the region handle + local position off the reply's LLVector3d globals, the base's handle rule) + the TELEPORT button on the event detail (the teleport view's HISTORY geometry, full width in the free band at y 340..384, dimmed while the ask is out) + the trunk port of EventInfoRequest (Low 179) + EventInfoReply (Low 180) into Wire.kt / Messages.kt (the vendored trunk carried neither id; the template + wiki + linkpoint-agy + Lumiya prove 179/180 — SEAM entry owed) + RegionConnect.requestEventInfo + onEventInfo + the activity's teleportFromEvent / onEventTeleportTick + setTeleportStatus routing to the event view while it is open. Host-verified by ProbeHarness section 175 (13 checks, harness 2459 total). Still owed: first run on a Quest. Next: unlisted — the event teleport closes the step-118 doc's named later chunk; the directory-search trio's teleport legs are now both done (places step 120, events step 121); the next genuinely workable M6 piece is the next run's call.
- [x] A manual refresh while our own profile is open, step 122 (landed Dec 8, 2026 — docs/M6-OWN-PROFILE-REFRESH.md): the step-94 doc's named later chunk, the layout decision it owed — the pure-Kotlin `profileOwnRefreshVisible` (a record on show and our own profile) + the edit band thirding on our own profile tab once a record stands (EDIT ABOUT / EDIT URL / REFRESH, 292 / 292 / 293 px at the default panel size, the composer's gap 24 on the left and 25 on the right by the fractions' rounding) and halving on the first-life tab (EDIT 1ST LIFE / REFRESH) + the halves guarded in `hitAt` while the thirds show, so a tap in a gap between two thirds hits nothing instead of falling through to the half underneath it + the activity's step-94 REFRESH dispatch riding the same `refreshProfile` for our own REFRESH too, with the in-flight guard. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 176 (11 checks, harness 2470 total). Still owed: first run on a Quest. Next: unlisted — the own-profile refresh closes the step-94 doc's named later chunk; the next genuinely workable M6 piece is the next run's call.
- [x] Request a teleport from a radar row, step 123 (landed Dec 8, 2026 — docs/M6-TELEPORT-REQUEST.md): the step-112 doc's named gap — every radar list row carrying a REQUEST button at its right end beside OFFER (130 px, the OFFER shrunk to 100 px) + the pure-Kotlin VrTeleportRequestLog (keyed by sender, cap 20, a re-request refreshes) + TeleportRequestSend (a reliable ImprovedInstantMessage, dialog 26, the null UUID as its session id, 145 bytes on the fixture) + RegionConnect.requestTeleport + onTeleportRequest + the teleport view's REQUESTS band (LURES the left half, REQUESTS the right half) + the VrTeleportRequestPanel request view (YES rides offerTeleport "Join me", NO sends nothing) + the radar-only request arm with the REQUEST_MESSAGE keyboard field (blank draft sends blank, 254 cap) — the wire pinned from the official viewer's teleport_request_callback + the SL wiki + linkpoint-base's ImDialog.REQUEST_LURE (the flat viewer's staged RadarTeleportDialog patch was not available locally) + the vendored ImDialog gaining REQUEST_LURE = 26 (SEAM entry owed). Host-verified by ProbeHarness section 177 (28 checks, harness 2498 total). Still owed: first run on a Quest. Next: unlisted — the teleport request closes the step-112 doc's named gap; the next genuinely workable M6 piece is the next run's call.
- [x] Follow a resident from VR, step 124 (landed Dec 8, 2026 — docs/M6-FOLLOW.md): the step-112 doc's named gap — the flat dialog's Follow action as an autopilot state, not a lure — the pure-Kotlin VrFollow model (FOLLOW_ARRIVE_M 2 m, FOLLOW_STALE_MS 10 s, walk-only AT_POS, the bearing-to-yaw-offset steering, the tick's arrive / resume / lost / wait / stick-cancel rules) + the IM thread view's FOLLOW button at the hidden INVENTORY rect (STOP lit while following) + the frame loop's onFollowTick + the locomotion source merging the follow's flags + yaw offset into the posed AgentUpdate + the scene's yaw-offset provider carrying the same offset so the local body turns with the grid body + the flat status line's follow part + the fresh-login / Exit-VR / region-change / teleport-arrival cancels — no new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 178 (18 checks, harness 2516 total). Still owed: first run on a Quest. Next: unlisted — the follow closes the step-112 doc's named gap; the next genuinely workable M6 piece is the next run's call.
- [x] Follow FAST_AT run tuning, step 125 (landed Dec 8, 2026 — docs/M6-FOLLOW-RUN.md): the step-124 doc's named later chunk — the pure-Kotlin FOLLOW_RUN_M 10 m + FOLLOW_RUN_CONTROL_FLAGS (AT_POS or FAST_AT) + followControlFor's running flag + followTick running past ten metres (exactly 10 m walks, just past runs) and walking inside it + FollowTick.running + the flat line's " (running)" suffix with waiting winning over running + the activity's followRunning carried from the tick into the line and cleared on every follow reset (the locomotion source already ORs the follow's flags into the posed AgentUpdate, so FAST_AT rides the same path AT_POS did) — no new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 179 (6 checks, harness 2522 total). Still owed: first run on a Quest. Next: unlisted — the follow's run tuning closes the step-124 doc's named later chunk; the next genuinely workable M6 piece is the next run's call.
- [x] The DirEventsReply StatusData from VR, step 126 (landed Dec 8, 2026 — docs/M6-EVENT-STATUS.md): the step-118 doc's named later chunk — the vendored decode now reads the reply's StatusData block the base's way (block 0's value, 0 when the reply carries none) + `Incoming.DirEventsReply` carrying the status + the pure-Kotlin `EventSearchStatus` bits (the base's `DirSearchStatus`, events meanings) + `eventSearchStatusWords` / `eventSearchStatusLine` / `eventSearchStatusIsError` (a refusal named on the view's status line in red; FOUND_NONE alone falls back to "NO EVENTS FOUND" in the plain colour; unknown bits collapse to "STATUS <bits>") + the listener passing the status through `EventSearchReply` into `onEventSearchTick` — the trunk port of the StatusData read into `Messages.kt` (SEAM entry owed, new blob `241592d1…`); `Wire.kt` untouched, no new wire. Host-verified by ProbeHarness section 180 (10 checks, harness 2532 total). Still owed: first run on a Quest. Next: unlisted — the events search now hears the grid's refusals as well as its hits; the places StatusData (the step-119 doc's later chunk) is the next genuinely workable piece.
- [x] The DirPlacesReply StatusData from VR, step 127 (landed Dec 8, 2026 — docs/M6-PLACE-STATUS.md): the step-119 doc's named later chunk — the vendored decode now reads the reply's StatusData block the base's way (block 0's value, 0 when the reply carries none) + `Incoming.DirPlacesReply` carrying the status + the pure-Kotlin `PlaceSearchStatus` bits (the base's `DirSearchStatus`, places meanings — PLACES_ESTATE_EMPTY 16, sharing the bit with the events-only EVENTS_NO_DATE_OFFSET) + `placeSearchStatusWords` / `placeSearchStatusLine` / `placeSearchStatusIsError` (a refusal named on the view's status line in red; FOUND_NONE alone falls back to "NO PLACES FOUND" in the plain colour; unknown bits collapse to "STATUS <bits>") + the listener passing the status through `PlaceSearchReply` into `onPlaceSearchTick` — the trunk port of the StatusData read into `Messages.kt` (SEAM entry owed, new blob `555faf39…`); `Wire.kt` untouched, no new wire. Host-verified by ProbeHarness section 181 (10 checks, harness 2542 total). Still owed: first run on a Quest. Next: unlisted — the places search now hears the grid's refusals as well as its hits; the next genuinely workable M6 piece is the next run's call.
- [x] Browse-all with an empty event query from VR, step 128 (landed Dec 8, 2026 — docs/M6-EVENT-BROWSE.md): the step-118 / step-126 doc's named later chunk — the second EVENTS tap with a blank draft sends the deliberate empty-query browse (packed "u|0|", a reliable DirFindQuery, Low 31, flags DATE_EVENTS = 32 plus all maturities, 62 body bytes) instead of refusing "TYPE A NAME" + the pure-Kotlin `isEventSearchBrowse` + `EVENT_SEARCH_STATUS_BROWSING` ("BROWSING...") + the `browse` flag on `EventSearchSearch` + the view titling itself "BROWSE EVENTS" and reading "BROWSING..." while the browse is out + the first-tap hint ("TYPE A NAME OR TAP EVENTS TO BROWSE") and DONE naming the browse ("BROWSE ALL EVENTS") before the send + `RegionConnect.searchEventsByName` no longer refusing a blank text (a grid that requires one answers EVENTS_NO_QUERY, surfaced as "NO QUERY" by step 126) — no new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 182 (8 checks, harness 2550 total). Still owed: first run on a Quest. Next: unlisted — the events search now browses as well as searches; the next genuinely workable M6 piece is browse-all with an empty places query.
- [x] Browse-all with an empty places query from VR, step 129 (landed Dec 8, 2026 — docs/M6-PLACE-BROWSE.md): the step-119 / step-127 doc's named later chunk — the second PLACES tap with a blank draft sends the deliberate empty-query browse (a reliable DirPlacesQuery, Low 33, flags DWELL_SORT = 1024 plus all maturities, 61 body bytes) instead of refusing "TYPE A NAME" + the pure-Kotlin `isPlaceSearchBrowse` + `PLACE_SEARCH_STATUS_BROWSING` ("BROWSING...") + the `browse` flag on `PlaceSearchSearch` + the view titling itself "BROWSE PLACES" and reading "BROWSING..." while the browse is out + the first-tap hint ("TYPE A NAME OR TAP PLACES TO BROWSE") and DONE naming the browse ("BROWSE ALL PLACES") before the send + `RegionConnect.searchPlacesByName` no longer refusing a blank text (a grid that requires one answers with a status the shell already surfaces — SHORT_STRING, "QUERY TOO SHORT", step 127) — no new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 183 (7 checks, harness 2557 total). Still owed: first run on a Quest. Next: unlisted — the places search now browses as well as searches; the directory searches now all browse as well as search, and the next genuinely workable M6 piece is the next run's call.
- [x] Carry blank-named places from VR, step 130 (landed Dec 8, 2026 — docs/M6-PLACE-BLANK-NAMES.md): the step-119 / step-127 doc's named later chunk — the vendored `DirPlacesReply` decode now carries every hit the base's way (linkpoint-base reads `List(n) { PlaceHit(...) }` with no skip; the android trunk's decode skipped null-id / blank-name hits — SEAM entry owed, new blob `cfe75ff7…`) + the pure-Kotlin `placeSearchDisplayName` (blank → "UNNAMED", a label never an invented name) applied where the rows and the detail are built + the pure-Kotlin `placeTeleportRefusal` (the zero UUID → "NO PLACE ID", anything else → null) + the detail's TELEPORT drawing dimmed for a null-id place (`teleportAvailable` on `PlaceSearchPanelState`) and the activity's `teleportFromPlace` refusing it on the status line instead of sending a ParcelInfoRequest for the zero UUID. Host-verified by ProbeHarness section 184 (7 checks, harness 2564 total); section 173's decode check now pins the carry. Still owed: first run on a Quest; carrying blank-named events / groups / people (each decode's own skip, each a later chunk). Next: unlisted — the places search now carries the grid's whole answer, named or not, and the next genuinely workable M6 piece is the next run's call.
- [x] Carry blank-named events from VR, step 131 (landed Dec 8, 2026 — docs/M6-EVENT-BLANK-NAMES.md): the step-130 doc's named later chunk — the vendored `DirEventsReply` decode now carries every hit the base's way (linkpoint-base reads `List(n) { EventHit(...) }` with no skip; the android trunk's decode skipped blank-name hits — SEAM entry owed, new blob `1960b6dc…`) + the pure-Kotlin `eventSearchDisplayName` (blank → "UNNAMED", a label never an invented name) applied where the rows and the detail are built + no teleport refusal owed — the event's identity is its event id, which the carry keeps, so a blank-named event still asks the dataserver for its own info (EventInfoRequest, Low 179) and teleports exactly like a named one, and two blank-named events never collide on the detail key the way two null-id places share the zero UUID. Host-verified by ProbeHarness section 185 (7 checks, harness 2571 total); section 172's decode check now pins the carry. Still owed: first run on a Quest; carrying blank-named groups / people (each decode's own skip, each a later chunk). Next: unlisted — the events search now carries the grid's whole answer, named or not, and the next genuinely workable M6 piece is the next run's call.
- [x] Carry blank-named groups from VR, step 132 (landed Dec 8, 2026 — docs/M6-GROUP-BLANK-NAMES.md): the step-131 doc's named later chunk — the vendored `DirGroupsReply` decode now carries every hit in the grid's order (no linkpoint-base decode to compare against — base carries no group directory search at all — so the authority is the template's field order, GroupID / Name / Members / SearchOrder, plus the steps 130/131 carry rule; the android trunk's decode skipped null-id / blank-name hits — SEAM entry owed, new blob `b484473c…`) + the pure-Kotlin `groupSearchDisplayName` (blank → "UNNAMED", a label never an invented name) applied where the rows are built and into the join status + the pure-Kotlin `groupJoinRefusal` (the zero UUID → "NO GROUP ID", the place's refusal idiom) with the activity's confirm tap naming it and sending nothing. Host-verified by ProbeHarness section 186 (7 checks, harness 2578 total); section 171's decode check now pins the carry. Still owed: first run on a Quest; carrying null-id people (the last of the four directory decodes). Next: unlisted — the groups search now carries the grid's whole answer, named or not, and the next genuinely workable M6 piece is the next run's call.
- [x] Carry null-id people from VR, step 133 (landed Dec 8, 2026 — docs/M6-PEOPLE-NULL-ID.md): the step-132 doc's named later chunk, the last of the four directory decodes — the vendored `DirPeopleReply` decode now carries every hit the base's way (linkpoint-base reads `List(n) { PeopleHit(...) }` with no skip; the android trunk's decode skipped null-id hits — SEAM entry owed, new blob `34501a83…`) + the pure-Kotlin `exactPeopleMatch` now skipping null-id hits (the first hit with a real id wins) + the pure-Kotlin `exactPeopleMatchHasNoId` (true only when every exact-name hit is null-id) + the `FriendAddReply.matchHasNoId` flag carried to the frame tick, which names it "NO PERSON ID" instead of "NO MATCH" + the `friendAddCachedId` zero-UUID guard closing the cache path too, so no resolution path in the shell offers to the zero UUID. Host-verified by ProbeHarness section 187 (7 checks, harness 2585 total); section 158's decode check now pins the carry. Still owed: first run on a Quest. Next: unlisted — the people search now carries the grid's whole answer, named or not, and the next genuinely workable M6 piece is the next run's call.
- [x] A group's title, set from VR, step 134 (landed Dec 8, 2026 — docs/M6-GROUP-TITLE.md): the step-70 doc's named later chunk and the named separate step from docs/M6-GROUP-ACTIVATE.md — the trunk port of `GroupTitlesRequest` (Low 375) + `GroupTitlesReply` (Low 376) + `GroupTitleUpdate` (Low 377) into `Wire.kt` / `Messages.kt` / `Models.kt` (`GroupTitleChoice`; the vendored trunk carried none of the three ids — SEAM entry owed, new blobs `62c83ff8…`, `571df63a…`, `00a2b75a…`) + the pure-Kotlin `VrGroupTitles` store (wholesale per group, sorted by title then role id, `selectedTitleLabel` reading "(NO TITLE)" for a blank shown title and "—" while no list landed, `withSelected` following the send) + the `VrGroupTitlePanel` picker (TITLES FOR <name>, nine rows a page, LOADING... / NO TITLES YET, the shown row marked (TITLE) and dim, a tap on it a no-op) + the membership detail's TITLE button in the free band under the four detail lines (y 160..208, teal, its label naming the title currently shown) + `RegionConnect.requestGroupTitles` + `setGroupTitle` + the `onGroupTitles` listener + the activity's `openGroupTitles` / `requestGroupTitlesFor` / `setGroupTitleFromPicker` with the fresh-login clear, the leave close and the `closeChatPanel` block. Host-verified by ProbeHarness section 188 (21 checks, harness 2606 total). Still owed: first run on a Quest. Next: unlisted — the people directory search view (places, events and groups have views, people only has the by-name add), the next genuinely workable M6 piece, is the next run's call.
- [x] The people directory search view from VR, step 135 (landed Dec 8, 2026 — docs/M6-PEOPLE-SEARCH.md): the step-134 doc's named later chunk — the friends list's SEARCH button top-right in the title row (the membership SEARCH geometry mirrored) + the pure-Kotlin `VrPeopleSearch` (63-char cap, 15 s timeout, DirFindFlags.PEOPLE = 1, the row text with the online state and the (FRIEND) mark, nine rows a page, the zero-UUID profile refusal) + the `VrPeopleSearchPanel` search view over the friends list (title with the page, SEARCHING... / NO PEOPLE FOUND, online rows bright and offline rows dim) + the PEOPLE_SEARCH_NAME keyboard field + the activity's search flow (SEARCH arm + keyboard + second-tap send through the existing `searchPeopleByName`, the shared `onPeopleSearchResults` listener dispatching by query id between the friend-add search and the view, row-tap profile open with the search view staying underneath, `onPeopleSearchTick` applying the reply by query id). No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 189 (15 checks, harness 2621 total). Still owed: first run on a Quest. Next: unlisted — the directory searches now cover all four kinds (people, places, events, groups); the next genuinely workable M6 piece is the next run's call.
- [x] The active group on the flat status line, step 136 (landed Dec 8, 2026 — docs/M6-ACTIVE-GROUP-STATUS.md): the step-56 doc's named later chunk — the pure-Kotlin `activeGroupStatusLine` (" — Group: <name>" while a tag stands, "" otherwise, the membership's name with the GROUP_FALLBACK_NAME "Group chat" for a blank one, by id never by name) + the activity's `activeGroupLine()` riding `loopLine()` right after the group chat line + the toggle posting `renderStatus()` on both successful sends + the wholesale `AgentGroupDataUpdate` rebuild now clearing a stale tag when its group drops from the membership, closing the hole where only the leave-reply path cleared it. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 190 (7 checks, harness 2628 total). Still owed: first run on a Quest; the wearer's own nameplate showing the active group (weak — our own plate is not drawn). Next: unlisted — the active group now reads on the flat status line as well as the membership detail; the next genuinely workable M6 piece is the next run's call.
- [x] The button dialog's message scrolls, step 137 (landed Dec 8, 2026 — docs/M6-DIALOG-MESSAGE-SCROLL.md): the step-29 doc's named later chunk — the pure-Kotlin dialogMessagePageCount / dialogMessagePageLines / dialogMessagePageUp / dialogMessagePageDown / dialogMessageTitle / dialogMessageWrapped / dialogMessagePages (the two-pass wrap: full width first, narrowing by the scroll gutter only while the message runs past the five lines the grid leaves room for) + the UP / DOWN gutter buttons on the dialog panel (72x48 px, the grid cells' height, text labels, the panel's idiom) + the ScriptDialogPanelState messagePage + the activity's dialogMessagePage with the seq-change reset and the clamp + the ScrollUp / ScrollDown hits, the title naming the page while there is more than one. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 191 (8 checks, harness 2636 total). Still owed: first run on a Quest; the wearer's own nameplate showing the active group (weak — our own plate is not drawn); the question view's permission paragraph clipping at seven lines. Next: unlisted — the button dialog's whole 512-byte message now reads through the scroll; the next genuinely workable M6 piece is the next run's call.
- [ ] First run on a Quest.

## Explicitly NOT in this repo

- PC VR (Rift, or Quest-over-Link) — that is `linkpoint-oculus`.
- The flat phone/tablet app — that is `Linkpoint-Android`.
- Face tracking — Quest Pro, evaluated at M5 under the same privacy rules; not a founding requirement.
- Any gaze analytics / attention history — never, per EYE-TRACKING.md rule 5.

## Open questions for Joe (do not decide unilaterally)

1. Eye-tracking toggle default (doc proposes opt-in, default off) and whether local eye bones vs LookAt are separately toggleable — the toggle is built (Dec 5, 2026, docs/M5-CAPTURE-TOGGLE.md) with the proposed default all off and the three toggles split; Joe confirms the default and whether the split stays — see EYE-TRACKING.md.
2. Is a Quest Pro in reach for M3 verification? Which Quest models are the test targets?
3. Does linkpoint-quest join the 30-minute mirror rotation (a seventh surface), get its own loop, or stay manual?
4. Distribution when there's a build: sideload first, SideQuest, or straight at the Meta store review?

## Risks / unknowns

- Gradle was fixed on the dev VM Dec 4, 2026 (the "daemon never
  accepts connections" bug was Java dual-stack sockets; the fix is
  `-Djava.net.preferIPv4Stack=true`, verified end-to-end on the
  Linkpoint-Android build). The first quest Gradle build completed
  Dec 5, 2026 (docs/GRADLE-BUILD.md): BUILD SUCCESSFUL in 15m 58s,
  APK on the dev VM only (gitignored). Until one runs on a Quest,
  builds verify by kotlinc checks here and real builds on a proper
  machine / CI; nothing is claimed built that wasn't.
- Meta's eye-tracking permission and data policies for store distribution are strict and change; M3 includes a policy re-check before any store submission.
- Disk on the dev VM is 62 GB free (Dec 4, 2026), above the 55 GB floor
  — no SDK downloads were needed for this work (everything used was
  already on the VM); keep the floor in mind before any download.
- [x] The question view's permission paragraph never clips, step 138 (landed Dec 8, 2026 — docs/M6-QUESTION-PARAGRAPH-BOUND.md): the step-137 doc's named later chunk, closed as a bound not a scroll — the pure-Kotlin questionPermissionWrapped (the wrap the rasterizer and the harness share) + the worst case pinned: all fifteen LSL bits set is a 244-character paragraph wrapping to four lines at the DEFAULT 1024×512 panel and the same four at 512×256, the bound riding the panel's 2:1 aspect, with a squarer panel breaking it (eight lines at 1:1, so a future geometry change must re-prove the bound first) + the render drawing the fourth line and no fifth. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 192 (3 checks, harness 2639 total). Still owed: first run on a Quest; the wearer's own nameplate showing the active group (weak — our own plate is not drawn). Next: unlisted — the permission paragraph now reads whole at any request the grid can send; the next genuinely workable M6 piece is the next run's call.
- [x] Teleport to a resident from VR, step 139 (landed Dec 8, 2026 — docs/M6-TELEPORT-TO-RESIDENT.md): the flat viewer's RadarTeleportDialog Teleport action, the fourth and last of its four actions (Offer / Request / Follow landed as steps 112 / 123 / 124) — the step-19 TeleportLocationRequest aimed at the resident's feed position in the current region, presence first, coarse second, height included, same-region only (the Firestorm teleport-to-avatar bound: its tp2 command teleports "to any avatar in the same region") + the pure-Kotlin VrTeleportToResident (teleportToResidentRefusal / residentTeleportTarget / the TELEPORTING TO / ARRIVED AT lines) + the IM thread view's TELEPORT button at the chat view's TELEPORT rect (the thread view hides the teleport view button; the radar row and the profile composer row are both full) + the activity's teleportToResidentFromThread with the pending peer pairing the TeleportLocal / TeleportFailed arrival with the send, cleared on every other successful teleport send, on a fresh login and on Exit VR. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 193 (11 checks, harness 2650 total). Still owed: first run on a Quest; the wearer's own nameplate showing the active group (weak — our own plate is not drawn). Next: unlisted — the dialog's four actions are now all in VR; the next genuinely workable M6 piece is the next run's call.
- [x] Open the partner's profile from VR, step 140 (landed Dec 8, 2026 — docs/M6-PROFILE-PARTNER-JUMP.md): a tap on the PARTNER row while the grid named a partner opens that resident's profile in place — the member jump's shape (M6, step 67), the same openProfile the thread's PROFILE button rides — the pure-Kotlin profilePartnerJumpable (a record stands and the partner id is not the zero UUID; the name resolving is not part of the rule) + the ProfilePanelHit.Partner hit (the row minus the picture box, which keeps its own hit) + the partner's name drawing teal while a partner stands, so the row reads as the link it is + the activity's Partner dispatch with the same guard, a tap with no partner being silence, never a request for the zero UUID; BACK returns to the view that opened the first profile, not to the first profile. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 194 (8 checks, harness 2658 total). Still owed: first run on a Quest; the wearer's own nameplate showing the active group (weak — our own plate is not drawn). Next: unlisted — the partner's profile now opens from the profile view; the next genuinely workable M6 piece is the next run's call.
- [x] The objects list from VR, step 141 (landed Dec 8, 2026 — docs/M6-OBJECTS.md): the flat viewer's ObjectsScreen over the live snapshot — the pure-Kotlin VrObjects (objectKindLabel / objectRows / objectsCounts / objectsHeaderLine / objectsPageCount / objectsPageRows / objectsPageUp / objectsPageDown / objectRowText, nearest first, 3D distances, capped at the flat screen's 300) + the VrObjectsPanel list view (nine rows a page, PREV / BACK / NEXT, the counts line in the free band between the rows and the footer, a row with no full id yet dim) + the radar view's OBJECTS button below BACK (the chat view is full and the radar is the "what is around me" view) + the activity's objects branch (the pixels provider + the click dispatch before the radar's, a row tap opening the inspector for that object's full id, "NO OBJECT ID" on the status line when the shell has none) + the close sites (closeChatPanel, closeRadarPanel, the Exit-VR teardown's status clear, the fresh-login reset). No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 195 (14 checks, harness 2672 total). Still owed: first run on a Quest; the wearer's own nameplate showing the active group (weak — our own plate is not drawn). Next: unlisted — the region's objects now list beside its residents; the next genuinely workable M6 piece is the next run's call.
- [x] The wearer's own nameplate showing the active group, step 142 (landed Dec 8, 2026 — docs/M6-OWN-NAMEPLATE.md): the step-56 chunk's other half — the pure-Kotlin OwnNameplate (ownPlateGroupLabel / ownNameplateLines / ownPlateFor, the name over the group label while a tag stands, the selected title when the grid gave one else the group name, a stale tag labelling nothing) + the two-line nameplate rasterizer (the name line plus the group line, the gap + one glyph row taller, one-line plates byte-identical) + the world scene planning the own plate from the driven pose's turned anchor and merging it into the residents' plates + the region connect resolving our own display name once per region when the caps land + the activity's own-name / own-group-label providers. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 196 (13 checks, harness 2685 total). Still owed: first run on a Quest. Next: unlisted — the wearer's tag now reads in-world as well as on the flat line and the membership detail; the next genuinely workable M6 piece is the next run's call.
- [x] The name-filtered Area Search from VR, step 143 (landed Dec 8, 2026 — docs/M6-AREA-SEARCH.md): the named later chunk from docs/M6-OBJECTS.md (the base's AreaSearch.kt, design §14 U-51) — the pure-Kotlin VrAreaSearch (AreaSearchQuery, areaSearchCandidates (roots only, nearest first, 300 cap), areaSearchMissingProperties (cached and in-flight excluded, failed re-asked), areaSearchHits (the base's searchArea rules field-for-field: name / owner / description substring filters, no properties means no match while a filter stands, blank is the browse), areaSearchRowText / areaSearchHeaderLine / areaSearchDoneLine + the 9-row paging) + the VrAreaSearchPanel form (three keyboard fields, SEARCH + BACK) and results (the objects-list shape, tap-to-inspect) + the objects view's SEARCH button in the title row + the activity's runAreaSearch asking properties for the missing candidates over the existing requestObjectProperties and warming owner names + the close sites (closeChatPanel, closeRadarPanel, the fresh-login reset). No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 197 (20 checks, harness 2705 total). Still owed: first run on a Quest. Next: unlisted — the wearer can now find an object by name, owner or description instead of by distance alone; the next genuinely workable M6 piece is the next run's call.
- [x] The Area Search scope: child prims + attachments from VR, step 144 (landed Dec 8, 2026 — docs/M6-AREA-SEARCH-SCOPE.md): the named later chunk from docs/M6-AREA-SEARCH.md (the base's AreaQuery.rootOnly / includeAttachments flags, design §14 U-51) — the pure-Kotlin AreaSearchScope (ROOTS / PRIMS / ALL, cycling on the form's SCOPE button) + AreaSearchQuery carrying the two flags (fromDrafts, withScope, the derived scope) + areaSearchCandidates taking the query (the base's isAreaCandidate field-for-field, the attachment test the base's SceneStore.isAttachment rule read off the snapshot list) + areaSearchHeaderLine / areaSearchDoneLine naming the scope past ROOTS + the activity's areaSearchScope volatile riding the next SEARCH tap's query, resetting with the drafts on every close site. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 198 (13 checks, harness 2718 total). Still owed: first run on a Quest. Next: unlisted — the Area Search now lists what the wearer asks it to list, roots, child prims, or everything the region carries; the next genuinely workable M6 piece is the next run's call.
- [x] A payment we sent elsewhere, surfaced from VR, step 145 (landed Dec 8, 2026 — docs/M6-PAY-SENT.md): the step-48 balance doc's still-owed "surfacing payment notices" closes in two halves — the received half landed as step 49's pay line, this step is the outgoing half — the pure-Kotlin `PayNotice.Sent` (a settled MoneyBalanceReply whose source is ourselves, whose destination is a real id that is not ourselves, and whose amount is positive, with no pending payment behind it — a gift from the flat viewer while in VR, a group-join fee, group dues the grid deducted — reads "PAID L$ 50 TO Pyn" on the flat status line, the confirmation line's own words; the pending match still wins for a payment this shell sent) + `Incoming.MoneyBalance` now carrying the TransactionInfo block's two group flags (the vendored decode read both bools in the base's order and dropped them — docs/SEAM.md; a group destination names the group through the dividend's name chain, a resident destination through the display-name cache) + the activity's Sent branch (the flat line, the open profile / membership detail, and the missing-name lookups). No new wire — the read order is the base's `MoneyTransaction` read field-for-field. Host-verified by ProbeHarness section 199 (5 checks, harness 2724 total). Still owed: first run on a Quest; the Transactions ledger (design §14 U-21) — the zero-source inbound naming landed as step 146. Next: unlisted — the flat status line now names money leaving as well as money arriving, whoever sent it; the next genuinely workable M6 piece is the next run's call.
- [x] The grid paying us, named from VR, step 146 (landed Dec 8, 2026 — docs/M6-PAY-GRID.md): the step-145 doc's named later chunk — the zero-source inbound naming — the pure-Kotlin `PayNotice.Received.isGrid` (a settled MoneyBalanceReply to us from the zero UUID — a stipend, a Linden grant, a dwell bonus — tagged as a grid payment at classification; the type does not decide it, the source id does, and the flag never stands with the object / dividend flags) + `payNoticeLine` reading "L$ 50 FROM THE GRID" (`PAY_GRID_SOURCE_NAME`, checked first, none of the three resolvers called for it) + the activity's Received arm asking for nothing on a grid notice (no profile write, no display-name / object / group lookup — the zero UUID can never answer one). No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 200 (6 checks, harness 2730 total). Still owed: first run on a Quest; the Transactions ledger (design §14 U-21). Next: unlisted — the flat status line now names the grid as well as residents, groups, and objects, whoever the money moves between; the next genuinely workable M6 piece is the next run's call.
- [x] The Transactions ledger from VR, step 147 (landed Dec 8, 2026 — docs/M6-TRANSACTIONS.md): the step-145/146 docs' named next chunk — the flat viewer's Transactions screen (design §14 U-21) over this login's ledger — the pure-Kotlin `TransactionLedgerEntry` / `TransactionLedger` / `TransactionTab` ALL/PAYMENTS/RECEIPTS / `ledgerEntryFor` mirroring the base's `TransactionHistoryStore.record` rule exactly (pure balance updates and a null self id record nothing, a stranger-to-stranger transaction records unsigned from the destination's side) + `transactionKindName` / `ledgerRowText` / `ledgerSummaryLine` / the nine-a-page paging with totals over settled entries only + the `VrTransactionsPanel` ledger view (title with the page, NO TRANSACTIONS YET, settled rows bright and refused rows dim, the summary strip, TAB / PREV / BACK / NEXT) + the chat view's LEDGER button in the left-hand gap between INVENTORY and DONE (0.1015 wide, 103 px at 1024, the label fitting at line type where it would not at value type) + the activity's ledger feed in `onMoneyBalance` (the Other branch asking for a counterpart name only where the pay branches do not already), the pixels provider, the click dispatch, the closeChatPanel close and the fresh-login clear. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 201 (22 checks, harness 2752 total). Still owed: first run on a Quest; the external-ingest path (design §14 U-21); a per-row action, if Joe wants one. Next: unlisted — the ledger now keeps this login's books wherever the money moves, whoever sent it; the next genuinely workable M6 piece is the next run's call.
- [x] The Transactions ledger's external-ingest path from VR, step 148 (landed Dec 8, 2026 — docs/M6-LEDGER-EXTERNAL.md): the step-147 doc's named next chunk — the pure-Kotlin `TransactionLedgerSource` SESSION / EXTERNAL (the base's `TransactionHistorySource`) + `TransactionLedger.withExternal` (the base's `TransactionHistoryStore.addExternal` rule: the source forced EXTERNAL on every merged entry, the merged list newest-first by observation time, stable so a session entry keeps its place on a tie) + the pure-Kotlin `VrLedgerExternal` store (`serializeLedgerEntries` / `parseLedgerEntries`, nine `|`-separated fields a line with the description base64'd, a null settling balance as an empty field, `LEDGER_EXTERNAL_CAP` 200, malformed lines dropped never fatal) + the activity's `LEDGER_PREFS` per-account store with `loadLedgerExternal` merged into the fresh-login reset and `saveLedgerExternal` writing the whole ledger through on every record. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 202 (12 checks, harness 2764 total). Still owed: first run on a Quest; the account-website export as a second ingest source, if a format is ever verified; a per-row action, if Joe wants one. Next: unlisted — the ledger now reaches back past this login for a returning account; the next genuinely workable M6 piece is the next run's call.
- [x] The stale-presence teleport retry from VR, step 149 (landed Dec 8, 2026 — docs/M6-TELEPORT-RETRY.md): the step-20 doc's named next teleport follow-up — the pure-Kotlin `VrTeleportRetry` (`TeleportRetryRequest` Location/Home/Landmark/Lure + `TeleportRetryState` withSent/withRetried/withCleared/withRetryStartSeen/isStaleFailure/arrivalTimeoutMs, `TELEPORT_ARRIVAL_TIMEOUT_MS` 12_000, `TELEPORT_RETRY_DELAY_MS` 1_000, `STALE_FAILURE_WINDOW_MS` 45_000, `TELEPORT_RETRY_COUNT` 1, the base's `ViewerSession` retry rule field-for-field) + `RegionConnect` storing the last request on all four sends, re-entering the previous region once on a failed arrival and re-sending the stored request there, swallowing a stale TeleportFailed inside the 45 s window and clearing on TeleportLocal, the retry's fresh TeleportFinish arriving on the old region's new event queue — the shell-shaped difference from the base stated in the doc: the base restores the previous circuit and re-sends on it, this shell leaves no circuit behind so the retry re-enters the previous region first — + the activity's RETRYING TELEPORT... status. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 203 (11 checks, harness 2775 total). Still owed: first run on a Quest; the `<vector3>` parser follow-up, only if a grid ever sends one. Next: unlisted — a failed teleport now retries itself once before it ever reaches the wearer; the next genuinely workable M6 piece is the next run's call.
- [x] Derender an object from VR, step 150 (landed Dec 8, 2026 — docs/M6-OBJECT-DERENDER.md): the base's DerenderStore rule field-for-field — the pure-Kotlin `VrDerender` (a session-only set of object full-ids, derender / underender / isDerendered / clear) + the WorldSync filter (a listed full-id never reaches the draw list, counted in `WorldStats.derenderedSkipped`, a drawn object derendered mid-session destroyed on the next sync — the hide lands within one 500 ms sync interval, never at once — id-based with no avatar / pcode exception, checked after the avatar counting) + the inspector's HIDE / SHOW button top-right in the title row (the friends list's SEARCH geometry, the REFRESH / BUY / PAY band untouched) + the objects list's " (HIDDEN)" suffix with dim rows, still tap-to-inspect so the list is the way back + the activity's `derendered` volatile, the fresh-login reset, the scene's `derenderedProvider` and the Hide dispatch with the HIDDEN / SHOWN status lines. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 204 (18 checks, harness 2793 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — one object at a time can now be hidden for the session and shown again from its own inspector; the next genuinely workable M6 piece is the next run's call.
- [x] Invite a resident to a group from VR, step 151 (landed Dec 8, 2026 — docs/M6-GROUP-INVITE-SEND.md): the outbound half of group invitations — the pure-Kotlin `VrGroupInviteSend` (`GROUP_INVITE_NAME_MAX_LENGTH` 63, the friend-add validity rule shared, `GroupInviteSearch` / `GroupInviteReply` / `GroupInviteSent`, the fifteen-second timeout, `groupInviteResponseMatches` by group + invitee) + the trunk port `InviteGroupRequest` Low 349 / `InviteGroupResponse` Low 350 (base Wire.kt + Messages.kt field-for-field, the step-54 group block 340–352, the Lumiya calibration `-0xfea3 = 349`; 81 body bytes for one invite, the Everyone role) + `RegionConnect.inviteToGroup` (false + sends nothing when not connected / no circuit / ourselves) + the members list's INVITE button full width in the free band between the rows and the footer (the teleport HISTORY shape, y 340..384 — NOT the title row, the members title runs up to ~29 chars) + the activity's invite flow (the step-104 friend-add shape: display-name cache first, else the people-directory search, the frame tick applying the reply and naming the confirmation only on the matching response — "INVITE SENT", or "INVITE SENT - FEE L$ <fee>" when the group charges a joining fee — the role picker a named later chunk). Host-verified by ProbeHarness section 205 (15 checks, harness 2808 total). Still owed: first run on a Quest; a role picker for the invite (the step-72 picker is the shape). Next: unlisted — a resident can now be invited to a group from VR; the next genuinely workable M6 piece is the next run's call.
- [x] Pick a starting role for a group invite from VR, step 152 (landed Dec 9, 2026 — docs/M6-GROUP-INVITE-ROLE.md): the named later chunk from step 151 — the pure-Kotlin `VrGroupInviteRole` (`GroupInviteRolePending` carrying group + invitee so a late reply can never invite into the wrong group, `inviteRoleLine` the role's own `rowLine()` never "(IN ROLE)", `inviteRoleIsDefault` the zero UUID) + the members panel's `GroupMembersPanelMode.INVITE_ROLES` (the ROLES render branch serving it too, the title naming the invitee, the same PREV/BACK/NEXT footer) + the activity's picker flow (`openInviteRolePicker` with the "ALREADY A MEMBER" refusal at the open and "COULD NOT LOAD" when the roles request never went out, the name resolving first by cache or people-directory search and opening the picker instead of inviting, `inviteToGroupId` passing the role through and closing the picker on a verdict, a failed send keeping the picker open for retry, BACK abandoning with no send). No new wire (InviteGroupRequest Low 349 already carried the role); no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 206 (7 checks, harness 2815 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — a group invite from VR can now carry a starting role instead of always the default; the next genuinely workable M6 piece is the next run's call.
- [x] The nearby-chat log persists per account across logins from VR, step 153 (landed Dec 9, 2026 — docs/M6-CHAT-LOG-PERSIST.md): the step-148 ledger's shape for chat — the pure-Kotlin `VrChatLogStore` (`serializeChatLine` / `serializeChatLines` / `parseChatLines`, four `|`-separated fields per line in arrival order: sender (base64) | text (base64) | kind | own; `CHAT_LOG_STORE_CAP` is `CHAT_MAX_LINES`, 50) + `restoredChatLog` (the lines standing, unread 0 — history, never a badge; the echo dedup still holding on a restored log) + the activity's `CHAT_LOG_PREFS` per-account store with `loadChatLogExternal` / `saveChatLogExternal` beside the ledger's — the fresh-login reset restoring this login's own prior lines, the log written through on every append (the own send and the incoming line). No new wire; no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 207 (9 checks, harness 2824 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — a returning account's nearby-chat log now reaches back past this login; the next genuinely workable M6 piece is the next run's call.
- [x] The IM threads + group sessions persist per account across logins from VR, step 154 (landed Dec 9, 2026 — docs/M6-IM-GROUP-LOG-PERSIST.md): the step-153 shape for the other two conversation logs — the pure-Kotlin `VrImGroupLogStore` (`StoredImLine` / `StoredGroupLine`, `serializeImLog` / `parseImLines` / `restoredImLog`, `serializeGroupLog` / `parseGroupLines` / `restoredGroupLog`, one `|`-separated line per line in arrival order: ids bare, names and texts base64'd, unread never stored; 50 lines per thread / session, newest-created 20 threads / 20 sessions; a thread's name is its last line's peer name, a session's name its last line's group name) + `restoredImLog` / `restoredGroupLog` (the lines standing, unread 0 — history, never a badge; the echo dedup still holding on a restored log) + the activity's `IM_LOG_PREFS` / `GROUP_LOG_PREFS` per-account stores with `loadImLogExternal` / `saveImLogExternal` / `loadGroupLogExternal` / `saveGroupLogExternal` beside the chat log's — the fresh-login reset restoring both logs, the logs written through on every append (the own send and the incoming line) and on every group drop. No new wire; no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 208 (17 checks, harness 2841 total). Still owed: first run on a Quest. Next: unlisted — a returning account's IM and group panels now reach back past this login; the next genuinely workable M6 piece is the next run's call.
- [x] The base permission line on the object inspector from VR, step 155 (landed Dec 9, 2026 — docs/M6-OBJECT-INSPECT-BASE-PERMS.md): the last of the five masks the step-81 record carried that the inspector did not render — the pure-Kotlin `inspectBaseLine` (the base mask's words through the same `permWords` the PERMS line rides, the wiki's PERM_ALL order, "BASE PERMS: NONE" on an empty mask) + the panel's `basePermsRow` at y 0.703125 (360 px), one pitch below GROUP PERMS, ending 388 px with 4 px clear of BACK, no row moving; the step-116 doc's "last mask" claim corrected (the group mask was one of two unrendered masks, the base mask the other). No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 209 (3 checks, harness 2844 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the inspector now renders all five permission masks the grid sends; the next genuinely workable M6 piece is the next run's call.
- [x] Chat log scrollback from VR, step 156 (landed Dec 9, 2026 — docs/M6-CHAT-SCROLLBACK.md): the chat view showed only the newest nine lines of a fifty-line log, so a busy region's earlier lines were unreachable — the pure-Kotlin `VrChatScrollback` (CHAT_SCROLLBACK_PAGE_LINES 8, `chatPageCount` / `chatPageRows` / `chatPageUp` / `chatPageDown` / `chatPageLabel`, page 0 the newest) + the paging row in the log area's ninth row (PREV / NEXT + the PAGE n/m label, dimmed at the ends, hit-tested before the log, drawn only while the log spans more than one page) + the activity's `chatPage` with the open / close / fresh-login / disconnect resets and the pixels provider clamping it against the live log before slicing. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 210 (12 checks, harness 2856 total). Still owed: first run on a Quest; scrollback on the IM thread view + the group session view (their own steps, on this step's model); the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the chat view now pages back through its log; the next genuinely workable M6 piece is the next run's call.
- [x] IM thread + group session scrollback from VR, step 157 (landed Dec 9, 2026 — docs/M6-IM-GROUP-SCROLLBACK.md): the step-156 doc's named next chunk — the IM thread view and the group session view showed only the newest nine lines of their fifty-line logs, so a busy correspondent's or group's earlier lines were unreachable — `chatPageRows` generalized to `fun <T> chatPageRows(lines: List<T>, page: Int): List<T>` so the thread pages its `ImLine`s and the session its `GroupLine`s through the same function + `ImPanelState` / `GroupPanelState` gaining `page` / `pageCount` / `showScrollback`, passed through the THREAD / SESSION branches into the shared chat renderer + the activity's `imPage` / `groupPage` beside `chatPage`, the pixels provider clamping each against the live thread / session before slicing, the click dispatch checking `scrollbackItemAt` before `itemAt` in both branches, and the pages resetting on thread / session open (with the read mark, including the friends-list row opening a thread), on BACK to the list, on `closeChatPanel`, on a fresh login, and on disconnect (`openChatPanel` deliberately does not reset them). No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 211 (11 checks, harness 2867 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the IM thread and group session views now page back through their logs like the chat view; the next genuinely workable M6 piece is the next run's call.
- [x] Chat on a channel from VR, step 158 (landed Dec 9, 2026 — docs/M6-CHAT-CHANNEL.md): the composer could only ever send public chat — `ChatSend` already carried a channel and `RegionConnect.sendChat` already took one, but the parse never produced a non-zero channel, so a scripted object listening on a channel was unreachable from VR — the parse now takes Lumiya's `SendLocalChatMessage` rule ("/<digits> <text>" sends the text as SAY on that channel; no space needed after the digits; a bare "/5" sends nothing, the shell's empty-send rule; an overflowing number or a negative channel goes out verbatim as SAY on channel 0; a non-digit after the digits is just text; "/shout" / "/whisper" / "/me" keep their kinds on channel 0) + the activity's `sendChatDraft` branch (a channel send logs no own line — the simulator echoes nothing on a non-zero channel — and the view's status line reads "SENT ON CHANNEL n" instead, the dialog textbox's "SENT"; nothing is written to the per-account chat-log store). No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 212 (11 checks, harness 2878 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the composer now reaches scripted objects on their own channels; the next genuinely workable M6 piece is the next run's call.
- [x] Per-permission picker on the script question view, step 159 (landed Dec 9, 2026 — docs/M6-SCRIPT-QUESTION-PICK.md): the step-30 doc's named later chunk — the grant was all-or-nothing, so a script asking for Debit L$ plus Track Camera plus Teleport forced the wearer to take all three or refuse the whole request — the 15-bit SCRIPT_PERMISSION_BITS table in bit order, permissionPickLines listing the requested bits in order with unnamed bits collapsed to one dim line, pickToggle flipping only a requested bit, pickApplyRefusal naming the two ends (NOTHING PICKED — USE DENY / NOTHING WITHHELD — USE GRANT) and pickApplyLit lighting APPLY exactly while a picked subset stands + the question panel's PICK mode (PICK PERMISSIONS in the free band between the answer row and the status line, toggle rows [X] / [ ] in the paragraph's area, APPLY above the footer, PREV / BACK / NEXT below) + the activity's questionPickOpen / questionPickPage / questionPickMask / questionPickSeq, the draft seeding from the request's full set and re-seeding when the current request changes, answerQuestionPicked sending the picked mask as a reliable ScriptAnswerYes through the region connect's answerScriptQuestion — the same wire GRANT rides, only the mask differs — and the picker closing with the view on empty, on Exit-VR teardown, and on a fresh login. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 213 (14 checks, harness 2892 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — a script's permission request is no longer take-it-or-leave-it; the next genuinely workable M6 piece is the next run's call.
- [x] Chat log export as plain text from VR, step 160 (landed Dec 9, 2026 — docs/M6-CHAT-EXPORT.md): the step-153 doc's named later chunk — the nearby-chat log lived on-device only, so a conversation worth keeping died with the headset — the flat viewer's plain-text export, verified against Linkpoint-Android main (ChatLogStore.formatPlainTextExport, commit d7557524): the header, the entries count, one "[ts] [Local Chat] dir: text" line per line + the arrival time stamped on ChatLine at append (0 only for a line restored from a pre-timestamp store, or a local notice) + the store's fifth field with the legacy four-field lines still reading + the SAVE button in the chat view's title-row gap writing linkpoint_chat_<name>.txt to the app's external files dir + the activity's export helper with the resolved display name falling back to the avatar name. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 214 (12 checks, harness 2904 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the nearby-chat log now leaves the headset as a plain-text file in the flat viewer's own format; the next genuinely workable M6 piece is the next run's call.
- [x] IM / group log export as plain text from VR, step 161 (landed Dec 9, 2026 — docs/M6-IM-GROUP-EXPORT.md): the step-160 doc's named later chunk — the IM threads and the group sessions are separate stores with their own line shapes, and the flat viewer's sheet exports them beside chat with channel filters — their export on this step's model: one file per conversation from its own view — the flat viewer's plain-text export, verified against Linkpoint-Android main (ChatLogStore.formatPlainTextExport, commit d7557524): the header, the entries count, one "[ts] [channel] dir: text" line per line + the arrival time stamped on ImLine / GroupLine at append (0 only for a line restored from a pre-timestamp store) + the IM store's sixth field and the group store's seventh field, the legacy lines still reading + the SAVE button in the thread / session views' bottom-row BALANCE gap writing linkpoint_im_<peer>.txt / linkpoint_group_<name>.txt to the app's external files dir + the activity's export helpers. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 215 (18 checks, harness 2922 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the IM thread and group session logs now leave the headset as plain-text files in the flat viewer's own format; the next genuinely workable M6 piece is the next run's call.
- [x] The offer logs persist per account across logins from VR, step 162 (landed Dec 9, 2026 — docs/M6-OFFER-LOG-PERSIST.md): the step-153/154 shape for the three durable decision logs — inventory offers, friendship offers, group invitations — the pure-Kotlin VrOfferLogStore (serializeOfferLog / parseOfferEntries / restoredOfferLog, serializeFriendLog / parseFriendEntries / restoredFriendLog, serializeGroupInviteLog / parseGroupInviteEntries / restoredGroupInviteLog, one `|`-separated line per entry, arrival order, newest 20 each, the answer state standing so a re-delivered offer for an answered session is dropped, the unanswered count live because a restored offer is an open decision, not history) + the activity's OFFER_LOG_PREFS / FRIEND_LOG_PREFS / GROUP_INVITE_LOG_PREFS per-account stores with load/save beside the chat log's, the fresh-login reset restoring the three logs, write-through on every append, every answer and every mute drop — teleport lures stay session-only, a live invitation, not a durable decision. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 216 (19 checks, harness 2941 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — a returning account’s offer, friend and invite views now reach back past this login, like the conversation logs; the next genuinely workable M6 piece is the next run’s call.
- [x] The teleport history persists per account across logins from VR, step 163 (landed Dec 9, 2026 — docs/M6-TELEPORT-HISTORY-PERSIST.md): the step-153/154/162 shape for the history — the pure-Kotlin VrTeleportHistoryStore (serializeTeleportHistory / parseTeleportHistoryEntries / restoredTeleportHistory, one `|`-separated line per entry, arrival order, newest 20, the region base64'd and the coordinates bare as whole metres, the restore folding withArrival over the arrival-order rows so a restored history is newest first, deduped the model's own way, and capped) + the activity's TELEPORT_HISTORY_PREFS per-account store with load/save beside the offer log's, the fresh-login reset restoring the history, write-through on every arrival — the step-60 session-only rule is gone, the landmark picker stays the keep-forever route. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 217 (10 checks, harness 2951 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — a returning account's history picker now reaches back past this login, like the conversation and offer logs; the next genuinely workable M6 piece is the next run's call.
- [x] The login form remembers the last grid + avatar name from VR, step 164 (landed Dec 9, 2026 — docs/M6-LOGIN-PREFILL.md): the pure-Kotlin VrLoginPrefill (LoginPrefill, prefillGridFor / prefillUsernameFor / loginPrefillFor / loginPrefillToSave, the grid restoring only for a key in the trunk's Grid.PRESET_KEYS and anything else reading as the "agni" default, the name restoring verbatim) + the activity's LOGIN_PREFS store with loadLoginPrefill / saveLoginPrefill, the form opening on the pair and the pair overwriting on every successful login — the password never stored, the start / ToS / critical never prefilled. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 218 (12 checks, harness 2963 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] The saved accounts picker from VR, step 165 (landed Dec 9, 2026 — docs/M6-SAVED-ACCOUNTS.md): the step-164 doc's named later chunk — the pure-Kotlin VrSavedAccounts (savedAccountsWithLogin, savedAccountLabel, serializeSavedAccounts / parseSavedAccountEntries / restoredSavedAccounts, five pairs newest first, a re-login moving to the top instead of duplicating it, the grid riding the step-164 save rule) + the pure-Kotlin VrSavedAccountsPanel (the ACCOUNTS picker on the same quad panel, a row tap filling the form and BACK returning to it) + the ACCOUNTS button on the login form, top-left, the CAPTURE button's mirror + the activity's SAVED_ACCOUNTS_PREFS store with load/save beside the login prefill's, the successful login joining the list and the picker closing on login, on Exit VR and on a fresh panel — the password never stored. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 219 (18 checks, harness 2981 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — forgetting one saved account is the named later chunk; the next genuinely workable M6 piece is the next run's call.
- [x] Forget one saved account from VR, step 166 (landed Dec 9, 2026 — docs/M6-SAVED-ACCOUNTS-FORGET.md): the step-165 doc's named later chunk — the pure-Kotlin VrSavedAccountsForget (the step-38 delete arm's shape: FORGET latches the arm, a row tap marks the account pending, a second tap on the same account confirms, a tap on a different row re-targets, the confirm by account identity — grid exact, name case-insensitively — never by row index) + savedAccountsWithout in VrSavedAccounts + the picker's FORGET button in the footer's right slot, the inventory DELETE's place, lit while armed, the pending row reading " (FORGET?)" and the status line carrying the arm + the activity's savedAccountsForget volatile with the drop + save on confirm and the disarm on picker close, on Exit VR, on a fresh panel and on a fresh login — no grid send, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 220 (16 checks, harness 2997 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Take an object into inventory from the inspector, step 167 (landed Dec 9, 2026 — docs/M6-OBJECT-TAKE.md): the pure-Kotlin `VrObjectTake` (`TAKE_DESTINATION` 4 — Lumiya's DRD_TAKE_INTO_AGENT_INVENTORY, verified field-for-field against Lumiya's `SLAgentCircuit.DerezObject`: active group id, zero-UUID destination folder, fresh random transaction id, PacketCount 1, PacketNumber 0, one ObjectData block with the local id, 88 body bytes — `takeVisible` (the owner id is our own id; Take Copy is a later chunk), the two-tap `ObjectTakeArm`, `PendingTake` (object + name + region handle), `TakeNotice` / `takeNoticeLine`, `takeTickOutcome` (the snapshot drop confirms, a region change or disconnect drops the pending take)) + the region connect's `takeObject` (reliable `Messages.deRezObject`, destination 4) + the inspector's TAKE button taking BUY's rect (BUY hides while it shows) + the activity's `takeFromInspect` (local id resolved fresh from the live snapshot, "OBJECT GONE" when it is gone) / `onTakeTick` on the frame loop's `onFrameTick` hook / `showTakeOnInspect` / `takeLine` on the flat status line, with the arm disarming on BACK / REFRESH / close / open-another-object / fresh login and the pending take clearing on a fresh login. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 221 (21 checks, harness 3018 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it.
- [x] Take a copy of an object into inventory from the inspector, step 168 (landed Dec 9, 2026 — docs/M6-OBJECT-TAKE-COPY.md): the pure-Kotlin `VrObjectTakeCopy` (`TAKE_COPY_DESTINATION` 1 — Lumiya's DRD_ACQUIRE_TO_AGENT_INVENTORY, verified against Lumiya's `ObjectDerezDialog$DerezAction`: its TakeCopy action carries destination 1 behind the `derez_confirm_take_copy` question; `takeCopyVisible` (not our object and the next-owner mask grants copy + transfer, mutually exclusive with TAKE by the owner check), the two-tap `ObjectTakeCopyArm`, `takeCopyLabel` ("TAKE COPY" / "TAKE COPY?")) + the region connect's `takeCopyObject` (reliable `Messages.deRezObject`, destination 1) + the inspector's TAKE COPY button in its own slot (the band quarters while BUY and PAY show with it, so buying the listed original stays available beside the free copy) + the activity's `takeCopyFromInspect` (local id resolved fresh from the live snapshot, "OBJECT GONE" when it is gone, "COPY SENT" on the send — no pending copy, no frame tick, no notice: the copy leaves the original standing and the grid sends no reply), with the arm disarming on BACK / REFRESH / close / open-another-object / fresh login. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 222 (20 checks, harness 3038 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Delete an object from the inspector, step 169 (landed Dec 9, 2026 — docs/M6-OBJECT-DELETE.md): the pure-Kotlin `VrObjectDelete` (`DELETE_DESTINATION` 6 — Lumiya's DRD_TRASH, verified against Lumiya's `ObjectDerezDialog$DerezAction`: its Delete action carries destination 6 behind the `derez_confirm_delete` question, while Take carries 4 and TakeCopy carries 1 — the three actions of Lumiya's derez dialog, now all three in the inspector; `deleteVisible` (the owner id is our own id — the take's rule, shared), the two-tap `ObjectDeleteArm`, `PendingDelete` + `DeleteNotice` / `deleteNoticeLine` + `deleteTickOutcome` (the snapshot drop confirms, the take tick's shape)) + the region connect's `deleteObject` (reliable `Messages.deRezObject`, destination 6) + the inspector's DELETE button in its own slot beside TAKE (the band thirds while TAKE shows with it, quarters while PAY shows too — the halves of step 95 and the thirds of step 109 and the quarters of step 168, one more step in the same progression) + the activity's `deleteFromInspect` (local id resolved fresh from the live snapshot, "OBJECT GONE" when it is gone) / `onDeleteTick` on the frame loop's onFrameTick hook / `showDeleteOnInspect` / `deleteLine` on the flat status line, with the arm disarming on BACK / REFRESH / close / open-another-object / fresh login and the pending delete clearing on a fresh login. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 223 (21 checks, harness 3059 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Return an object to its owner from the inspector, step 170 (landed Dec 9, 2026 — docs/M6-OBJECT-RETURN.md): the pure-Kotlin `VrObjectReturn` (`RETURN_DESTINATION` 9 — Lumiya's DRD_RETURN_TO_OWNER, verified against Lumiya's `EDeRezDestination` enum — Lumiya's derez dialog carries no Return action, so the dialog cannot pin it; `returnVisible` (not our object — the take's rule, mirrored), the two-tap `ObjectReturnArm`, `PendingReturn` (object + name + region handle + send time) + `ReturnNotice` / `returnNoticeLine` + `returnTickOutcome` (the snapshot drop confirms, a region change or disconnect drops the pending return, past 15 s with the object still standing it ages out as TimedOut)) + the region connect's `returnObject` (reliable `Messages.deRezObject`, destination 9) + the inspector's RETURN button in the title row left of HIDE (the step-150 precedent — the band below is full and a fifth would squeeze "TAKE COPY?" past its label width) + the activity's `returnFromInspect` (local id resolved fresh from the live snapshot, "OBJECT GONE" when it is gone) / `onReturnTick` on the frame loop's `onFrameTick` hook / `showReturnOnInspect` / `returnLine` on the flat status line, with the arm disarming on BACK / REFRESH / close / open-another-object / fresh login and the pending return clearing on a fresh login. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 224 (23 checks, harness 3081 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Mark derendered objects in Area Search results, step 171 (landed Dec 9, 2026 — docs/M6-AREA-SEARCH-HIDDEN.md): the step-150 doc's named non-goal — the objects list marked a hidden row " (HIDDEN)" and dimmed it, but a search hit for the same object read like any other row — the pure-Kotlin `AreaSearchHit.hidden` (the hit carrying the derendered set's mark) + `areaSearchHits` gaining `derendered: Set<UUID> = emptySet()` + `areaSearchRowText` appending " (HIDDEN)" for a hidden hit, named or not + the results render drawing a hidden row dim (`LABEL_TEXT`) and a shown row bright (`VALUE_TEXT`), the objects panel's rule + the activity passing `derendered.ids` at both `areaSearchHits` call sites, the pixel cache re-rendering on a hide through the hit's data-class equality — the filter never drops a hit, so a hidden object still lists and still opens its inspector, whose button reads SHOW. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 225 (5 checks, harness 3086 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Open a resident's profile from a chat line, step 172 (landed Dec 9, 2026 — docs/M6-CHAT-PROFILE.md): the chat view was the one place a resident could speak without the wearer reaching them — the IM thread has PROFILE, a radar row opens a thread, a members row opens a profile, but a chat line was read-only — the pure-Kotlin `ChatLine.senderId` (stamped at append for a resident's line only, sourceType 1 — 0 is system, 2 is object, the base's `ViewerSession.chatMuted` table) + `profileId` (null for no id or the zero UUID) + `ChatPanelLayout.chatLineAt` (the visible slice's row, the ninth row never a line, null past the slice / outside the log area / non-finite) + the store's sixth field (bare id, empty when none; five- and four-field stores still read with a null id; a bad sixth field drops the line) + the activity's line tap in the chat dispatch (after the paging row, before `itemAt`, opening the step-46 profile over the chat view, BACK returning underneath) + the own line carrying `viewerSession?.agentUuid`. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 226 (15 checks, harness 3101 total). Still owed: first run on a Quest; the group-session view's lines (the named later chunk); the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Open a resident's profile from a group-session line, step 173 (landed Dec 9, 2026 — docs/M6-GROUP-CHAT-PROFILE.md): the group-session view was the last place a resident could speak without the wearer reaching them — the chat line tap landed in step 172, but a group line was still read-only — the pure-Kotlin `GroupLine.senderId` (stamped in `appendIncoming` from `m.fromAgentId`; a dialog-17 group message is always a resident speaking to the group, object IMs ride their own dialog 19 and the step-5 filter already drops every non-17 dialog, so no sourceType to consult) + `profileId` (null for no id or the zero UUID) + `GroupLine.toChatLine()` (the id carried to the chat shape, so the session view's renderer and hit test share one conversion) + the store's eighth field (bare id, empty when none; seven-field legacy reads with a null id, six-field pre-step-161 reads with a null id + atEpochMs 0; an eighth field neither empty nor a UUID drops the line) + the activity's line tap in the group-session dispatch (after the scrollback paging row, before `itemAt`, opening the step-46 profile over the session view, BACK returning underneath) + the own send carrying `viewerSession?.agentUuid`. No new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 227 (12 checks, harness 3113 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Export the offer / friendship-offer / group-invite logs as plain text from VR, step 174 (landed Dec 9, 2026 — docs/M6-OFFER-EXPORT.md): the step-162 persist doc's named later chunk — the three decision logs lived on-device only, and unlike chat there is no flat-viewer export format for them to verify against, so this step makes the shell's own format decision, modelled on the step-160/161 chat export (same header convention, timestamp rule, file-name sanitize rule, external-files-dir write; one file per log, whole log, arrival order) — arrival times stamped by appendIncoming (atEpochMs, a re-offer re-stamps, answering keeps the time), the store gaining the timestamp as the last field (offer 9→10, friend 5→6, invite 9→10; legacy lines read with atEpochMs 0), the new VrOfferExport.kt (labels, file names, [unknown] for undated lines, Group <first 8 hex> for unnamed groups), the SAVE button bottom-left of BACK on the three lists (the step-39/51 idiom — the activity checks the rect first, before hitAt), and exportOfferLog / exportFriendLog / exportGroupInviteLog in the activity (empty reads NOTHING TO SAVE, a null dir reads EXPORT FAILED, success reads SAVED <file>). No wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 228 (18 checks, harness 3131 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Export the teleport history as plain text from VR, step 175 (landed Dec 9, 2026 — docs/M6-TELEPORT-HISTORY-EXPORT.md): the last persisted per-account log with no way out of the headset — the nearby-chat log exports (step 160), the IM / group logs export (step 161), the offer logs export (step 174), and the teleport history, persisted per account since step 163, still lived on-device only — arrival times stamped on TeleportHistoryEntry at arrival (atEpochMs, a re-arrival re-stamps and moves to the top), the store gaining the timestamp as a fifth field (four-field legacy lines read with atEpochMs 0; a fifth field that is not a long drops the line; the restore passes the stored time through, so a restored entry keeps the time it was recorded with), the new VrTeleportHistoryExport.kt (header `# Linkpoint Teleport History — <account>` with no parenthetical label — the log has one name and it is the header's, and a history has no channel to name; file name `linkpoint_teleport_history_<safe>.txt`; one line per arrival in arrival order, oldest first, `[ts] <region> - <x>, <y>, <z>`; [unknown] for undated lines), the SAVE button in the footer gap right of BACK on the history picker (TeleportHistoryPanelLayout.saveButton, the chat view's BALANCE rect — the title row rejected, the centred title draws over any title-row rect, the step-161 lesson; the picker's own hit test gains the Save arm, no rect-first workaround needed), and exportTeleportHistory in the activity (empty reads NOTHING TO SAVE, a null dir reads EXPORT FAILED, success reads SAVED <file> on the picker's own status line — the step-60 "no status of its own" line is gone — clearing on picker open and on a fresh login). No wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 229 (11 checks, harness 3142 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Read a notecard from the inventory view, step 176 (landed Dec 9, 2026 — docs/M6-NOTECARD.md): the one inventory kind no wear branch claimed — a tap on a notecard row answered "NOT WEARABLE", while every other kind opened, wore, played or gestured — the vendored trunk NotecardParser (byte-identical, blob 2964a4a1, Linkpoint-Android main fe51689d) + the pure-Kotlin NotecardFetch (the flat viewer fetchNotecardText wire over the region ViewerAsset capability, 25 s timeout, octet-stream Accept, the flat viewer non-2xx wording) + the pure-Kotlin VrNotecard model (NOTECARD_ASSET_TYPE 7, forward paging nine wrapped lines a page — the list nine rows — the page label and title suffix, 77 columns at the default panel) + the pure-Kotlin VrNotecardPanel (PREV / BACK / NEXT in the history picker footer rects, LOADING... / COULD NOT LOAD / EMPTY NOTECARD hints dim, the footer dimmed at the ends) + the region connect fetchNotecardText + the activity openNotecard with the wearItem branch before the wear dispatch and the close on closeChatPanel / fresh login; a failed fetch retries on reopen, the profile idiom. No edit, no save, no embedded-item opening. No wire change, no trunk file changed — SEAM.md pins the vendored blob. Host-verified by ProbeHarness section 230 (21 checks, harness 3163 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — a notecard row now opens its text instead of answering "NOT WEARABLE"; the next genuinely workable M6 piece is the next run's call.
- [x] Read an LSL script from the inventory view, step 177 (landed Dec 9, 2026 — docs/M6-SCRIPT.md): the one inventory kind no wear branch claimed after the notecard — a tap on a script row answered "NOT WEARABLE", while every other kind opened, wore, played or gestured — the pure-Kotlin ScriptFetch (the flat viewer fetchAssetText wire for assetType 10 over the region ViewerAsset capability, ?lsltext_id=, 20 s timeout, octet-stream Accept, the flat viewer non-2xx wording, verified against Linkpoint-Android main fe51689d; no parser — a script carries no Linden framing, and no disk cache, re-fetched on reopen) + the pure-Kotlin VrScript model (SCRIPT_ASSET_TYPE 10, forward paging nine wrapped lines a page — the list nine rows — the page label and title suffix, 77 columns at the default panel) + the pure-Kotlin VrScriptPanel (PREV / BACK / NEXT in the history picker footer rects, LOADING... / COULD NOT LOAD / EMPTY SCRIPT hints dim, the footer dimmed at the ends) + the region connect fetchScriptText + the activity openScript with the wearItem branch beside the notecard's and the close on closeChatPanel / fresh login, closing the notecard reader on open so the two readers stay mutually exclusive; a failed fetch retries on reopen, the profile idiom. No edit, no save, no compile, no running-state badge. No wire change, no trunk file changed. Host-verified by ProbeHarness section 231 (15 checks, harness 3178 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — a script row now opens its source instead of answering "NOT WEARABLE"; the next genuinely workable M6 piece is the next run's call.
- [x] Teleport to a landmark from the inventory view, step 178 (landed Dec 9, 2026 — docs/M6-LANDMARK-TAP.md): the one inventory kind no wear branch claimed after the script — a tap on a landmark row answered "NOT WEARABLE", while every other kind opened, wore, played, gestured or read — the pure-Kotlin isLandmarkItem / landmarkEntryOf in VrLandmarks (asset type 3 wherever the item sits, the entry carrying the tapped row's item id, never the asset id) + the activity wearItem branch before the wear dispatch riding the picker's sendTeleportLandmark + setTeleportStatus writing the inventory view's status as well as the teleport view's, so the send, the arrival and the failure all land where the wearer is looking; the arms still win over it (wearItem is only reached when all six arms are disarmed). No wire change, no trunk file changed. Host-verified by ProbeHarness section 232 (10 checks, harness 3188 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — a landmark row now teleports from any folder instead of answering "NOT WEARABLE"; the next genuinely workable M6 piece is the next run's call.
- [x] Open a resident's profile from a calling card in the inventory view, step 179 (landed Dec 9, 2026 — docs/M6-CALLING-CARD.md): the one inventory kind no wear branch claimed after the landmark — a tap on a calling-card row answered "NOT WEARABLE", while every other kind opened, wore, played, gestured, read or teleported — the pure-Kotlin VrCallingCard (CALLING_CARD_ASSET_TYPE 2, the peer id carrying the card's asset id, never the item id, null for no asset id and for the zero asset id, the folder never deciding) + the activity openCallingCardProfile riding the step-46 openProfile + the wearItem branch beside the landmark's, the arms still winning over it (wearItem is only reached when all six arms are disarmed), and the profile dispatch moved above the inventory dispatch so the profile's BACK tap is not swallowed while it stands over the inventory. No wire change, no trunk file changed. Host-verified by ProbeHarness section 233 (11 checks, harness 3199 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — a calling-card row now opens its resident's profile instead of answering "NOT WEARABLE"; the next genuinely workable M6 piece is the next run's call.
- [x] Preview a texture from the inventory view, step 180 (landed Dec 9, 2026 — docs/M6-TEXTURE-PREVIEW.md): the one inventory kind no wear branch claimed after the calling card — a tap on a texture row answered "NOT WEARABLE", while every other kind opened, wore, played, gestured, read, teleported or profiled — the pure-Kotlin VrTexturePreview (isTextureItem on the trunk's TEXTURE_ASSET_TYPE 0, texturePreviewFit scaling the picture to the list area without ever stretching it) + the pure-Kotlin VrTexturePreviewPanel (the fitted blit through the profile picture's blitTextureData, LOADING... / COULD NOT LOAD hints centred in the picture area, BACK alone in the footer) + the activity openTexturePreview riding the profile picture's fetch tick (request once, peek each frame over the region's GetTexture capability, failing at once with NO GETTEXTURE CAPABILITY when the caps map carries none) + the wearItem branch before the wear dispatch and the close on closeChatPanel / fresh login. No wire change, no trunk file changed. Host-verified by ProbeHarness section 234 (14 checks, harness 3213 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — a texture row now previews its picture instead of answering "NOT WEARABLE"; the next genuinely workable M6 piece is the next run's call.
- [x] Play a sound from the inventory view, step 181 (landed Dec 9, 2026 — docs/M6-SOUND-PREVIEW.md): the one inventory kind no wear branch claimed after the texture — a tap on a sound row answered "NOT WEARABLE", while every other kind opened, wore, played, gestured, read, teleported, profiled or previewed — the vendored trunk audio closure (SoundFetcher + OggInfo + SoundScene + SpatialAudio + SoundEvents, byte-identical, blob-pinned in docs/SEAM.md) + the flat viewer's SoundPool backend ported field-for-field apart from its package (quest/audio/AndroidSoundBackend.kt) + the pure-Kotlin VrSoundPreview (isSoundItem on asset type 1, the tap state machine — tap starts, tap-again stops, another sound re-targets — SOUND_PREVIEW_CHANNEL 0, the status lines) + the activity playSound riding the texture preview's fetch tick (request once, peek each frame over the region's ViewerAsset capability, failing at once with NO VIEWERASSET CAPABILITY when the caps map carries none) + the wearItem branch before the wear dispatch and the close on closeChatPanel / fresh login / onDestroy. No wire change; the world sounds are the named next chunk (the vendored SoundScene is undriven until then). Host-verified by ProbeHarness section 235 (28 checks, harness 3241 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — a sound row now plays once, flat, instead of answering "NOT WEARABLE"; the next genuinely workable M6 piece is the next run's call.
- [x] World sounds from VR, step 182 (landed Dec 9, 2026 — docs/M6-WORLD-SOUND.md): the vendored SoundScene was undriven — the simulator's SoundTrigger / AttachedSound / Preload events arrived on the circuit and nobody played them — the pure-Kotlin VrWorldSound (soundEventOf mapping the flat viewer's ViewerSession way, gains clamped to 0..1, a preload's ids its entries' third UUIDs deduplicated; listenerFromHead placing the head joint by the rig placement — the ears, not the body yaw — null before the first solved frame or before login, non-finite never reaching the speakers; the 100 ms tick cadence) + the region connect's onSoundEvent listener + the activity's lazy worldSoundScene over the preview's backend + fetcher (channels 1..15, the preview keeping channel 0) ticking on the frame loop's onFrameTick hook + the onFinished routing + stopAll on region change, cross-region teleport arrival, fresh login, Exit VR and disconnect. No sound settings yet (full volume, AudioSettings is the later chunk); no sound before Enter VR; no SoundWAV (Ogg-only fetcher); no new wire, no SEAM entry. Host-verified by ProbeHarness section 236 (14 checks, harness 3255 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the world now sounds from VR instead of staying silent; the next genuinely workable M6 piece is the next run's call.
- [x] Sound settings from VR, step 183 (landed Dec 9, 2026 — docs/M6-AUDIO-SETTINGS.md): the scene ran enabled at full volume and the preview played flat at full volume — the pure-Kotlin VrAudioSettings (soundOn / soundVolume / musicOn / musicVolume, the flat defaults true / 0.8 / true / 0.6, the flat key names, VOLUME_STEP 0.1 landing on clean tenths, volumeUp / volumeDown no-op while off, volumeLevel / volumePercent from the level, previewVolume, applyToScene, fromPrefs) + the pure-Kotlin VrAudioSettingsPanel (the SOUND toggle row, the VOLUME row with the level bar + VOL- / VOL+ steppers + percent, the dim MUSIC row, DONE, the capture view's rows) + the SOUND button on the login form, top-left right of ACCOUNTS + the activity's AUDIO_PREFS store with load/saveAudioSettings, applyAudioSettings (scene + preview stop when off), the factory applying at creation, the preview tick playing flat at previewVolume, playSound refusing with SOUND OFF, the view closing on Exit VR / fresh panel / fresh login. No in-world control yet; no parcel music player (music rides the model + store); no SoundWAV (Ogg-only fetcher); no new wire, no SEAM entry. Host-verified by ProbeHarness section 237 (18 checks, harness 3273 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the wearer can now mute the world and turn it down from VR; the next genuinely workable M6 piece is the next run's call.
- [x] In-world sound control from VR, step 184 (landed Dec 9, 2026 — docs/M6-AUDIO-IN-WORLD.md): the sound settings view lived only on the login panel — once in-world the wearer could not mute the world or turn it down — the radar view's title row now carries a SOUND button (RadarPanelHit.Sound, the teleport PLACES geometry 192×32 px at 1024×512, top-left; RadarPanelState.soundOn, dim BUTTON_FILL_BUSY while off, the BALANCE idiom) opening the same VrAudioSettingsPanel the login form opens, DONE returning to the radar + the activity's dispatch arm (soundOpen = true, status cleared), the radar guard, closeRadarPanel closing the sound view, the onChatToggle else-branch closing it beside radarOpen, the pixels provider passing soundOn = audioSettings.soundOn. No parcel music player (music rides the model + store); no SoundWAV (Ogg-only fetcher); no new wire, no SEAM entry. Host-verified by ProbeHarness section 238 (5 checks, harness 3278 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the wearer can now mute the world and turn it down from inside it; the next genuinely workable M6 piece is the next run's call.
- [x] Parcel music from VR, step 185 (landed Dec 9, 2026 — docs/M6-PARCEL-MUSIC.md): the step-183/184 docs' named next gap — the MUSIC row said NOT HERE YET — the pure-Kotlin VrParcelMusic (parcelInfoOfEvent / parcelMediaOf / parcelMediaOfUpdate / applyMediaCommand, the flat viewer's command table: 0 STOP, 1 PAUSE, 2 PLAY, 3 LOOP, 6 TIME clamped at zero, 8 UNLOAD resetting the state and clearing the media, 13 LOOP_SET, anything else leaving the state alone / parcelMusicPlan / parcelMusicStatusLine, the music stream played while connected and music is on, the audio-only parcel media played on the simulator's command, a media URL change on ParcelProperties resetting the playback) + the vendored trunk StreamPlayer ported field-for-field apart from its package (quest/audio/StreamPlayer.kt, blob-pinned in docs/SEAM.md) + the shell-owned ParcelMusicPlayer (two StreamPlayers, music at musicVolume, media at previewVolume) + the music steppers on VrAudioSettings (withMusicOn / musicVolumeUp / musicVolumeDown no-op while off, musicVolumeLevel / musicVolumePercent) + the MUSIC row live on the sound view (the toggle box + the stream-state description + the music steppers + the percent, the steppers hit before the row) + the region connect's onParcelProperties / onParcelMedia / onMediaPlayback listeners with the parcel state on the connect + the activity's applyParcelMusic (UI thread only, disconnected plans silence) and the stop sites beside every worldSoundScene stop. No user play for parcel media yet (userMediaPlay false — the simulator's commands drive it); no video/web media through the speakers; no SoundWAV (Ogg-only fetcher); no new wire, no SEAM entry beyond the StreamPlayer port pin. Host-verified by ProbeHarness section 239 (22 checks + the StreamPlayer port blob check, harness 3301 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the wearer can now hear the parcel; the next genuinely workable M6 piece is the next run's call.
- [x] User play for parcel media from VR, step 186 (landed Dec 9, 2026 — docs/M6-MEDIA-PLAY.md): the step-185 doc's named later chunk — the MEDIA row on the sound view, the wearer's local play override for the parcel media (UserMediaControl FOLLOW / PLAY / PAUSE, playableParcelMedia the one rule the plan and the row share, mediaWantedByControl / mediaEffectivelyPlaying / mediaControlToggle / mediaRowStatus / mediaRowActionLabel, parcelMusicPlan's userMediaPlay Boolean replaced by the control defaulting to FOLLOW, a PAUSE hold keeping the URL with the seek following the simulator's clock) + the MEDIA row on VrAudioSettingsPanel (PanelRect 0.0469f/0.6504f/0.9062f/0.125f, y 333..397 at 512 with DONE at 398..442, the label at the row's left edge with no checkbox box, the state line under it, PLAY / PAUSE teal at the right edge, the hyphen not the em-dash the panel font cannot draw) + the activity's userMediaControl with the FOLLOW reset on a media change and in stopParcelMusic (Exit VR / fresh login / region change / cross-region arrival) + the MEDIA dispatch arm refusing NO MEDIA / VIDEO - NOT PLAYED / MUSIC OFF and reporting MEDIA PLAYING / MEDIA PAUSED. No video/web media through the speakers; no SoundWAV (Ogg-only fetcher); no new wire, no SEAM entry. Host-verified by ProbeHarness section 240 (11 checks, harness 3312 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the wearer can now press play on the parcel's media instead of waiting on the simulator; the next genuinely workable M6 piece is the next run's call.
- [x] Preview a snapshot from the inventory view, step 187 (landed Dec 9, 2026 — docs/M6-SNAPSHOT-PREVIEW.md): the last picture-bearing inventory kind still answering "NOT WEARABLE" after the sound (step 181) — the pure-Kotlin VrSnapshotPreview (SNAPSHOT_ASSET_TYPE 15, Lumiya's IT_SNAPSHOT, isSnapshotItem keyed on the asset type alone, never the folder) + the texture preview's own panel and renderer (VrTexturePreviewPanel, no new panel file — the snapshot's name as the title, the picture fitted into the list area through the profile picture's blitTextureData and the shared texturePreviewFit, a 4:3 snapshot reading 336×252 at the default panel, LOADING... / COULD NOT LOAD dim in the picture's place, BACK alone in the footer at the notecard reader's rect) + the fetch over the region's GetTexture through the trunk's TextureFetcher (request once, peek each frame, a failed fetch marking the preview failed so it reads COULD NOT LOAD instead of retrying every frame, reopening retrying it) + the activity's openSnapshotPreview (failing at once with NO ASSET ID / NOT CONNECTED / NO GETTEXTURE CAPABILITY, closing the notecard, script and texture readers, the texture open closing the snapshot preview the same way) + the wearItem branch after the sound branch and before animation (the arms still win). The row read "(Item)", not "(Snapshot)", until step 188 gave the label table its Snapshot entry; no snapshot taking, editing, saving, or applying from VR; no new wire, no SEAM entry. Host-verified by ProbeHarness section 241 (9 checks, harness 3321 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the wearer can now see a snapshot instead of being told it is not wearable; the next genuinely workable M6 piece is the next run's call.
- [x] The Snapshot label on inventory rows, step 188 (landed Dec 10, 2026 — docs/M6-SNAPSHOT-LABEL.md): the step-187 doc's named gap — the preview opened but the row read "(Item)" because the label table carried no Snapshot entry — the one line `15 -> "Snapshot"` in the vendored trunk's `assetTypeLabelFor` (Models.kt, between Body Part and Animation), so a snapshot row reads "NAME (Snapshot)", a blank-named one reads "Snapshot", and a snapshot inventory offer carries the Snapshot label. The table is shell-maintained in the vendored copy (the android trunk at head df950a1 carries no `assetTypeLabelFor` at all, verified by grep), so the label lands with a SEAM.md divergence note and the harness's section-10 blob pin moves to `53f8f2b9…`; no other label added, no wire change, no new file. Host-verified by ProbeHarness section 242 (5 checks, harness 3326 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the row names the kind now, not only the preview it opens; the next genuinely workable M6 piece is the next run's call.
- [x] An object's contents from the inspector, step 189 (landed Dec 10, 2026 — docs/M6-TASK-INVENTORY.md): the CONTENTS button top-left in the inspector's title row (the friends list's SEARCH geometry mirrored left) opens the scripts and notecards (and everything else) inside the tapped object on the same quad panel — the pure-Kotlin `TaskInventoryFetch` (one request → one reply → at most one Xfer download, the mute seed's shape: `RequestTaskInventory` Low 289 answered by `ReplyTaskInventory` Low 290, the file parsed by the trunk's `TaskInventoryParser`, scripts first then by name, the xfer-id collision guard refusing while the mute seed's fetch runs) + the per-object `VrTaskContents` cache + the `VrTaskInventoryPanel` (nine rows a page, "CONTENTS (n)" + " (p/q)", LOADING... / COULD NOT LOAD / NO CONTENTS dim in the rows area, readable rows bright, unreadable dim) + the `taskItemToInventoryItem` bridge so a script or notecard row opens the step-177 / step-176 reader exactly like an inventory item + the activity's `openTaskContents` / `closeTaskContents` with the `onTaskContentsArrived` / `onTaskContentsFailed` listeners and the provider + dispatch branches before the inventory's, BACK re-showing the inspector from its entry cache. Drive-by fix in the same step: the inspector's RETURN button was drawn but dead (the dispatch never passed `returnVisible` to `hitAt`, so the step-170 arm was unreachable). No wire change — the request, reply and parser were already vendored — so no SEAM entry is owed. Host-verified by ProbeHarness section 243 (28 checks, harness 3354 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the running-state badge landed as step 190; the next genuinely workable M6 piece is the next run's call.
- [x] The running-state badge on the script reader, step 190 (landed Dec 10, 2026 — docs/M6-SCRIPT-RUNNING.md): the step-177 doc's named gap and the step-189 doc's named next piece — the reader showed a script's source only, never whether it runs — the pure-Kotlin scriptRunBadge (null with no answer, "RUNNING" / "STOPPED", " (MONO)" for a mono-compiled script) + the ScriptPanelState.runStatus with the badge drawn as one centred line in the empty band between the text rows and the footer (y 0.66 of the height), bright while running, dim while stopped, never a hit, read-only + RegionConnect.requestScriptRunning (a reliable GetScriptRunning, Low 243) with the onScriptRunning listener and the ScriptRunningReply (Low 245) dispatch arm + the activity's openScript(item, objectId) with the scriptObjectId / scriptRunStatus volatiles, the ask on open only when an object id stands, the badge clearing on every open and at the five close sites, the reply applied only when it names the open script in the open object. A script from our inventory asks nothing and draws no badge. No wire change — the builder + decode were already vendored — so no SEAM entry is owed; SetScriptRunning (Low 244) stays unused, start/stop is the editor chunk's. Host-verified by ProbeHarness section 244 (9 checks, harness 3363 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the start / stop toggle landed as step 191 (docs/M6-SCRIPT-TOGGLE.md); the next genuinely workable M6 piece is the next run's call.
- [x] Start / stop a script from the reader, step 191 (landed Dec 10, 2026 — docs/M6-SCRIPT-TOGGLE.md): the step-190 doc's named editor chunk, first piece — the badge said whether the script runs, now the wearer can flip it — the pure-Kotlin scriptRunToggleLabel ("STOP" while running, "START" while stopped, null with no answer) + scriptRunToggleTarget (the opposite of the answer, null with no answer) + the ScriptPanelHit.RunToggle + ScriptPanelLayout.runToggleButton (the NEXT rect's width, in the badge band at the right end, clear of the centred badge line, the last text row and the footer) with hitAt answering only while an answer stands + the renderer drawing the teal START / STOP button in the footer's button shape only once the grid has answered + RegionConnect.setScriptRunning (a reliable SetScriptRunning, Low 244, false and sending nothing when not CONNECTED or with no circuit) + the activity's toggleScriptRunning (the opposite of the known answer for the open script in the open object, nothing sent with no script / no object / no answer, "NOT CONNECTED" on a failed send, "STARTING..." / "STOPPING..." until the matching reply lands, the reply clearing only that line). No wire change — the builder + decode were already vendored — so no SEAM entry is owed; ScriptReset (Low 246) stays unused, the editor chunk's next piece. Host-verified by ProbeHarness section 245 (7 checks, harness 3370 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — resetting a script from the reader landed as step 192 (docs/M6-SCRIPT-RESET.md); the next genuinely workable M6 piece is the next run's call.
- [x] Reset a script from the reader, step 192 (landed Dec 10, 2026 — docs/M6-SCRIPT-RESET.md): the step-191 doc's named editor chunk, second piece — the badge said whether the script runs and the toggle flipped it, now the wearer can restart it — the pure-Kotlin scriptResetAvailable (true exactly while the script lives in an object) + the ScriptPanelHit.RunReset + ScriptPanelLayout.runResetButton (the PREV rect's width, in the badge band at the left end, mirroring the toggle at the right, clear of the centred badge line, the last text row and the footer) with hitAt answering only while an object stands, with or without an answer + the renderer drawing the teal RESET button in the footer's button shape as soon as the object stands + RegionConnect.resetScript (a reliable ScriptReset, Low 246, false and sending nothing when not CONNECTED or with no circuit) + the activity's resetScript (nothing sent with no script / no object, "NOT CONNECTED" on a failed send, "RESETTING..." until the re-asked running answer lands, the reply clearing only that line). No wire change — the builder was already vendored — so no SEAM entry is owed. Host-verified by ProbeHarness section 246 (8 checks, harness 3378 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the editor chunk's named pieces are now done; previewing a texture from the contents view landed as step 193 (docs/M6-TASK-TEXTURE-PREVIEW.md); the next genuinely workable M6 piece is the next run's call.
- [x] Preview a texture from the object's contents view, step 193 (landed Dec 10, 2026 — docs/M6-TASK-TEXTURE-PREVIEW.md): the step-189 doc's named later chunk — a texture row in an object's contents answered "NOT READABLE" while the same texture in the inventory opened its picture since step 180 — the pure-Kotlin isTaskTextureItem (asset type 0, keyed on the asset type alone, never the folder) + taskContentsRowOpens (a reader kind or a texture — the one rule the renderer and the dispatch share) + the contents panel's row brightness riding it, so a texture row draws bright beside the scripts and notecards and a sound row still draws dim + the activity's contents-dispatch texture arm before the "NOT READABLE" refusal, opening the step-180 preview through taskItemToInventoryItem with its own refusals at once, the contents staying open underneath and BACK returning to it. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 247 (5 checks, harness 3383 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the sound preview from the contents landed as step 194 (docs/M6-TASK-SOUND-PREVIEW.md); the next genuinely workable M6 piece is the next run's call.
- [x] Play a sound from the object's contents view, step 194 (landed Dec 10, 2026 — docs/M6-TASK-SOUND-PREVIEW.md): the step-193 doc's named later chunk — a sound row in an object's contents answered "NOT READABLE" while the same sound in the inventory played since step 181 — the pure-Kotlin isTaskSoundItem (asset type 1, keyed on the asset type alone, never the folder) + taskContentsRowOpens (a reader kind, a texture or a sound — the one rule the renderer and the dispatch share) + the contents panel's row brightness riding it, so a sound row draws bright beside the scripts, notecards and textures + the activity's soundPreviewStatus / soundPreviewStatusError sink pair, routing the preview's writes to the contents view's status line when started from the contents and the inventory view's when started from the inventory + the contents-dispatch sound arm before the "NOT READABLE" refusal, playing the step-181 preview through taskItemToInventoryItem with its own refusals at once, the contents staying open underneath and BACK leaving the sound playing, the inventory's folder-navigation rule. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 248 (3 checks, harness 3386 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — playing / stopping an animation from the contents landed as step 195 (docs/M6-TASK-ANIMATION.md); the next genuinely workable M6 piece is the next run's call.
- [x] Play / stop an animation from the object's contents view, step 195 (landed Dec 10, 2026 — docs/M6-TASK-ANIMATION.md): an animation row in an object's contents answered "NOT READABLE" while the same animation in the inventory played since step 33, and AgentAnimation carries the asset id alone, so no inventory item is needed — the pure-Kotlin isTaskAnimationItem (asset type 20 with a real asset id, keyed on the asset type alone; an assetless animation stays dim, since it could never play) + taskContentsRowOpens (a reader kind, a texture, a sound or a playable animation — the one rule the renderer and the dispatch share) + the contents panel's row brightness riding it + the contents-dispatch animation arm before the "NOT READABLE" refusal, toggling through taskItemToInventoryItem with the status on the contents view's own line (toggleAnimation's fromContents) and play vs stop riding the AvatarAnimation echo, never the tap. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 249 (4 checks, harness 3390 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the contents row's "(PLAYING)" mark landed as step 196 (docs/M6-TASK-ANIMATION-PLAYING.md); the next genuinely workable M6 piece is the next run's call.
- [x] The contents animation row's "(PLAYING)" mark, step 196 (landed Dec 10, 2026 — docs/M6-TASK-ANIMATION-PLAYING.md): the step-195 doc's named later chunk — an animation played from an object's contents left no mark on its row, the status line the only confirmation — the pure-Kotlin isTaskAnimationPlaying (only a playable animation whose asset id the AvatarAnimation echo reports active; a sound/gesture sharing the asset id and an assetless animation never mark) + taskContentsRowLine gaining the echo set + TaskInventoryPanelState carrying playingAnimationIds, the inventory panel's step-33 set + the activity passing its echo set into the contents state, the pixels cache already keying on the whole state so an echo landing redraws the mark. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 250 (3 checks, harness 3393 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — a calling card in the contents opens its resident's profile as step 197 (docs/M6-TASK-CALLING-CARD.md); the next genuinely workable M6 piece is the next run's call.
- [x] Open a resident's profile from a calling card in the object's contents view, step 197 (landed Dec 10, 2026 — docs/M6-TASK-CALLING-CARD.md): a calling-card row in an object's contents answered "NOT READABLE" while the same card in the inventory opened its resident's profile since step 179, and the profile request carries the card's asset id alone, so no inventory item is needed — the pure-Kotlin isTaskCallingCardItem (asset type 2, keyed on the asset type alone) + taskContentsRowOpens (a reader kind, a texture, a sound, a playable animation or a calling card — the one rule the renderer and the dispatch share) + the contents-dispatch calling-card arm before the "NOT READABLE" refusal, opening through taskItemToInventoryItem with the "NO RESIDENT" refusal on the contents view's own line (openCallingCardProfile's fromContents) and the profile drawing over the contents, BACK falling back to it. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 251 (4 checks, harness 3397 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: a snapshot in the contents previews as step 198 (docs/M6-TASK-SNAPSHOT-PREVIEW.md); the next genuinely workable M6 piece is the next run's call.
- [x] Preview a snapshot from the object's contents view, step 198 (landed Dec 10, 2026 — docs/M6-TASK-SNAPSHOT-PREVIEW.md): a snapshot row in an object's contents answered "NOT READABLE" while the same snapshot in the inventory previewed since step 187, and the GetTexture fetch carries the asset id alone, so no inventory item is needed — the pure-Kotlin isTaskSnapshotItem (asset type 15, keyed on the asset type alone) + taskContentsRowOpens (a reader kind, a texture, a sound, a playable animation, a calling card or a snapshot — the one rule the renderer and the dispatch share) + the contents-dispatch snapshot arm before the "NOT READABLE" refusal, opening through taskItemToInventoryItem with its refusals on the preview's own line and the preview drawing over the contents, BACK falling back to it. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 252 (4 checks, harness 3401 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: copying a contents item to inventory lands as step 199 (docs/M6-TASK-COPY.md); unlisted otherwise — the next genuinely workable M6 piece is the next run's call.
- [x] Copy a contents item to inventory, step 199 (landed Dec 10, 2026 — docs/M6-TASK-COPY.md): a landmark, gesture or wearable inside an object could not be used from the contents view and there was no way to take a copy out — the COPY arm in the contents view's free band (lit while armed, rows bright exactly while copyable, cleared on open/close) + canCopyTaskItem gating on the owner mask's COPY bit (MoveTaskInventory would MOVE a no-copy original out of the object, so it refuses "NO COPY PERM" and sends nothing) + Messages.moveTaskInventory (Low 288; SEAM divergence owed, Messages blob 168ad171) + RegionConnect.copyTaskItem to the inventory root, status naming the request since the grid sends no acknowledgement. Host-verified by ProbeHarness section 253 (5 checks, harness 3406 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: the destination-folder picker lands as step 200 (docs/M6-TASK-COPY-DESTINATION.md); unlisted otherwise — the next genuinely workable M6 piece is the next run's call.
- [x] Destination-folder picker for copying a contents item, step 200 (landed Dec 10, 2026 — docs/M6-TASK-COPY-DESTINATION.md): step 199 copied straight to the inventory root, its doc's named missing piece — an armed row tap now picks the item (taskCopyPick gating no-copy first, then no inventory root, both refusing before any picker) and opens the inventory COPY picker's shape ("COPY TO", taskCopyFolders listing every folder and the root as INVENTORY) over the contents view, BACK keeping arm and pick; a folder tap re-resolves the pick against the live contents list (ITEM GONE / NO COPY PERM / OBJECT GONE refuse on the picker's line, picker staying open) and sends copyTaskItem to the tapped folder, status "COPIED <name>" naming the request. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 254 (5 checks, harness 3411 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: the picked-row mark lands as step 201 (docs/M6-TASK-COPY-PICK-MARK.md); unlisted otherwise — the next genuinely workable M6 piece is the next run's call.
- [x] Picked-row "(COPY?)" mark in the contents view, step 201 (landed Dec 10, 2026 — docs/M6-TASK-COPY-PICK-MARK.md): step 200's named missing piece — after BACK from the destination picker the arm and pick stood but no row said which item was picked — isTaskCopyPending (keyed on the item id alone) + taskContentsRowLine reading "NAME (TYPE) (COPY?)" after any " (PLAYING)" + TaskInventoryPanelState.pendingCopyId fed from the standing pick, and disarming COPY now drops the pick so the mark never outlives the arm or resurrects on re-arm. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 255 (4 checks, harness 3415 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: moving a no-copy item out lands as step 202 (docs/M6-TASK-MOVE.md); unlisted otherwise — the next genuinely workable M6 piece is the next run's call.
- [x] Move a no-copy contents item out of the object, step 202 (landed Dec 10, 2026 — docs/M6-TASK-MOVE.md): steps 199–201's named missing piece — a no-copy item could not leave the wearer's own object at all — the MOVE arm beside COPY as a radio (arming one disarms the other and drops its pick), canMoveTaskItem the copy gate's exact complement (a known mask without the COPY bit; a copyable item refuses "USE COPY" because the send would copy, a zero mask "NO MOVE PERM" because unknown is not permission), taskMovePick gating perm before inventory, the shared destination picker titled "MOVE TO" with "LEAVES THE OBJECT - PICK FOLDER" as the confirm shape, the picked row reading " (MOVE?)", and RegionConnect.moveTaskItem on the same MoveTaskInventory Low 288 wire, the send re-resolving the pick against the live contents so a COPY bit gained since the pick refuses instead of copying. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 256 (6 checks, harness 3421 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Delete a contents item outright, step 203 (landed Dec 10, 2026 — docs/M6-TASK-DELETE.md): step 202's named missing piece — no arm removed an item from the object without taking it into inventory — the DELETE arm as the contents band's third button, a radio with COPY/MOVE (the band is thirds now), the inventory delete's two-tap confirm (taskDeleteTap: first tap marks "(DELETE?)", a different row re-targets, second tap on the marked row confirms), no item-perm gate (the grid's object-modify check decides, the flat viewer's shape), and RegionConnect.deleteTaskItem on the vendored trunk's RemoveTaskInventory Low 287, the confirm re-resolving the mark against the live contents so a vanished item refuses instead of sending. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 257 (5 checks, harness 3426 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Refresh a contents list in place, step 204 (landed Dec 10, 2026 — docs/M6-TASK-REFRESH.md): steps 199–203's copy/move/delete sends get no acknowledgement and the row stood until BACK + reopen, losing page and arms — the REFRESH title-row button (the friends list's SEARCH geometry, dimmed while a fetch flies) + the pure-Kotlin taskContentsRefresh decision (NoObject / AlreadyLoading no-op, never a failure mark / Ready) + refreshTaskContents re-asking through requestTaskInventory with the cached list, page and arms standing, refusals in the open path's words. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 258 (5 checks, harness 3431 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Filter a contents list by name or type, step 205 (landed Dec 10, 2026 — docs/M6-TASK-FILTER.md): a prim can hold far more than nine rows a page and paging was the only way to find an item — the FILTER title-row button (the inspector's CONTENTS geometry mirrored, lit while a query stands) opens the VR keyboard on TASK_CONTENTS_FILTER; the pure-Kotlin taskContentsFilter (blank = identity, trimmed case-insensitive substring on name or type label, order kept) drives rows, paging, counts and row dispatch, a second FILTER tap or a blank DONE clears, the title reads matches against total and an empty match reads NO MATCHES, never NO CONTENTS; the query clears on open/close/fresh login and stands across REFRESH. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 259 (6 checks, harness 3437 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it (step-150 doc). Next: unlisted — the next genuinely workable M6 piece is the next run's call.

- [x] Filter the inventory view by name or type, step 206 (landed Dec 10, 2026 — docs/M6-INVENTORY-FILTER.md): step 205's named follow-on, and the view showed only a folder's first nine entries with no paging at all — the FILTER title-row button (contents geometry, lit while a query stands) opens the VR keyboard on INVENTORY_FILTER, PREV/NEXT page the (filtered) entries from the title row's right; the pure-Kotlin inventoryFilter (blank = identity, trimmed case-insensitive substring on name or type label, folders matching name or "Folder", order kept) drives rows, paging, counts and row dispatch, a second FILTER tap or a blank DONE clears, the title reads matches against total and an empty match reads NO MATCHES, never EMPTY FOLDER; the query clears on open, folder navigation, close and fresh login and stands across a fetch landing. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 260 (6 checks, harness 3443 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.

- [x] Filter the mute list by name or kind, step 207 (landed Dec 10, 2026 — docs/M6-MUTE-FILTER.md): step 206's named follow-on, and the list showed only its first nine rows with no paging at all — the FILTER title-row button (inventory geometry, lit while a query stands) opens the VR keyboard on MUTE_LIST_FILTER, PREV/NEXT page the (filtered) rows from the bottom row either side of BACK (the contents view's paging geometry); the pure-Kotlin muteListFilter (blank = identity, trimmed case-insensitive substring on display name or kind label — OBJECT / RESIDENT / GROUP, fallback names included, order kept) drives rows, paging, counts and row dispatch, a second FILTER tap or a blank DONE clears, the title reads matches against total and an empty match reads NO MATCHES, never NOTHING MUTED; the query clears on open, BACK, panel close and fresh login and stands across a detail visit and an unmute. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 261 (6 checks, harness 3449 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Filter the friends list by name or state, step 208 (landed Dec 10, 2026 — docs/M6-FRIENDS-FILTER.md): step 207's named follow-on, and the list showed only its first nine rows with no paging at all — the FILTER / PREV / NEXT band thirds between the rows and the footer (the group-members profile/roles/eject geometry; title row holds ADD/SEARCH, footer holds REMOVE/BACK/RIGHTS) open the VR keyboard on FRIEND_LIST_FILTER and page the (filtered) rows; the pure-Kotlin friendListFilter (blank = identity, trimmed case-insensitive substring on name or state word — ONLINE / OFFLINE, the row's own word checked alone so "online" never matches an offline row, fallback "Resident" included, order kept) drives rows, paging, counts and row dispatch (IM thread, remove arm and rights editor all resolve against the filtered page), a second FILTER tap or a blank DONE clears, the title reads matches against total and an empty match reads NO MATCHES, never NO FRIENDS YET; the query clears on open, BACK, thread open, panel close and fresh login and stands across a rights-editor visit and a removal, arms standing across a filter change. SEARCH stays the people-directory search, distinct from this local FILTER. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 262 (6 checks, harness 3455 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Filter the membership list by name or mark, step 209 (landed Dec 10, 2026 — docs/M6-MEMBERSHIP-FILTER.md): step 208's named follow-on, and up to 70 groups page eight deep — the FILTER title-row button top-left mirroring SEARCH (lit while a query stands) opens the VR keyboard on MEMBERSHIP_FILTER; the pure-Kotlin membershipFilter (blank = identity, trimmed case-insensitive substring on display name or mark word — CHAT only while a session stands, ACTIVE only for the tag, each mark checked alone, order kept) drives rows, paging, counts and row dispatch (the detail opens for the filtered row), a second FILTER tap or a blank DONE clears, the title keeps its exact unfiltered strings and reads matches against total while filtered, and an empty match reads NO MATCHES, never NO GROUPS YET; the query clears on open, BACK, panel close and fresh login and stands across a detail visit, its page clamped against the live list. SEARCH stays the group-directory search, distinct from this local FILTER. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 263 (6 checks, harness 3461 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Filter the IM thread list by name or latest line, step 210 (landed Dec 10, 2026 — docs/M6-IM-FILTER.md): the filter shape's remaining list — step 209's doc called membership the last unfiltered list, but the IM list still showed only its first nine threads with no paging at all — the FILTER / PREV / NEXT band thirds between the rows and the footer (the friends list's geometry; the rects ride ImPanelLayout but the shared hitAt gains no arm, the activity checks them first on the IM list only) open the VR keyboard on IM_LIST_FILTER and page the (filtered) rows; the pure-Kotlin imThreadFilter (blank = identity, trimmed case-insensitive substring on peer name or the latest line's text — the row's preview, ours or theirs, an empty thread by name alone; the unread state is deliberately no filter word, "read" sitting inside "unread") drives rows, paging, counts and row dispatch (the row the wearer sees is the thread that opens), a second FILTER tap or a blank DONE clears, the title reads matches against total and an empty match reads NO MATCHES, never NO IMS YET; the query clears on open, BACK, thread open (the friends rule — BACK from the thread returns to the whole list), panel close and fresh login and stands across a friends-list visit. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 264 (6 checks, harness 3467 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the group session list is the same first-nine shape if it runs long; the next genuinely workable M6 piece is the next run's call.
- [x] Filter the group session list by name or latest line, step 211 (landed Dec 10, 2026 — docs/M6-GROUP-FILTER.md): step 210's named remainder — the group session list was the same first-nine shape, showing only its first nine sessions with no paging at all — the FILTER / PREV / NEXT band thirds between the rows and the INVITES/BACK/MEMBERSHIP footer (the IM list's geometry; the rects ride GroupPanelLayout but the shared hitAt gains no arm, the activity checks them first on the session list only) open the VR keyboard on GROUP_LIST_FILTER and page the (filtered) rows; the pure-Kotlin groupSessionFilter (blank = identity, trimmed case-insensitive substring on display name or the latest line's text — the row's preview, ours or theirs, an empty session by name alone, an unnamed session by its "Group chat" label; the unread state is deliberately no filter word, "read" sitting inside "unread") drives rows, paging, counts and row dispatch (the row the wearer sees is the session that opens), a second FILTER tap or a blank DONE clears, the title reads matches against total and an empty match reads NO MATCHES, never NO GROUPS YET; the query clears on open, BACK, session open (the IM rule — BACK from the session returns to the whole list), panel close and fresh login and stands across INVITES and MEMBERSHIP visits. Every list view now filters. No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 265 (6 checks, harness 3473 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — the next genuinely workable M6 piece is the next run's call.
- [x] Filter the inventory-offer list by sender, item, type or state, step 212 (landed Dec 10, 2026 — docs/M6-OFFER-FILTER.md): steps 207–211 claimed every list filters, but the offer list still showed only its first nine offers though the log keeps twenty, with no paging at all — the FILTER / PREV / NEXT band thirds between the rows and the SAVE/BACK footer (the group list's geometry, clear of SAVE bottom-left of BACK; the rects ride OfferPanelLayout but the shared hitAt gains no arm, the activity checks them first on the offer list only, and SAVE still exports the whole log, its dim guard reading the whole log's count never the page) open the VR keyboard on OFFER_LIST_FILTER and page the (filtered) rows; the pure-Kotlin offerFilter (blank = identity, trimmed case-insensitive substring on sender display name or item name or asset-type label or answer-state word — PENDING / ACCEPTED / DECLINED each checked alone, none sitting inside another unlike read/unread, order kept) drives rows, paging, counts and row dispatch (the row the wearer sees is the offer that opens), a second FILTER tap or a blank DONE clears, the title reads matches against total and an empty match reads NO MATCHES, never NO OFFERS YET; the query clears on open, BACK, panel close and fresh login and stands across a detail visit (the membership/mute rule — answering happens in the detail, so a filtered queue is worked offer by offer, page clamped). No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 266 (6 checks, harness 3479 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: the friend-request and group-invite lists are the same first-nine shape — filter + paging for each is the named remainder.
- [x] Filter the friend-request list by sender, message or state, step 213 (landed Dec 10, 2026 — docs/M6-FRIEND-FILTER.md): step 212's named remainder — the friend-request list showed only its first nine requests though the log keeps twenty, with no paging at all — the FILTER / PREV / NEXT band thirds between the rows and the SAVE/BACK footer (the offer list's geometry, rects on FriendPanelLayout, the shared hitAt gains no arm, the activity checks them first on the friend-request list only, SAVE still exports the whole log, its dim guard reading the whole log's count) open the VR keyboard on FRIEND_REQUEST_FILTER (distinct from step 208's FRIEND_LIST_FILTER, the friends list) and page the (filtered) rows; the pure-Kotlin friendFilter (blank = identity, trimmed case-insensitive substring on sender display name or request message or answer-state word — PENDING / ACCEPTED / DECLINED each checked alone, order kept) drives rows, paging, counts and row dispatch, a second FILTER tap or a blank DONE clears, the title reads matches against total and an empty match reads NO MATCHES, never NO FRIEND REQUESTS YET; the query clears on open, BACK, panel close and fresh login and stands across a detail visit (the offer rule — answering happens in the detail, so a filtered queue is worked request by request, page clamped). No new wire, no trunk file changed, so no SEAM entry is owed. Host-verified by ProbeHarness section 267 (6 checks, harness 3485 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: the group-invite list is the same first-nine shape — filter + paging for it is the named remainder.
- [x] Filter the group-invite list by group, inviter, message or state, step 214 (landed Dec 10, 2026 — docs/M6-GROUP-INVITE-FILTER.md): step 213's named remainder, the last first-nine shape — the group-invite list showed only its first nine invitations though the log keeps twenty, with no paging at all — the FILTER / PREV / NEXT band thirds between the rows and the SAVE/BACK footer (the friend-request list's geometry, rects on GroupInvitePanelLayout, checked in the activity before the shared hitAt, SAVE still exporting the whole log), lit while a query stands, groupInviteFilter blank-identity + case-insensitive resolved-group-name-or-inviter-or-message-or-answer-state substring, each haystack checked alone (an unresolved group has no name haystack, never a UUID; PENDING / ACCEPTED / DECLINED are safe state words), second tap or blank DONE clears, NO MATCHES never NO GROUP INVITES YET, filtered invitations drive paging and row dispatch, query clears on open / BACK / panel close / fresh login and stands across a detail visit so a filtered queue is worked invitation by invitation; opening asks the group-profile lookup for the whole log, not the first nine; keyboard field GROUP_INVITE_FILTER, distinct from GROUP_LIST_FILTER and GROUP_INVITE_NAME — no new wire, no trunk change, so no SEAM entry is owed. Host-verified by ProbeHarness section 268 (6 checks, harness 3491 total). Still owed: first run on a Quest; the Asset Blacklist, per-account and persisted, only if Joe wants it. Next: unlisted — every first-nine list now filters and pages; the next genuinely workable M6 piece is the next run's call. + M6 step 215 (filter the landmark list by name: paging already existed (step 21) but no filter; FILTER full width in the gap between the rows and NEW LANDMARK (the thirds band is NEW LANDMARK's full width and PREV / NEXT already hold the footer), lit while a query stands, landmarkFilter blank-identity + trimmed case-insensitive name substring (the entry carries no region or description, so the name — or its UNNAMED LANDMARK label — is the only haystack, never the item id), second tap or blank DONE clears, NO MATCHES never NO LANDMARKS YET, filtered landmarks drive paging and row dispatch, query clears on open / BACK / panel close / fresh login and stands across a teleport tap (no detail visit; the picker stays open on the narrowed list); keyboard field LANDMARK_LIST_FILTER, distinct from LANDMARK — no new wire, no trunk change, so no SEAM entry is owed — harness section 269, docs/M6-LANDMARK-FILTER.md) + M6 step 216 (filter the teleport-history picker by region/coordinate label: paging already existed (step 60) but no filter; FILTER full width in the gap between the rows and the PREV/BACK/NEXT/SAVE footer, lit while a query stands, teleportHistoryFilter blank-identity + trimmed case-insensitive row-label substring (region + coordinates as the wearer sees them, never the arrival time), second tap or blank DONE clears, NO MATCHES never NO TELEPORTS YET, filtered entries drive paging and row dispatch (a filtered row refills its own destination), SAVE exports the whole history while a filter stands with its dim guard on the whole-log count, query clears on open / BACK / row-tap close / panel close / fresh login; keyboard field TELEPORT_HISTORY_FILTER — no new wire, no trunk change, so no SEAM entry is owed — harness section 270, docs/M6-TELEPORT-HISTORY-FILTER.md) + M6 step 217 (filter the teleport-lure list by sender, message or state: the log keeps twenty but only the first nine showed, with no paging at all, so PREV/NEXT paging landed in the same step; FILTER / PREV / NEXT band thirds between the rows and the BACK footer (the group-invite geometry, rects on LurePanelLayout, checked in the activity before the shared hitAt), lit while a query stands, lureFilter blank-identity + trimmed case-insensitive sender-or-message-or-answer-state substring, each haystack checked alone (PENDING / ACCEPTED / DECLINED are safe state words), second tap or blank DONE clears, NO MATCHES never NO LURES YET, filtered lures drive paging and row dispatch, query clears on open / BACK / panel close / fresh login and stands across a detail visit so a filtered queue is worked lure by lure; keyboard field TELEPORT_LURE_FILTER, distinct from LURE_MESSAGE — no new wire, no trunk change, so no SEAM entry is owed — harness section 271, docs/M6-TELEPORT-LURE-FILTER.md) + M6 step 218 (filter the teleport-request list by sender, message or state: the log keeps twenty but only the first nine showed, with no paging at all, so PREV/NEXT paging landed in the same step; FILTER / PREV / NEXT band thirds between the rows and the BACK footer (the teleport-lure geometry, rects on TeleportRequestPanelLayout, checked in the activity before the shared hitAt), lit while a query stands, teleportRequestFilter blank-identity + trimmed case-insensitive sender-or-message-or-answer-state substring, each haystack checked alone (PENDING / OFFERED / DECLINED are safe state words), second tap or blank DONE clears, NO MATCHES never NO REQUESTS YET, filtered requests drive paging and row dispatch, query clears on open / BACK / panel close / fresh login and stands across a detail visit so a filtered queue is worked request by request; keyboard field TELEPORT_REQUEST_FILTER, distinct from REQUEST_MESSAGE — no new wire, no trunk change, so no SEAM entry is owed — harness section 272, docs/M6-TELEPORT-REQUEST-FILTER.md) + M6 step 219 (filter the group-notices list by subject, sender or date: paging already existed (step 57) but no filter; the band was not free — COMPOSE held it full width and PREV / BACK / NEXT hold the footer — so the band splits into halves, FILTER left / COMPOSE right, lit while a query stands, groupNoticesFilter blank-identity + trimmed case-insensitive subject-or-sender-or-displayed-date substring, each haystack checked alone, no read state exists so no state word rides it and the body is never a haystack, second tap or blank DONE clears, NO MATCHES never NO NOTICES YET, filtered notices drive paging and row dispatch, query clears on open / BACK / panel close / fresh login / group leave and stands across a detail and composer visit so a filtered queue is worked notice by notice; keyboard field GROUP_NOTICES_FILTER, distinct from NOTICE_SUBJECT / NOTICE_BODY — no new wire, no trunk change, so no SEAM entry is owed — harness section 273, docs/M6-GROUP-NOTICES-FILTER.md) + M6 step 220 (filter the group-members list by name, title or status: paging already existed (step 66) but no filter; the band was not free — INVITE held it full width and PREV / BACK / NEXT hold the footer — so the band splits into halves, FILTER left / INVITE right, lit while a query stands, groupMembersFilter blank-identity + trimmed case-insensitive name-or-title-or-status-mark substring, each haystack checked alone (Online / Offline / last seen are safe state words; owner flag and contribution are detail-only, never haystacks), second tap or blank DONE clears, NO MATCHES never NO MEMBERS YET, filtered members drive paging and row dispatch, query clears on open / BACK / panel close / fresh login / group leave and stands across a member-detail, role-picker and invite visit so a filtered list is worked member by member; keyboard field GROUP_MEMBERS_FILTER, distinct from GROUP_INVITE_NAME — no new wire, no trunk change, so no SEAM entry is owed — harness section 274, docs/M6-GROUP-MEMBERS-FILTER.md) + M6 step 221 (filter the objects list by kind, hover text, distance or hidden: paging already existed (step 141, nine a page, up to 300) but no filter; the band was not free — the counts header held it full width, SEARCH holds the title row's right and PREV / BACK / NEXT hold the footer — so the band splits, FILTER the left third / counts header narrowed into the right two-thirds (the Area Search query line keeps the shared headerBand full width), lit while a query stands, objectsFilter blank-identity + trimmed case-insensitive kind-or-hover-text-or-shown-distance-or-HIDDEN-mark substring, each haystack checked alone (Mesh / Sculpt / Prim / Object are safe kind words; the local and full ids are never haystacks, nor are name / owner / description), second tap or blank DONE clears, NO MATCHES never NO OBJECTS YET, filtered objects drive paging and row dispatch, query clears on open / BACK / panel close / fresh login and stands across an inspector and an Area Search visit so a filtered list is worked object by object; keyboard field OBJECTS_FILTER, distinct from the AREA_SEARCH fields — no new wire, no trunk change, so no SEAM entry is owed — harness section 275, docs/M6-OBJECTS-FILTER.md) + M6 step 222 (filter the group-roles list by name, title or members: paging already existed (step 70, nine a page) but no filter; the band was not free — CREATE ROLE held it full width and PREV / BACK / NEXT hold the footer — so the band splits into halves, FILTER left / CREATE ROLE right, lit while a query stands; the old full-width rect survives as bandButton for EDIT POWERS / APPLY (POWERS / POWERS_EDIT, both halves meaning the whole-band action) and the script-question APPLY that borrowed it, so non-LIST behaviour is preserved exactly and PICK treats Filter as inert; groupRolesFilter blank-identity + trimmed case-insensitive name-or-title-or-shown-member-count-"(N)" substring, each haystack checked alone (description / powers / id are detail-only, never haystacks), second tap or blank DONE clears, NO MATCHES never NO ROLES YET and LOADING... unchanged with no list, filtered roles drive paging and row dispatch, query clears on open / BACK / panel close / fresh login / group-gone / group leave and stands across a role-detail, powers, create, pick and powers-edit visit so a filtered list is worked role by role; keyboard field GROUP_ROLES_FILTER, distinct from ROLE_CREATE_NAME / ROLE_NAME / ROLE_TITLE — no new wire, no trunk change, so no SEAM entry is owed — harness section 276, docs/M6-GROUP-ROLES-FILTER.md) + M6 step 223 (filter the group-titles picker by its displayed text: paging already existed (step 134, nine a page) and the band y 0.6641 was wholly free, so FILTER holds it full width, lit while a query stands, on the picker layout's own hitAt (shared by no other panel or mode, so no step-222 shared-rect trap); groupTitlesFilter blank-identity + trimmed case-insensitive substring on the shown title text (the title, or "(NO TITLE)" for a blank one) or the shown "(TITLE)" mark, each haystack checked alone (cross-boundary matches nothing; "(TITLE)" matches the shown row alone, not "(NO TITLE)"; the role id is never a haystack), second tap or blank DONE clears, NO MATCHES never NO TITLES YET and LOADING... unchanged with no list, filtered titles drive paging and row dispatch, query clears on open / BACK / panel close / fresh login / group-gone / group leave and stands across setting a title so a filtered picker is worked title by title; keyboard field GROUP_TITLES_FILTER, distinct from ROLE_TITLE — no new wire, no trunk change, so no SEAM entry is owed — harness section 277, docs/M6-GROUP-TITLES-FILTER.md) + M6 step 224 (filter the attachment-point picker by its displayed label: paging already existed (step 17, 56 rows, seven pages) and the band y 0.6641 was wholly free, so FILTER holds it full width, lit while a query stands, on the picker layout's own hitAt (shared by no other panel or mode, so no step-222 shared-rect trap); attachmentPointFilter blank-identity + trimmed case-insensitive substring on the displayed label (DEFAULT (LAST POINT), the point name, the "(HUD)" mark riding the label; the point id is never a haystack), second tap or blank DONE clears, NO MATCHES for an empty match (the fixed 56-row list never empties unfiltered), filtered points drive paging and row dispatch (picking still wears at the picked point id), query clears on open / BACK / the wear / panel close / fresh login and stands across a refused wear (no sub-visit); keyboard field ATTACHMENT_POINT_FILTER — no new wire, no trunk change, so no SEAM entry is owed — harness section 278, docs/M6-ATTACHMENT-POINT-FILTER.md) + M6 step 225 (filter the give-recipient picker by its displayed label: paging already existed (step 45, nine a page) and the band y 0.6641 was wholly free, so FILTER holds it full width, lit while a query stands, in the picker's own GiveRecipientPanelLayout wrapper — the shared MoveFolderPanelLayout.hitAt / MoveFolderHit are untouched, so the move, copy, task move/copy, notice-attachment and picture pickers keep their exact hits and the band stays no-hit for them (the step-222 shared-hitAt trap avoided by construction); giveRecipientFilter blank-identity + trimmed case-insensitive substring on the displayed label (the name with the distance riding it, so "(12 m)" narrows; the agent id is never a haystack), second tap or blank DONE clears, NO MATCHES for an empty match never NO RESIDENTS NEARBY, filtered recipients drive paging and row dispatch (picking still gives to the picked recipient id), query clears on open / BACK / the give / panel close / fresh login / inventory arm-or-BACK closes and stands across a refused give (no sub-visit); keyboard field GIVE_RECIPIENT_FILTER — no new wire, no trunk change, so no SEAM entry is owed — harness section 279, docs/M6-GIVE-RECIPIENT-FILTER.md) + M6 step 226 (filter the move-folder picker by its displayed label: paging already existed (step 40, nine a page) and the band y 0.6641 was wholly free, so FILTER holds it full width, lit while a query stands, gated to the move mode alone (MoveFolderPanelState.showFilter, default off) behind the move picker's own MoveFolderFilterPanelLayout wrapper — the shared MoveFolderPanelLayout.hitAt / MoveFolderHit and the shared renderer are untouched for the copy, task move/copy, notice-attachment and profile / first-life picture modes, whose pixels and hits stay exact and the band stays no-hit for them (the step-222 shared-hitAt trap avoided by construction); moveFolderFilter blank-identity + trimmed case-insensitive substring on the displayed label (the parent riding a shared name, so "in parent" narrows; the folder id is never a haystack), second tap or blank DONE clears, NO MATCHES for an empty match never NO FOLDERS YET, filtered folders drive paging and row dispatch (picking still moves to the picked folder id), query clears on open / BACK / the move / panel close / fresh login / every picker-closing inventory path and stands across a refused move (no sub-visit); keyboard field MOVE_FOLDER_FILTER — no new wire, no trunk change, so no SEAM entry is owed — harness section 280, docs/M6-MOVE-FOLDER-FILTER.md) + M6 step 227 (filter the copy-folder picker by its displayed label: paging already existed (step 44, nine a page) and the band y 0.6641 was wholly free, so FILTER holds it full width, lit while a query stands, riding the MoveFolderPanelState.showFilter gate (default off, now set by the move and copy pickers alone) behind the copy picker's own CopyFolderFilterPanelLayout wrapper — the shared MoveFolderPanelLayout.hitAt / MoveFolderHit and the shared renderer are untouched for the task move/copy, notice-attachment and profile / first-life picture modes, whose pixels and hits stay exact and the band stays no-hit for them (the step-222 shared-hitAt trap avoided by construction); copyFolderFilter blank-identity + trimmed case-insensitive substring on the displayed label (the parent riding a shared name, so "in parent" narrows; the folder id is never a haystack; the item's own folder stays listed whenever its label matches, so a same-folder duplicate stays reachable), second tap or blank DONE clears, NO MATCHES for an empty match never NO FOLDERS YET, filtered folders drive paging and row dispatch (picking still copies to the picked folder id), query clears on open / BACK / the copy / panel close / fresh login / every picker-closing inventory path and stands across a refused copy (no sub-visit); keyboard field COPY_FOLDER_FILTER — no new wire, no trunk change, so no SEAM entry is owed — harness section 281, docs/M6-COPY-FOLDER-FILTER.md) + M6 step 228 (filter the task move/copy destination picker by its displayed label: paging already existed (step 200, one picker titled MOVE TO or COPY TO by the pending verb, nine a page) and the band y 0.6641 was wholly free, so FILTER holds it full width, lit while a query stands, riding the MoveFolderPanelState.showFilter gate (default off, now set by the move, copy and task destination pickers alone) behind the task picker's own TaskDestinationFilterPanelLayout wrapper — the shared MoveFolderPanelLayout.hitAt / MoveFolderHit and the shared renderer are untouched for the notice-attachment and profile / first-life picture modes, whose pixels and hits stay exact and the band stays no-hit for them (the step-222 shared-hitAt trap avoided by construction); taskDestinationFilter blank-identity + trimmed case-insensitive substring on the displayed label (the parent riding a shared name, so "in parent" narrows; the folder id is never a haystack), second tap or blank DONE clears, NO MATCHES for an empty match never NO FOLDERS YET, filtered folders drive paging and row dispatch (picking still sends to the picked folder id with the pending verb), query clears on open / BACK / the successful move or copy / panel close / fresh login / every picker-closing path and stands across a refused send (no sub-visit, either verb); keyboard field TASK_DESTINATION_FILTER — no new wire, no trunk change, so no SEAM entry is owed — harness section 282, docs/M6-TASK-DESTINATION-FILTER.md) + M6 step 229 (filter the notice-attachment picker by its displayed label: paging already existed (step 62, the open folder's entries, nine a page) and the band y 0.6641 was wholly free, so FILTER holds it full width, lit while a query stands, riding the MoveFolderPanelState.showFilter gate (default off, now set by the move, copy, task destination and notice-attachment pickers alone) behind the picker's own NoticeAttachFilterPanelLayout wrapper — the shared MoveFolderPanelLayout.hitAt / MoveFolderHit and the shared renderer are untouched for the profile / first-life picture modes, whose pixels and hits stay exact and the band stays no-hit for them; noticeAttachFilter blank-identity + trimmed case-insensitive substring on the displayed label (a folder "NAME /", an item "NAME (TYPE)", so "/" and "(type)" narrow; the row id is never a haystack), second tap or blank DONE clears, NO MATCHES for an empty match never EMPTY FOLDER, filtered entries drive paging and row dispatch (a folder row still descends, an item row still attaches its own id), and the sub-visit rule: the query narrows the current folder only and clears on descending (openNoticeAttachFolder, covering the root open), on BACK (which closes the picker — no up-navigation), the item pick, panel close, fresh login and every picker-closing path; keyboard field NOTICE_ATTACH_FILTER — no new wire, no trunk change, so no SEAM entry is owed — harness section 283, docs/M6-GROUP-NOTICE-ATTACH-FILTER.md) + M6 step 230 (filter BOTH profile-picture and first-life-picture pickers by their displayed label: paging already existed (steps 100/101, nine a page over the open folder, opening at Textures/root) and the band y 0.6641 was wholly free, so FILTER holds it full width in both, lit while a query stands, riding the MoveFolderPanelState.showFilter gate (default off, both picture pickers now set it — the last modes to join) behind one shared PictureFilterPanelLayout wrapper — one shared model (same rows/labels/layout/sub-visit, the CLEAR sentinel precedent) but separate query+draft+cursor and keyboard fields PROFILE_PICTURE_FILTER / FIRST_LIFE_PICTURE_FILTER so queries never leak between pickers; pictureFilter blank-identity + trimmed case-insensitive substring on the displayed label (a folder "NAME /", a texture "NAME (Texture)", so "/" and "(texture)" narrow; the row id is never a haystack), the CLEAR PICTURE row filtering by its label like any row ("clear" finds it, other queries hide it until the filter clears — pinning it would break NO MATCHES and the title counts, harness-pinned), second tap or blank DONE clears, NO MATCHES for an empty match never EMPTY FOLDER, filtered rows drive paging and row dispatch (folder descends, texture pictures its own asset id, CLEAR clears), and the sub-visit rule: the query narrows the current folder only and clears on descending (the folder openers, covering the Textures/root open), on BACK (closes the picker, no up-navigation), the successful picture/CLEAR pick, panel close, fresh login (both blocks) and every picker-closing path (all six closing sites per picker), standing across a refused pick/clear — no new wire, no trunk change, so no SEAM entry is owed — harness section 284, docs/M6-PICTURE-PICKER-FILTER.md) + M6 step 231 (filter the Transactions ledger by its displayed row: paging already existed (step 147, nine a page over the ALL / PAYMENTS / RECEIPTS tabs, persisted entries merging in since step 148) but no filter; the band y 0.6641 was not free (the summary strip held it full width), so it splits the objects list's way (step 221) — FILTER the left third lit while a query stands, the summary narrowed into the right two-thirds still reading the tab's unfiltered totals; transactionsFilter blank-identity + trimmed case-insensitive substring on the displayed row text (signed amount, kind word, counterpart name, description, FAILED mark — no id is a haystack), second tap or blank DONE clears, NO MATCHES for an empty match never NO TRANSACTIONS YET, filtered rows drive paging, the query narrows the current tab and stands across a TAB cycle (slices of the same ledger) and clears on open, BACK, panel close and fresh login (both blocks), the view gaining a status line for the prompt/apply line; keyboard field TRANSACTIONS_FILTER, prompt TYPE NAME OR KIND — no new wire, no trunk change, so no SEAM entry is owed — harness section 285, docs/M6-TRANSACTIONS-FILTER.md) + M6 step 232 (page the radar list beyond the nearest nine: nine a page over every resident the plot carries uncapped in both NEARBY and REGION modes while the dots stay capped at sixteen, PREV / NEXT flanking BACK dimmed past their ends, title page past one page, page clamping as residents come and go and resetting on open / RANGE / close / fresh login — no new wire, no trunk change, so no SEAM entry is owed — harness section 286, docs/M6-RADAR-PAGING.md) + M6 step 233 (filter the radar list by its displayed row: the RANGE band halves into FILTER / RANGE with an 8 px gap, FILTER lit while a query stands; radarFilter blank-identity + trimmed case-insensitive substring on the displayed "NAME - 12 M" row (name or Resident fallback + whole-metre distance — the agent id is never a haystack), order kept, filtered residents drive rows / paging / title counts / row + OFFER + REQUEST dispatch while the plot dots and the header count stay unfiltered; second tap or blank DONE clears, NO MATCHES for an empty match never the plot's NO RESIDENTS line, the query stands across a RANGE flip and the OBJECTS / SOUND sub-views (page resets on the flip) and clears on open, every radar-close path, panel close, fresh login (both blocks) and Exit VR; keyboard field RADAR_FILTER, prompt TYPE NAME — no new wire, no trunk change, so no SEAM entry is owed — harness section 287, docs/M6-RADAR-FILTER.md) + M6 step 234 (filter the place-search results by their displayed row: surveyed search-result lists — people/place/event/group are query-driven but place/event also browse unfiltered, chat/IM/group scrollback shares one renderer across three views, script-dialog/question queues show only their head, saved accounts cap at five; place chosen, its browse answer is the unfiltered one and the detail TELEPORT band is free in list view — FILTER full width x0.0469 y0.6641 w0.9062 h0.0859 in that band, lit while query stands; placeSearchFilter blank-identity, trimmed case-insensitive substring on displayed "NAME (DWELL n)" (UNNAMED fallback), parcel id never haystack, order kept, filtered results drive rows/page count/title counts/row+NEXT dispatch while the detail resolves against the whole answer; second tap/blank DONE clears, NO MATCHES vs NO PLACES FOUND, title "SEARCH/BROWSE PLACES (m/t) (p/n)", status FILTER "q": N OF M; query stands across a detail visit and while the reply is out, clears on a new search and wherever the view closes via clearPlaceSearch; keyboard field PLACE_SEARCH_FILTER, prompt TYPE NAME — no new wire, no trunk change, so no SEAM entry is owed — harness section 288, docs/M6-PLACE-FILTER.md) + M6 step 235 (filter the event-search results by their displayed row: step 234's named same-shape follow-on — event browse also answers unfiltered paging nine, and the event panel's detail TELEPORT band is likewise free in list view (rows end y 300, footer y 392, detail four lines in y 48..300) — FILTER full width x0.0469 y0.6641 w0.9062 h0.0859 in that band, lit while query stands; eventSearchFilter blank-identity, trimmed case-insensitive substring on displayed "NAME (date)" (UNNAMED fallback, grid date string verbatim), event id and owner id never haystacks, order kept, filtered results drive rows/page count/title counts/row+NEXT dispatch while the detail resolves against the whole answer; second tap/blank DONE clears, NO MATCHES vs NO EVENTS FOUND, title "SEARCH/BROWSE EVENTS (m/t) (p/n)", status FILTER "q": N OF M; query stands across a detail visit and while the reply is out, clears on a new search and wherever the view closes via clearEventSearch; keyboard field EVENT_SEARCH_FILTER, prompt TYPE NAME — no new wire, no trunk change, so no SEAM entry is owed — harness section 289, docs/M6-EVENT-FILTER.md) + M6 step 236 (filter the group-search results by their displayed row: a directory answer pages nine at a time and narrowing meant a new grid ask — the group panel rows end y 300 and the footer starts y 392, so the band between is free — FILTER full width x0.0469 y0.6641 w0.9062 h0.0859 in that band, lit while query stands; groupSearchFilter blank-identity, trimmed case-insensitive substring on displayed "NAME (n members)" (UNNAMED fallback), transient MEMBER/JOIN?/JOINING marks and group id never haystacks, order kept, filtered results drive rows/page count/title counts/row+NEXT dispatch; second tap/blank DONE clears and drops the join arm, NO MATCHES vs NO GROUPS FOUND, title "SEARCH GROUPS (m/t) (p/n)", status FILTER "q": N OF M; query stands while the reply is out, clears on a new search and wherever the view closes via clearGroupSearch; keyboard field GROUP_SEARCH_FILTER, prompt TYPE NAME — no new wire, no trunk change, so no SEAM entry is owed — harness section 290, docs/M6-GROUP-SEARCH-FILTER.md) + M6 step 237 (filter the people-search results by their displayed row: step 236's named same-shape follow-on — a directory answer pages nine at a time and narrowing meant a new grid ask — the people panel rows end y 300 and the footer starts y 392, so the band between is free — FILTER full width x0.0469 y0.6641 w0.9062 h0.0859 in that band, lit while query stands; peopleSearchFilter blank-identity, trimmed case-insensitive substring on displayed "NAME (online)"/"(offline)" (UNNAMED fallback), FRIEND mark and agent id never haystacks, order kept, filtered results drive rows/page count/title counts/row+NEXT dispatch; second tap/blank DONE clears, NO MATCHES vs NO PEOPLE FOUND, title "SEARCH PEOPLE (m/t) (p/n)", status FILTER "q": N OF M; query stands across a profile visit and while the reply is out, clears on a new search and wherever the view closes via clearPeopleSearch; keyboard field PEOPLE_SEARCH_FILTER, prompt TYPE NAME — no new wire, no trunk change, so no SEAM entry is owed — harness section 291, docs/M6-PEOPLE-SEARCH-FILTER.md) + M6 step 238 (filter the notecard reader by its displayed wrapped lines: a long card pages nine wrapped lines at a time and finding a line meant paging through all of it — the reader lines end y 300 and the footer starts y 392, so the band between is free — FILTER full width x0.0469 y0.6641 w0.9062 h0.0859 in that band, lit while query stands; notecardFilter blank-identity, trimmed case-insensitive substring on the displayed wrapped line (a phrase split across a wrap does not match), order kept, filtered lines drive page count/title counts/NEXT dispatch, page clamp written back in the pixels provider; second tap/blank DONE clears, NO MATCHES vs EMPTY NOTECARD, title "NAME (m/t) (p/n)", status FILTER "q": N OF M; query stands while the fetch is out, clears wherever the reader closes and on every fresh open; keyboard field NOTECARD_FILTER, prompt TYPE TEXT — no new wire, no trunk change, so no SEAM entry is owed — harness section 292, docs/M6-NOTECARD-FILTER.md) + M6 step 239 (filter the script reader by its displayed wrapped lines: a long script pages nine wrapped lines at a time and finding a line meant paging through all of it — its band is not free (RESET left, START/STOP right, badge text centre), so FILTER centres in the run band x0.2891 y0.6406 w0.4219 h0.0625 with 8 px gaps and the badge text moves up into the clear gap between the last text row (ends y 300) and the band (starts y 328) at y 0.60, never overlapping; FILTER lit while query stands; scriptFilter blank-identity, trimmed case-insensitive substring on the displayed wrapped line (a phrase split across a wrap does not match), order kept, filtered lines drive page count/title counts/NEXT dispatch, page clamp written back in the pixels provider; second tap/blank DONE clears, NO MATCHES vs EMPTY SCRIPT, title "NAME (m/t) (p/n)", status FILTER "q": N OF M; query stands while the fetch is out, clears wherever the reader closes and on every fresh open; RESET/START-STOP unchanged; keyboard field SCRIPT_FILTER, prompt TYPE TEXT — no new wire, no trunk change, so no SEAM entry is owed — harness section 293, docs/M6-SCRIPT-FILTER.md) + M6 step 240 (filter the nearby chat log by its displayed lines: the one paging list left unfiltered — fifty lines, eight a page — FILTER in the scrollback row's centre band left half x0.2891 y0.5313 w0.2031 h0.0547 with 8 px gaps, label counts+page centred in the band's right half (title row full, so counts ride the label), a standing filter keeps the row drawn at one page of matches, FILTER lit while query stands; chatLogFilter blank-identity, trimmed case-insensitive substring on ChatLine.describe(), sender id never a haystack, order kept newest-last, matches drive rows/page count/PREV+NEXT/line-tap dispatch, page clamp written back in the pixels provider; second tap/blank DONE clears, NO MATCHES vs NO CHAT YET, label "(m/t) PAGE p/n", status FILTER "q": N OF M; query stands across sub-views and new lines, clears at chat-panel close/fresh open/fresh login; IM thread and group session views do not filter yet, named follow-on; keyboard field CHAT_LOG_FILTER, prompt TYPE TEXT — no new wire, no trunk change, so no SEAM entry is owed — harness section 294, docs/M6-CHAT-LOG-FILTER.md) + M6 step 241 (filter the IM thread and group session scrollback by their displayed lines: step 240's named follow-on, both views in one step — each its own query/draft/cursor/keyboard field (IM_LOG_FILTER / GROUP_LOG_FILTER, zero-rect, 63 cap, prompt TYPE TEXT), FILTER in the same scrollback-row centre-band left-half geometry lit while its query stands, a standing filter keeps the row drawn at one page of matches, label "(m/t) PAGE p/n"; imLogFilter/groupLogFilter blank-identity, trimmed case-insensitive substring on ImLine.describe()/GroupLine.describe(), peer/sender/session/group ids and the group name never haystacks, order kept newest-last, matches drive rows/page count/PREV+NEXT/group line-tap dispatch, page clamp written back in the pixels provider; second tap/blank DONE clears, NO MATCHES vs the empty hint, status FILTER "q": N OF M; query stands across a profile visit, new lines and the keyboard round-trip, clears on BACK from the thread/session and from the list, on every fresh thread/session open (never leaks across correspondents/sessions), when a session closes under it (a mute), at chat-panel close incl. Exit VR, on fresh panel open and on fresh login — no new wire, no trunk change, so no SEAM entry is owed — harness section 295, docs/M6-IM-GROUP-LOG-FILTER.md) + M6 step 242 (filter the Area Search results by their displayed rows: areaSearchFilter blank-identity, trimmed case-insensitive substring per haystack alone on name/kind/hover text/shown distance/(HIDDEN), local/full ids and owner/description never haystacks, order kept nearest-first; FILTER reuses ObjectsPanelLayout.filterButton/countsBand geometry lit while query stands, query line narrowed beside it, header keeps the search's unfiltered total while title "AREA SEARCH (m/t)" + page and status FILTER "q": N OF M count matches, SEARCHING... outranks NO MATCHES while properties land, NO OBJECTS FOUND unfiltered/zero-total; AREA_SEARCH_FILTER zero-rect 63 cap, prompt TYPE NAME, KIND, HOVER TEXT, DISTANCE OR HIDDEN, second tap/blank DONE clears; matches drive rows/page count/PREV+NEXT/row-tap dispatch, page clamp written back in pixels provider; query stands across inspector visit and landing properties, clears on new SEARCH, BACK results-to-form, fresh form open, and clearAreaSearch closes (form BACK, chat-panel close incl. Exit VR, radar close, fresh login; no separate disconnect site) — no new wire, no trunk change, so no SEAM entry is owed — harness section 296, 3694 total, docs/M6-AREA-SEARCH-FILTER.md) + M6 step 262 (login status wraps whole: loginStatusLines wraps the uppercased status at loginStatusMaxChars over the status row + free row under it, replacing the centred 85-char prefix clip so a long login-failure reason reads whole — no new wire, no trunk change, so no SEAM entry is owed — harness section 316, 3896 total, docs/M6-LOGIN-STATUS-WRAP.md) + M6 step 263 (reader titles fit whole: panelTitleScale steps the asset readers' title — notecard, script, texture preview — down a size until the asset name plus page/match counts fits the title row, replacing the 42-char prefix clip that lost the counts on the tail — no new wire, no trunk change, so no SEAM entry is owed — harness section 317, 3906 total, docs/M6-READER-TITLE-FIT.md) + M6 step 264 (inventory titles fit whole: panelTitleScale steps the inventory view's folder title and the attachment-point picker's POINT FOR title down a size until the user name plus count/page fits the title row, replacing the 42-char prefix clip that lost the counts on the tail — no new wire, no trunk change, so no SEAM entry is owed — harness section 318, 3917 total, docs/M6-INVENTORY-TITLE-FIT.md) + M6 step 265 (group/member-name titles fit whole: panelTitleScale steps the role picker's ROLES FOR, the group-titles TITLES FOR and the notice composer's NEW NOTICE titles down until the name plus counts fits the title row, replacing the 42-char prefix clip — no new wire, no trunk change, so no SEAM entry is owed — harness section 319, 3927 total, docs/M6-GROUP-TITLE-FIT.md) + M6 step 266 (conversation titles fit whole: centredTitleScale steps the conversation views' centred peer/group-name title down until it fits the free span between the title row's buttons, replacing the unclipped draw that ran off both edges and under PROFILE/MUTE/LEAVE — no new wire, no trunk change, so no SEAM entry is owed — harness section 320, 3937 total, docs/M6-CONVERSATION-TITLE-FIT.md) + M6 step 267 (group title label fits whole: centredTextScale generalises the centred fit to a base type and steps the group detail's TITLE button label — "TITLE: <title>", the shown title up to 254 chars — down until it fits the button, replacing the unclipped draw that ran off both edges and the panel — no new wire, no trunk change, so no SEAM entry is owed — harness section 321, 3947 total, docs/M6-GROUP-TITLE-LABEL-FIT.md) + M6 step 268 (inventory status line fits whole: centredTextScale steps the inventory view's status down a size until it fits the panel, replacing the centred-prefix clip that lost the destination/recipient on the tail of the two-name confirmations — "MOVED <name> TO <folder>" and its copy/give/wear kin, up to ~137 chars against the 85 status type holds; the move/copy/give pickers' status lines carry only fixed strings plus the capped filter line and stay exact — no new wire, no trunk change, so no SEAM entry is owed — harness section 322, 3957 total, docs/M6-INVENTORY-STATUS-FIT.md) + M6 step 269 (group-titles status line fits whole: centredTextScale steps the title picker's status down a size until it fits the panel, replacing the centred-prefix clip that lost the shown title's tail on "TITLE SET - <title>" — the title up to 254 chars against the 85 status type holds, fitting whole to 170 at scale 1 and clipping only at that floor beyond; the picker's other statuses are fixed strings and stay exact — no new wire, no trunk change, so no SEAM entry is owed — harness section 323, 3967 total, docs/M6-GROUP-TITLES-STATUS-FIT.md) + M6 step 270 (group-roles status line fits whole: centredTextScale steps the roles view's status down a size until it fits the panel, replacing the centred-prefix clip that lost the role name's tail on the delete confirm and the rename/create/delete confirmations — the name up to 254 bytes against the 85 status type holds, fitting whole to 170 at scale 1 and clipping only at that floor beyond; the view's other statuses are fixed or the capped filter line and stay exact — no new wire, no trunk change, so no SEAM entry is owed — harness section 324, 3977 total, docs/M6-GROUP-ROLES-STATUS-FIT.md) + M6 step 271 (group-notices status line fits whole: centredTextScale steps the notices view's status down a size until it fits the panel, replacing the centred-prefix clip that lost the subject's tail on the sent confirmation — the typed subject unbounded against the 85 status type holds, fitting whole to 170 at scale 1 and clipping only at that floor beyond; the view's other statuses are fixed, the capped filter line, or TAKEN/DECLINED plus a 63-char item name and stay exact — no new wire, no trunk change, so no SEAM entry is owed — harness section 325, 3987 total, docs/M6-GROUP-NOTICES-STATUS-FIT.md) + M6 step 272 (group-membership status line fits whole: centredTextScale steps the membership view's status down a size until it fits the panel, replacing the centred-prefix clip that lost the memo's tail on the group-pay apply line — amount, group name and typed memo up to the 254-char cap against the 85 status type holds, fitting whole to 170 at scale 1 and clipping only at that floor beyond; the view's other statuses are fixed or carry only a group name and stay exact — no new wire, no trunk change, so no SEAM entry is owed — harness section 326, 3997 total, docs/M6-GROUP-MEMBERSHIP-STATUS-FIT.md) + M6 step 273 (profile status line fits whole: centredTextScale steps the profile view's status down a size until it fits the panel, replacing the centred-prefix clip that lost the memo's tail on the resident-pay apply line — amount, peer name and typed memo up to the 254-char cap against the 85 status type holds, fitting whole to 170 at scale 1 and clipping only at that floor beyond; the view's other statuses are fixed or carry only a name and stay exact — no new wire, no trunk change, so no SEAM entry is owed — harness section 327, 4007 total, docs/M6-PROFILE-STATUS-FIT.md) + M6 step 274 (teleport status line fits whole: centredTextScale steps the teleport view status down a size until it fits the panel, replacing the centred-prefix clip that lost the failure reason tail — the grid TeleportProgress/TeleportFailed text unbounded and the 108-char landmark send line against the 85 status type holds, fitting whole to 170 at scale 1 and clipping only at that floor beyond; the landmark/place-search/event-search sub-views still clip the same status — no new wire, no trunk change, so no SEAM entry is owed — harness section 328, 4017 total, docs/M6-TELEPORT-STATUS-FIT.md) + M6 step 275 (teleport sub-view status lines fit whole: centredTextScale steps the landmark / place-search / event-search views' shared teleport status down a size until it fits the panel, replacing the centred-prefix clip step 274 left on the sub-views that lost the failure reason tail — the grid TeleportProgress/TeleportFailed text unbounded and the 108-char landmark send line against the 85 status type holds, fitting whole to 170 at scale 1 and clipping only at that floor beyond — no new wire, no trunk change, so no SEAM entry is owed — harness section 329, 4027 total, docs/M6-TELEPORT-SUBVIEW-STATUS-FIT.md) + M6 step 276 (area-search status lines fit whole: centredTextScale steps the area-search form/results shared status down a size until it fits the panel, replacing the centred-prefix clip that lost the typed description's tail — the 127-char description cap inside the SEARCH DESC done line plus scope suffix, ~147 at longest, against the 85 status type holds, fitting whole to 170 at scale 1 and clipping only at that floor beyond; name/owner done lines and the capped filter line fit and stay exact — no new wire, no trunk change, so no SEAM entry is owed — harness section 330, 4037 total, docs/M6-AREA-SEARCH-STATUS-FIT.md) + M6 step 277 (notice-send ATTACHED label fits whole: centredTextScale steps the group-notice composer ATTACHED button label down a size until it fits the 616 px button, replacing the centred-prefix clip at 34 chars that lost the picked item name tail past 24 chars — the name grid-supplied and uncapped in the shell, a 63-char name 73-char label fitting whole at scale 1 holding 102 and clipping only at that floor beyond; remaining unfitted status lines carry only fixed words, 63-capped filters or names inside 85 and stay exact — no new wire, no trunk change, so no SEAM entry is owed — harness section 331, 4047 total, docs/M6-NOTICE-ATTACHED-LABEL-FIT.md) + M6 step 278 (inventory row fits whole: centredTextScale steps each inventory list row down a size until it fits the 928 px list, replacing the prefix clip at 77 chars that lost a 63-char name's type label tail (78 with " (Calling Card)") and its pending mark (88 with " (RENAME?)"), fitting whole to 154 at scale 1 and clipping only at that floor beyond; harness section 332 lives in tools/ProbeHarnessInventoryRow.kt because ProbeHarnessKt hit the JVM class-size limit — no new wire, no trunk change, so no SEAM entry is owed — harness section 332, 4057 total, docs/M6-INVENTORY-ROW-FIT.md)
- [x] Saved-accounts rows fit whole, step 304 (landed Dec 13, 2026 — docs/M6-SAVED-ACCOUNTS-ROW-FIT.md): centredTextScale steps each account row down a size until it fits the 927 px list, replacing the prefix clip at 77 chars that lost a long avatar name's grid tail and its " (FORGET?)" mark, fitting whole to 154 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 358, 4317 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first; group powers / script-question pick stay passed over.
- [x] Group-roles rows fit whole, step 305 (landed Dec 13, 2026 — docs/M6-GROUP-ROLES-ROW-FIT.md): centredTextScale steps each role row down a size until it fits the 927 px list, replacing the prefix clip at 77 chars that lost a long role name's title and member-count tail, fitting whole to 154 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 359, 4327 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first; group powers / script-question pick stay passed over.
- [x] Role-detail NAME / TITLE lines fit whole, step 306 (landed Dec 13, 2026 — docs/M6-GROUP-ROLE-DETAIL-ROW-FIT.md): centredTextScale steps each detail line down a size until it fits the 927 px detail area, replacing the prefix clip at 77 chars that lost a long role name / title tail, fitting whole to 154 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 360, 4337 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — friend-request detail FROM and group-invite detail GROUP / FROM lines still clip the same way; group powers / script-question pick stay passed over.
- [x] Friend / group-invite detail lines fit whole, step 307 (landed Dec 13, 2026 — docs/M6-INVITE-DETAIL-ROW-FIT.md): centredTextScale steps each detail line down a size until it fits the 927 px detail area, replacing the prefix clip at 77 chars that lost a long sender / group name tail, fitting whole to 154 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 361, 4347 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — teleport-lure and teleport-request detail FROM lines still clip the same way; group powers / script-question pick stay passed over.
- [x] Teleport-lure / teleport-request detail lines fit whole, step 308 (landed Dec 13, 2026 — docs/M6-TELEPORT-DETAIL-ROW-FIT.md): centredTextScale steps each detail line down a size until it fits the 927 px detail area, replacing the prefix clip at 77 chars that lost a long sender name tail, fitting whole to 154 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 362, 4357 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — script-dialog and script-question FROM lines and the profile URL line still clip the same way; group powers / script-question pick stay passed over.
- [x] Script-dialog / script-question FROM and profile URL lines fit whole, step 309 (landed Dec 13, 2026 — docs/M6-SCRIPT-PROFILE-DETAIL-ROW-FIT.md): centredTextScale steps each line down a size until it fits the 927 px area, replacing the prefix clip at 77 chars that lost a long object / owner name or URL tail, fitting whole to 154 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 363, 4367 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — profile NAME / PARTNER lines still clip the same way; group powers / script-question pick stay passed over.
- [x] Profile NAME / PARTNER lines fit whole, step 310 (landed Dec 13, 2026 — docs/M6-PROFILE-NAME-ROW-FIT.md): centredTextScale steps each field line down a size until it fits the 768 px span beside the picture box, replacing the prefix clip at 64 chars that lost a long name tail, fitting whole to 128 at scale 1 and clipping only at that floor; the PARTNER label and teal name step down together — no new wire, no trunk change, so no SEAM entry is owed — harness section 364, 4377 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first; group powers / script-question pick stay passed over.
- [x] Chat status / typing lines fit whole, step 311 (landed Dec 13, 2026 — docs/M6-CHAT-STATUS-ROW-FIT.md): centredTextScale steps the shared chat renderer's status and typing lines down a size until they fit the full 1024 px panel, replacing the prefix clip at 85 chars that lost a long embedded group / query / peer name tail in the chat, IM thread and group session views alike, fitting whole to 170 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 365, 4387 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — the IM / group list status lines and the other panels' status lines still clip the same way; group powers / script-question pick stay passed over.
- [x] IM / group list status lines fit whole, step 312 (landed Dec 13, 2026 — docs/M6-LIST-STATUS-ROW-FIT.md): centredTextScale steps each list status line down a size until it fits the full 1024 px panel, replacing the prefix clip at 85 chars that lost a long embedded query / peer / group / export-file name tail, fitting whole to 170 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 366, 4397 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — the other panels' status lines still clip the same way; group powers / script-question pick stay passed over.
- [x] Offer / friend-request status lines fit whole, step 313 (landed Dec 13, 2026 — docs/M6-OFFER-FRIEND-STATUS-ROW-FIT.md): centredTextScale steps each status line down a size until it fits the full 1024 px panel, replacing the prefix clip at 85 chars that lost a long embedded query / export-file name tail, fitting whole to 170 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 367, 4407 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — the other panels' status lines still clip the same way; group powers / script-question pick stay passed over.
- [x] Teleport-lure / teleport-request status lines fit whole, step 314 (landed Dec 13, 2026 — docs/M6-TELEPORT-STATUS-ROW-FIT.md): centredTextScale steps each status line down a size until it fits the full 1024 px panel, replacing the prefix clip at 85 chars that lost a long embedded query / export-file name tail, fitting whole to 170 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 368, 4417 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — the other panels' status lines still clip the same way; group powers / script-question pick stay passed over.
- [x] Mute-list / friend-list status lines fit whole, step 315 (landed Dec 13, 2026 — docs/M6-MUTE-FRIEND-STATUS-ROW-FIT.md): centredTextScale steps each status line down a size until it fits the full 1024 px panel, replacing the prefix clip at 85 chars that lost a long embedded muted-entry / friend name tail, fitting whole to 170 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 369, 4427 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — the other panels' status lines still clip the same way; group powers / script-question pick stay passed over.
- [x] Group-invite / group-members status lines fit whole, step 316 (landed Dec 13, 2026 — docs/M6-GROUP-INVITE-MEMBERS-STATUS-ROW-FIT.md): centredTextScale steps each status line down a size until it fits the full 1024 px panel, replacing the prefix clip at 85 chars that lost a long embedded export-file / query / member name tail, fitting whole to 170 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 370, 4437 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — the other panels' status lines still clip the same way; group powers / script-question pick stay passed over.
- [x] Keyboard / attachment-picker status lines fit whole, step 317 (landed Dec 13, 2026 — docs/M6-KEYBOARD-PICKER-STATUS-ROW-FIT.md): centredTextScale steps each status line down a size until it fits the full 1024 px panel, replacing the prefix clip at 85 chars that lost a long embedded login-result / account / query / item name tail, fitting whole to 170 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 371, 4447 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — the other panels' status lines still clip the same way; group powers / script-question pick stay passed over.
- [x] Radar / script-dialog status lines fit whole, step 318 (landed Dec 13, 2026 — docs/M6-RADAR-SCRIPT-DIALOG-STATUS-ROW-FIT.md): centredTextScale steps each status line down a size until it fits the full 1024 px panel, replacing the prefix clip at 85 chars that lost a long embedded query / resident / message / button / object name tail, fitting whole to 170 at scale 1 and clipping only at that floor — no new wire, no trunk change, so no SEAM entry is owed — harness section 372, 4457 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; Asset Blacklist only if Joe wants. Next: next M6 piece next run's call, survey first — the other panels' status lines still clip the same way; group powers / script-question pick stay passed over.
- [x] Media page script timeout reported, step 453 (landed Dec 17, 2026 — docs/M6-MEDIA-JS-TIMEOUT.md): the standing WebChromeClient gains onJsTimeout, reporting the first timeout per decoder on the panel-else-touch status line and returning false, exactly the platform default, so no behaviour changes and no script content is read — harness section 507, 12 checks, 6024 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: shouldInterceptRequest is the last open decide-things default, or the next M6 piece.
- [x] Media page load offered for interception reported, step 454 (landed Dec 17, 2026 — docs/M6-MEDIA-INTERCEPT-REQUEST.md): the standing WebViewClient gains shouldInterceptRequest, reporting the first present request per decoder on the panel-else-touch status line and returning null, exactly the platform default, so no behaviour changes and nothing about the request is read — the first report is claimed under the decoder's lock and posted to the main thread, the platform asking off it — harness section 508, 13 checks, 6037 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: no open decide-things default remains; the next M6 piece is next run's survey.
- [x] Media page renderer unresponsive reported, step 455 (landed Dec 17, 2026 — docs/M6-MEDIA-RENDER-UNRESPONSIVE.md): the standing page gains a WebViewRenderProcessClient, reporting the first unresponsive call per decoder on the panel-else-touch status line and neither ending nor reading the renderer, so no behaviour changes; the responsive call and the transport client are ignored whole — harness section 509, 13 checks, 6050 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: the next M6 piece is next run's survey.
- [x] Media player info reported, step 456 (landed Dec 17, 2026 — docs/M6-MEDIA-PLAYER-INFO.md): the VIDEO decoder's MediaPlayer gains an info listener, reporting the first info or warning per decoder on the panel-else-touch status line and returning false, so the info is discarded exactly as having no listener discarded it and no behaviour changes; the codes are never read — harness section 510, 13 checks, 6063 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: the next M6 piece is next run's survey.
- [x] Media buffering reported, step 457 (landed Dec 17, 2026 — docs/M6-MEDIA-BUFFERING.md): the VIDEO decoder's MediaPlayer gains a buffering-update listener, reporting the first update per decoder on the panel-else-touch status line; the percent the call carries is never read, stored or shown, and playback is unchanged — harness section 511, 13 checks, 6076 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: the next M6 piece is next run's survey.
- [x] Media video size reported, step 458 (landed Dec 17, 2026 — docs/M6-MEDIA-VIDEO-SIZE.md): the VIDEO decoder's MediaPlayer gains a video-size-changed listener, reporting the first size per decoder on the panel-else-touch status line; the width and height the call carries are never read, stored or shown, and playback is unchanged — harness section 512, 13 checks, 6089 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: the next M6 piece is next run's survey.
- [x] Media timed text reported, step 459 (landed Dec 17, 2026 — docs/M6-MEDIA-TIMED-TEXT.md): the VIDEO decoder's MediaPlayer gains a timed-text listener, reporting the first timed text per decoder on the panel-else-touch status line; the text the call carries is never read, stored or shown, and playback is unchanged — harness section 513, 13 checks, 6102 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: the next M6 piece is next run's survey.
- [x] Media timed metadata reported, step 460 (landed Dec 17, 2026 — docs/M6-MEDIA-TIMED-METADATA.md): the VIDEO decoder's MediaPlayer gains a timed-metadata listener, reporting the first timed metadata per decoder on the panel-else-touch status line; the metadata the call carries is never read, stored or shown, and playback is unchanged — harness section 514, 13 checks, 6115 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: the next M6 piece is next run's survey.
- [x] Media subtitle data reported, step 461 (landed Dec 17, 2026 — docs/M6-MEDIA-SUBTITLE-DATA.md): the VIDEO decoder's MediaPlayer gains a subtitle-data listener, reporting the first subtitle data per decoder on the panel-else-touch status line; the data the call carries is never read, stored or shown, and playback is unchanged — harness section 515, 13 checks, 6128 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: the next M6 piece is next run's survey.
- [x] Media time discontinuity reported, step 462 (landed Dec 17, 2026 — docs/M6-MEDIA-TIME-DISCONTINUITY.md): the VIDEO decoder's MediaPlayer gains a media-time-discontinuity listener, reporting the first discontinuity per decoder on the panel-else-touch status line; the timestamp the call carries is never read, stored or shown, and playback is unchanged — harness section 516, 13 checks, 6141 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: the next M6 piece is next run's survey.
- [x] Media routing change reported, step 463 (landed Dec 17, 2026 — docs/M6-MEDIA-ROUTING-CHANGE.md): the VIDEO decoder's MediaPlayer gains a routing-change listener, reporting the first routing change per decoder on the panel-else-touch status line; the router the call carries is never read, stored or shown, and playback is unchanged — harness section 517, 13 checks, 6154 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: the next M6 piece is next run's survey.
- [x] Media DRM info reported, step 464 (landed Dec 17, 2026 — docs/M6-MEDIA-DRM-INFO.md): the VIDEO decoder's MediaPlayer gains a DRM-info listener, reporting the first DRM info per decoder on the panel-else-touch status line; the info the call carries is never read, stored or shown, no DRM preparation is started, and playback is unchanged — harness section 518, 13 checks, 6167 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: the next M6 piece is next run's survey.
- [x] Media ended reported, step 465 (landed Dec 17, 2026 — docs/M6-MEDIA-ENDED.md): the VIDEO decoder's MediaPlayer completion listener, standing empty, now reports the first ended playback per decoder on the panel-else-touch status line; the call carries no content, the last frame stands, playback is not restarted, and the decoder is not stopped — harness section 519, 13 checks, 6180 total. UNVERIFIED-ON-DEVICE. Still owed: first run on Quest; HOME/reload, Asset Blacklist and downloads only if Joe wants. Next: the next M6 piece is next run's survey.
- [x] Audio stream ended stands, step 466 (landed Dec 17, 2026 — docs/M6-AUDIO-STREAM-ENDED.md): the parcel audio StreamPlayer's completion stood as PAUSED while the plan applies every frame, so a non-looping audio media restarted and looped against its own loop flag; completion now stands ENDED, the per-frame apply cannot restart it, and only a deliberate replay (play asked again), a seek, or a new address clears the end — harness section 520, 13 checks, 6193 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream buffering stands, step 467 (landed Dec 17, 2026 — docs/M6-AUDIO-STREAM-BUFFERING.md): the parcel audio StreamPlayer had no info listener, so a buffering stall stood PLAYING through silence and the per-frame apply could start against it; the stall now stands BUFFERING on the MUSIC row, its end resumes PLAYING, and only a wanted, unended stream stalls — harness section 521, 13 checks, 6206 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream seeking stands, step 468 (landed Dec 17, 2026 — docs/M6-AUDIO-STREAM-SEEKING.md): the parcel audio StreamPlayer's seekTo is asynchronous yet no seek-complete listener stood, so a wanted stream read PLAYING through the seek's silence; a seek now stands SEEKING on the MUSIC row, completion resumes PLAYING (or BUFFERING under a standing stall), and only a wanted, unended stream seeks — harness section 522, 13 checks, 6219 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream error retry, step 469 (landed Dec 17, 2026 — docs/M6-AUDIO-STREAM-ERROR-RETRY.md): the parcel audio StreamPlayer's error stood forever — the per-frame plan reopens only on a new address, so a transient network error silenced the stream until the parcel changed and toggling music off and on did nothing; play asked again after not asking now reopens the same address once, the standing want never retries — harness section 523, 13 checks, 6232 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream unexpected stop stands errored, step 470 (landed Dec 17, 2026 — docs/M6-AUDIO-STREAM-UNEXPECTED-STOP.md): apply()'s IllegalStateException catch stood ERROR but left prepared true and errored false, so the per-frame plan re-applied against the dead player every frame and step 469's deliberate retry never saw it; the catch now stands the error listener's errored state and apply gates on prepared-and-unerrored — harness section 524, 13 checks, 6245 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream seek pending, step 471 (landed Dec 17, 2026 — docs/M6-AUDIO-STREAM-SEEK-PENDING.md): the parcel plan seeks the media whenever the simulator's playback time moves, wanted or not, yet the seek rule ignored an unwanted seek, so play pressed before it completed started against it and read PLAYING through its silence — and pausing mid-seek cleared the flag the same way; a seek issued while paused now stands pending (the flag, not the word), play during it reads SEEKING with the start gated, and only completion, end, error or release clears it — harness section 525, 13 checks, 6258 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream buffering pending, step 472 (landed Dec 17, 2026 — docs/M6-AUDIO-STREAM-BUFFERING-PENDING.md): the buffering rule ignored a stall on an unwanted stream outright, so play pressed before it ended started against it and read PLAYING through its silence — and pausing mid-stall cleared the flag the same way; a stall begun while paused now stands pending (the flag, not the word), play during it reads BUFFERING with the start gated, its end clears the flag wanted or not, and only stall end, stream end, error or release clears it — harness section 526, 13 checks, 6271 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream seek under stall, step 473 (landed Dec 17, 2026 — docs/M6-AUDIO-STREAM-SEEK-UNDER-STALL.md): step 472 gave BUFFERING precedence over SEEKING only one way — a seek issued during a stall flipped the word to SEEKING while the stall still stood; a wanted seek under a standing stall now stands pending (the flag, not the word), BUFFERING stands until the stall ends, then apply surfaces SEEKING until the seek completes — harness section 527, 13 checks, 6284 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream buffering unprepared, step 474 (landed Dec 17, 2026 — docs/M6-AUDIO-STREAM-BUFFERING-UNPREPARED.md): the buffering rule knew ended but not prepared or errored, so a stall reported before prepared overwrote PREPARING with BUFFERING and its end flipped to PLAYING before apply may start, and a stall after an error flipped ERROR to BUFFERING then PLAYING over a dead player; a pre-prepared stall now stands pending (the flag, not the word), a post-error stall is ignored, and the stall-end word flip is gated on prepared — harness section 528, 13 checks, 6297 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream stale callback ignored, step 475 (landed Dec 17, 2026 — docs/M6-AUDIO-STREAM-STALE-CALLBACK.md): steps 466–474 gated each listener on the stream's state but none on which player called, so a queued callback from a player replaced by a new address or the error retry could prepare, end, error, seek or stall its successor — a stale prepared errored the new stream through apply; all five listeners now stand only for the player still current — harness section 529, 13 checks, 6310 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream open failure releases, step 476 (landed Dec 17, 2026 — docs/M6-AUDIO-STREAM-OPEN-FAILURE-RELEASE.md): open()'s catch stood player null and ERROR without releasing the fresh MediaPlayer, so setDataSource or prepareAsync throwing on a bad address leaked a native player nothing could reach, and every error retry leaked another; the created player is now remembered outside the try and reset + released in the catch, which also stands the error listener's state — harness section 530, 13 checks, 6323 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream errored configure, step 477 (landed Dec 18, 2026 — docs/M6-AUDIO-STREAM-ERRORED-CONFIGURE.md): step 470 gated apply() against a dead player, but update()'s per-frame loop/volume touch stood ungated, and the error listener retains the player for the deliberate retry — so every frame after an error configured a player in MediaPlayer's Error state, where only reset and release are valid, an uncaught throw away from crashing the frame instead of standing ERROR; loop and volume now configure only while unerrored, a preparing stream still configures, and the retry's reopened player is configured by the same update() — harness section 531, 13 checks, 6336 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream seek before prepared, step 478 (landed Dec 18, 2026 — docs/M6-AUDIO-STREAM-SEEK-BEFORE-PREPARED.md): seekTo() stood gated whole on prepared, so a seek asked while the stream still prepared — the normal join-a-parcel-mid-media frame, where update() has just opened the address — was discarded, and the plan emits each position once and advances its seek clock regardless, so the media played from the start out of step with the parcel until a new time was commanded; a seek on a standing-but-unprepared stream (preparing, or errored awaiting the deliberate retry) is now held latest-wins and issued on prepared through the standing seeking/pending word, cleared by release, restored across the retry reopen, and dropped when no stream stands — harness section 532, 13 checks, 6349 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream seek while silenced, step 479 (landed Dec 18, 2026 — docs/M6-AUDIO-STREAM-SEEK-WHILE-SILENCED.md): step 478 held a seek asked of a preparing or errored stream, but the plan still asked — and advanced its seek clock — while no media stream stood, so a position commanded with music off or disconnected was dropped by the released player yet never re-asked when the stream stood again, and the media restarted from the beginning out of step with the parcel; the seek is now due, and its clock advanced, only while the stream stands (connected, music on, audio media present), so a silenced position is asked the frame the stream returns — harness section 533, 13 checks, 6362 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream seek reopened, step 480 (landed Dec 18, 2026 — docs/M6-AUDIO-STREAM-SEEK-REOPENED.md): step 479 froze the seek clock while no stream stood, so a position commanded while silenced was re-asked — but the unchanged position never was: music off and on, disconnect and reconnect, or UNLOAD and return release the player, the reopened stream starts from the beginning, and the frozen clock read the standing time as already asked; a ParcelMediaUpdate naming a new address at the same commanded time met the same silence on its fresh player. The clock now resets whenever no stream stands and carries the address it was asked of, so a returning or replaced stream is asked its position while a stream standing throughout still asks each position once — harness section 534, 13 checks, 6375 total. UNVERIFIED-ON-DEVICE.
- [x] Audio stream seek to zero, step 481 (landed Dec 18, 2026 — docs/M6-AUDIO-STREAM-SEEK-TO-ZERO.md): steps 478-480 held, froze and re-asked the parcel media seek, but zero itself was never sought — the due rule required a time past zero while the command table clamps TIME at zero and STOP resets the time to zero, so a TIME to the start or a STOP after a nonzero TIME asked for a rewind the plan never emitted, yet the clock still advanced to zero and never re-asked it; zero is now due on the same stream whose clock last stood nonzero, while a fresh or reopened stream already at zero (clock NaN, or a new address) and zero standing throughout still seek nothing — harness section 535, 13 checks, 6388 total. UNVERIFIED-ON-DEVICE.
- [x] Parcel video seek to zero, step 482 (landed Dec 18, 2026 — docs/M6-PARCEL-VIDEO-SEEK-TO-ZERO.md): step 481 let the parcel audio seek to zero and named its twin — the parcel-video seek in ViewerSession still required a time past zero while the command table clamps TIME at zero and STOP resets the time to zero, so a TIME to the start or a STOP after a nonzero TIME asked for a rewind that never reached the decoder, yet the seek clock still advanced to zero and never re-asked it; zero is now due on the same stream (same address, the clock carrying the address it was asked of) whose clock last stood nonzero, riding the live Seek(0) or the pending seek into Start, while a fresh stream already at zero (clock NaN, or a new address) and zero standing throughout still seek nothing — harness section 536, 13 checks, 6401 total. UNVERIFIED-ON-DEVICE.
- [x] Parcel video seek reopened, step 483 (landed Dec 18, 2026 — docs/M6-PARCEL-VIDEO-SEEK-REOPENED.md): steps 479-480 closed the silenced/reopened seek gaps for parcel audio and step 482 named the video twins — the session asked the parcel-video seek, and advanced its clock, whether or not a stream stood, so music off and on, disconnect and return, candidate gone and back, or a new address at the same commanded time never re-asked the position and the fresh decoder started from the beginning; the seek is now due, and its clock advanced, only while the stream stands (connected, music on, candidate present), the clock resets while no stream stands, a pending seek the fallen or replaced stream never carried is dropped, and a replaced address's seek rides the pending seek into its Start instead of seeking the old decoder — harness section 537, 13 checks, 6414 total. UNVERIFIED-ON-DEVICE.
- [x] Eye readback buffer refuses wrapping extents, step 563 (landed Dec 20, 2026 — docs/M6-EYE-READBACK-BUFFER.md): the stereo renderer's per-eye read-back buffers were sized ByteBuffer.allocateDirect(width * height * 4) in Int over the native swapchain view's extents — 65536x65536 wrapped to zero capacity and 40000x40000 to an undersized positive buffer readPixels filled at the full extent, past-Int.MAX_VALUE bytes wrapped negative inside the constructor; both buffers route through eyeReadbackBuffer (EyeCopyPipeline.kt) whose Long byte count refuses on the require path naming the true count, ordinary extents bit-for-bit — shell-owned only, no trunk change, so no SEAM entry is owed — harness section 617, 8 checks, 7234 total. UNVERIFIED-ON-DEVICE.
- [x] Teleport finish port refuses truncating numbers, step 564 (landed Dec 20, 2026 — docs/M6-TELEPORT-FINISH-PORT.md): parseTeleportFinish read SimPort and CircuitCode with Number.toInt(), which truncates — a Long 2^32+9001 aliased port 9001 the re-enter loop then dials, any Int outside 1..65535 stood as a port, a fractional real dropped its fraction and NaN became 0, and a Long circuit code past 2^32 aliased another circuit; both fields now require an exact Int (integral Long/real in range still reads as before), the port must be 1..65535, and a malformed numeric circuit code refuses the arrival on the existing null path while absent/non-numeric still defaults — shell-owned only, no trunk change, so no SEAM entry is owed — harness section 618, 8 checks, 7242 total. UNVERIFIED-ON-DEVICE.
- [x] Wire int parsers refuse truncating numbers, step 565 (landed Dec 20, 2026 — docs/M6-WIRE-INT-PARSERS.md): the remaining shell Number.toInt() sites step 564 named — InventoryFetch (type/inv_type, the five permission masks the rename writes back whole, flags, sale type/price, creation date, folder type/version), GroupMemberData (member_count, contribution, title index), VrParcelMusic (LocalID, area, prim counts, media size, media bool) — all truncated, so a Long past 2^32 aliased permission bits / a title / a parcel id and the media bool read 2^32 as false; all read through wireIntOrNull now (step 564 exactIntOrNull shared), a malformed number taking the field absent default, integral Long/real in range reading as before, the media bool any finite nonzero — shell-owned only, no trunk change, so no SEAM entry is owed — harness section 619, 8 checks, 7250 total. UNVERIFIED-ON-DEVICE.
- [x] Wire long parsers refuse saturating numbers, step 566 (landed Dec 20, 2026 — docs/M6-WIRE-LONG-PARSERS.md): the remaining shell Number.toLong() sites step 565 named — group powers (default_powers / powers in GroupMemberData) and the TeleportFinish RegionHandle — saturated a real past the Long range (a powers real of 2^63 read as Long.MAX_VALUE, every power bit set), dropped fractions, and read NaN as 0; all read through wireLongOrNull now (integral types sign and all, a real only finite/integral/in range, -2^63 exact, 2^63 refused), a malformed number taking the field absent default, ordinary values bit-for-bit. The survey also bounded the event/place teleport tile math: a global at or past 2^32 m packs region meters past the handle 32-bit half and aliased another region (far past it toLong/toInt saturated), so both targets refuse on their existing malformed path, just-below exact. Int widenings, the StereoFrame budget fraction, and the ledger String.toLong() in its drop-the-line catch left as genuinely safe — shell-owned only, no trunk change, so no SEAM entry is owed — harness section 620, 8 checks, 7258 total. UNVERIFIED-ON-DEVICE.
- [x] Handle packing refuses aliasing coordinates, step 567 (landed Dec 20, 2026 — docs/M6-HANDLE-PACKING.md): the handle-packing survey step 566 named — regionHandleFor packed a map block Int grid coordinates unchecked, so a coordinate at or past 2^24 packed meters past the handle 32-bit half (X aliased coordinate 0, Y ORed into the X half) and a negative coordinate sign-extended across both halves; it refuses outside 0 until 2^24 now, first match still winning, ordinary and boundary coordinates bit-for-bit. The huge global Z: the event target Double Z narrowed to Float infinity past the Float range and neither event nor place target bounded Z, so both refuse past the 4096 m height limit the form and classified/pick teleports already enforce — shell-owned only, no trunk change, so no SEAM entry is owed — harness section 621, 8 checks, 7266 total. UNVERIFIED-ON-DEVICE.
- [x] Double-to-Float narrowings refuse aliasing values, step 568 (landed Dec 20, 2026 — docs/M6-DOUBLE-FLOAT-NARROWING.md): the remaining shell Double-to-Float survey step 567 named — TeleportFinish Location/LookAt narrowed a huge/NaN wire real to a Float infinity/NaN arrival the re-enter loop acts on (a huge finite real/Long to a finite Float far outside the region), a panel-ray aim/panel position past the Float range went NaN and every NaN comparison read false so a NaN hit stood as a click (aim/object-touch laser starts and capture-indicator dots likewise anchored at infinity), classified/pick globals at/past 2^32 moduloed to a plausible local spot, coarse slots outside the wire u8 difference-overflowed and aliased a far resident as near (plotted and followed), and the teleport-history restore rode stored Ints through Float so a coordinate past 2^24 aliased a metre the form then teleports to; all refuse/skip/take the absent default now, ordinary values bit-for-bit. Safe and left alone: follow bearing (atan2 bounded), plate sin/cos, sky-dome unit verts, terrain indices, water angle/time, PBR channel, audio volume, normalised quaternions, rig/touch/sampler positions (steps 545-549), scene head (caller-guarded), environment colours — shell-owned only, no trunk change, so no SEAM entry is owed — harness section 622, 8 checks, 7274 total. UNVERIFIED-ON-DEVICE.
- [x] Float-to-Int conversions refuse saturation, step 569 (landed Dec 20, 2026 — docs/M6-FLOAT-INT-SATURATION.md): the shell Float/Double-to-Int survey — a wire parcel-media TIME infinite or past ~24.8 days saturated Float.toInt() to Int.MAX_VALUE milliseconds and the player seeked to a time never commanded (clock still advancing), the video decoder seek mediaSeekMs saturated roundToInt() the same way aliasing distinct commanded times, teleport-history recording saturated a finite component past the Int range to a destination the arrival never named (persisted, refilled into the teleport form), and a stored NaN audio volume passed coerceIn so the level bars' roundToInt() threw. Both seeks now refuse on their existing null path at 2^31 ms (just below exact, past-the-end still the player's), withArrival records nothing past the Int range (-2^31 exact), and a stored NaN volume reads as the flat default like a missing value; ordinary values bit-for-bit, shell-owned only, no SEAM entry. Harness section 623, 8 checks, 7282 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Object distance refuses guessed metres, step 570 (landed Dec 20, 2026 — docs/M6-OBJECT-DISTANCE.md): the objects list and Area Search computed sqrt(dx*dx+dy*dy+dz*dz) unguarded — a non-finite snapshot or self position made the distance NaN, which the row text read as a guessed "0 m" and the list filter matched as "0 m"; a huge finite separation overflowed the squared sum to infinity and read as saturated 2147483647 m; the candidate sort keyed on the same NaN/infinity. One guarded producer (objectDistanceM: null on no self, non-finite component, or squared-sum overflow — the existing absent-distance path) and one text form (distanceMetresText: null at/past 2^31 m, non-finite, or negative; a huge finite distance still sorts, only its text refuses) now serve both lists, both row texts and both filters; ordinary values bit-for-bit, shell-owned only, no SEAM entry. Harness section 624, 8 checks, 7290 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Tenths conversions refuse saturation, step 571 (landed Dec 20, 2026 — docs/M6-TENTHS-SATURATION.md): the shell tenths conversions (`* 10f` into an Int) left after steps 569-570 — the sit camera offset formatter's offsets are the grid's unbounded AvatarSitResponse wire floats, so a component past ~2.1e8 m saturated roundToInt() to a guessed 214748364.7 (the negative side's abs(Int.MIN_VALUE) stayed negative and broke the text) and past Float.MAX/10 the scaling overflowed to infinity, whose roundToInt() throws on the status line the formatter promises never to crash; and the media volume step's Int tenths saturated on a finite current past ~2.1e8 so a step up wrapped past Int.MAX_VALUE and silenced the face, a huge step count wrapping the same way from an ordinary current. The sit component now reads "?" (the existing absent form) when its tenths do not fit, and the volume step counts tenths in Long (Double past the Float tenths range, the 0..1 clamp deciding by sign); ordinary values bit-for-bit, shell-owned only, no SEAM entry. Harness section 625, 8 checks, 7298 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Ledger amounts refuse Int overflow, step 572 (landed Dec 20, 2026 — docs/M6-LEDGER-AMOUNT-OVERFLOW.md): the Int negation/abs/summation survey over wire money — an outgoing MoneyBalanceReply amount of Int.MIN_VALUE negated to itself so a payment out recorded as a huge negative, abs(Int.MIN_VALUE) stayed negative in the row text ("-L$ -2147483648"), and the earned/spent totals summed in Int so two large settled entries wrapped the summary negative (net likewise). signedAmount and TransactionTotals earned/spent/net are Long now, the wire amount widening before negation and the stored-ledger parser reading toLong() (pre-572 stored Int amounts parse unchanged, past-Int amounts round-trip); ordinary amounts bit-for-bit, shell-owned only, no SEAM entry. Harness section 626, 8 checks, 7306 total. UNVERIFIED-ON-DEVICE; next is the classified/pick position roundToLong saturation survey / first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Classified/pick positions refuse roundToLong saturation, step 573 (landed Dec 20, 2026 — docs/M6-POSITION-ROUND-SATURATION.md): the roundToLong / Double-to-Long saturation survey step 572 named — the classified/pick detail position coordinates are the grid's unbounded wire doubles, so a finite coordinate at or past 2^63 saturated roundToLong() to a guessed 9223372036854775807 m (below -2^63 to Long.MIN_VALUE), distinct wire positions aliasing to one metre while only non-finite coordinates read "-". A coordinate now rounds only inside the Long range (-2^63 <= value < 2^63, the step-566 boundary) and reads "-" outside it, per coordinate; -2^63 itself and the largest Double below 2^63 round exact, ordinary positions bit-for-bit, shell-owned only, no SEAM entry. Safe, left: classified/pick teleports (566-568), event teleport (566-567), wire Long parsers (566), media volume tenths (571), stereo frame budget (trunk constant), vendored DiskByteCache water marks (limit/ratio clamped, trunk-owned). Harness section 627, 8 checks, 7314 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Ledger totals refuse Long overflow, step 574 (landed Dec 20, 2026 — docs/M6-LEDGER-TOTAL-OVERFLOW.md): the Long-width remainder of step 572 — the stored ledger parser round-trips past-Int amounts at full Long width, so two large settled stored entries wrapped the earned/spent Long sum to the opposite sign, negating a stored Long.MIN_VALUE wrapped to itself (spent read negative), abs(Long.MIN_VALUE) stayed negative in the row text, and net (earned - spent) had no guard. Earned/spent now accumulate exact-or-absent (Math.addExact; a side no Long holds is null and the summary reads "-", the other side and count still stand), net is exact-or-absent, and the row magnitude is exact digits; Long.MAX_VALUE alone still totals exact, ordinary bit-for-bit, shell-owned only, no SEAM entry. Safe, left: wire amounts (Int, widened exactly, 572), balanceAfter (display only), pay validation (balance-bounded), stored parser past-Int round-trip (572 deliberate). Harness section 628, 8 checks, 7322 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Viewer time refuses timestamp overflow, step 575 (landed Dec 20, 2026 — docs/M6-VIEWER-TIME-OVERFLOW.md): the multiplication/shift/division/timestamp survey left after steps 565-574 — the simulator viewer's space-time dead reckoning added the grid's unbounded wire Long counter to elapsed wall-clock millis scaled x1000 with no guard on any operation, so a counter near Long.MAX_VALUE wrapped to a huge negative one millisecond after arrival (the scaling and anchor subtraction wrapping at their own extremes), a guessed standing clock where the session reader already has an absent form. Dead reckoning is exact-or-absent now (subtractExact/multiplyExact/addExact; overflow reads null), Long.MAX_VALUE at the anchor and one millisecond below it still exact, ordinary bit-for-bit, shell-owned only, no SEAM entry. Safe, left: page/drop products (list-clamped), percent (clamped/capped), shifts (bounded/range-checked/caller-bounded), division (constant divisors), retry-after additions (wall clock + constant), civil-date arithmetic (Long, overflow-free), media frame packing (559), vendored OggInfo duration scaling (trunk-owned). Harness section 629, 8 checks, 7330 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Export timestamps refuse unnameable years, step 576 (landed Dec 20, 2026 — docs/M6-EXPORT-TIMESTAMP-RANGE.md): the date/time formatting-extremes survey over stored input (substring/index arithmetic and quaternion normalization surveyed first, both guarded) — every plain-text export (chat, IM, group, the three offer logs, teleport history; seven SimpleDateFormat sites) formatted its stored atEpochMs Long unbounded, so a torn or hand-edited store's Long.MIN_VALUE printed as a positive nine-digit BC year with no era, aliasing an AD date, and past-9999 years printed wider than the yyyy the format promises, where the exports already have an absent form ("unknown"). One shared exportTimestampText now formats only AD 1..9999 in the formatter's zone and reads "unknown" otherwise; 0, ordinary stamps (1969 included) and both boundary years bit-for-bit, shell-owned only, no SEAM entry. Safe, left: civil-date formatters (signed year, overflow-free), media position label (display), substring sites (clamped/guarded), quaternion normalization (scaled, finite-checked). Harness section 630, 8 checks, 7338 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Stored UUIDs refuse non-canonical forms, step 577 (landed Dec 20, 2026 — docs/M6-STORED-UUID-CANONICAL.md): the stored-id parsing survey — every on-device store writes ids with UUID.toString (canonical 36-char lowercase) but read them back with UUID.fromString, which accepts short components ("1-1-1-1-1", "0-0-0-0-0" as the zero UUID), uppercase, and a first component wider than eight digits truncated ("123456789-…" reads as "23456789-…"), so a torn or hand-edited field aliased an id the store never held across the chat / IM / group / three offer / ledger stores (twelve sites), where every parser already drops a malformed line. One shared parseStoredUuid now requires exactly the canonical form and throws the IllegalArgumentException each parser drops the line for; canonical ids (zero included) bit-for-bit, shell-owned only, no SEAM entry. Safe, left: wire/login UUID strings (the grid's to name), numeric stored fields (value-exact), base64 fields (decoder-strict). Harness section 631, 8 checks, 7346 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Stored base64 refuses non-canonical forms, step 578 (landed Dec 20, 2026 — docs/M6-STORED-BASE64-CANONICAL.md): the stored-text parsing survey, the remainder step 577 left as "decoder-strict" — it is not: every on-device store writes text (and the offer bucket) with Base64.getEncoder (canonical: padded, unused trailing bits zero) but read them back with Base64.getDecoder, which accepts missing padding ("aGVsbG8" for "hello") and non-zero trailing bits ("QR==" for "A"), and String(bytes, UTF_8), which silently replaces malformed UTF-8 (a lone 0xFF, an overlong encoding) with U+FFFD, so a torn or hand-edited field aliased or invented content across the chat / IM / group / three offer / ledger / teleport-history / saved-account stores, where every parser already drops a malformed line. Shared decodeStoredBase64 (canonical re-encoding must equal the field) + decodeStoredText (strict UTF-8, REPORT) now throw the IllegalArgumentException each parser drops the line for; canonical fields (empty and non-ASCII included) bit-for-bit, shell-owned only, no SEAM entry. Safe, left: wire/login base64 (the grid's to name), numeric/boolean/enum stored fields (strict parsers), stored UUIDs (577). Harness section 632, 8 checks, 7354 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Stored numbers refuse non-canonical forms, step 579 (landed Dec 20, 2026 — docs/M6-STORED-NUMBER-CANONICAL.md): the stored-number parsing survey, the remainder steps 577-578 left as "strict parsers" — they are not: every on-device store writes numbers with Int/Long.toString (canonical decimal: no sign on a positive, no leading zeros, "-0" never) but read them back with toIntOrNull/toLongOrNull (the ledger with the throwing toInt/toLong), which accept "+1000", "01000", "-0", and even non-ASCII decimal digits, so a torn or hand-edited field aliased a value the store never held across the chat / IM / group / three offer / teleport-history / ledger stores (sixteen sites), where every parser already drops a malformed line. Shared parseStoredIntOrNull / parseStoredLongOrNull now require the value's toString to equal the field exactly and read null otherwise (the ledger's empty balance still reads as no balance); canonical fields (zero, negatives, Int/Long extremes included) bit-for-bit, shell-owned only, no SEAM entry. Safe, left: wire/native/user-typed numbers (not this store's to name), boolean/enum stored fields (strict), stored UUIDs (577), stored base64 (578). Harness section 633, 8 checks, 7362 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Native integers refuse non-canonical forms, step 580 (landed Dec 20, 2026 — docs/M6-NATIVE-NUMBER-CANONICAL.md): the native-wire integer survey, the wire twin of step 579's stored numbers: every integer field the JNI side sends is std::to_string (canonical decimal) but the ten NativeXr* parsers read them with toIntOrNull/toLongOrNull, which accept "+5", "007", "-0", and non-ASCII decimal digits, so wire no honest native side sent aliased a view count, a display timestamp, a swapchain format, an engine pointer, a flag mask, or a result code (55 sites). Shared parseNativeIntOrNull / parseNativeLongOrNull now require the value's toString to equal the field exactly and read null otherwise — the malformed/absent form each parser already handles, the empty optional-code field still reading as no code; canonical fields (zero, negatives, Int/Long extremes included) bit-for-bit, shell-owned only, no SEAM entry. Safe, left: native float fields (finite/range-checked, steps 552-554), grid wire/login/user-typed numbers, stored numbers (579). Harness section 634, 8 checks, 7370 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Native floats refuse non-canonical forms, step 581 (landed Dec 20, 2026 — docs/M6-NATIVE-FLOAT-CANONICAL.md): the native-wire float survey, the float twin of step 580's native integers: every float field the JNI side sends is std::to_string (the %f form — optional minus, no leading zeros, exactly six fraction digits) but the frame / sample / face parsers read them with toDoubleOrNull/toFloatOrNull, which accept "0.5", "1", "+1.000000", ".500000", "1e0", hex floats, "1.0f", and padded whitespace, so wire no honest native side sent aliased a head pose, a trigger value, or a face weight (4 sites). Shared parseNativeDoubleOrNull / parseNativeFloatOrNull now require the %f shape exactly and read null otherwise — the malformed form each site already handles, the finite / Float-range checks (steps 552-554) standing behind them; canonical fields (negative zero included) bit-for-bit, and the harness fixtures that spelled native floats in shorthand now spell the wire form, shell-owned only, no SEAM entry. Safe, left: grid wire/login/user-typed numbers, stored numbers (579), native integers (580). Harness section 635, 8 checks, 7378 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Native flags refuse non-canonical forms, step 582 (landed Dec 20, 2026 — docs/M6-NATIVE-FLAG-CANONICAL.md): the native-wire flag survey, the flag twin of steps 580-581: every two-valued flag the JNI side sends is exactly "1" or "0" but the probe / frame / sample parsers read them as field == "1", so "2", "true", "", " 1", or "0.000000" silently aliased false — a real not-render, an invalid gaze / controller / hand / body pose, an unknown extension list — instead of the malformed result every other garbage field produces (the face sample valid flag already refused). Shared parseNativeFlagOrNull now reads "1" / "0" or null, each site routing null to its existing malformed path; canonical flags bit-for-bit, and the harness fixtures that left body-joint validity at the float shorthand now spell "0", shell-owned only, no SEAM entry. Safe, left: tri-state capture flags ("1" / "0" / "" = unknown, documented, never guessed), packed flag masks (557), stored booleans (strict). Harness section 636, 8 checks, 7386 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Native tri-state flags refuse non-canonical forms, step 583 (landed Dec 20, 2026 — docs/M6-NATIVE-TRI-STATE-FLAG-CANONICAL.md): the native-wire tri-state flag survey, the remainder step 582 left documented-unknown, resolvable from the native source: every capture flag the JNI side sends is exactly "1", "0", or "" (unknown / not attempted; flag_string(known, value), created_flag(enabled, created), the face-create forms) but the session attach / sample create / face create parsers read anything else as null too, so "2", "true", " 1", or "01" silently aliased the documented unknown — an unreported eye/hand/body/face capture capability — instead of the malformed result every other garbage field produces. Shared parseNativeTriStateFlagOrNull (wrapper keeps unknown distinct from malformed) now reads "1" / "0" / "" or null at the three parsers, 14 fields, each site routing null to its existing malformed path; canonical flags, unknown included, bit-for-bit, and the two harness fixtures that spelled garbage flags now spell the "" unknown, shell-owned only, no SEAM entry. Safe, left: two-valued flags (582), packed flag masks (557), stored booleans (strict). Harness section 637, 8 checks, 7394 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Login UUIDs refuse non-canonical forms, step 584 (landed Dec 20, 2026 — docs/M6-LOGIN-UUID-CANONICAL.md): the login-reply UUID survey, the grid twin of step 577's stored UUIDs: the grid sends ids in the canonical 36-char lowercase form but the shell's two login parsers (inventory root, buddy list) read them with UUID.fromString, which accepts short components ("1-1-1-1-1"), uppercase, and a first component wider than eight digits, which it truncates, so a malformed reply aliased an inventory root or a buddy the grid never named. Shared parseLoginUuidOrNull now reads the canonical form or null, each site routing null to its existing absent path; canonical ids (zero included) bit-for-bit, shell-owned only, no SEAM entry. Safe, left: trunk-core login/model UUID parses (vendored), stored UUIDs (577). Harness section 638, 8 checks, 7402 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Session/caps UUIDs refuse non-canonical forms, step 585 (landed Dec 20, 2026 — docs/M6-SESSION-CAPS-UUID-CANONICAL.md): the shell UUID parses step 584 left — the session agent id and region-connect session/agent ids (login reply) plus the capability replies' string ids (GetDisplayNames agent id, GroupMemberData group id and member keys) — read with UUID.fromString, which accepts short components ("1-1-1-1-1"), uppercase, and a first component wider than eight digits, which it truncates, so a malformed reply aliased an agent, a session, a resident or a group the grid never named. parseLoginUuidOrNull (584) at the login sites and shared parseCapsUuidOrNull at the caps sites now read the canonical form or null, each site routing null to its existing absent path; canonical ids (zero included) bit-for-bit, already-parsed LLSD uuid elements untouched, shell-owned only, no SEAM entry. Safe, left: trunk-core login/model/LLSD UUID parses (vendored), stored UUIDs (577), login inventory/buddy UUIDs (584). Harness section 639, 8 checks, 7410 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Simulator IPs refuse non-canonical forms, step 586 (landed Dec 20, 2026 — docs/M6-SIM-IP-CANONICAL.md): the simulator-destination survey — the grid names a simulator by dotted IPv4 (login `sim_ip`, TeleportFinish string `SimIP`; binary is four bytes) but the string stood unchecked at both shell gates and the login port with it, while the dial resolves whatever it is handed (hostnames, "127.1", octal "0177.0.0.1", a bare integer), so a malformed reply pointed the circuit at a host the grid never named. Shared parseDottedIpv4OrNull (four decimal octets 0..255, no leading zeros/sign/spaces, ASCII digits) now reads canonical form or null at parseTeleportFinish (refused, session stays) and RegionFacts.fromLogin (null, "no region"), the login port also a real UDP port 1..65535; canonical addresses bit-for-bit, binary form untouched, shell-owned only, no SEAM entry. Safe, left: trunk-core login parse (vendored), CrossedRegion ip (trunk binary), seed capability URLs. Harness section 640, 8 checks, 7418 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Seed capability URLs refuse non-canonical forms, step 587 (landed Dec 20, 2026 — docs/M6-SEED-CAPABILITY-CANONICAL.md): the seed-capability survey step 586 left — the grid hands the seed as an http(s) URL (login `seed_capability`, TeleportFinish `SeedCapability`, CrossedRegion seed) and the shell POSTs the capability list to whatever string it holds, but TeleportFinish read it with toString() (a number/map/list became a "URL") and no shell gate checked the string, so userinfo dialled a host other than the one named first and short/octal/bare-integer hosts resolved through InetAddress aliases. Shared parseSeedCapabilityOrNull (lowercase http/https, lowercase hostname / canonical dotted IPv4 / bracketed IPv6, optional port 1..65535 no leading zeros, / path with valid %HH escapes, no userinfo/fragment/backslash/space) now reads canonical form or the absent "" at parseTeleportFinish, RegionFacts.fromLogin and the crossing construction; canonical seeds bit-for-bit, connect/arrival stands, shell-owned only, no SEAM entry. Safe, left: trunk-core login/CrossedRegion parse (vendored), caps reply per-capability URLs, media/parcel URLs. Harness section 641, 8 checks, 7426 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Caps reply URLs refuse non-canonical forms, step 588 (landed Dec 20, 2026 — docs/M6-CAPS-URL-CANONICAL.md): the caps-reply survey step 587 left — the seed POST answers with bearer per-capability URLs (EventQueueGet, ExtEnvironment, GetMesh2/GetTexture/ViewerAsset, FetchInventoryDescendents2, GetDisplayNames, GroupMemberData, ObjectMedia(+Navigate), Accept/DeclineGroupInvite, ChatSessionRequest) the shell GETs/POSTs as-is, unchecked, so userinfo dialled a host other than the one named first and short/octal/bare-integer hosts resolved through InetAddress aliases. Shared canonicalCapabilities filters the map once where it lands (RegionConnect store + EnvironmentFetch seed variant), keeping only step-587 canonical URLs; a refused URL reads absent to every consumer, canonical entries bit-for-bit, connect stands, shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), media/parcel URLs. Harness section 642, 8 checks, 7434 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Parcel stream URLs refuse local and non-http(s) forms, step 589 (landed Dec 20, 2026 — docs/M6-PARCEL-STREAM-URL.md): the media/parcel survey step 588 left — the parcel's MusicURL/MediaURL is parcel-owner content, music is on by default, and the plan handed it to MediaPlayer.setDataSource unchecked, so a bare path or file:/content: URL opened a local file on the headset. Shared parcelStreamUrlOrNull gates the music plan, the audio media rule, the parcel video rule and the MUSIC row: http/https with a non-empty host and a dialable port, content forms (case, userinfo, fragment, no path) bit-for-bit, a refused URL reading as no stream. Shell-owned only, no SEAM entry. Safe, left: object-media entry URLs, trunk Caps.fetch parse (vendored). Harness section 643, 8 checks, 7442 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Object-media entry URLs refuse local and other schemes, step 590 (landed Dec 20, 2026 — docs/M6-OBJECT-MEDIA-ENTRY-URL.md): the object-media survey step 589 left — the entry is object-owner content, auto-play is on by default, and the trunk maps file: to WEB, so a file:///sdcard/... entry reached a JavaScript-enabled WebView's loadUrl unchecked. Shared objectMediaEntryUrlOrNull gates the plan and the manual PLAY: http/https through step 589's gate plus the self-contained data: page and about:blank step 418 left standing; a refused entry reads like an oversize one (standing impl keeps its previous entry, a new face gets none) and manual PLAY answers NO_URL. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), page subresource loads. Harness section 644, 8 checks, 7450 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse local file/content access, step 591 (landed Dec 20, 2026 — docs/M6-MEDIA-WEBVIEW-LOCAL-ACCESS.md): the page-subresource survey step 590 left — entry and navigation gates refuse local schemes, but the standing media WebView kept the platform file/content access defaults, so an object-owner http(s)/data: page could name local files or content providers as subresources. lockDownLocalAccess disables file access, content access, and both file-URL origin relaxations on the standing WebView (before script is enabled) and the new-window transport; allowed pages load as before. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), mixed content / third-party cookies. Harness section 645, 8 checks, 7458 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse mixed content and third-party cookies, step 592 (landed Dec 20, 2026 — docs/M6-MEDIA-WEBVIEW-NETWORK-PRIVACY.md): the remainder step 591 left — the standing media WebView kept the platform defaults, so an https object-owner page could pull cleartext subresources and embedded third parties could set/read cookies through the wearer's viewer. lockDownNetworkPrivacy pins MIXED_CONTENT_NEVER_ALLOW and refuses third-party cookies on the standing WebView (before script is enabled) and the new-window transport; first-party cookies and http pages load as before. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence. Harness section 646, 8 checks, 7466 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse saved form data and passwords, step 593 (landed Dec 20, 2026 — docs/M6-MEDIA-WEBVIEW-FORM-SAVING.md): the remainder step 592 left — the standing media WebView kept the platform form-saving defaults and the VR keyboard dispatches real key events into it, so text typed into an object-owner page's form could be saved on the headset and suggested back on a later face or page. lockDownFormSaving sets saveFormData/savePassword false on the standing WebView (before script is enabled) and the new-window transport; typing and submitting work as before. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence, geolocation/database switches (default off). Harness section 647, 8 checks, 7474 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse text-selection action-mode menu items, step 602 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-ACTION-MODE.md): the remainder step 598 left — long-press is refused, but text selection can still be reached (double-tap word select, keyboard selection in a field), and its flat action mode offers Share / Web Search / Process Text, flat chrome the wearer cannot dismiss and a path for page or typed text to leave to other apps. lockDownActionModeMenu pins disabledActionModeMenuItems to MENU_ITEM_SHARE or MENU_ITEM_WEB_SEARCH or MENU_ITEM_PROCESS_TEXT (no MENU_ITEM_ALL exists in the platform stub; those three are the whole set) on the standing WebView (before script is enabled) and the new-window transport; selection, taps, drag and typing unchanged. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence. Harness section 656, 8 checks, 7546 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse the platform text classifier, step 603 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-TEXT-CLASSIFIER.md): the remainder step 602 left — the action-mode menu items are gone, but the platform text classifier is a separate reader on the selection path, receiving selected page or typed text with surrounding context to classify entities and suggest actions, outside the page and outside VR. lockDownTextClassifier pins TextClassifier.NO_OP via WebView.setTextClassifier (API 26+, under minSdk 29) on the standing WebView (before script is enabled) and the new-window transport; selection, taps, drag and typing unchanged, no smart-selection suggestions. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence. Harness section 657, 8 checks, 7554 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse platform click sound and haptics, step 604 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-FEEDBACK.md): the remainder steps 598-603 left — the platform view feedback defaults stood, so a laser tap reaching the standing WebView as a synthesised touch could be answered with the platform click sound and a haptic pulse, flat-device feedback for a controller-ray interaction. lockDownFeedback pins isSoundEffectsEnabled and isHapticFeedbackEnabled false on the standing WebView (before script is enabled) and the new-window transport; taps, drag, typing and page audio unchanged. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence. Harness section 658, 8 checks, 7562 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse context click, step 605 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-CONTEXT-CLICK.md): the remainder steps 598-604 left — long-press is refused, but a context click is a separate platform path, and a secondary-button or stylus press can raise the flat context menu over the face texture, chrome the wearer cannot dismiss and a path for page content to leave to other apps. lockDownContextClick pins isContextClickable false and a consuming context-click listener on the standing WebView (before script is enabled) and the new-window transport; taps, drag, typing and selection unchanged. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence. Harness section 659, 8 checks, 7570 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse platform drag-and-drop, step 606 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-DRAG-DROP.md): the remainder steps 598-605 left — a drag started in the page can carry page content out to other apps, and a drop from outside can inject content into the page, neither with a VR surface here. lockDownDragDrop pins a refusing drag listener on the standing WebView (before script is enabled) and the new-window transport; taps, drag-scroll, typing and selection unchanged. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence. Harness section 660, 8 checks, 7578 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse platform darkening, step 607 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-DARKENING.md): the remainder steps 591-606 left — algorithmic darkening / force-dark rode its default, so a headset in dark mode could recolor a light media page its owner never asked to darken, and every resident looking at the face would see colors nobody chose. lockDownDarkening pins setAlgorithmicDarkeningAllowed(false) on API 33+ and FORCE_DARK_OFF below it, on the standing WebView (before script is enabled) and the new-window transport; a page that themes itself dark still does. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence, service-worker registration. Harness section 661, 8 checks, 7586 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews' service workers refuse local access and cache, step 608 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-SERVICE-WORKER.md): the remainder steps 591/595/607 left — a service worker a media page registers runs under its own platform settings object (ServiceWorkerWebSettings via the app-global ServiceWorkerController), which rode its defaults, so file/content access and cached responses through the worker context were paths the page pins never reached. lockDownServiceWorker pins allowFileAccess/allowContentAccess false and cacheMode LOAD_NO_CACHE, on the standing WebView (before script is enabled) and the new-window transport (app-global, idempotent; the two media WebViews are this app's only WebViews); page, script and network loads unchanged. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence, service-worker registration/worker network loads. Harness section 662, 8 checks, 7594 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse web-contents debugging, step 609 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-DEBUGGING.md): the remainder steps 591-608 left — the app-global setWebContentsDebuggingEnabled switch rode its default, so one static flip anywhere in the app would make every object-owner media page, including what the wearer types into it, inspectable over the DevTools protocol. lockDownWebContentsDebugging pins it off on the standing WebView (before script is enabled) and the new-window transport (app-global, idempotent; the two media WebViews are this app's only WebViews); page, script and network loads unchanged. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence, service-worker registration/worker network loads, accessibility services (user-chosen). Harness section 663, 8 checks, 7602 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse fading edges, step 610 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-FADING-EDGES.md): step 599 pinned scrollbars/overscroll off but the vertical/horizontal fading edges and scrollbar fading rode their defaults, so a drag-scroll could paint the platform's faded edge into the face texture. lockDownFadingEdges pins all three off on the standing WebView (before script) and the new-window transport; scrolling unchanged. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence, service-worker registration/worker network loads, accessibility services (user-chosen), text autosizing/initial-focus semantics (layout/typing call). Harness section 664, 8 checks, 7610 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse the default focus highlight, step 611 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-FOCUS-HIGHLIGHT.md): steps 598-610 pinned the flat chrome around a media page but the platform default focus highlight rode its default, and the VR keyboard requestFocus()es the standing WebView so typed keys land in the page field — focus could paint a flat highlight rectangle over the whole face texture. lockDownFocusHighlight pins setDefaultFocusHighlightEnabled(false) on the standing WebView (before script) and the new-window transport; focus, taps and typing unchanged, the page's own :focus styling still draws. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence, service-worker registration/worker loads, accessibility services (user-chosen), text autosizing/initial-focus semantics (layout/typing call). Harness section 665, 8 checks, 7618 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse instance-state saving, step 612 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-STATE-SAVING.md): steps 591-611 pinned the media page's storage, chrome and debugging surfaces but view instance-state saving rode its default, so a hierarchy state freeze could parcel the page's saved state (its history) into the activity bundle — a copy of where the wearer has been on an object owner's page, kept by a path nothing here ever restores (no saveState/restoreState call exists). lockDownStateSaving pins isSaveEnabled and isSaveFromParentEnabled false on the standing WebView (before script) and the new-window transport; the page, its history buttons and typing unchanged. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence, service-worker registration/worker loads, accessibility services (user-chosen), text autosizing/initial-focus semantics (layout/typing call). Harness section 666, 8 checks, 7626 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews filter obscured touches, step 613 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-OBSCURED-TOUCHES.md): steps 591-612 pinned the media page's storage, chrome and debugging surfaces but filterTouchesWhenObscured rode its default (off), so a touch flagged as arriving while the window was obscured — the tapjacking shape — would still reach the object owner's page; the wearer's own taps are synthetic events this source dispatches, carrying no obscured flag. lockDownObscuredTouches pins filtering on for the standing WebView (before script) and the new-window transport; taps, drag-scroll and typing unchanged. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence, service-worker registration/worker loads, accessibility services (user-chosen), text autosizing/initial-focus semantics (layout/typing call). Harness section 667, 8 checks, 7634 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse view-level force dark, step 614 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-FORCE-DARK.md): step 607 pinned the WebSettings darkening switches off but the View-level isForceDarkAllowed rode its default (allowed), a separate platform switch that can let the system darken this view's rendering on a headset in dark mode — recoloring a light page its owner never asked to darken, on a face everyone nearby sees. lockDownForceDark pins it off on the standing WebView (before script) and the new-window transport; a page that themes itself dark still does. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence, service-worker registration/worker loads, accessibility services (user-chosen), text autosizing/initial-focus semantics (layout/typing call). Harness section 668, 8 checks, 7642 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse stylus handwriting, step 615 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-HANDWRITING.md): steps 600/603 kept Autofill and the text classifier out of what the wearer types but automatic stylus handwriting rode its default — on API 34+ a WebView text field supports stylus handwriting by default, so stylus motion in a field can start the platform IME's handwriting mode, strokes read by a recogniser outside the page and outside VR, in a flat mode the wearer cannot see or dismiss; the VR keyboard is the typing path here. lockDownHandwriting pins setAutoHandwritingEnabled(false) (API 33+) on the standing WebView (before script) and the new-window transport; taps, drag-scroll and typing unchanged. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence, service-worker registration/worker loads, accessibility services (user-chosen), text autosizing/initial-focus semantics (layout/typing call). Harness section 669, 8 checks, 7650 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
- [x] Media WebViews refuse nested scrolling, step 616 (landed Dec 21, 2026 — docs/M6-MEDIA-WEBVIEW-NESTED-SCROLLING.md): step 599 pinned the scrollbars and overscroll glow off but nested scrolling rode its default, so a drag-scroll reaching the page's edge could hand its remaining motion to a flat parent view through the nested scrolling protocol — motion the wearer aimed at the page moving chrome outside VR; there is no scrolling parent here, the page is the whole surface. lockDownNestedScrolling pins isNestedScrollingEnabled false on the standing WebView (before script) and the new-window transport; drag-scroll inside the page unchanged. Shell-owned only, no SEAM entry. Safe, left: trunk Caps.fetch parse (vendored), first-party cookie/DOM-storage persistence, service-worker registration/worker loads, accessibility services (user-chosen), text autosizing/initial-focus semantics (layout/typing call). Harness section 670, 8 checks, 7658 total. UNVERIFIED-ON-DEVICE; next is the first Quest run (HOME/reload and Asset Blacklist only if Joe wants; DRM preparation not taken).
