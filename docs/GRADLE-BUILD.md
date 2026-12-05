# Gradle build on the dev VM — groundwork + first real build (Dec 5, 2026)

## What this is

The first real Gradle build of linkpoint-quest on the Linux dev VM.
Before this chunk the build files were written, never built, here:
the Dec 3 comments said "Gradle does not run on the dev VM". That
was true until Dec 4, 2026, when the daemon failure was root-caused
(Java dual-stack sockets — see below) and fixed. This chunk retargets
the build at the SDK that is actually installed, records the daemon
fix in the repo's own `gradle.properties`, adds the Gradle wrapper,
and attempts the first build. Everything is still
UNVERIFIED-ON-DEVICE until a real Quest runs the APK.

## Groundwork (this chunk)

- **SDK retarget:** `compileSdk` / `targetSdk` 35 → **37**
  (`app/build.gradle.kts`). The VM's SDK has platforms 34 / 36 /
  37.0 — no 35 — so the old pins failed at configure time with
  "failed to find target with hash string", and the first retarget
  (36) then failed `:app:checkDebugAarMetadata`: Filament 1.81.0's
  AAR metadata requires dependents to compile against API 37 or
  later. No SDK download: the retarget uses an installed
  platform. `minSdk` stays 29 (Quest 2 floor). AGP 8.6.0 warns it
  was only tested up to compileSdk 35 — a warning, not an error.
  `ndkVersion` is pinned to 27.2.12479018 (the installed NDK
  r27c); AGP 8.6.0 defaults to 26.1.10909125 and fails configure
  ([CXX1104]) when the NDK it finds disagrees. The rule is pinned
  in pure Kotlin
  (`app/linkpoint/quest/GradleBuildConfig.kt` — `GradleSdkLevels`:
  compileSdk must be installed, targetSdk no newer than
  compileSdk (it needs no platform of its own — only compileSdk
  does), minSdk no newer than targetSdk, compileSdk at least
  AGP 9.1.1's floor of 36) and asserted by ProbeHarness
  section 54 (13 checks, harness 922 total), including two checks
  that read the seed's own `app/build.gradle.kts` /
  `gradle.properties` so the pins cannot drift from the model.
- **Daemon flags in the repo:** `gradle.properties` now carries
  `org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
  -Djava.net.preferIPv4Stack=true` plus the lean settings for the
  6 GB shared cell (`org.gradle.parallel=false`,
  `org.gradle.workers.max=2`). The same flags live in the VM's
  Gradle user home (`~/workspace/tools/android-build/gradle-home/
  gradle.properties`); the project file makes the fix travel with
  the repo so any machine gets it.
- **Gradle wrapper:** `gradlew` / `gradlew.bat` +
  `gradle/wrapper/` generated from the standalone Gradle 9.3.1
  on the VM (`gradle wrapper --gradle-version 9.3.1`), so the
  standard `./gradlew` invocation works. The wrapper pins
  Gradle 9.3.1, which is the compatible release for AGP 9.1.1.
- **Local-only files (gitignored, never commit):**
  `local.properties` (`sdk.dir` + `ndk.dir` for this VM) and the
  Gradle user home. The NDK is r27c at
  `~/workspace/tools/android-build/android-ndk-r27c`; the CMake
  step uses the system CMake 3.28.3.

## The invocation (dev VM)

```sh
cd ~/workspace/linkpoint-repos-work/quest-seed
export JAVA_HOME=/home/hatch/workspace/tools/jdk21/jdk-21.0.13.1+2
export GRADLE_USER_HOME=/home/hatch/workspace/tools/android-build/gradle-home
export JAVA_TOOL_OPTIONS="-Djava.net.preferIPv4Stack=true"
./gradlew :app:assembleDebug --console=plain
```

`JAVA_TOOL_OPTIONS` is needed as well as the `gradle.properties`
flags: the Gradle *client* JVM also opens a loopback socket to the
daemon, and without the flag that socket goes out as
`::ffff:127.0.0.1` and never lands (the Dec 4 root cause). The
daemon itself gets the flag from `org.gradle.jvmargs`.

## Why the daemon never worked (Dec 4 root cause)

A Java client on a default dual-stack socket reaches `127.0.0.1`
as `::ffff:127.0.0.1`, which this VM NAT64-translates out the
external interface and blackholes — the server never sees the
connection. The Gradle daemon therefore never accepted
connections and every build hung. `-Djava.net.preferIPv4Stack=true`
forces real IPv4 loopback. Verified Dec 4 on a probe project and
on Linkpoint's `./gradlew help` (Gradle 9.3.1, BUILD SUCCESSFUL).

## Egress: Gradle goes direct, not through the proxy

Gradle does not read the shell's `http_proxy` / `https_proxy`.
Direct HTTPS from the JDK works for all three repositories this
build needs — `repo.maven.apache.org`, `plugins.gradle.org`,
`dl.google.com` — verified Dec 5 from the JDK with
`-Djava.net.preferIPv4Stack=true` (all 200). The Dec 4 Linkpoint
dependency cache was populated the same way (no proxy properties
existed then).

The proxy path was tried first and is **broken for Java**: the
egress proxy MITMs TLS with the Hatch Sandbox Egress CA
(`CN = Hatch Sandbox Egress CA, O = Hatch`), and that CA
**rotates** — a truststore built from
`/etc/ssl/certs/hatch-egress-ca.pem` went stale within the hour
when `/usr/local/share/ca-certificates/hatch-egress-ca.crt` was
re-issued (Dec 5, 19:57 UTC), failing every fetch afterwards
with `(bad_certificate) PKIX path validation failed: signature
check failed`. The stale truststore was deleted; do not rebuild
one unless the CA stops rotating. `curl` keeps working through
the proxy because the platform refreshes `/etc/ssl/certs`, but
Java reads its own truststore, not the system store.

Two dead ends recorded so a later run does not repeat them:

- `systemProp.*` proxy lines in the Gradle user home did not
  fix resolution: the first attempt failed the same way, and
  `--info` showed `SocketException: Connection reset` on the
  proxied TLS tunnels — the proxy reset Java's handshakes
  before the CA was trusted at all.
- Command-line `-Dhttps.proxyHost=...` on the Gradle invocation
  did not reliably reach a reused daemon. `systemProp.*` in
  `gradle.properties` is the mechanism that reaches the daemon
  JVM — but with a rotating CA it buys nothing, so the lines
  were removed again.

## Build outcome (Dec 5, 2026)

COMPLETED. The first `:app:assembleDebug` run got through
configure and ran real tasks (the manifest merger and the
AAR-metadata check both produced intermediates under
`app/build/`), but the run was interrupted before the APK was
produced — the backgrounded build died when the worker scope
tore down (~75 s after the turn ended; see the session note).
The second run, the same day, finished it: **BUILD SUCCESSFUL
in 15m 58s, 44 actionable tasks, GRADLE_EXIT=0**, after one
more configure-time fix (below). The APK is
`app/build/outputs/apk/debug/app-debug.apk`, 26,862,716 bytes
(25.6 MiB): 11 dex files, `libquest_xr.so` + `libfilament-jni.so`
for all four ABIs (arm64-v8a, armeabi-v7a, x86, x86_64).
The configure-time failures the groundwork fixed are real and
evidenced (compileSdk 35 not installed, `checkDebugAarMetadata`
on 36, AGP 8.6.0 failing the same check even at 37, the
`kotlinOptions` / `for`-accessor script errors). The APK is
gitignored (`*.apk`) — it lives on the dev VM only, never in
the repo. It is still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.

The last fix the build itself named: AGP 9.0+ has built-in
Kotlin support, so applying `org.jetbrains.kotlin.android`
fails configure ("The 'org.jetbrains.kotlin.android' plugin
is no longer required for Kotlin support since AGP 9.0").
The 13:10 run's "configure passes" was under AGP 8.6.0, where
the plugin is required — the AGP 9.1.1 retarget never
configured until this run. The plugin line was removed from
`app/build.gradle.kts`; the `kotlin` compiler-options block
and the serialization compiler plugin stay (AGP's built-in
support provides the former, not the latter). The local
android-seed is still AGP 8.6.0 / Kotlin 2.1.21, so it could
not have shown this — the "trunk's verified set" line above
is the remote-main claim, not the local seed.

Two build-time notes: AGP installed CMake 3.22.1 into the SDK
on its own during the build (a build tool, not a platform —
disk stayed 58 GB free, above the floor); and the daemon log
carries a warning that `platforms;android-34-ext12` sits in an
inconsistent location (`android-34` instead of
`android-34-ext12`) — a pre-existing SDK layout quirk, a
warning, not an error.
