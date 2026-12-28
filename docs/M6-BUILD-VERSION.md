# M6 step 908 — build version identity

UNVERIFIED-ON-DEVICE.

## Survey

Step 907's candidate: build version identity still declared
`versionCode 1` / `versionName "0.1.0-M1"` at M6 step 907.
Surveying every version surface in the shell:

- `app/build.gradle.kts` declared `versionCode = 1`,
  `versionName = "0.1.0-M1"` (comment: "M1 skeleton").
- `QuestBuildInfo.VERSION_NAME` duplicated that string by
  hand, harness-pinned equal ("build version in sync").
- The one consumer was login: `QuestVrActivity` passed the
  constant as `viewerVersion`, which the vendored trunk
  sends as the login `version` and folds into
  `viewer_digest`. So the grid has been told every build
  since M1 is the M1 skeleton.
- No about/status surface reports a version yet, and
  nothing reads `BuildConfig` or PackageManager.
- The manifest declares no `android:versionCode` /
  `versionName` (AGP injects the Gradle values), so there
  was no third declaration to disagree.

The surfaces agreed — but only by hand sync, and all of
them were stale. Two concrete harms: the grid-side identity
misstates the build (support/bug reports against "0.1.0-M1"
span the whole M2–M6 history), and `versionCode 1` gives
Android, Horizon, and any future self-update check (Joe's
Dec 24 standing requirement for all apps) no way to tell an
M6 build from an M1 build or to offer an upgrade.

## Fix

Smallest honest fix, claiming no scheme Joe owns:

- **Single source of truth:** the Gradle declaration is
  what AGP stamps into the installed package;
  `questPackageVersionName(context)`
  (`QuestPackageVersion.kt`) now reads the
  installed `versionName` back through PackageManager and
  login sends that. Login, Horizon settings, and any
  future about/self-update surface therefore cannot
  disagree, and a future version bump is a one-line Gradle
  change. `BuildConfig` is still avoided so plain
  `kotlinc` verification against `android.jar` keeps
  working.
- **Fallback, pinned:** `QuestBuildInfo.VERSION_NAME`
  remains only for a failed/empty package query (pure
  `resolve()`), and the harness pins it equal to the
  Gradle declaration so even the fallback cannot silently
  go stale again.
- **Identity advanced minimally:** `0.1.0-M1` →
  `0.1.0-M6` (same pre-release 0.1.0, suffix names the
  current milestone — no release/marketing claim) and
  `versionCode 1` → `2`, the smallest monotonic step, so
  an M6 build installs as newer than every M1 build
  without burning versionCode headroom a scheme Joe picks
  later (with the still-open distribution question) might
  want. No tags, no release.

Shell-owned; no SEAM divergence (the trunk login surface
already takes `viewerVersion` from the shell), no wire
change — the same login `version` field carrying a truer
value. Historical docs (M1-SKELETON.md) keep their M1
wording; harness fake-login fixtures keep their arbitrary
version strings, which test passthrough, not identity.

## Verification

Harness section 962 (`tools/ProbeHarnessBuildVersion.kt`,
10 checks): doc referenced from Gradle + QuestBuildInfo;
exactly one `versionName = "0.1.0-M6"` and one
`versionCode = 2` (no `versionCode = 1`) declaration;
fallback constant equals the Gradle declaration;
`resolve()` reported-wins (trimmed) and null/blank
fallback; login reads `questPackageVersionName(this)`
exactly once with no direct constant use left in the
activity; the PackageManager query shape
(`getPackageInfo(context.packageName, 0)`,
`NameNotFoundException` caught); no `0.1.0-M1` anywhere
under `app/src` or the Gradle file; prior manifest
declarations (theme/icon/VR category) stand. The older
"build version in sync" pin was updated to the M6 value.
Whole `verify.sh` result recorded under Landing; native
127 expected (NDK gone).

## First Quest run

Install over any M1 build — it should install as an
upgrade (versionCode 2), Horizon settings should show
version 0.1.0-M6, and a grid login should arrive with
`version` 0.1.0-M6 (viewer digest follows).

## Landing

Landed Dec 27, 2026 as remote
21de89f17c3ecd4e1faa6a5a647c4be37696f0cf
(tree e8a042a5ed467d6383da407a42f7f73e9da8d3c6, verified
local=remote). Whole verify.sh: run 1 failed in the
harness compile (QuestBuildInfo had gained Android imports
while it sits in the pure compile list — split into
QuestPackageVersion.kt, Android compile list); run 2 was
OOM-killed in kotlinc under cross-loop memory contention;
run 3 section 962 all 10 PASS, 10133 PASS, no FAIL,
harness + Android compile passed (reached native), native
127 expected (NDK gone). Harness total 10133 checks.
UNVERIFIED-ON-DEVICE.
