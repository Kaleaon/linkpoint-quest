package app.linkpoint.quest.tools

import app.linkpoint.quest.memory.MEMORY_TRIM_BACKGROUND
import app.linkpoint.quest.memory.MEMORY_TRIM_COMPLETE
import app.linkpoint.quest.memory.MEMORY_TRIM_MODERATE
import app.linkpoint.quest.memory.MEMORY_TRIM_RUNNING_CRITICAL
import app.linkpoint.quest.memory.MEMORY_TRIM_RUNNING_LOW
import app.linkpoint.quest.memory.MEMORY_TRIM_RUNNING_MODERATE
import app.linkpoint.quest.memory.MEMORY_TRIM_UI_HIDDEN
import app.linkpoint.quest.memory.MemoryTrimAction
import app.linkpoint.quest.memory.memoryTrimAction
import app.linkpoint.quest.memory.memoryTrimLowMemoryAction
import java.io.File

/**
 * ProbeHarness section 975 (M6 step 921)
 * lives in its own file, like sections
 * 332-974. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the trunk fetchers' trimMemory
 * sheds had no caller — no onTrimMemory,
 * no onLowMemory anywhere in the shell —
 * so OS memory pressure held every
 * decoded cache until the platform
 * killed the process. Fix: graded pure
 * decision + activity overrides shedding
 * decoded caches, then sound bytes and
 * idle pool samples at critical levels.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-MEMORY-TRIM.md.
 */
internal fun memoryTrimChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val region = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/session/RegionConnect.kt",
    )
    val sounds = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "core/audio/SoundFetcher.kt",
    )
    val backend = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/AndroidSoundBackend.kt",
    )

    // --- 975. M6, OS memory-pressure trim,
    // step 921 (docs/M6-MEMORY-TRIM.md).
    check("memory trim: doc exists") {
        File(seed, "docs/M6-MEMORY-TRIM.md")
            .exists()
    }
    check("memory trim: no request holds") {
        memoryTrimAction(0) ==
            MemoryTrimAction.HOLD &&
            memoryTrimAction(-1) ==
            MemoryTrimAction.HOLD &&
            memoryTrimAction(
                MEMORY_TRIM_RUNNING_MODERATE - 1,
            ) == MemoryTrimAction.HOLD
    }
    check("memory trim: moderate sheds decoded only") {
        memoryTrimAction(
            MEMORY_TRIM_RUNNING_MODERATE,
        ) == MemoryTrimAction.SHED_DECODED &&
            memoryTrimAction(
                MEMORY_TRIM_RUNNING_LOW,
            ) == MemoryTrimAction.SHED_DECODED &&
            // A level between known codes
            // sheds at least the code below.
            memoryTrimAction(
                MEMORY_TRIM_RUNNING_CRITICAL - 1,
            ) == MemoryTrimAction.SHED_DECODED
    }
    check("memory trim: critical and above shed all") {
        memoryTrimAction(
            MEMORY_TRIM_RUNNING_CRITICAL,
        ) == MemoryTrimAction.SHED_ALL &&
            memoryTrimAction(MEMORY_TRIM_UI_HIDDEN) ==
            MemoryTrimAction.SHED_ALL &&
            memoryTrimAction(MEMORY_TRIM_BACKGROUND) ==
            MemoryTrimAction.SHED_ALL &&
            memoryTrimAction(MEMORY_TRIM_MODERATE) ==
            MemoryTrimAction.SHED_ALL &&
            memoryTrimAction(MEMORY_TRIM_COMPLETE) ==
            MemoryTrimAction.SHED_ALL
    }
    check("memory trim: low memory sheds all") {
        memoryTrimLowMemoryAction() ==
            MemoryTrimAction.SHED_ALL
    }
    check("memory trim: activity overrides ride one apply") {
        activity.contains(
            "override fun onTrimMemory(level: Int)",
        ) &&
            activity.contains(
                "applyMemoryTrim(memoryTrimAction(level))",
            ) &&
            activity.contains(
                "override fun onLowMemory()",
            ) &&
            activity.contains(
                "applyMemoryTrim(memoryTrimLowMemoryAction())",
            ) &&
            activity.contains(
                "private fun applyMemoryTrim(",
            )
    }
    check("memory trim: graded apply, cold start creates nothing") {
        activity.contains(
            "if (action == MemoryTrimAction.HOLD) return",
        ) &&
            activity.contains("regionConnect?.trimMemory()") &&
            activity.contains(
                "if (action == MemoryTrimAction.SHED_ALL)",
            ) &&
            activity.contains("soundFetcher.trimMemory()") &&
            activity.contains("soundBackend?.trimMemory()")
    }
    check("memory trim: region sheds decoded fetchers") {
        region.contains("fun trimMemory()") &&
            region.contains("textureFetcher?.trimMemory()") &&
            region.contains("meshFetcher?.trimMemory()") &&
            region.contains("materialFetcher?.trimMemory()")
    }
    check("memory trim: sound fetcher sheds successes only") {
        sounds.contains("fun trimMemory()") &&
            // In-flight keeps its waiter, a
            // remembered failure keeps its
            // retry clock.
            sounds.contains(
                "if (!e.result.isCompleted) continue",
            ) &&
            sounds.contains(
                "e.result.getCompleted().getOrNull() ?: continue",
            ) &&
            sounds.contains("cachedBytes -= s.bytes.size")
    }
    check("memory trim: backend unloads idle samples only") {
        backend.contains("fun trimMemory()") &&
            // A sample a standing channel
            // names is never unloaded under it.
            backend.contains(
                "val busy = channels.values.map { it.soundId }.toSet()",
            ) &&
            backend.contains("if (id in busy) continue") &&
            backend.contains("pool.unload(sample)")
    }
    becomingNoisyChecks(seed)
}
