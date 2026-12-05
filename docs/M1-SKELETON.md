# M1 shell skeleton — what landed (Dec 3, 2026)

The first code in this repo. A working skeleton, not a viewer yet.

## Layout

```
settings.gradle.kts / build.gradle.kts / gradle/libs.versions.toml
    Gradle files (AGP 9.1.1 / Kotlin 2.4.0, trunk's verified set).
    First build completed on the dev VM Dec 5, 2026 (BUILD
    SUCCESSFUL, 15m 58s; APK gitignored, on the VM only) — see
    docs/GRADLE-BUILD.md.
app/build.gradle.kts        namespace app.linkpoint.quest, minSdk 29 (Quest 2 floor)
app/src/main/AndroidManifest.xml
    Launcher activity only; VR flags land with M2.
app/src/main/kotlin/app/linkpoint/core/xr/
    XrCameraRig.kt          vendored byte-identical from the trunk (see docs/SEAM.md)
    XrSession.kt            vendored byte-identical from the trunk (see docs/SEAM.md)
app/src/main/kotlin/app/linkpoint/core/
    ViewerIdentity.kt       vendored byte-identical from the trunk (login binding)
    login/Login.kt          vendored byte-identical from the trunk (login binding)
    login/XmlRpc.kt         vendored byte-identical from the trunk (login binding)
    model/Models.kt         vendored byte-identical from the trunk (login binding)
    net/Http.kt             vendored byte-identical from the trunk (login binding)
app/src/main/kotlin/app/linkpoint/quest/xr/
    QuestProbe.kt           headset model + eye-tracking capability (pure Kotlin)
    AndroidQuestProbe.kt    platform half (Build.MODEL; loader facts as suppliers)
    QuestVrSession.kt       trunk session graph + probe report, one native probe call
    NativeXrProbe.kt        native loader facts + trunk XrRuntimeProbe mapping (pure Kotlin)
    JniXrLoaderBridge.kt    JNI bridge + tryCreate() (loader-missing degrade)
app/src/main/cpp/
    xr_probe.h / .cpp       native probe: extension enumeration + instance (real/stub)
    xr_probe_jni.cpp        JNI entry point -> String[7] wire format
    CMakeLists.txt          libquest_xr (Gradle externalNativeBuild)
app/src/main/kotlin/app/linkpoint/quest/login/
    CoreLogin.kt            shell-side login contract + NotLinked stand-in + validation
    TrunkCoreLogin.kt       real binding: LoginClient.login over UrlConnectionHttp
    DeviceId.kt             per-install device id + MFA-hash store (SharedPreferences)
app/src/main/kotlin/app/linkpoint/quest/
    QuestVrActivity.kt      probe panel + flat login form (platform views, no Compose)
    QuestBuildInfo.kt       shell's stamped version (login `version`), kept in sync
                            with app/build.gradle.kts versionName by a harness check
tools/
    ProbeHarness.kt         JVM verification harness (see Verification)
    xr_probe_host_test.cpp  host C++ probe test (stub + real, no runtime)
docs/
    SEAM.md                 seam pins (trunk head + blob SHAs) and re-sync rules
    NATIVE-LOADER.md        the native loader probe (wire format, build pin)
    M1-SKELETON.md          this file
```

## Design decisions baked in

- **The XR math and session graph are not new inventions.** They are
  the trunk's `XrCameraRig` / `XrSessionController`, vendored
  byte-identical and SHA-pinned in `docs/SEAM.md`. The harness fails
  if the vendored bytes drift from the pins.
