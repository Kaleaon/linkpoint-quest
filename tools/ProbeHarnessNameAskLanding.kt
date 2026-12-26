package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 918 (M6 step 864)
 * lives in its own file, like sections
 * 332-917. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 863's candidate — the
 * remaining scope-launched activity
 * landings outside the connect callbacks.
 * Most already judge: the seven log
 * exports (855), the reader/teleport
 * fetches (853), the invite answers
 * (854), the inventory/landmark/picker
 * folder fetches (generation bumped on
 * fresh login, 847/848), the silent
 * root/outfit fetches (849), the login
 * connect result (850), the group-members
 * caps fetch (connect identity, 852),
 * and the connect-internal media/caps/
 * environment launches (circuit epoch,
 * 851/852). The one unjudged family:
 * every display-name ask launched
 * `{ regionConnect?.resolveDisplayNames }`,
 * re-reading the connect inside the
 * launch body — a launch still queued
 * when a fresh login replaced the
 * connect asked the NEW login's connect
 * for the old login's ids (cache marks +
 * merge, legacy UUIDNameRequest on its
 * circuit). Fifteen sites: five outside
 * the callbacks (friends list, event
 * detail owner, area-search owners,
 * ledger counterpart, presence listener)
 * and ten inside entry-judged callbacks,
 * whose judge runs at callback time, not
 * launch-body time.
 * Fix: launchResolveDisplayNames captures
 * the connect before launching; all
 * fifteen sites ride it. Shell-owned,
 * no SEAM. Docs: docs/M6-NAME-ASK-LANDING.md.
 */
internal fun nameAskLandingChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun count(needle: String): Int =
        activity.split(needle).size - 1
    val helperStart = activity.indexOf(
        "private fun launchResolveDisplayNames(",
    )
    val helper = if (helperStart >= 0) {
        activity.substring(
            helperStart,
            minOf(helperStart + 300, activity.length),
        )
    } else {
        ""
    }

    // --- 918. M6, name-ask landing, step 864
    // (docs/M6-NAME-ASK-LANDING.md).
    check("name ask landing: helper present") {
        helperStart >= 0 &&
            activity.contains("M6-NAME-ASK-LANDING")
    }
    check("name ask landing: capture before launch") {
        val capture = helper.indexOf(
            "val rc = regionConnect ?: return",
        )
        val launch = helper.indexOf("regionScope.launch")
        capture >= 0 && launch > capture
    }
    check("name ask landing: body uses captured") {
        helper.contains(
            "regionScope.launch { rc.resolveDisplayNames(ids) }",
        )
    }
    check("name ask landing: no re-read launch left") {
        count("regionConnect?.resolveDisplayNames(") == 0
    }
    check("name ask landing: fifteen sites ride it") {
        // 15 call sites + the definition.
        count("launchResolveDisplayNames(") == 16
    }
    check("name ask landing: outside sites ride it") {
        activity.contains(
            "launchResolveDisplayNames(setOf(row.ownerId))",
        ) && activity.contains(
            "launchResolveDisplayNames(owners.toSet())",
        ) && activity.contains(
            "launchResolveDisplayNames(setOf(id))",
        )
    }
    check("name ask landing: presence site rides it") {
        activity.contains(
            "if (unresolved.isNotEmpty()) " +
                "launchResolveDisplayNames(unresolved)",
        )
    }
    check("name ask landing: callback sites ride it") {
        activity.contains(
            "launchResolveDisplayNames(setOf(partner))",
        ) && activity.contains(
            "launchResolveDisplayNames(setOf(creator))",
        ) && activity.contains(
            "launchResolveDisplayNames(unnamed)",
        ) && count(
            "launchResolveDisplayNames(setOf(owner))",
        ) == 2 &&
            count(
                "setOf(notice.",
            ) == 2
    }
    check("name ask landing: epoch judge stands") {
        // The captured connect's own step-852
        // circuit-epoch judge still guards the
        // fetch + legacy fallback inside.
        File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "session/RegionConnect.kt",
        ).readText().let { connect ->
            connect.contains(
                "suspend fun resolveDisplayNames(",
            ) && connect.contains("circuitLandingStands(")
        }
    }
    check("name ask landing: one definition") {
        count("fun launchResolveDisplayNames(") == 1 &&
            count("rc.resolveDisplayNames(ids)") == 1
    }
}
