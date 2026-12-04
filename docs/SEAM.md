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

## Rules

1. These two files are copied byte-identical from the trunk. Do not
   edit them in this repo — a seam change lands in the trunk (or in
   linkpoint-base, when the seam moves there) first, then is
   re-vendored here with the pins above updated.
2. The Filament XR frame contract comes from the same trunk work and
   is consumed the same way when M2 lands it.
3. The gaze → LookAt core surface does NOT live in the seam yet: it
   lands in linkpoint-base commonMain first, and this shell consumes
   it (docs/EYE-TRACKING.md).
4. The trunk login flow consumed by the next M1 step is
   `LoginClient.login` (`core/login/Login.kt` in the trunk):
   `LoginRequest(grid, username, password, start, mfaToken, mfaHash,
   deviceId)`. One deliberate difference: the trunk's `buildParams`
   hardcodes `agree_to_tos` / `read_critical` to true; this shell's
   `CoreLogin` carries the user's real checkbox choices and the
   binding must map them, never the trunk default.

## Re-sync

Re-fetch the two blobs from the trunk head, replace the vendored
files, update the pins above, and run `tools/ProbeHarness.kt`
(`hidden_files/verify.sh` in the goal workspace). If the harness's
blob-SHA check fails, the vendoring drifted — do not "fix" the pins
to match; find what changed in the trunk first.
