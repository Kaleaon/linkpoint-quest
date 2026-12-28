# XR seam — what this repo consumes, and where it lives

The Quest shell consumes the Linkpoint-Android trunk's XR seam — it
never re-derives its constants. The seam files are vendored
byte-identical in this repo; the harness asserts their git blob SHAs
against the pins below, so drift is caught, not silently absorbed.

## Source

- Repo: `Kaleaon/Linkpoint-Android`
- Head at vendoring: `11b5e5d232e541f457659d74e1d92e80a34f52e5`
  ("feat(water): screen-space refraction — water.mat samples the
  RefractionPass texture (R/D/P)")
- `core/src/main/kotlin/app/linkpoint/core/xr/XrCameraRig.kt`
  — blob `26a37a0aba4e618f3cc382d4d1ffcb2e9cf6e7c4`
  (per-eye lookAt triples + asymmetric projection from runtime FOV,
  z-up SL world, identity looks +X, IPD 0.064 m fallback only)
- `core/src/main/kotlin/app/linkpoint/core/xr/XrSession.kt`
  — blob `b8010b1ca4f4eca57c47635c830f6eabccec4f97`
  (runtime probe + session state machine
  `IDLE -> PROBING -> READY | NO_RUNTIME | ERROR`)

Vendored at: `app/src/main/kotlin/app/linkpoint/core/xr/`

## Login sources (M1 binding)

The login binding vendors the trunk's login flow the same way —
byte-identical, SHA-pinned, re-sync by re-fetch + harness check.

- Repo / head: same trunk head `11b5e5d2` as above.
- `core/src/main/kotlin/app/linkpoint/core/ViewerIdentity.kt`
  — blob `051836206cc913c776c92a7ba587a36d45517e06`
  (channel `Linkpoint Viewer`, fallback version — the shell sends
  its own stamped version instead, see `QuestBuildInfo`)
- `core/src/main/kotlin/app/linkpoint/core/login/Login.kt`
  — blob `ee6803c8418b36e906a6f54630d8fd29c22f7b6b`
  (`LoginClient.login`, `Grid` with custom-grid support,
  `LoginRequest` with `viewerVersion` + `tosAccepted` +
  `criticalRead`; and, M6 step 491, the
  core-login-secrets-never-ride-a-toString rule —
  `LoginRequest` / `LoginResult` override `toString`
  with password, MFA token/hash, device id, session
  ids, circuit code, seed capability and the raw map
  standing redacted — see
  docs/M6-CORE-LOGIN-SECRET-TOSTRING.md)
- `core/src/main/kotlin/app/linkpoint/core/login/XmlRpc.kt`
  — blob `551cc90597eecde8b3994de32e268116a4f06a32`
  (the small XML-RPC slice the login service speaks)
- `core/src/main/kotlin/app/linkpoint/core/model/Models.kt`
  — blob `366e329c629541a41c3c18342462248ebabd27a3`
  (inventory / chat models; the login path needs `InventoryFolder`).
  The blob moved from the trunk's `c11d76ec…` Dec 6, 2026 (M6 step 41):
  `InventoryItem` now also carries the full U-22 record (creator /
  owner / group ids, the five permission masks, GroupOwned, sale
  type / price, creation date), all defaulted, ported from
  linkpoint-base — the android trunk's item carries only the identity
  fields — so the `UpdateInventoryItem` rename writes the item's real
  permissions back instead of zeros; same divergence class as the
  step-16 port, until a trunk re-vendor brings it in. The blob moved
  again Dec 7, 2026 (M6 step 66): the file now also carries
  `GroupMember` (id, contribution, online status, powers, title,
  owner), ported from linkpoint-base — the android trunk carries no
  group-member model — same divergence class as the step-16 port.
  New blob `bc3438043481af994c09245f3d34bd2b860bf82c`. The blob
  moved again Dec 7, 2026 (M6 step 70): the file now also
  carries `GroupRole` (id, name, title, description, powers,
  memberCount), ported from linkpoint-base — the android trunk
  carries no group-role model — same divergence class as the
  step-16 port. New blob
  `9a1c5bf79019c4395c3a908ea9b26f688067a7f5`. The blob moved
  again Dec 8, 2026 (M6 step 134): the file now also carries
  `GroupTitleChoice` (title, roleId, selected), ported from
  linkpoint-base — the android trunk carries no titles model —
  same divergence class as the step-16 port. New blob
  `00a2b75a266314a274ab33774ddc4537661eda10`. The blob moved
  again Dec 10, 2026 (M6 step 188): `assetTypeLabelFor` now
  also carries `15 -> "Snapshot"` — the step-187 doc's named
  gap, so a snapshot row reads "(Snapshot)" instead of
  "(Item)". The table is shell-maintained in this vendored
  copy: the android trunk at head `df950a1` carries no
  `assetTypeLabelFor` at all (verified by grep), so there is
  no trunk entry to port from — a future trunk re-vendor must
  preserve the label. New blob
  `53f8f2b969995acab389f45ba4a462cb17908ebd`.
- `core/src/main/kotlin/app/linkpoint/core/net/Http.kt`
  — blob `e091cf977fa1d775cae31c6a04ef2f47867ce40f`
  (`Http` interface + `UrlConnectionHttp` over `java.net`;
  and, M6 step 489, the
  address-parse-failure-never-carries-the-address rule —
  a fixed failure word, no parser text, no cause — see
  docs/M6-HTTP-ADDRESS-FAILURE.md)

Vendored at: `app/src/main/kotlin/app/linkpoint/core/` (same
paths as the trunk). The harness asserts all five blob SHAs.

**Correction (Dec 3, 2026):** an earlier version of this doc said
the trunk's `buildParams` hardcodes `agree_to_tos` /
`read_critical` to true. That was true of the older trunk the
first M1 run read locally, but at the pinned head `11b5e5d2` the
trunk's `LoginRequest` carries `tosAccepted` / `criticalRead` and
`buildParams` asserts them from the request — the hardcoded
default is gone. This shell's binding maps the user's real
checkboxes into those fields; the rule "never hardcoded true"
still holds on the shell side, and the harness checks the wire
(`agree_to_tos` 0/1 follows the checkboxes).

## Native loader (M1 loader step)

The native probe is shell code against the Khronos OpenXR 1.x
spec — not trunk-vendored, so no blob pin; the pin is the SDK
version instead.

- OpenXR SDK **1.1.65** (`KhronosGroup/OpenXR-SDK-Source`
  release-1.1.65): headers + Android loader AAR
  `org.khronos.openxr:openxr_loader_for_android:1.1.65` (see
  `gradle/libs.versions.toml`). The Gradle build links the AAR's
  prefab `OpenXR::openxr_loader`; without the SDK the CMake step
  builds the honest no-runtime stub (`LINKPOINT_QUEST_HAVE_OPENXR`
  undefined). Never bump the pin without re-running the NDK
  compile check in `hidden_files/verify.sh`.
- Native sources: `app/src/main/cpp/xr_probe.h` / `xr_probe.cpp`
  (extension enumeration + instance + HMD system, real/stub
  two-build pattern mirroring the oculus shell's probe),
  `xr_probe_jni.cpp` (one JNI call, `String[7]` wire format —
  see `docs/NATIVE-LOADER.md`), `xr_session.h` / `xr_session.cpp`
  (instance with `XR_KHR_vulkan_enable2` + Vulkan instance/device
  via the enable2 helpers + `xrCreateSession` + begin/end/detach,
  same two-build pattern), `xr_session_jni.cpp` (four JNI calls,
  `String[7]` attach / `String[4]` calls — see
  `docs/M2-SESSION-ATTACH.md`), `xr_swapchain.h` / `xr_swapchain.cpp`
  (one swapchain per `PRIMARY_STEREO` view, format picked from the
  runtime's list, acquire / wait / release, same two-build pattern;
  borrows the session via `xr_session_handles()` in `xr_session.h`,
  and the session cleanup destroys the swapchains first),
  `xr_swapchain_jni.cpp` (five JNI calls, `String[4 + 4 * viewCount]`
  create / `String[4]` calls — see `docs/M2-SWAPCHAIN.md`),
  `CMakeLists.txt`
  (`libquest_xr`, Gradle `externalNativeBuild`; links `vulkan`
  only in the real build). Copy side: `app/src/main/cpp/xr_copy.h`
  / `xr_copy.cpp` (pure format/swizzle/validation helpers + the
  real staging-buffer copy on the session's Vulkan device, cached
  command pool + staging buffer + fence; `destroy_xr_copy()`),
  `xr_copy_jni.cpp` (one JNI call, `String[3]` wire: kind /
  reason / vkResult — see `docs/M2-COPY.md`),
  `xr_session.h` gains `XrVulkanHandles` +
  `xr_session_vulkan_handles()` (session instance / physical
  device / device / queue, cached queue via `vkGetDeviceQueue`;
  session cleanup calls `destroy_xr_copy()` after destroying
  the swapchains, before `vkDestroyDevice`) and
  `xr_swapchain.h/.cpp` gain `SwapchainViewFacts` +
  `xr_swapchain_view()` (the view's extent + format for the
  copy's validation).
- Kotlin side: `quest/xr/NativeXrProbe.kt` (`XrLoaderFacts`,
  `XrLoaderBridge`, `parseNativeProbe`, `NativeXrProbe` over the
  trunk `XrRuntimeProbe`) + `quest/xr/JniXrLoaderBridge.kt`
  (loads `libquest_xr.so`, degrades to loader-missing when it is
  absent). The eye-tracking permission is a platform fact
  (`com.oculus.permission.EYE_TRACKING`, Meta docs — see the
  manifest + `docs/NATIVE-LOADER.md`), read by the activity at
  probe time, not by native code. Session side:
  `quest/xr/NativeXrSession.kt` (`XrSessionAttachFacts`,
  `XrSessionBridge`, `parseNativeAttach` /
  `parseNativeSessionCall`, `NativeXrSession`) +
  `quest/xr/JniXrSessionBridge.kt` (same library, same degrade) +
  `QuestVrSession` attach/begin/end wiring behind the trunk graph
  (failed attach leaves READY; failed native begin never claims
  SESSION_RUNNING). The attach instance enables `XR_KHR_vulkan_enable2`
  plus the capture extensions the runtime offers — eye gaze
  (`XR_EXT_eye_gaze_interaction`), hand tracking
  (`XR_EXT_hand_tracking`), body tracking (`XR_FB_body_tracking`)
  — and reports each one's support flag (M3 capture seams,
  docs/M3-CAPTURE.md; the JNI attach wire is `String[13]`).
  Swapchain side:
  `quest/xr/NativeXrSwapchain.kt` (`XrSwapchainFacts` /
  `XrSwapchainView`, `XrSwapchainBridge`, `parseNativeSwapchains` /
  `parseNativeSwapchainCall`, `NativeXrSwapchain`,
  `SwapchainEyeImagesAdapter`) +
  `quest/xr/JniXrSwapchainBridge.kt` (same library, same degrade) +
  `quest/xr/StereoFrustum.kt` (pure-Kotlin frustum recovery from the
  rig's projection matrix — no Filament, no native code) +
  the `SwapchainEyeImages` hook on `StereoFrameDriver.renderFrame`
  + `QuestVrSession` create/destroy wiring (failed create detaches
  and leaves READY; end destroys the swapchains before the detach).
  The swapchain image handle for the native copy step is
  `xr_swapchain_image_handle` (`xr_swapchain.h/.cpp`, JNI
  `nativeImageHandleRaw`, `NativeXrSwapchain.imageHandle` — 0 when
  none, never a fake handle). Copy side:
  `quest/xr/NativeXrCopy.kt` (`XrCopyFacts` / `XrCopyBridge`,
  `parseNativeCopy`, `NativeXrCopy`) +
  `quest/xr/JniXrCopyBridge.kt` (same library, same degrade) +
  `quest/render/EyeCopyPipeline.kt` (`EyeReadbackSource`,
  `EyeCopyPipeline` — copies both eyes, one failure never hides
  the other) + the driver's `StereoFrameCopy` /
  `renderFrameWithCopy` + the renderer's `readbackEnabled` /
  `issueReadback` / `waitForReadbacks` / `finishFrame` (see
  `docs/M2-COPY.md`). Filament 1.81.0 `readPixels` facts the copy
  relies on: called within a frame (after `beginFrame`, before
  `endFrame`), typically after `render()`; callback fires on the
  main thread, typically after multiple frames — this step waits
  on a `Fence` instead (FLUSH, 100 ms); the colour texture needs
  `TextureUsage::BLIT_SRC`; "intended for debugging and testing.
  It will impact performance significantly" — the copy is an
  interim host-staging path, not the final one. The nested
  `Texture.PixelBufferDescriptor` is `@Deprecated` in 1.81.0 —
  the top-level `com.google.android.filament.PixelBufferDescriptor`
  is used instead.

## Rules

1. These two files are copied byte-identical from the trunk. Do not
   edit them in this repo — a seam change lands in the trunk (or in
   linkpoint-base, when the seam moves there) first, then is
   re-vendored here with the pins above updated.
2. The Filament XR frame contract comes from the same trunk work and
   is consumed the same way when M2 lands it.
   **Correction (Dec 3, 2026):** checked at trunk main head
   `e5839404` — the trunk's `core/xr` still contains only the two
   files above (blob SHAs unchanged), and there is NO Filament XR
   frame contract file in the trunk. The trunk's stereo work is the
   flat world's stereoscopic preview. The M2 frame driver
   (`quest/xr/StereoFrame.kt`, docs/M2-STEREO.md) is therefore
   shell-owned code built on the two vendored seam files, not a
   vendored contract; if the trunk later lands a frame contract,
   this driver is re-checked against it before being replaced.
   **Renderer correction (Dec 3, 2026):** the M2 Filament renderer
   (`quest/render/FilamentStereoRenderer.kt`, docs/M2-FILAMENT.md)
   is likewise shell-owned — no trunk frame contract exists to
   consume. It pins Filament **1.81.0**, the trunk's current pin
   (read off Linkpoint-Android remote main this run; the local
   android-seed still says 1.53.4 and is stale), and consumes the
   trunk only for the sky colour (`Lighting` default) and the rig
   projection it inverts via `StereoFrustum`. The native copy from
   the renderer's offscreen targets into the runtime-owned swapchain
   images is a native step, not a Filament one — Filament 1.81.0
   documents no Vulkan path for importing a runtime `VkImage`.
   **Zero-copy correction (Dec 4, 2026):** the no-import finding
   stands in its narrow form, but the zero-copy route does not
   import: it runs the Engine on the session's Vulkan device via a
   `VulkanPlatform` subclass + `VulkanSharedContext` and hands the
   runtime's swapchains to Filament as a custom `SwapChain`
   (`SwapChainBundle` + `acquire`/`present` overrides) — the
   documented external-swapchain path (docs/M2-ZEROCOPY.md). Two
   packaging facts the platform step established: Filament 1.81.0's
   released native include tree does NOT ship `bluevk/BlueVK.h`
   (the 3-line shim in `app/src/main/cpp/filament-shim/` supplies
   the Vulkan types it needs), and the filament-android AAR ships
   no C++ static libs — the Gradle/CMake link comes from the
   extracted android-native tgz via `FILAMENT_NATIVE_DIR`.
   **Zero-copy part 2 (Dec 4, 2026, docs/M2-ZEROCOPY-PART2.md):**
   the Engine is created on the platform and the renderer renders
   straight into the XR images (copy path retired to fallback).
   Two facts the Engine step established, verified against the
   1.81.0 AAR on the dev VM (classes.jar via javap; arm64
   `libfilament-jni.so` via `nm -D`): (a) the Java API offers no
   public custom-platform path — `Engine.Builder` has no
   `platform()` and `Platform` is package-private abstract — so
   the wrap is reflection over the private `Engine(long, Config)`
   constructor (fails loudly if Filament changes it); (b) the
   **single-copy rule**: the Engine MUST be created by the code in
   `libfilament-jni.so`, never a second statically-linked Filament
   copy, because the Java renderer creates entities through the
   JNI copy's `utils::EntityManager` singleton. CMake links
   `libfilament-jni.so` FIRST, then the static archives, so the
   Builder symbols resolve to the JNI copy; the platform subclass
   still links `libbackend.a` (its vtable is not exported from the
   JNI `.so`) and is safe because it is only touched through
   virtual calls by the JNI-copy Engine and touches no Filament
   singletons. `FILAMENT_JNI_DIR` (the dir holding the AAR's
   extracted `jni/<abi>/libfilament-jni.so`) is the second native
   dir the Gradle build passes; unset means the stubs.
3. The gaze → LookAt core surface does NOT live in the seam yet: it
   lands in linkpoint-base commonMain first, and this shell consumes
   it (docs/EYE-TRACKING.md).
4. The trunk login flow consumed by the M1 binding is
   `LoginClient.login` (`core/login/Login.kt` in the trunk):
   `LoginRequest(grid, username, password, start, mfaToken, mfaHash,
   deviceId, viewerVersion, tosAccepted, criticalRead)`. The
   binding (`quest/login/TrunkCoreLogin.kt`) maps the shell's real
   checkbox choices and stamped version into it, never the trunk
   fallback version. The same byte-identical rule as (1) covers
   the five login files above.

## World-sync sources (M2 world sync)

The world sync vendors the trunk's scene data types and geometry
upload the same way — byte-identical, SHA-pinned, re-sync by
re-fetch + harness check. Trunk head: `e5839404`
("feat(water): per-eye refraction pass for the stereoscopic
preview").

- `core/src/main/kotlin/app/linkpoint/core/scene/PrimVolume.kt`
  — blob `60d059b526da129074bb780cd05edb3e4c96f55c`
  (`MeshFace` / `PrimMesh` / `PrimVolume.build`)
- `core/src/main/kotlin/app/linkpoint/core/scene/Objects.kt`
  — blob `ffc80a755d9d01df01683022876b45b7a068c875`
  (`PrimParams` / `SimObject` / `ObjectChange`).
  Diverged Dec 16, 2026 (M6 step 408 —
  docs/M6-MEDIA-GROUP-PERMS.md): `SimObject`
  also carries `groupId` (the object's group,
  from ObjectPropertiesFamily /
  ObjectProperties; ObjectUpdate carries none),
  which neither trunk carries yet — quest-first
  until a trunk re-vendor brings it in. Was
  byte-identical at `7f950566…`.
- `core/src/main/kotlin/app/linkpoint/core/scene/Math.kt`
  — blob `db1c125cd75eb940db82198c8d18eac5b29a13a5`
  (`Vec3` / `Quat`)
- `core/src/main/kotlin/app/linkpoint/core/scene/TextureEntry.kt`
  — blob `831bfba9840021e5aea13454370851a84f6bac84`
  (`FaceAppearance` / `TextureEntry`)
- `core/src/main/kotlin/app/linkpoint/core/scene/LightParams.kt`
  — blob `906aa1181e1267bf2b0758c8792250770f1390a3`
  (`LightParams` / `LightImageParams`)
- `core/src/main/kotlin/app/linkpoint/core/scene/Particles.kt`
  — blob `90a7e20aa8767bbad8331c7f4bc224c9df8e1d61`
  (`ParticleParams` / `ParticleEmitter`)
- `core/src/main/kotlin/app/linkpoint/core/scene/ObjectMedia.kt`
  — blob `acbbb16a3a750dcb1ef5876d27ea0f41b50b0f1d`
  (`MediaEntry` / `ObjectMedia`)
- `core/src/main/kotlin/app/linkpoint/core/scene/MediaPlayback.kt`
  — blob `bfef08417058aa745ac563d7295fba73fa9c69e4`
  (`ObjectMediaPlayback` — the permission constants
  `ObjectMedia` references)
- `core/src/main/kotlin/app/linkpoint/core/scene/DynamicPrimEffects.kt`
  — blob `cb724ac35073b6cdabc5d88d2f798ef1e339eb9f`
  (`FlexibleParams` / `TextureAnimParams`)
- `core/src/main/kotlin/app/linkpoint/core/llsd/Llsd.kt`
  — blob `7742de48e54c515a163b1c8963024716f6051f13`
  (`ObjectMedia`'s LLSD helpers)
- `core/src/main/kotlin/app/linkpoint/core/llsd/LlsdBinary.kt`
  — blob `cb5b896043111ac82df657755f9b3c7445767588`
- `app/src/main/kotlin/app/linkpoint/viewer/world/Geometry.kt`
  — blob `24954de187616d994e424f87767b710251b10457`
  (`GpuFace` / `Geometry.upload` / `Geometry.transform`; the
  head version also carries mirror/rigged upload helpers the
  sync does not call — `mirrorFace` is unused by the trunk's
  `WorldRenderer` too). Re-vendored at trunk head `98b61e9e`
  (docs/M3-RENDER-CORE.md): `packVertices` pools its
  `SurfaceOrientation` scratch through the new
  `NativeBufferPool` instead of allocating five direct buffers
  per mesh/skin update; the renderer releases the pooled slabs
  at teardown via `Geometry.releaseScratchBuffers()`.

Vendored at: `app/src/main/kotlin/app/linkpoint/core/` and
`app/src/main/kotlin/app/linkpoint/viewer/world/` (same paths as
the trunk). The harness asserts all eleven blob SHAs.

Assets (same trunk head, compiled `.filamat` — the trunk's
matc 1.81.0 build):

- `app/src/main/assets/materials/prim.filamat`
  — blob `b68fee75b349caa13cbc380e63c6bfa26382f4ec`
- `app/src/main/assets/materials/prim_blend.filamat`
  — blob `b3307cf69ab35fa1627c1c4a289c53c0d192c310`

**Materials NOT vendored (Dec 4, 2026):** the trunk's
`viewer/world/Materials.kt` at head e5839404 is the full PBR /
water / lit / terrain / sky / particle system (571 lines,
12+ materials, `ResolvedPbr` / `SpotProjector` / `TextureSlot` /
`TextureTransform` / `WaterPrimRender` /
`MobileMaterialCompiler`) — its closure is a vendor project of
its own. The sync needs only the unlit prim path, so the shell
owns a minimal loader (`quest/render/WorldMaterials.kt`) with
the trunk's `face()` parameter contract verbatim and the
trunk's `Lighting` defaults. The full Materials vendor lands
with the terrain / water / lit-material steps that need those
materials.

**Sync discipline pins (trunk head e5839404):** draw distance
128 m and 1000 objects max (`WorldRenderOptimization`
`DEFAULT_DRAW_DISTANCE_METERS` /
`DEFAULT_DRAWN_OBJECTS`); 40 builds per sync
(`WorldRenderer.MAX_CREATE_PER_SYNC`); 500 ms re-sync
interval; the signature field order in `WorldSync.signature`;
the avatar constant `0x41564154`. The sync itself
(`quest/render/WorldSync.kt`) is shell-owned pure Kotlin over
the vendored types — the trunk's `syncObjects` also runs the
avatar renderer, frustum culler, mesh LOD, water prims, and
HUDs, none of which the shell has yet; see
docs/M2-WORLD-SYNC.md for the follow-up list.

## Session-feed sources (M2 session feed)

The session feed vendors the trunk's scene store and the wire
layer its `process(Received)` path needs — byte-identical,
SHA-pinned, re-sync by re-fetch + harness check. Trunk head:
`e5839404` (same head as the world sync; verified unchanged
Dec 4, 2026 — the remote main head read this run).

- `core/src/main/kotlin/app/linkpoint/core/scene/SceneStore.kt`
  — blob `b3c61f41401cde9cf4330fc56db706b6ca075d25`.
  Diverged Dec 16, 2026 (M6 step 408):
  `applyObjectOwnership` lands owner/group
  answers (pending for not-yet-known objects,
  preserved across a Full replacement, which
  carries neither) beside the trunk's
  `applyObjectOwner` — quest-first, same
  divergence class as Objects.kt above. Was
  byte-identical at `9017d9e3…`.
  (the region's objects as the simulator described them:
  `process(Received)` → `ObjectChange`s, `worldTransform` /
  `root` / `members` / `relativeTransform` /
  `attachmentRoot`, avatar appearance / animation state,
  pending media, material overrides)
- `core/src/main/kotlin/app/linkpoint/core/scene/ObjectDecoder.kt`
  — blob `ef9ccce0834bbaab14ecead4fa71c44907681285`
  (ObjectUpdate / Compressed / Cached / Terse / Kill decoding
  into `ObjectChange`s; layouts follow the official message
  template and libopenmetaverse)
- `core/src/main/kotlin/app/linkpoint/core/scene/AvatarAppearance.kt`
  — blob `9746945b82370875f47ddd3f899432c56cf2e272`
  (`AvatarAppearanceState` / `AvatarAppearanceResolver` —
  the per-avatar texture-entry merge the store applies)
- `core/src/main/kotlin/app/linkpoint/core/scene/GltfMaterial.kt`
  — blob `45df5f9fc70fed27612d398df44b4b1860507849`
  (the glTF material types the store's overrides need:
  `MaterialOverride` / `OverridePayload` / `MAX_TES`)
- `core/src/main/kotlin/app/linkpoint/core/scene/AttachmentPoint.kt`
  — blob `4a679771f4e21a49789ca330b52ad2da8726e7af`
  (`AttachmentPoint.fromState` — the state-byte → point map
  the decoder applies)
- `core/src/main/kotlin/app/linkpoint/core/net/Wire.kt`
  — blob `8dc4b32fb04fbd7a72b307cb7135e3dcaab3ad51`
  (`Msg` ids, `Packet` / `PacketCodec` / `PacketFlags`,
  `WireReader` / `WireWriter`, `AgentControl`). The blob
  moved from the trunk's `ba88bf43…` Dec 5, 2026 (M6 step
  16): the file now also carries `Msg.AgentWearablesUpdate`
  (Low 382), ported from linkpoint-base — the android trunk
  has no 382 id, so this file diverges from the trunk pin
  by that one line until a trunk re-vendor brings it in.
  The blob moved again Dec 6, 2026 (M6 step 41): the file
  now also carries `Msg.UpdateInventoryItem` (Low 266),
  ported from linkpoint-base — the android trunk has no 266
  id — same divergence class as the step-16 port. The blob
  moved again Dec 6, 2026 (M6 step 44): the file now also
  carries `Msg.CopyInventoryItem` (Low 269), ported from
  linkpoint-base — the android trunk has no 269 id — same
  divergence class as the step-16 port. The blob moved
  again Dec 6, 2026 (M6 step 54): the file's
  `Msg.LeaveGroupRequest` / `Msg.LeaveGroupReply` are
  corrected 393/394 → 347/348 — the trunk's numbers were
  wrong (the template leaves 393/394 unassigned; the
  template's own group block runs 340–352 and
  linkpoint-base ports it, and Lumiya's SLMessageFactory
  keys prove 347/348 — docs/M6-GROUP-LEAVE.md). The
  builder body and the reply decode were already
  field-for-field right; only the numbers moved. The blob
  moved again Dec 7, 2026 (M6 step 64): the file now also
  carries `Msg.SetGroupAcceptNotices` (Low 370), ported
  from linkpoint-base — the android trunk has no 370 id —
  same divergence class as the step-16 port. New blob
  `f27a16dcf3438f1d8d441e6b8ef9089f3ab170f4`. The blob moved
  again Dec 7, 2026 (M6 step 66): the file now also carries
  `Msg.GroupMembersRequest` (Low 366) /
  `Msg.GroupMembersReply` (Low 367), ported from
  linkpoint-base — the android trunk carries neither id —
  same divergence class as the step-16 port. New blob
  `85acd7c713b2e2ab2308a06f2764ab36c1293713`. The blob moved
  again Dec 7, 2026 (M6 step 69): the file now also carries
  `Msg.EjectGroupMemberRequest` (Low 345) /
  `Msg.EjectGroupMemberReply` (Low 346), ported from
  linkpoint-base — the android trunk carries neither id —
  same divergence class as the step-16 port. New blob
  `32254f1e0957f66f581774e4a71c1af8b2dbf83c`. The blob moved
  again Dec 7, 2026 (M6 step 70): the file now also carries
  `Msg.GroupRoleDataRequest` (Low 371) /
  `Msg.GroupRoleDataReply` (Low 372), ported from
  linkpoint-base — the android trunk carries neither id —
  same divergence class as the step-16 port. New blob
  `4231f645ca580fbb6880490d92ee1ea0771923bc`. The blob moved
  again Dec 7, 2026 (M6 step 72): the file now also carries
  `Msg.GroupRoleChanges` (Low 342), ported from
  linkpoint-base — the android trunk carries no 342 id —
  same divergence class as the step-16 port. New blob
  `c37e7bf277089875a0e047589e786242fde433fa`. The blob moved
  again Dec 7, 2026 (M6 step 73): the file now also carries
  `Msg.GroupRoleUpdate` (Low 378), ported from
  linkpoint-base — the android trunk carries no 378 id —
  same divergence class as the step-16 port. New blob
  `f5b3539e75a5d8fc704860022a9e73b1c25bfcd7`. The blob moved
  again Dec 7, 2026 (M6 step 88): the file now also carries
  `Msg.ChangeUserRights` (Low 321), ported from
  linkpoint-base — the android trunk carries the 320 id
  (`Msg.GrantUserRights`) but no 321 id — same divergence
  class as the step-16 port. New blob
  `04911742f1c87518cdfda33f18c50ee2d46764f9`. The blob moved
  again Dec 8, 2026 (M6 step 104): the file's directory run
  is corrected — the trunk's numbers were wrong (a phantom
  `DirPeopleQuery = low(36)` stole DirPeopleReply's number
  and shifted the run +1; proven three ways in
  docs/M6-FRIEND-ADD-BY-NAME.md — base Wire.kt, Lumiya's
  message classes, the SL wiki layouts): `DirFindQuery`
  Low 31 added; `DirPeopleReply` 37 → 36, `DirEventsReply`
  39 → 37, `DirGroupsReply` 41 → 38, `DirClassifiedQuery`
  42 → 39, `DirClassifiedReply` 43 → 41,
  `AvatarClassifiedReply` 44 → 42,
  `ClassifiedInfoRequest` / `Reply` / `Update` 45 / 46 / 47
  → 43 / 44 / 45; the phantom `DirPeopleQuery` /
  `DirEventsQuery` / `DirGroupsQuery` removed;
  `ClassifiedDelete` corrected 48 → 46. The decode arms
  were already field-for-field right; only the numbers
  moved. New blob
  `1477ede68d9cf863a2cf8e6a1e5ca507ed29a7ab`. The blob moved
  again Dec 8, 2026 (M6 step 117): the file now also carries
  `Msg.JoinGroupRequest` (Low 343) / `Msg.JoinGroupReply`
  (Low 344), ported from linkpoint-base — the android trunk
  carries neither id — same divergence class as the step-16
  port. New blob
  `08a3b20c6d9f932306538d16a92d8eda90b686c9`. The blob moved
  again Dec 8, 2026 (M6 step 120): the file now also carries
  `Msg.ParcelInfoRequest` (Low 54) / `Msg.ParcelInfoReply`
  (Low 55), ported from the template — the android trunk
  carries neither id — same divergence class as the step-16
  port. New blob
  `ef3f1502e571d497dbbe075f07d1ac5876f7bd49`. The blob moved
  again Dec 8, 2026 (M6 step 121): the file now also carries
  `Msg.EventInfoRequest` (Low 179) / `Msg.EventInfoReply`
  (Low 180), ported from the template — the android trunk
  carries neither id — same divergence class as the step-16
  port. New blob
  `df4ef8fb4304b1b1c0b592942dd30734dc36c4da`. The blob moved
  again Dec 8, 2026 (M6 step 134): the file now also carries
  `Msg.GroupTitlesRequest` (Low 375) / `Msg.GroupTitlesReply`
  (Low 376) / `Msg.GroupTitleUpdate` (Low 377), ported from
  linkpoint-base — the android trunk carries none of the three
  ids — same divergence class as the step-16 port. New blob
  `62c83ff8c9805d40df17459160aa677d38954912`. The blob moved
  again Dec 8, 2026 (M6 step 151): the file now also carries
  `Msg.InviteGroupRequest` (Low 349) /
  `Msg.InviteGroupResponse` (Low 350), ported from
  linkpoint-base — the android trunk carries neither id —
  same divergence class as the step-16 port. New blob
  `c6dfcd31d75c3fadd7905f2b6e984d67f00e6dab`.
- `core/src/main/kotlin/app/linkpoint/core/net/Circuit.kt`
  — blob `ea11bc736314ca2d48af995d051414dc0f5b449b`
  (`Received` — the one-line raw-message type the store
  consumes — plus the UDP circuit itself: sequence numbers,
  reliable delivery, ping replies, duplicate suppression)
- `core/src/main/kotlin/app/linkpoint/core/net/Messages.kt`
  — blob `b9492b82c93c477db30ed234f661be487a72fc64`
  (M6 step 492: `Incoming.CrossedRegion` overrides
  `toString` with its seed capability standing
  redacted — see docs/M6-CROSSING-SECRET-TOSTRING.md;
  the pin line had lagged the harness pin
  `c5a017bd…` and now stands at the current blob)
  (message builders incl. `Outgoing` and
  `Messages.completePingCheck`, which the circuit calls;
  its model imports resolve against the already-vendored
  `Models.kt` — the trunk's `Models.kt` blob at this head is
  unchanged, `366e329c…`). The blob moved from the trunk's
  `089b730a…` Dec 5, 2026 (M6 step 16): the file now also
  carries `WearableEntry` + `Incoming.AgentWearablesUpdate`
  + its decode arm, ported field-for-field from
  linkpoint-base — the android trunk parses no inbound
  `AgentWearablesUpdate`, so this file diverges from the
  trunk pin by that port until a trunk re-vendor brings it
  in. The blob moved again Dec 6, 2026 (M6 step 24): the file
  now also carries `objectGrabUpdate` (Low 118), ported
  field-for-field from linkpoint-base — the android trunk
  carries no builder for it — and `objectGrab` takes the real
  grab offset (default zero, so the touch's call is
  unchanged); same divergence class as the step-16 port.
  The blob moved again Dec 6, 2026 (M6 step 40): the file's
  `moveInventoryItem` (Low 268) now sends Stamp=false —
  the trunk's builder sent true, and the template's own
  comment ("should the server re-timestamp?"),
  linkpoint-base's port and LibreMetaverse's
  `InventoryManager.MoveItem` all send false — a one-bool
  correction, same divergence class, until a trunk
  re-vendor brings it in. The blob moved again Dec 6, 2026
  (M6 step 41): the file now also carries `uuidCrc` +
  `itemCrc` + `updateInventoryItem` (Low 266), ported
  field-for-field from linkpoint-base — the android trunk
  carries no builder for it — same divergence class as the
  step-16 port. The blob moved again Dec 6, 2026 (M6 step
  44): the file now also carries `copyInventoryItem` (Low
  269), ported field-for-field from linkpoint-base — the
  android trunk carries no builder for it — same divergence
  class as the step-16 port. The blob moved again Dec 6,
  2026 (M6 step 50): the file now also carries
  `terminateFriendship` (Low 300) +
  `Incoming.FriendshipTerminated` + its decode arm, ported
  field-for-field from linkpoint-base — the android trunk
  carries no builder for it and parses no inbound
  TerminateFriendship — same divergence class as the
  step-16 port. The blob moved again Dec 7, 2026 (M6 step
  59): the file's `moneyTransferRequest` now also carries
  the `flags` byte (default 0, the resident gift — the
  base's parameter order, `transactionType, flags,
  description`), ported field-for-field from
  linkpoint-base — the android trunk carries no flags
  parameter, so a group gift (DEST_GROUP, 2) had no wire
  — same divergence class as the step-16 port. The blob
  moved again Dec 7, 2026 (M6 step 64): the file now also
  carries `setGroupAcceptNotices` (Low 370), ported
  field-for-field from linkpoint-base — the android trunk
  carries no builder for it — same divergence class as
  the step-16 port. New blob
  `a105b7ed014a0d2bf10e433c2e6fe25d078a85d3`. The blob moved
  again Dec 7, 2026 (M6 step 66): the file now also carries
  `groupMembersRequest` (Low 366) +
  `Incoming.GroupMembersData` + its decode arm, ported
  field-for-field from linkpoint-base — the android trunk
  carries no builder for it and parses no inbound
  GroupMembersReply — same divergence class as the step-16
  port. New blob
  `5a84b43d8706dc8a6b5f4bc15e2c2148964d3475`. The blob moved
  again Dec 7, 2026 (M6 step 69): the file now also carries
  `ejectGroupMemberRequest` (Low 345) +
  `Incoming.GroupMemberEjected` + its decode arm, ported
  field-for-field from linkpoint-base — the android trunk
  carries no builder for it and parses no inbound
  EjectGroupMemberReply — same divergence class as the
  step-16 port. New blob
  `b2428a2b4b79d0f2e10dab9b421bbd9516f95a64`. The blob moved
  again Dec 7, 2026 (M6 step 70): the file now also carries
  `groupRoleDataRequest` (Low 371) +
  `Incoming.GroupRolesData` + its decode arm, ported
  field-for-field from linkpoint-base — the android trunk
  carries no builder for it and parses no inbound
  GroupRoleDataReply — same divergence class as the
  step-16 port. New blob
  `aa5dea761e35efacda4f7a31cf3ed533a2fd36c0`. The blob moved
  again Dec 7, 2026 (M6 step 72): the file now also carries
  `GroupRoleChange` + `groupRoleChanges` (Low 342), ported
  field-for-field from linkpoint-base — the android trunk
  carries no builder for it — same divergence class as the
  step-16 port. New blob
  `b4bd3fd31dcb51cac8d4e16119ba2d20f3f75bef`. The blob moved
  again Dec 7, 2026 (M6 step 73): the file now also carries
  `GroupRoleUpdate` + `groupRoleUpdate` (Low 378), ported
  field-for-field from linkpoint-base — the android trunk
  carries no builder for it — same divergence class as the
  step-16 port. New blob
  `13fbe621db36f38a49057158f32892bb67c62708`. The blob moved
  again Dec 7, 2026 (M6 step 77): the file now also carries
  `createInventoryItem` (Low 305), ported field-for-field
  from linkpoint-base — the android trunk carries no builder
  for it — same divergence class as the step-16 port. New blob
  `bbd9116cf6eea65260b8a7d5b4b0541970e60c4a`. The blob moved
  again Dec 7, 2026 (M6 step 86): `Incoming.AvatarProperties`
  now also carries the reply's FLImageID + FLAboutText
  (defaulted, so older constructions keep compiling), ported
  field-for-field from linkpoint-base — the android trunk
  reads and discards them — same divergence class as the
  step-16 port. The `avatarPropertiesUpdate` builder (Low
  174) the send rides needed no port: it was already in the
  file, and it is verified field-for-field against Lumiya's
  `AvatarPropertiesUpdate.PackPayload` this step, so no
  divergence is owed for it. New blob
  `745c145df1075415c376e6ac455cf991bbb5a1f7`. The blob moved
  again Dec 7, 2026 (M6 step 88): the file now also carries
  `grantUserRights` (Low 320) + `Incoming.FriendRightsChanged`
  + its decode arm, ported field-for-field from
  linkpoint-base — the android trunk carries no builder for
  it and parses no inbound ChangeUserRights — same
  divergence class as the step-16 port. New blob
  `6de955f1f523ac36fe6bce76ab03fb94b80fe0cb`.
  re-vendor brings it in. The blob moved again Dec 8, 2026
  (M6 step 104): the file now also carries `dirFindQuery`
  (Low 31), ported field-for-field from linkpoint-base —
  the android trunk carries no builder for it — and the
  phantom builders `dirPeopleQuery` / `dirEventsQuery` /
  `dirGroupsQuery` are deleted (they sent on phantom
  numbers 36 / 38 / 40); `dirClassifiedQuery` stays, its
  message (Low 39) being real — same divergence class as
  the step-16 port. New blob
  `ec8176ef7ffa203bf0d67c5de2b1f3e8456dbe4b`. The blob moved
  again Dec 8, 2026 (M6 step 117): the file now also carries
  `joinGroupRequest` (Low 343) + `Incoming.GroupJoined` + its
  decode arm, ported field-for-field from linkpoint-base —
  the android trunk carries no builder for it and parses no
  inbound JoinGroupReply — same divergence class as the
  step-16 port. New blob
  `7fa38b291670d27bd9055e5c4bb3b7398a486d98`. The blob moved
  again Dec 8, 2026 (M6 step 120): the file now also carries
  `parcelInfoRequest` (Low 54) + `Incoming.ParcelInfoReply` +
  its decode arm, ported field-for-field from the template
  (message_template.msg, verified against the SL wiki layouts
  and linkpoint-agy's generated protocol — the base carries no
  ParcelInfoRequest / Reply surface) — the android trunk
  carries no builder for it and parses no inbound
  ParcelInfoReply — same divergence class as the step-16
  port. New blob
  `b0d5da79bd278d869dc83aa084bc120659717fc4`. The blob moved
  again Dec 8, 2026 (M6 step 121): the file now also carries
  `eventInfoRequest` (Low 179) + `Incoming.EventInfoReply` +
  its decode arm, ported field-for-field from the template
  (message_template.msg, verified against the SL wiki layouts,
  linkpoint-agy's generated protocol and Lumiya's message
  classes — the base carries no EventInfoRequest / Reply
  surface) — the android trunk carries no builder for it and
  parses no inbound EventInfoReply — same divergence class as
  the step-16 port. New blob
  `178e2037a920053727f107bee2c570b7e4110401`. The blob moved
  again Dec 8, 2026 (M6 step 123): the file now also carries
  `ImDialog.REQUEST_LURE` (26), ported from linkpoint-base —
  the vendored `ImDialog` stopped at 24 and the android trunk
  carries no `ImDialog` object at all — same divergence class
  as the step-16 port. New blob
  `fde7bec15028c9dabfd7cab0fd1395fded7e93a0`. The blob moved
  again Dec 8, 2026 (M6 step 126): `Incoming.DirEventsReply`
  now also carries the reply's `status` — the first
  StatusData block's value, 0 when the reply carries none —
  ported field-for-field from linkpoint-base (the base's
  `EventsSearchResults.status`, read the base's way: block
  0 only, absent on a truncated packet) — the android trunk's
  decode drops the block, so this file diverges from the
  trunk pin by that read until a trunk re-vendor brings it
  in. New blob
  `241592d1b40a12d813f6c8b051794f8bbbde3183`. The blob moved
  again Dec 8, 2026 (M6 step 127): `Incoming.DirPlacesReply`
  now also carries the reply's `status` — the first
  StatusData block's value, 0 when the reply carries none —
  ported field-for-field from linkpoint-base (the base's
  `PlacesSearchResults.status`, read the base's way: block
  0 only, absent on a truncated packet) — the android trunk's
  decode drops the block, so this file diverges from the
  trunk pin by that read until a trunk re-vendor brings it
  in. New blob
  `555faf397e6d527d8b8a2d576c5e08254e48b77a`. The blob moved
  again Dec 8, 2026 (M6 step 130): the `DirPlacesReply`
  decode now carries every hit the base's way — the
  null-id / blank-name skip is gone (linkpoint-base reads
  `List(n) { PlaceHit(...) }` with no skip) — the android
  trunk's decode skips them, so this file diverges from the
  trunk pin by that carry until a trunk re-vendor brings it
  in. New blob
  `cfe75ff7cc20927b83710663000912d23fbb8149`. The blob moved
  again Dec 8, 2026 (M6 step 131): the `DirEventsReply`
  decode now carries every hit the base's way — the
  blank-name skip is gone (linkpoint-base reads
  `List(n) { EventHit(...) }` with no skip) — the android
  trunk's decode skips them, so this file diverges from the
  trunk pin by that carry until a trunk re-vendor brings it
  in. New blob
  `1960b6dcf71d1af43ad125ec554761c154765973`. The blob moved
  again Dec 8, 2026 (M6 step 132): the `DirGroupsReply`
  decode now carries every hit in the grid's order — the
  null-id / blank-name skip is gone (no linkpoint-base
  decode to compare against: base carries no group
  directory search at all — the authority is the template's
  field order, GroupID / Name / Members / SearchOrder, plus
  the steps 130/131 carry rule) — the android trunk's decode
  skips them, so this file diverges from the trunk pin by
  that carry until a trunk re-vendor brings it in. New blob
  `b484473cd31e05d9722cad4f087c9f930ed7dc0c`. The blob moved
  again Dec 8, 2026 (M6 step 133): the `DirPeopleReply`
  decode now carries every hit the base's way — the
  null-id skip is gone (linkpoint-base reads
  `List(n) { PeopleHit(...) }` with no skip) — the android
  trunk's decode skips them, so this file diverges from the
  trunk pin by that carry until a trunk re-vendor brings it
  in. New blob
  `34501a8373a1648310db11b075ad1db644983043`. The blob moved
  again Dec 8, 2026 (M6 step 134): the file now also carries
  `Incoming.GroupTitlesData` + the `GroupTitlesReply` decode
  arm + the `groupTitlesRequest` / `groupTitleUpdate`
  builders, ported field-for-field from linkpoint-base — the
  android trunk parses no inbound `GroupTitlesReply` and
  carries no builder for either — same divergence class as
  the step-16 port. New blob
  `571df63a5a8fe1ef0dc89f9fffb1f08ff26a35cf`. The blob moved
  again Dec 8, 2026 (M6 step 145): `Incoming.MoneyBalance`
  now carries the TransactionInfo block's two group flags
  (`isSourceGroup` / `isDestGroup`, defaulted false) — the
  decode already read both bools in the base's order (type,
  source, IsSourceGroup, destination, IsDestGroup, amount,
  item) and dropped them; it now passes them through, so
  the shell can tell a group party from a resident one
  without guessing from its own records. No wire change —
  the read order is the base's `MoneyTransaction` read
  field-for-field — same divergence class as the step-16
  port until a trunk re-vendor brings it in. New blob
  `5422cc66874d736efe2ae28ed48f0514d66a21da`. The blob moved
  again Dec 8, 2026 (M6 step 151): the file now also carries
  `inviteGroupRequest` (Low 349) +
  `Incoming.GroupInviteResponse` + its decode arm, ported
  field-for-field from linkpoint-base — the android trunk
  carries no builder for it and parses no inbound
  InviteGroupResponse — same divergence class as the step-16
  port. New blob
  `1a879cec40a0f482c390113929a2713599d742e5`. The blob moved
  again Dec 10, 2026 (M6 step 199): the file now also carries
  `moveTaskInventory` (Low 288) — the message id was already in
  the vendored `Wire.kt`, the android trunk carries no builder
  for it — same divergence class as the step-16 port. New blob
  `168ad17125711ba49aa834a9c7b61e5b0024d9c6`.

Vendored at: `app/src/main/kotlin/app/linkpoint/core/` (same
paths as the trunk). The harness asserts all eight blob SHAs.

**Closure note:** the store's `process` path is the whole
reason these eight land together — `SceneStore` needs
`Received` (Circuit) + `ObjectDecoder` (Wire) +
`AvatarAppearance` + the override types (GltfMaterial) +
`AttachmentPoint`; the circuit needs `Messages` (for
`Outgoing` / `completePingCheck`). None of the eight imports
any Android type; all compile in the harness. The shell does
NOT open a circuit yet — `Circuit` is vendored so the
region-connect step has it, not so this step uses it.

**Shell-owned, not vendored:** `quest/session/ViewerSession.kt`
(login facts → store → `WorldSnapshotProvider`, world-transform
resolution, disconnect) and the `WorldSnapshotProvider` fun
interface itself, which moved from `SyncedWorldScene.kt`
(Android sources) into pure `WorldSync.kt` so the harness can
compile the session.

## Region-connect sources (M2 region connect)

The connect step vendors NOTHING new — it drives the
already-vendored `Circuit` + `Messages` + `Wire` + `SceneStore`
closure from the session-feed step. The discipline it follows
is the trunk's `enterSimulator` + `onMessage` + `agentUpdateLoop`
+ `watchdog` in `core/src/main/kotlin/app/linkpoint/core/ViewerSession.kt`
(trunk head `e5839404`, blob `7c1d7396f2cdecd9fe1791f5a8e842c07971839f`,
241,083 bytes) — a READ-ONLY reference, not a vendored file:
the shell's `quest/session/RegionConnect.kt` is shell-owned and
implements the same order (subscribe UNDISPATCHED →
`UseCircuitCode` → `CompleteAgentMovement` → idle `AgentUpdate`
→ 30 s wait for `AgentMovementComplete`; `RegionHandshake` →
`RegionHandshakeReply` + `AgentThrottle`; movement complete →
`AgentUpdate` + `AgentWearablesRequest`; object messages →
`store.process` + `RequestMultipleObjects` for announced ids;
1 s idle update loop following our avatar; 5 s / 60 s
watchdog). The trunk file is too large for `fetch_trunk.py`
(`gh.py` truncates printed JSON to `GH_LIMIT`, 100000 chars —
the base64 of a 241 KB file exceeds it, so the fetch fails);
it was fetched from `raw.githubusercontent.com` (no auth) with
its SHA verified against the tree by `git hash-object` — the
same fallback the session-feed run established. Do not vendor
the trunk's `ViewerSession.kt`: it is the flat app's 241 KB
session (chat, inventory, voice, gestures, …); the Quest shell
needs only the connect discipline, which `RegionConnect.kt`
carries.

**Shell-owned, not vendored:** `quest/session/RegionConnect.kt`
(`RegionFacts` / `RegionInfo` / `RegionConnectState` /
`RegionConnectResult` / the `RegionCircuit` seam +
`CircuitRegionAdapter`) and the `LoginRegionFacts` on
`CoreLoginResult.LoggedIn` (the login reply's region facts,
mapped by `TrunkCoreLogin` from the vendored `LoginResult`).

## Region-crossing sources (M2 CrossedRegion auto re-enter)

No new vendoring — the step drives the already-vendored
`Circuit` + `Messages` + `Wire` + `SceneStore` closure, and
the shell-owned `ViewerSession.clearWorld()` (store clear
only). The discipline is the trunk's `onMessage` →
`enterSimulator` in `core/.../ViewerSession.kt` (head
`e5839404`, blob `7c1d7396f2cdecd9fe1791f5a8e842c07971839f`,
241,083 bytes — re-fetched this run from
`raw.githubusercontent.com` and SHA-verified against the
tree; the local android-seed copy is at a different revision
and is not a pin source): a `CrossedRegion` (both the UDP
`onMessage` branch and the caps EventQueue branch) runs
`scope.launch { try { enterSimulator(ip, port, seedCap,
initialPosition = position) } catch { notice "Crossing into
the next region failed: …" } }`; `enterSimulator` under its
switch lock cancels the old circuit's jobs, clears the scene
(+ heightmap / parcel / media), sets the initial position,
opens a fresh circuit (or promotes a held child circuit),
subscribes UNDISPATCHED, `UseCircuitCode` →
`CompleteAgentMovement` → idle `AgentUpdate`, waits for
`AgentMovementComplete`, and on timeout closes the fresh
circuit and goes back to listening to the old simulator.

Shell adaptations (deliberate deviations, not drift): the
shell holds no child circuits, so every re-enter opens a
fresh circuit; the shell has no switch lock, so the re-enter
loop waits out a handshake in flight instead of tearing it
down; the shell closes the old circuit before the new
handshake, so a failed re-enter has no old circuit to fall
back to — it ends the connection (state FAILED,
`lastCrossingError` with the trunk's wording) and the
activity re-connects by logging in again. The environment is
kept until the new region's fetch replaces it (the trunk's
`startCaps` replaces it the same way). `pendingCrossing` is
the last crossing announced (a fresh `connect` no longer
clears it); `crossingCount` is the lifetime count.

## Environment-fetch sources (M2 caps environment fetch)

The environment fetch vendors the trunk's env types and caps
client the same way — byte-identical, SHA-pinned, re-sync by
re-fetch + harness check. **Trunk head: `6d1e7a7f`**
("fix(water): disable post-processing on the refraction
pass", Dec 4, 2026) — the trunk MOVED since the `e5839404`
pin the other vendored files carry. These five are pinned at
the new head; the rest stay at `e5839404` (their pins still
verify — those files were not re-vendored).

- `core/src/main/kotlin/app/linkpoint/core/env/Environment.kt`
  — blob `3eddda3d9114328c94260e8bb8478e73d472c10b`
  (`Sky` / `Water` / `SkyState` / `EnvSample` — the sky and
  water settings and the derived light)
- `core/src/main/kotlin/app/linkpoint/core/env/RegionEnvironment.kt`
  — blob `e2a265515160152ebe529202038339b3958f94f1`
  (`RegionEnvironment.fromLlsd` / `FALLBACK` / `sample` — the
  LLSD day cycle → sample at a time)
- `core/src/main/kotlin/app/linkpoint/core/env/Amblit.kt`
  — blob `a190fd6c5eaf68e0aca779234d05385c211f685c`
  (the ambient-light helper `Environment` references as a
  default parameter)
- `core/src/main/kotlin/app/linkpoint/core/env/DynamicSH.kt`
  — blob `43ecb2523e5d44e2cb40c78637702a406e08d62d`
  (spherical-harmonics irradiance — `EnvSample.shIrradiance`)
- `core/src/main/kotlin/app/linkpoint/core/net/Caps.kt`
  — blob `89c7b7a171e7dc6729c327b720f35657f6e24965`
  (`Caps.fetch` — the wanted-capability LLSD POST to the seed
  — plus `EventQueue`; the WANTED list grew at this head:
  InventoryAPIv3, voice signalling, ObjectMedia,
  ChatSessionRequest, …; and, M6 step 488, the
  failure-word-never-carries-the-address rule — the
  event queue's five-failure word built from the
  failure count alone, the capability address and
  exception text never surfaced — see
  docs/M6-EVENT-QUEUE-FAILURE-WORD.md)

Vendored at: `app/src/main/kotlin/app/linkpoint/core/` (same
paths as the trunk). The harness asserts all five blob SHAs.

**Trunk drift at this head (Dec 4, 2026 — read before
re-vendoring):** the env package grew (Amblit, CloudBind,
DynamicCubemap, DynamicSH, EnvironmentMapBind,
FixedEnvironment, ParcelEnvironment, StarBind, WaterFog, …).
`Environment.kt`: Sky/Water gained cloud/texture/rainbow/
halo/probe fields; `SkyState` gained `lightDiffuse`;
`EnvSample.ambientColor` is now the RAW sky ambient by day,
not the cloud-shadow-raised `sunAmbient`; `EnvSample` gained
`shIrradiance` (DynamicSH), `waterNext`/`skyNext` blends.
`RegionEnvironment.kt`: fixed-environment support (W-5); the
no-cycle sample is now the viewer's built-in default (W-6) —
the WindLight wall-clock estimate is GONE; the default
`day_offset` in `fromLlsd` is now 57600.0. `Windlight.kt`:
the presets are no longer the pre-first-environment fallback
— they remain only for the legacy preset-conversion path.
`Caps.kt`: only the WANTED list grew; `fetch` and
`EventQueue` are otherwise unchanged.

**NOT vendored, deliberately:** `Windlight.kt` and the eight
windlight XML presets — nothing in the closure references
them at the new head, and
`RegionEnvironment.FALLBACK.sample()` returns the built-in
default with no resource load. A future run must not "fix"
their absence. The closure the fetch needs is exactly the
five files above: `Environment.kt` references `Amblit`
(default param), `RegionEnvironment.kt` references
`DynamicSH` (default param); both are pure-Kotlin math, no
Android/Filament imports; everything else they use is the
already-vendored `Llsd`/`Http`.

**Shell-owned, not vendored:** `quest/session/EnvironmentFetch.kt`
(seed → `Caps.fetch` → `ExtEnvironment` GET `?parcelid=-1`
with `Accept: application/llsd+xml` → `RegionEnvironment.fromLlsd`
→ sample → `WorldEnvironment.fromSample`; any failure returns
null, cancellation rethrown) and the `WorldEnvironment.fromSample`
companion in `quest/render/WorldSync.kt` (the trunk's
`EnvironmentRenderer.update` mapping at the new head — see
docs/M2-ENVIRONMENT.md).

## Avatar-mesh sources (M3 skinned Bento mesh, part 1)

The skinned mesh vendors the trunk's avatar rig seam the same
way — byte-identical, SHA-pinned, re-sync by re-fetch +
harness check. Trunk head: `0f7a0472`
("feat: add bug report key and materials", Dec 4, 2026) — the
trunk MOVED since the `e5839404` / `6d1e7a7f` pins the other
vendored files carry. Eight are pinned at that head; the rig
moved on to `b5d51ec9` with the draw chunk (see its pin
below). The rest stay at their pins (their pins still
verify — those files were not re-vendored).

- `core/src/main/kotlin/app/linkpoint/core/scene/LlMesh.kt`
  — blob `d32a823b2e54921be1b239abe130e64aa8a17539`
  (`.llmesh` decode: `MeshFace` / `MeshSkin`, u16 positions,
  skin joints/weights, inverse-bind matrices)
- `core/src/main/kotlin/app/linkpoint/core/scene/AvatarSkeleton.kt`
  — blob `32ee2538b27a45ee0314b1d8d760a5620586ebfd`
  (the base skeleton name list; Bento extras are unknown to
  it — informational, never a rejection)
- `core/src/main/kotlin/app/linkpoint/core/scene/AvatarRig.kt`
  — blob `2fa5a99efefe67e829a2494c35cd87c52f84f810`
  (the full Bento skeleton: 157 joints, `REST_POSITIONS`,
  `computePose`, `MeshSkinner`) — re-vendored at trunk head
  `e62cc9fb` with the `.anim` joint-constraint chunk
  (docs/M3-ANIM-CONSTRAINTS.md); the `b5d51ec9` pin
  (`7f54b711…`) is superseded.
- `core/src/main/kotlin/app/linkpoint/core/scene/AvatarBodyMesh.kt`
  — blob `34bca6877034a70d66306c12151a0012b456623d`
  (the procedural system body: four faces, `SKIN`,
  `skinFor`)
- `core/src/main/kotlin/app/linkpoint/core/scene/AnimationPlayer.kt`
  — blob `7581e381954b35f1c8977b0c728b59b4f3e5db40`
  (home of `BlendedPose`, which `computePose` layers) —
  re-vendored at trunk head `e62cc9fb` with the `.anim`
  joint-constraint chunk (docs/M3-ANIM-CONSTRAINTS.md); the
  `b5d51ec9` pin (`ddf8feeb…`) is superseded.
- `core/src/main/kotlin/app/linkpoint/core/scene/AnimConstraints.kt`
  — blob `f1e912a8192983b3c473906b90045badc09671cc`
  (the `.anim` joint-constraint solver `computePose` runs
  after its first FK pass: POINT / PLANE chains, the
  chainLength-0 positional move, the ease-window weight) —
  new at trunk head `e62cc9fb`
  (docs/M3-ANIM-CONSTRAINTS.md).
- `core/src/main/kotlin/app/linkpoint/core/scene/VisualParams.kt`
  — blob `6f3c5b263fabc17ac9b21b61703200843737f0c1`
  (home of `AvatarShapeMorph`)
- `core/src/main/kotlin/app/linkpoint/core/scene/AnimDecoder.kt`
  — blob `336fa52da6ab9d5bfa3926b8ef1e0bffdbec950c`
  (home of `KeyframeAnim`, which `AnimationPlayer` samples —
  there is no `KeyframeAnim.kt` in the trunk)
- `core/src/main/kotlin/app/linkpoint/core/cache/DiskByteCache.kt`
  — blob `73cd99ffb6236aebd698d747cc0f987e81a8074a`
  (`AnimDecoder`'s disk-cache half)
- `core/src/main/kotlin/app/linkpoint/core/net/CapabilityAssetCache.kt`
  — blob `6fd12da6b727220f0cded13c04cb39968e2df7e4`
  (`AnimDecoder`'s capability-asset-cache half)

Vendored at: `app/src/main/kotlin/app/linkpoint/core/` (same
paths as the trunk). The harness asserts all ten blob SHAs.

**The discovery this vendor set carries:** the wearer's
classic system body needs NO grid fetch — it is procedural
(`AvatarBodyMesh` + `AvatarRig`). The mesh-asset fetch
(GetMesh2) is still owed, but only for worn mesh attachments
(mesh bodies / heads / clothing). The three fetch-closure
files (`AnimDecoder` + `DiskByteCache` +
`CapabilityAssetCache`) are the same closure the
worn-attachment fetch chunk (`AssetFetcher` / `MeshFetcher`)
needed — that chunk has since landed (docs/M3-MESH-FETCH.md):
`AssetFetcher.kt` is vendored at trunk head `b5d51ec9`, with
its J2k closure, in the mesh-fetch section below.

**Shell-owned, not vendored:** `core/tracking/AvatarPoseBridge.kt`
(driven bone map → `AvatarPose`, pelvis at sole height +
crouch delta, shape scale on the entity transform) and
`quest/render/SkinnedAvatarMesh.kt` (Filament glue:
`uploadRigged` + `skinning(158)` + per-frame
`setBonesAsMatrices`) plus the `SyncedWorldScene` wiring
(mesh replaces the proxy while drawn, proxy fallback on a
deterministic build failure). See docs/M3-AVATAR-MESH.md.

## Mesh-fetch sources (M3 worn mesh-attachment fetch)

The fetch vendors the trunk's asset-fetch seam the same way —
byte-identical, SHA-pinned, re-sync by re-fetch + harness
check. Trunk head: `b5d51ec9`
("fix(ci): restore CI #65 — Gestures chip wiring, modifier-first
lint, procedural pose factoring", Dec 5, 2026) — the trunk moved
since the `0f7a0472` avatar-rig pin. These five are pinned at
the new head; the rest stay at their pins.

- `core/src/main/kotlin/app/linkpoint/core/scene/AssetFetcher.kt`
  — blob `02d8a88aa33c1d27a0b379f5d9acb1589fd1c3ae`
  (`MeshFetcher` / `MaterialFetcher` / `SculptFetcher` — the
  capability-cache + LOD generation, newer than the local
  `android-seed` copy, which predates both)
- `core/src/main/kotlin/app/linkpoint/core/image/J2kDecoder.kt`
  — blob `fbb46b5157955545984aba64738dce5ab8b6a4f8`
  (the J2K codestream decoder `SculptFetcher` calls)
- `core/src/main/kotlin/app/linkpoint/core/image/J2kEntropy.kt`
  — blob `920d25f27f66d10c848e569e14bff670e5aee1cb`
  (home of `J2kImage` + `J2kException`)
- `core/src/main/kotlin/app/linkpoint/core/image/TextureData.kt`
  — blob `962a1b2263740121f3617d90b581e6b0aaa53d68`
  (home of `J2kHeader` — `discardLevelsFor` — plus
  `TextureData` / `TextureFetcher`, the baked-texture
  follow-up's closure)
- `core/src/main/kotlin/app/linkpoint/core/image/TextureEviction.kt`
  — blob `6eab870143c82d5f7dc435dea7f5955c3b571ff4`
  (`TextureEviction.gpuBytes`, which `TextureData` calls)

Vendored at: `app/src/main/kotlin/app/linkpoint/core/` (same
paths as the trunk). The harness asserts all five blob SHAs.

**Staleness this vendor round surfaced, now fixed:** the
trunk's `AvatarRig.kt` at `b5d51ec9` is blob
`7f54b711172f8c06be9482ef8076132029a6d072` (the CI #65 fix
restored the Phase 1 deviation-2 procedural pose factoring
`0f7a0472`'s rig dropped); the shell re-vendored it with the
draw chunk (docs/M3-MESH-DRAW.md) — the avatar-mesh section
above now pins `b5d51ec9` for the rig, and the harness checks
the factored halves compose back to the same pose.

**Shell-owned, not vendored:** `quest/session/WornMeshAttachments.kt`
(the resolver: worn mesh attachments → fetch entries +
driven-pose anchors + `readyAttachmentIds` for BoM auto-hide)
and the `RegionConnect` caps store (one seed POST per connect
serves the caps map + the environment fetch) plus the
`EnvironmentFetch` caps-map overload and the `SyncedWorldScene`
fetch tick. See docs/M3-MESH-FETCH.md.

## Baked-texture sources (M3 baked textures)

The upload vendors the trunk's texture-upload seam the same
way — byte-identical, SHA-pinned, re-sync by re-fetch +
harness check. Trunk head: `98b61e9e` (same head as the
render-core pin above).

- `app/src/main/kotlin/app/linkpoint/viewer/world/GpuTextures.kt`
  — blob `173cdfa5e2735dd96ce966be1719e8bda8b4dc48`
  (decoded `TextureData` → Filament `Texture` with the full
  mip chain, eight uploads a frame plus a 4 MiB per-frame byte
  cap, GPU-memory budget with LRU
  eviction, preview-mip show + in-place promotion, and the
  media-texture registry the shell does not use yet; its
  closure — `TextureData` / `TextureFetcher` /
  `TextureEviction` / `ObjectMediaPlayback` — was already
  vendored. The local `android-seed` copy predates the
  budget, the preview mips and the media registry.)
- `app/src/main/kotlin/app/linkpoint/viewer/world/NativeBufferPool.kt`
  — blob `6114538a2642fd4f976e932d03fbd1214cb853d6`
  (new at trunk head `98b61e9e`, docs/M3-RENDER-CORE.md: the
  pooled native-order direct-`ByteBuffer` slabs
  `Geometry.packVertices` reuses, plus the
  `TextureUploadBudget` `GpuTextures` paces uploads through —
  8 uploads + 4 MiB per frame, first upload of a frame always
  admitted so a large texture never starves.)

Vendored at: `app/src/main/kotlin/app/linkpoint/viewer/world/`
(same path as the trunk). The harness asserts both blob SHAs.

**Harness fixture, not a source:** `tools/j2k/tiny.j2k` is
trunk test data (`core/src/test/resources/j2k/tiny.j2k` at
`b5d51ec9`, blob `8a8e935c0db7fd7534d673dd0a135063cf5ef353`,
151 bytes) — the canned J2K codestream the baked-texture
checks decode through the real `TextureFetcher`. It is not
shipped in the app.

**Shell-owned, not vendored:** `quest/session/BakedTextures.kt`
(the resolver: the wearer's four baked slots →
`TextureFetcher` ids + pending / failed counts +
`IMG_INVISIBLE` hidden faces), the `RegionConnect`
`textureCapability` / `textureFetcher` pair (GetTexture,
created with the caps, cleared on disconnect), the
`SkinnedAvatarMesh` per-face texture map + caller-owned
material instances, `WorldMaterials.unsharedFace`, and the
`SyncedWorldScene` tick + lazy `GpuTextures`. See
docs/M3-BAKED-TEXTURES.md.

## Notecard parser (M6 step 176 — read a notecard)

The reader vendors the trunk's notecard parser the same
way — byte-identical, SHA-pinned, re-sync by re-fetch +
harness check. Trunk head: `fe51689d` (Dec 9, 2026) —
the trunk MOVED since the `98b61e9e` pin the baked-texture
sources carry; this one file is pinned at the new head,
the rest stay where they are (their pins still verify).

- `core/src/main/kotlin/app/linkpoint/core/inventory/NotecardParser.kt`
  — blob `2964a4a1c98f25dbac530f6e61e622fd39641289`
  (the Linden text version 2 framing, the `Text length`
  byte count read past an embedded-items block with
  nested braces, CRLF line endings, the plain-UTF-8
  fallback with a BOM stripped, trailing NULs stripped
  from the body slice; pure Kotlin, self-contained.)

Vendored at: `app/src/main/kotlin/app/linkpoint/core/inventory/`
(same path as the trunk). The harness asserts the blob SHA.

**Shell-owned, not vendored:** `quest/session/NotecardFetch.kt`
(the flat viewer's `fetchNotecardText` wire, verified
against Linkpoint-Android core `ViewerSession.kt:2584` at
the same head — a GET over the region's `ViewerAsset`
capability, `?notecard_id=<assetId>`, `Accept:
application/octet-stream`, 25,000 ms timeout, a non-2xx
answer throwing `IOException("Could not download
notecard (HTTP <status>.)")`), the `RegionConnect`
`viewerAssetCapability` / `fetchNotecardText` pair, and
the `quest/xr/VrNotecard.kt` model + `VrNotecardPanel.kt`
renderer. The fetch is NOT in linkpoint-base remote main
(f251ca87) — it lives in the Android trunk's core module.
See docs/M6-NOTECARD.md.

## Sound preview (M6 step 181 — play a sound)

The preview vendors the trunk's audio closure the same
way — byte-identical, SHA-pinned, re-sync by re-fetch +
harness check. Trunk head: `fe51689d` (Dec 9, 2026) —
the head the notecard parser carries.

- `core/src/main/kotlin/app/linkpoint/core/audio/SoundFetcher.kt`
  — blob `13f49cbdad88b28791ee5ea2810ec7e8b92bfd01`
  (the ViewerAsset `?sound_id=` fetch, Ogg Vorbis
  checked by `OggInfo`, size-limited LRU cache; pure
  Kotlin + coroutines + the trunk `Http`. Step 921
  adds `trimMemory()` — completed successes shed
  under OS memory pressure, in-flight and failed
  entries kept — the same verb the trunk's other
  fetchers already carry; same divergence class as
  the step-16 port until a trunk re-sync carries it.
  Was `b99d6e73f6f66d9c666e70826e690c5b01b0cc68`.)
- `core/src/main/kotlin/app/linkpoint/core/audio/OggInfo.kt`
  — blob `5fa1abbd6deceeda1d09b656afe308f9ffeddf85`
  (the Vorbis identification header + the length from
  the last page's granule position; pure Kotlin,
  self-contained.)
- `core/src/main/kotlin/app/linkpoint/core/audio/SoundScene.kt`
  — blob `f988f4cf615a2d240b5c9833ea8024efc2c313cc`
  (the 3D mixer over SoundTrigger / AttachedSound /
  Preload, with the `SoundBackend` interface the
  backend implements; pure Kotlin over the vendored
  `SceneStore` / `SimObject` / `SoundFlags` / `Vec3`.)
- `core/src/main/kotlin/app/linkpoint/core/audio/SpatialAudio.kt`
  — blob `4159106ade819ef0a3a3f6e3a4f2cc3ee4492464`
  (the `Listener` + the inverse-distance / constant-power
  pan model; pure Kotlin + `Vec3`.)
- `core/src/main/kotlin/app/linkpoint/core/audio/SoundEvents.kt`
  — blob `4da02a8e830c047263b1f91813675122a06a5bfb`
  (the Trigger / Attached / GainChange / Preload
  shapes; pure Kotlin + `Vec3`.)

Vendored at: `app/src/main/kotlin/app/linkpoint/core/audio/`
(same path as the trunk). The harness asserts the blob SHAs.

**Ported, not vendored:** `quest/audio/AndroidSoundBackend.kt`
(the flat viewer's SoundPool backend, from
`app/src/main/kotlin/app/linkpoint/viewer/audio/AndroidSoundBackend.kt`
at the same head — ported field-for-field apart from its
package, `app.linkpoint.viewer.audio` →
`app.linkpoint.quest.audio`; source blob
`5361abbd3c9fa0ca68bd08e36d172f3f0395f80e`, ported blob
`fe6280bf4afd7880660f15b43f70d4e6bfcd0682`).
The harness asserts the ported blob SHA. The backend
implements the vendored scene's `SoundBackend` interface;
it is the preview's player this step, and the world's
when the scene is wired. One divergence note, carried
as usage, not as a file change: the flat backend never
reuses a channel (the scene numbers from 1 up), so its
play over a channel whose one-shot finish is still
scheduled would let the stale finish drop the new
sound — the activity stops the preview channel before
every play, so the preview never meets it.
See docs/M6-SOUND-PREVIEW.md.

**Ported, not vendored:** `quest/audio/StreamPlayer.kt`
(the flat viewer's streaming-audio player, from
`app/src/main/kotlin/app/linkpoint/viewer/audio/StreamPlayer.kt`
at the same head — ported field-for-field apart from its
package, `app.linkpoint.viewer.audio` →
`app.linkpoint.quest.audio`; source blob
`0a8c274630d29f9253c270f7faf7ee39f62e05b3`, ported blob
`221acae8fd47b9892a5f0ce487070040a22573f4`; M6 step 466
diverges from the port by exactly the ended-stands rule —
`StreamStatus.ENDED`, the `ended` flag, and the pure-rule
gates — and, M6 step 467, the buffering-stands rule —
`StreamStatus.BUFFERING`, the `buffering` flag, and the
info listener — and, M6 step 468, the
seeking-stands rule —
`StreamStatus.SEEKING`, the `seeking`
flag, and the seek-complete listener —
and, M6 step 469, the error-retry rule —
the `errored` flag and the deliberate
re-want reopening the same address — and,
M6 step 470, the unexpected-stop rule —
apply()'s IllegalStateException catch
standing the same errored state, apply
gated on prepared-and-unerrored — and,
M6 step 471, the seek-pending rule — a
seek issued while paused standing
pending, pausing never clearing it —
and, M6 step 472, the
buffering-pending rule — a stall begun
while paused standing pending, pausing
never clearing it — and, M6 step 473,
the seek-under-stall rule — a seek
issued under a standing stall standing
pending under BUFFERING — and, M6
step 474, the buffering-unprepared
rule — a stall before prepared
standing pending under PREPARING, a
stall after error ignored under
ERROR — and, M6 step 475, the
stale-callback rule — all five
listeners standing only for the
player still current, a replaced
player's queued callback ignored
whole — and, M6 step 476, the
open-failure-release rule — a failed
open resetting and releasing the
player it created instead of leaking
it unreachable — and, M6 step 477,
the errored-configure rule — an
errored player retained for the
deliberate retry never configured
again — and, M6 step 478, the
seek-before-prepared rule — a seek
asked while the stream prepares (or
stands errored for the retry) held
and issued on prepared, never
dropped — and, M6 step 485, the
seek-from-ended rule — a seek issued
from the ended state resuming
through apply at seek-complete or
stall-end instead of flipping the
word to PLAYING over a completed
player seekTo never started —
and, M6 step 487, the
address-never-logged rule — the
error and failed-open log lines
and the ERROR status word built
from codes alone, the stream
address and exception text never
logged or surfaced — ported blob
now
`a970006feefb612f828f6d8a26c926868494052f`, see
docs/M6-AUDIO-STREAM-ENDED.md,
docs/M6-AUDIO-STREAM-BUFFERING.md,
docs/M6-AUDIO-STREAM-SEEKING.md,
docs/M6-AUDIO-STREAM-ERROR-RETRY.md,
docs/M6-AUDIO-STREAM-UNEXPECTED-STOP.md,
docs/M6-AUDIO-STREAM-SEEK-PENDING.md and
docs/M6-AUDIO-STREAM-BUFFERING-PENDING.md,
docs/M6-AUDIO-STREAM-SEEK-UNDER-STALL.md,
docs/M6-AUDIO-STREAM-BUFFERING-UNPREPARED.md,
docs/M6-AUDIO-STREAM-STALE-CALLBACK.md,
docs/M6-AUDIO-STREAM-OPEN-FAILURE-RELEASE.md and
docs/M6-AUDIO-STREAM-ERRORED-CONFIGURE.md and
docs/M6-AUDIO-STREAM-SEEK-BEFORE-PREPARED.md and
docs/M6-AUDIO-STREAM-SEEK-FROM-ENDED.md and
docs/M6-AUDIO-STREAM-ADDRESS-LOG.md).
The harness asserts the ported blob SHA. The parcel
music player owns two of them — music at `musicVolume`,
media at `previewVolume` — and applies the
`parcelMusicPlan` to them on the UI thread.
See docs/M6-PARCEL-MUSIC.md.

## AvatarSitResponse (M6 step 351 — object-sit handshake)

`Msg.AvatarSitResponse = high(21)` in Wire.kt and the
`Incoming.AvatarSitResponse` record + decode in
Messages.kt are ported field-for-field from the trunk
(Linkpoint-Android core net, ViewerSession
onAvatarSitResponse/confirmSit): target id, autopilot
bool, sit position vec3, sit rotation packed vec3
(Quat.fromPacked), camera eye/at offset vec3s,
force-mouselook bool. The vendored trunk in this repo
predated the message; `Messages.agentSit` (High 7) was
already vendored but never called. A re-vendor should
bring the same fields; if the trunk's shape moves, this
entry is the diff to check.

## Terrain decoder (M6 step 394 — heightfield)

`app/src/main/kotlin/app/linkpoint/core/terrain/BitReader.kt`
(blob `ca8d0bb11975bc92ba484a7041426eef1c27c530`) and
`app/src/main/kotlin/app/linkpoint/core/terrain/TerrainDecoder.kt`
(blob `12a6cffd5c0c8bafbb9e11b6b774e2394ee63569`, carrying
`TerrainPatch` and the 256x256 `Heightmap`) are vendored
byte-identical from the trunk (Linkpoint-Android core
terrain). Provenance caveat: the copies came from the
local android-seed snapshot (single import commit
`df950a1`, "Import android-kotlin from React-Linkpoint @
67ea26df"), not a fresh fetch of current trunk main —
whether upstream has moved these files since is
unverified; the base-seed commonMain copies differ only
in multiplatform spellings. The harness asserts both
blob SHAs (section 448). See docs/M6-TERRAIN-DECODER.md.

## Terrain render (M6 step 395)

`app/src/main/kotlin/app/linkpoint/core/terrain/TerrainComposition.kt`
(blob `558de230de7634d114ee1ace37b54b8670a77be1`) and the
compiled terrain material
`app/src/main/assets/materials/terrain.filamat`
(blob `e72241a8572dceb22ad0078ce8275b0fa04ad0de`) are
vendored byte-identical from the same android-seed
snapshot (same provenance caveat as above: upstream
drift unverified). The harness asserts both blob SHAs
(section 449). The trunk's `TerrainRenderer`
(viewer/world/Terrain.kt) is NOT vendored — its
`Materials`/`GpuTextures` closure is the full
materials system; the shell's `TerrainDraw` +
`TerrainMeshPlan` follow its upload/parameter/throttle
contract over the vendored material, with one honest
difference (holes where patches have not arrived,
instead of the trunk's flat-at-zero whole grid).
See docs/M6-TERRAIN-RENDER.md.

## Water plane (M6 step 397)

The compiled water material
`app/src/main/assets/materials/water.filamat`
(blob `de78fd313cf504a499878fa073f263988f11bbd5`) is
vendored byte-identical from the same android-seed
snapshot (same provenance caveat as the terrain
entries: upstream drift unverified). The harness
asserts the blob SHA (section 451). The trunk's
`EnvironmentRenderer` (viewer/world/) is NOT
vendored — its `Materials` closure is the full
materials system and it also owns the sky dome;
the shell's `WaterDraw` + `WaterPlanePlan` follow
its quad/wave-table/parameter contract over the
vendored material, with two honest differences
(the entity exists only while a real environment
stands, instead of from renderer init; the pixel
angle derives from the eye projection instead of
the trunk's flat 60-degree guess).
See docs/M6-WATER-PLANE.md.

## Sky dome (M6 step 398)

The compiled sky material
`app/src/main/assets/materials/sky.filamat`
(blob `302249f68990ceb64b7b8a63ff79214a82686ff6`) is
vendored byte-identical from the same android-seed
snapshot (same provenance caveat as the terrain
entries: upstream drift unverified). The harness
asserts the blob SHA (section 452). The trunk's
`EnvironmentRenderer` (viewer/world/) is NOT
vendored — its `Materials` closure is the full
materials system and it also owns the water
plane; the shell's `SkyDraw` + `SkyDomePlan`
follow its icosphere/parameter contract over
the vendored material, with one honest
difference (the entity exists only while a real
environment stands, instead of from renderer
init).
See docs/M6-SKY-DOME.md.

## PBR lit materials (M6 step 400)

The compiled lit materials
`app/src/main/assets/materials/prim_lit.filamat`
(blob `e29d82be77c74db05e70fbf17425f06d3805e8d8`),
`prim_lit_mask.filamat`
(blob `2a4506dc6d64a060f22bb920130a02d662b286dc`)
and `prim_lit_blend.filamat`
(blob `9ac7b9e0a3485ab2b9edf60d654de78259b05820`)
are vendored byte-identical from trunk main
`b985a09924d0083a095d4caf31195d0797f19661`
(fetched as bytes through the contents API,
blob SHAs verified against the trunk tree).
Provenance divergence, recorded honestly: unlike
the terrain/water/sky entries above, these do
NOT come from the android-seed snapshot — that
snapshot's `Materials.kt` is the 83-line unlit
loader and has no lit materials at all — and
they are newer than the e5839404 prim pair, so
the shell now carries materials from two trunk
heads. The harness asserts all three blob SHAs
(section 454). The trunk's `Materials` /
`WorldRenderer` / `IndirectLightManager` are NOT
vendored — the shell's `PbrLitPlan` +
`WorldMaterials.unsharedLitFace` +
`SyncedWorldScene` sun/indirect-light rig follow
their variant rule, parameter contract and
fingerprint discipline, with recorded
differences: there is no projector or amblit
additive yet. The reflections cubemap landed
in M6 step 403 (docs/M6-REFLECTIONS-CUBEMAP.md):
`core/src/main/kotlin/app/linkpoint/core/env/DynamicCubemap.kt`
vendored byte-identical from the same trunk
main `b985a099` (blob
`4a9e98f843462fd2cdec3886bbee9a78da06218b`,
harness-asserted, section 457), generated
off-thread on the trunk fingerprint gate and
attached through `Builder.reflections` with
`Usage.DEFAULT` (UPLOADABLE — the #758 lesson);
reflections only, no cubemap skybox under the
step 398 sky dome, and no local reflection
probes yet. The normal /
metallic-roughness / emissive slot textures
feed since M6 step 401 (docs/M6-PBR-SLOT-FEED.md)
through the shell's own `GpuTextures` shape.
Legacy faces light through the trunk's
`LEGACY_PRIM_PBR` matte fallback since M6 step
402 (docs/M6-LEGACY-LIT.md), closing step 400's
recorded divergence; legacy normal/specular
channels are not resolved in this shell
(`uLegacySpecularMode` stays 0).
See docs/M6-PBR-LIT.md.

## Object media playback resolution (M6 step 404)

No new vendor and no trunk file changed: the
object-media model (`ObjectMedia.kt` +
`ObjectMediaPlayback.kt`, blob pins asserted in
the harness since the world-sync step) was
already vendored whole, and the seed fetch
already asked for the `ObjectMedia` +
`ObjectMediaNavigate` capabilities. What neither
side had was a caller — at trunk main `b985a099`
`SceneStore.applyObjectMedia` has no caller
outside the store and its tests (code search,
Dec 16, 2026), and this shell dropped the
announced `x-mv:` version the same way. Step
404 adds the shell caller (capability fetch +
impl registry + playing-only face switch +
`submitMediaFrame` seam; docs/
M6-MEDIA-PLAYBACK.md) following the vendored
model's contract field-for-field, so this shell
is ahead of the trunk here rather than diverged
from it. The decoder (WebView/MediaPlayer frame
source) is the recorded next chunk on both
sides; until it lands no impl reaches PLAYING
and media faces keep their diffuse textures.

## Re-sync

Re-fetch the blobs from the trunk head, replace the vendored
files, update the pins above, and run `tools/ProbeHarness.kt`
(`hidden_files/verify.sh` in the goal workspace). If the harness's
blob-SHA check fails, the vendoring drifted — do not "fix" the pins
to match; find what changed in the trunk first. Fetch blobs by SHA
(`gh.py GET /repos/Kaleaon/Linkpoint-Android/git/blobs/<sha>`);
`gh.py`'s decode path appends a newline — strip exactly one
trailing newline and re-check the SHA before copying the file in.
Binary blobs (`.filamat`) must be fetched without the text decode
and written as bytes.

**Transport note (Dec 4, 2026):** `gh.py` (PAT surrogate) flaps
intermittently — an SSL handshake timeout, then a 401 "Bad
credentials", then 200s again on identical calls. For this public
repo the equivalent route is `raw.githubusercontent.com` (no
auth) through the egress proxy, with the SHA verified against
the tree by `git hash-object` before the file is copied in —
that is how the session-feed eight were fetched this run. A
failed fetch is a transport failure, not evidence the file
changed; retry, do not re-pin.

**Correction (Dec 4, 2026, evening):** the 401 half of that
flap is now diagnosed, and it is NOT flapping — it is
deterministic. The surrogate is a placeholder the egress proxy
swaps for the real token, so any call made WITHOUT the proxy
environment (`HTTP(S)_PROXY` etc.) sends the `hsurr:` token to
GitHub raw and 401s every time; with the proxy env the same
call 200s. `fetch_trunk.py` stripped the env and hit exactly
this: fixed by carrying the proxy + CA-bundle vars through
(allowlist, never hardcoded). The SSL-timeout half may still
be transient — retry those, do not re-pin.
