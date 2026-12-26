package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 920 (M6 step 866)
 * lives in its own file, like sections
 * 332-919. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 865's candidate — the
 * scene-internal caches across the provider
 * switch (sync diff, lastEnvironment, media
 * texture registry, nameplate signature)
 * plus onDestroy disconnect order. The
 * nameplate signature already resets in
 * clearNameplates, and onDestroy already
 * releases sound/music/decoders, logs out
 * bounded, then cancels the scope. The real
 * set: a null snapshot cleared water/sky/
 * indirect/plates but left every drawn
 * object standing and the sync diff behind
 * it (local ids collide across regions, an
 * avatar's signature is constant), the
 * sync's environment gate outlived the
 * scene's cleared copy so an equal
 * environment never re-applied, lighting/
 * skybox kept the old region's values, and
 * the GPU registry fetched through the
 * first login's dead caps forever, its
 * media registry included.
 * Fix: provider-identity + null-snapshot
 * clearWorldCache whole, WorldSync.reset,
 * fetcher-identity retire of the GPU
 * registry after the drawn faces clear.
 * Shell-owned, no SEAM (GpuTextures stays
 * vendored byte-identical).
 * Docs: docs/M6-SCENE-CACHE.md.
 */
internal fun sceneCacheChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val scene = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "render/SyncedWorldScene.kt",
    ).readText()
    val sync = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "render/WorldSync.kt",
    ).readText()

    // --- 920. M6, scene cache, step 866
    // (docs/M6-SCENE-CACHE.md).
    check("scene cache: doc referenced") {
        scene.contains("M6-SCENE-CACHE") &&
            sync.contains("M6-SCENE-CACHE")
    }
    check("scene cache: sync reset whole") {
        sync.contains("fun reset() {") &&
            sync.contains("drawn.clear()") &&
            sync.contains("lastVersion = -1L") &&
            sync.contains("lastSync = 0L") &&
            sync.contains("lastEnvironment = null") &&
            sync.contains("lastStats = WorldStats()")
    }
    check("scene cache: provider identity judged") {
        scene.contains(
            "private var standingProvider: " +
                "WorldSnapshotProvider? = null",
        ) && scene.contains(
            "if (provider !== standingProvider) {",
        )
    }
    check("scene cache: null snapshot clears whole") {
        scene.contains(
            "val snapshot = provider?.snapshot()",
        ) && scene.contains(
            "if (snapshot == null) {",
        ) && scene.split("clearWorldCache()").size - 1 >= 3
    }
    check("scene cache: drawn and diff clear") {
        scene.contains(
            "for (localId in drawn.keys.toList()) " +
                "destroyDrawn(localId)\n" +
                "        sync.reset()",
        )
    }
    check("scene cache: environment resets") {
        scene.contains("lastEnvironment = null") &&
            scene.contains("val fresh = Lighting()") &&
            scene.contains("lighting.sky = fresh.sky") &&
            scene.contains("materials.relight(lighting)") &&
            scene.contains("skybox.setColor(")
    }
    check("scene cache: stats and plates reset") {
        scene.contains("stats = WorldStats()") &&
            scene.contains("waterDraw.clear()") &&
            scene.contains("skyDraw.clear()") &&
            scene.contains("clearIndirectLight()") &&
            scene.contains(
                "materials.relight(lighting)\n" +
                    "        clearNameplates()",
            )
    }
    check("scene cache: fetcher identity judged") {
        scene.contains(
            "private var gpuFetcher: TextureFetcher? = null",
        ) && scene.contains("fetcher !== gpuFetcher")
    }
    check("scene cache: retire clears before destroy") {
        scene.contains(
            "clearWorldCache()\n" +
                "            gpuTextures?.destroy()",
        ) && scene.contains("gpuFetcher = fetcher")
    }
    check("scene cache: onDestroy order stands") {
        val release = activity.indexOf("soundBackend?.release()")
        val logout = activity.indexOf(
            "regionConnect?.let { rc -> runBlocking { rc.logout() } }",
        )
        val cancel = activity.indexOf("regionScope.cancel()")
        release >= 0 && logout > release && cancel > logout
    }
}