- **One native probe call per run.** `QuestVrSession` caches the
  runtime probe result and feeds the same result to the trunk state
  machine and to the Quest report — the runtime is asked once and
  both consumers agree. (The trunk controller never exposes the
  result it consumed, so the wrapper's probe caches it.)
- **Eye tracking is a three-state fact.** `resolveEyeTracking`
  reports PRESENT / ABSENT / PERMISSION_DENIED with a user-facing
  detail for each: no cameras on this headset, extension not
  enumerated, permission off, probe did not run, probe incomplete.
  Unknown hardware never claims a capability; a null loader fact is
  "unknown", never a silent yes or no.
- **Login is a bridge with an honest NotLinked state.** `CoreLogin`
  is the shell-side contract for the trunk's `LoginClient.login`;
  until the binding landed, `NotLinkedCoreLogin` answered every
  attempt with `NotLinked` and the form said so — nothing was sent.
  ToS and critical-read come from the user's own checkboxes, never
  hardcoded true (the trunk's current `LoginRequest` carries them as
  `tosAccepted` / `criticalRead`; the old hardcoded-true default was
  fixed in the trunk at the pinned head).
- **The login binding is real, and it is verified without a grid.**
  `TrunkCoreLogin` calls the vendored trunk `LoginClient.login`
  over `UrlConnectionHttp` on the activity's worker thread, with a
  per-install random device id (not the Android ID), the shell's own
  stamped version (`QuestBuildInfo`, kept in sync with
  `versionName` by a harness check), an MFA field on the form, and
  the returned `mfa_hash` stored per-install so the next login is
  not challenged again. The harness drives the binding against a
  fake HTTP transport with canned XML-RPC responses (same shape as
  the trunk MockGrid's): success maps to `LoggedIn`, an
  `mfa_challenge` maps to `Refused(mfa_required)`, bad credentials
  map to `Refused(bad_credentials)`, HTTP 500 and garbage XML map
  to `Failed`, and the cleartext password appears nowhere — not in
  any result, not in the request body (only the `$1$`-md5 hash).
- **Absence is reported, never papered over.** No runtime -> the
  activity shows "No XR runtime found on this device" with the flat
  login below it. No loader -> the eye-tracking detail says the probe
  did not run. Unknown values show "—", never invented.
- **No Compose in the skeleton.** Platform views only, so the
  activity verifies with `kotlinc` against `android.jar` on the dev
  VM. Compose / Filament join with the steps that need them.

## Verification (Dec 3, 2026, Linux development VM)

- `tools/ProbeHarness.kt`: **81 checks, 0 failures** — vendored blob
  SHAs (XR seam + login files), the eye-tracking hardware table and decision table (all
  branches, including permission-denied distinct from absent),
  single-probe-call counting, the full trunk session graph including
  illegal calls, the rig's identity eye split (T1) and 90° yaw (T2),
  the symmetric projection centre, the NotLinked login contract, and
  the password-never-in-results rule — plus the login binding over a
  fake transport: success / MFA challenge / bad credentials / HTTP
  500 / garbage XML mapping, ToS + critical mapping from the real
  checkboxes, unknown-grid fallback to Agni, stored `mfa_hash`
  sent on the next login, and the build-version sync check — plus
  the native loader probe: the JNI wire parsing (all kinds,
  malformed arrays, garbage result codes), the `NativeXrProbe`
  mapping onto the trunk contract, the extension-known/unknown
  distinction, the permission passthrough, and the one-native-call
  rule through `QuestVrSession`. Run via
  `hidden_files/verify.sh` in the goal workspace.
- `QuestVrActivity.kt` + `AndroidQuestProbe.kt` + `DeviceId.kt`
  compile clean with `kotlinc` 2.4.21 against
  `android-34/android.jar` (same verify script). They have never run
  — no Quest, no emulator here.
- Native probe: NDK `aarch64-linux-android35-clang++` compiles
  `xr_probe.cpp` + `xr_probe_jni.cpp` clean for arm64 (real +
  stub builds); the host test runs the real probe against the
  stock OpenXR loader on this VM (no runtime: `xrCreateInstance`
  fails with the real code `-51`, mapped to Absent). See
  `docs/NATIVE-LOADER.md`.
- Gradle files are written, not built: the Gradle daemon does not run
  on this VM, and the disk floor forbids downloading a toolchain.
  The login binding adds coroutines 1.10.2 + serialization-json
  1.8.1 (the trunk's versions) and the kotlin-serialization plugin.
  The loader step adds the OpenXR loader AAR 1.1.65 +
  `externalNativeBuild` (CMake `src/main/cpp/CMakeLists.txt`).
- **UNVERIFIED-ON-DEVICE:** nothing here has run on a Quest. The
  probe panel, the eye-tracking states and the login form are all
  first-run-on-hardware items. No real grid login has been attempted
  from this shell — the binding is verified against canned responses
  only.

## Still M1, not yet done

- Nothing: the skeleton, the core-login binding and the native
  OpenXR loader probe have all landed. M1 is complete except for
  first-run-on-hardware verification.
- Filament stereo rendering is M2.
