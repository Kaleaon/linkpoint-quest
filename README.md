# linkpoint-quest

**Linkpoint Viewer for Meta Quest** — a standalone VR shell for Second Life / OpenSim, built over the shared `linkpoint-base` core.

Current release: **none yet** — founding / scoping phase (Dec 3, 2026). This page will show the current release up top once one is published.

## What this is

A standalone viewer that runs **on the headset itself** — Meta Quest / Quest 2 / Quest 3 / Quest 3S / Quest Pro, on Horizon OS (Meta's Android-based system). No PC required. It is its own model in the Linkpoint family — its own repo, per the family rule:

- **Not `linkpoint-oculus`**: that repo is the *PC VR* viewer for Oculus Rift (Windows, headset cabled to a PC). A Quest used with Link cable / Air Link is a PC headset and is covered there. This repo is the Quest running on its own.
- **Not `Linkpoint-Android`**: that is the flat phone/tablet viewer. This shell shares its lineage and its OpenXR/Filament XR work, but a headset UI, guardian-bounded movement and eye tracking are a different model with different parameters.

| Linkpoint model | Repo |
|---|---|
| Android (phone/tablet) | `Kaleaon/Linkpoint-Android` |
| Windows desktop | `Kaleaon/linkpoint-pc` |
| Oculus Rift (PC VR) | `Kaleaon/linkpoint-oculus` |
| **Meta Quest standalone (this repo)** | **`Kaleaon/linkpoint-quest`** |
| iOS / macOS / Linux / Flip phones | `Linkpoint-Apple` / `linkpoint-mac` / `linkpoint-linux` / `Linkpoint-Flip` |
| Shared core | `Kaleaon/linkpoint-base` |

## Founding requirement: eye tracking for avatars (Joe, Dec 3, 2026)

Eye tracking is a core feature of this viewer, not an add-on:

- On headsets **with** eye-tracking hardware — **Quest Pro first** — the wearer's real gaze drives their avatar:
  - the avatar's **eyes** (Bento `mEyeLeft` / `mEyeRight` bones, within natural rotation limits, plus blink/lid state where the runtime exposes it), and
  - the avatar's **LookAt target** sent to the grid, so other residents see the avatar actually looking at what its wearer is looking at.
- On headsets **without** eye tracking (Quest 2 / 3 / 3S have no eye-tracking cameras) the viewer falls back to head-gaze LookAt — the avatar looks where the head points. No eye data is ever faked.
- **Privacy is part of the feature, not a setting buried later:** gaze is biometric-grade data. It is processed on-device only, it is never logged and never sent anywhere except as the avatar LookAt the grid protocol already carries, it sits behind the Horizon OS eye-tracking permission plus an in-viewer opt-in with a visible on/off state, and turning it off stops capture immediately. See `docs/EYE-TRACKING.md`.

## Target and stack (decided at founding, Dec 3, 2026)

- **Runtime: OpenXR on Horizon OS**, via Meta's OpenXR runtime. Eye gaze via the OpenXR eye-gaze interaction profile (`XR_EXT_eye_gaze_interaction`) and Meta's eye-tracking support where the standard path is insufficient; face tracking (Quest Pro) is a later milestone on the same privacy rules.
- **Shell: Kotlin / Android** (the Linkpoint-Android lineage), a VR activity presenting stereo views; the flat Android viewer is a separate app and stays that way.
- **Rendering: Filament (Vulkan)** — Quest 2 and later are Vulkan devices — rendering two views from the runtime's per-eye poses. The Android trunk's XR seam (`XrCameraRig`, `XrSession`, the Filament XR frame contract) is the starting point, consumed — not re-invented.
- **Core: `linkpoint-base`** (Kotlin Multiplatform) as the Android target of the shared core. All grid protocol, session, chat, inventory and asset behaviour lives there; this repo is the VR shell plus the gaze pipeline's shell half. The gaze → LookAt surface the shell needs does not exist in the base yet — that lands in `linkpoint-base` first (commonMain), then is consumed here.
- **Input:** Quest Touch / Touch Plus controllers (laser-pointer UI, thumbstick + teleport locomotion, snap turn default) and hand tracking where available. Login uses the in-headset panel with the system keyboard.
- **Distribution reality:** sideloading / SideQuest / Meta's store are separate decisions for Joe; nothing about the store is assumed here. The viewer stays open source per Second Life's viewer policy.

## Comfort and safety defaults

Snap turn by default, movement vignette on, seated and standing modes, dynamic render scale before dropped frames, IPD from the runtime, no camera motion the user did not cause.

## Milestones

1. **M1 — Scaffold + login**: repo, architecture/scope/eye-tracking docs, Android VR activity skeleton with the OpenXR session probe (headset model, eye-tracking capability detection), flat fallback panel when no runtime answers, shared login flow via the core.
2. **M2 — In-world stereo**: login to a real grid, head-tracked stereo scene (terrain + prims), seated mode.
3. **M3 — Eye tracking for avatars**: gaze capture on Quest Pro, gaze → Bento eye bones locally, gaze → LookAt through the new base surface, privacy gate + indicator, head-gaze fallback verified on a no-eye-tracking headset.
4. **M4 — Touch interaction + locomotion**: laser-pointer UI, object touch / sit, thumbstick + teleport.
5. **M5 — Social in VR**: chat / IM panels, nearby people, voice where the grid offers it, inventory basics. Face tracking (Quest Pro) evaluated here.
6. **M6+ — Full viewer parity** in milestones, following the shared Linkpoint roadmap.

## Honest status

- Nothing here has run on a Quest yet. Development starts on a Linux VM with **no Android SDK/NDK usable for Gradle builds** (the Gradle daemon does not work on this VM — a known, documented limitation), **no OpenXR mobile SDK, and no headset**. Source is written against documentation and the Android trunk's verified XR seam, and labelled **UNVERIFIED-ON-DEVICE** until it runs on real Quest hardware.
- Automated crash / log reporting follows the family diagnostics spec (redacted — no credentials, session keys, **and no gaze data, ever**) as in every other Linkpoint shell.
