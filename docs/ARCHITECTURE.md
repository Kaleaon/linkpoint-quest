# linkpoint-quest — Architecture (v0.1, Dec 3, 2026)

Status: founding design. Written against OpenXR 1.x, Horizon OS and
Filament documentation, and the Linkpoint Android trunk's verified
XR seam. All implementation is UNVERIFIED-ON-DEVICE until run on a
real Quest.

## Layers

```
┌──────────────────────────────────────────────────────────┐
│ VR shell (this repo, Kotlin / Android, Horizon OS)       │
│  VR activity · OpenXR session · swapchains · frame loop  │
│  Touch + hand input · VR panels · gaze pipeline (shell)  │
├──────────────────────────────────────────────────────────┤
│ linkpoint-base (Kotlin Multiplatform, Android target)    │
│  Grid protocol · session · chat/IM · inventory · assets  │
│  Scene state · avatar control · LookAt surface (to land) │
│  XR seam: XrCameraRig / XrSession (design section 9)     │
├──────────────────────────────────────────────────────────┤
│ Filament (Vulkan) — stereo rendering, two views          │
└──────────────────────────────────────────────────────────┘
```

The shell owns presentation, input, and the gaze capture half.
Grid behaviour is the core's. The Android trunk
(`Kaleaon/Linkpoint-Android`) already carries the XR seam this
shell consumes — `core/xr/XrCameraRig.kt` (per-eye lookAt triples +
asymmetric projection from runtime FOV, z-up SL world, identity
looks +X) and `core/xr/XrSession.kt` (session state machine), plus
the Filament XR frame contract from the Lumiya-lineage work. Those
are consumed and extended here / in base — never re-derived with
different constants.

## OpenXR session (standalone)

- Meta OpenXR runtime on Horizon OS; Vulkan graphics binding
  (`XR_KHR_vulkan_enable2`), `PRIMARY_STEREO`, per-eye poses and
  FOV from `xrLocateViews` verbatim (the runtime applies the
  wearer's IPD; the 0.064 m default is a fallback only, per the seam).
- Reference spaces: `LOCAL` (seated) and `STAGE` (guardian
  room-scale), fallback LOCAL.
- Frame loop follows the seam's discipline: poll core events on a
  bounded per-frame budget, locate views, render per eye with
  Filament, submit projection + quad layers for world-anchored UI
  panels. Dynamic render scale protects the frame rate.
- No runtime / session failure: the activity shows a flat panel
  saying exactly that — never a crash, never a fake session (the
  seam's probe contract).

## Eye tracking pipeline (shell half)

`gaze pose (OpenXR eye-gaze profile) -> clamp/smooth -> two sinks:`
(1) Bento eye bones on the local avatar render; (2) world-space
LookAt target handed to the core's LookAt surface (lands in base
first). Full design, hardware table and privacy rules:
`docs/EYE-TRACKING.md`. Capability (present / absent /
permission-denied) is probed at session start and reported as-is.

## Input

Touch / Touch Plus controllers: aim pose → laser pointer for UI
and object touch; trigger = select/touch, grip = grab; left stick
smooth move (vignette), right stick snap turn (30° default),
teleport mode alternative. Hand tracking: pinch = select where the
runtime offers it. Movement goes through the core's agent-update
path — the shell never invents movement protocol. Text entry uses
the Horizon OS system keyboard in-headset (the keyboard-visibility
rule from the flat viewers applies to VR panels too: the field and
its send button stay visible together).

## Comfort guardrails (defaults, all adjustable)

Snap turn ON, vignette ON, dynamic render scale ON, seated offset
without recalibration, no user-uncaused camera motion.

## Diagnostics

Family diagnostics spec: log buffer, redaction (credentials,
session keys — and gaze: gaze data is never logged or reported),
queued reports flushed at launch/login.

## Build reality

Gradle/Android builds do not run on the Linux development VM (the
Gradle daemon limitation is documented family-wide), and there is
no Quest here. Kotlin is verified the family's standing way
(direct `kotlinc` against `android.jar` where possible) and every
artifact is labelled UNVERIFIED-ON-DEVICE until a real Quest runs
it. Distribution (sideload / SideQuest / store) is Joe's decision,
not assumed.
