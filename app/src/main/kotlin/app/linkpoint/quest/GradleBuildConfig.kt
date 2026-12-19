package app.linkpoint.quest

/**
 * The Gradle build's SDK-level contract (docs/GRADLE-BUILD.md):
 * the pinned compileSdk / targetSdk / minSdk from
 * `app/build.gradle.kts` against the Android platforms actually
 * installed on the machine doing the build. A build whose
 * compileSdk names a platform the SDK does not have fails at
 * configure time with "failed to find target with hash string" —
 * this model names the failure before Gradle does, and the
 * harness asserts the seed's own pins satisfy it on this VM.
 *
 * Rules (AGP 9.1.1, the seed's pin):
 * - compileSdk must be an installed platform;
 * - targetSdk must be no newer than compileSdk (it needs no
 *   installed platform of its own — only compileSdk does; the
 *   seed pins targetSdk 35 against compileSdk 37 with no
 *   android-35 platform on the VM, and that configures fine);
 * - minSdk must be no newer than targetSdk;
 * - compileSdk must be 36 or newer (AGP 9.1's floor — AGP 9.1
 *   rejects a project below compileSdk 36; older platforms are
 *   not accepted by this AGP).
 */
data class GradleSdkLevels(
    val compileSdk: Int,
    val targetSdk: Int,
    val minSdk: Int,
    val installedPlatforms: Set<Int>,
) {
    /** Every way the pinned levels fail to build, in plain words. */
    fun problems(): List<String> = buildList {
        if (compileSdk !in installedPlatforms) {
            add(
                "compileSdk $compileSdk is not installed " +
                    "(installed: ${installedPlatforms.sorted().joinToString(", ")})",
            )
        }
        if (targetSdk > compileSdk) {
            add("targetSdk $targetSdk is newer than compileSdk $compileSdk")
        }
        if (minSdk > targetSdk) {
            add("minSdk $minSdk is newer than targetSdk $targetSdk")
        }
        if (compileSdk < 36) {
            add("compileSdk $compileSdk is older than AGP 9.1.1's floor (36)")
        }
    }

    val buildable: Boolean get() = problems().isEmpty()
}

/**
 * The Gradle daemon's JVM flags from `gradle.properties`
 * (`org.gradle.jvmargs`). The Dec 4, 2026 root cause (see
 * docs/GRADLE-BUILD.md): a Java client on a default dual-stack
 * socket reaches the daemon's loopback as `::ffff:127.0.0.1`,
 * which this VM NAT64-translates away, so the daemon never
 * accepts connections. `-Djava.net.preferIPv4Stack=true` is the
 * fix — without it the daemon is unreachable on this VM.
 */
data class GradleDaemonConfig(val jvmArgs: String) {
    private val flags: List<String> =
        jvmArgs.split(Regex("\\s+")).filter { it.isNotEmpty() }

    /** True when the daemon is forced onto the IPv4 stack. */
    val prefersIPv4: Boolean
        get() = "-Djava.net.preferIPv4Stack=true" in flags

    /** The `-Xmx` heap in MiB, or null when no `-Xmx` flag is set. */
    val maxHeapMb: Int?
        get() {
            val raw = flags.firstOrNull { it.startsWith("-Xmx") } ?: return null
            val value = raw.removePrefix("-Xmx")
            val number = value.dropLast(1).toIntOrNull() ?: return null
            return when (value.last().lowercaseChar()) {
                'g' -> number * 1024
                'm' -> number
                'k' -> number / 1024
                else -> null
            }
        }

    // M6 step 520: the generated toString
    // printed the daemon's JVM flags whole
    // — config words that can carry -D
    // paths and properties — so the flags
    // stand as redacted presence; the
    // derived facts stay
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "GradleDaemonConfig(" +
            "jvmArgs=<redacted:${jvmArgs.isNotBlank()}>, " +
            "prefersIPv4=$prefersIPv4, " +
            "maxHeapMb=$maxHeapMb)"
}
