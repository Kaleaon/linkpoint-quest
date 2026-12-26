package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 932 (M6 step 878)
 * lives in its own file, like sections
 * 332-931. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 877's candidate — the same
 * transient family in remaining sub-view
 * switches beyond detail (mute detail,
 * parcel/estate, sit/lure/request detail
 * arms across row switch in place). Already
 * stood, now pinned: mute/lure/request/
 * friend open, row open and BACKs mirror
 * their clear sets, answers judge entry
 * identity, parcel add search judges kind +
 * region + parcel at add time, removal/add
 * judge the parcel underfoot, sit walk
 * target identity is judged and region
 * change cancels it. The real set: the
 * parcel ADD arm/draft/search stood across
 * row arm, RETURN arm, REFRESH and page
 * change though arming ADD disarms both
 * others; the RETURN confirm judged only
 * the stale snapshot, never the parcel or
 * region underfoot; region change left the
 * covenant and parcel views standing with
 * their arms; a near sit left a walk to a
 * different seat steering; detail-gone
 * render fallback cleared the message
 * filter but left the detail id + status
 * standing, so list taps dispatched to the
 * detail layout; parcel page never clamped
 * in render; panel close left the lure /
 * request list filters standing.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-SUBVIEW-ARMS.md.
 */
internal fun subViewArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun count(needle: String) =
        activity.split(needle).size - 1
    fun block(marker: String, span: Int): String {
        val at = activity.indexOf(marker)
        return if (at < 0) "" else
            activity.substring(at, minOf(at + span, activity.length))
    }

    // --- 932. M6, sub-view arms, step 878
    // (docs/M6-SUBVIEW-ARMS.md).
    check("sub-view arms: doc referenced") {
        activity.contains("M6-SUBVIEW-ARMS")
    }
    check("sub-view arms: mute detail-gone clears id") {
        block("Step 878 — the detail is gone", 500).let {
            it.contains("muteListRowId = null") &&
                it.contains("muteListStatus = \"\"")
        }
    }
    check("sub-view arms: lure/request/friend gone clear id") {
        count("lureSessionId = null") >= 6 &&
            count("requestFromId = null") >= 6 &&
            count("friendSessionId = null") >= 6
    }
    check("sub-view arms: parcel arms are a radio") {
        count("clearParcelAccessAdd()") >= 11 &&
            block("the three\n                                // parcel arms", 400)
                .contains("clearParcelAccessAdd()")
    }
    check("sub-view arms: refresh and page disarm add") {
        block("REFRESH disarms", 300)
            .contains("clearParcelAccessAdd()") &&
            count("clearParcelAccessAdd() // step 878") >= 2
    }
    check("sub-view arms: return judges parcel underfoot") {
        block("judged against the parcel", 900).let {
            it.contains("parcelNow.localId != arm.parcelLocalId") &&
                it.contains("arm.regionName !=")
        }
    }
    check("sub-view arms: region change closes parcel/estate") {
        block("the covenant and parcel", 1200).let {
            it.contains("covenantOpen = false") &&
                it.contains("parcelAccessOpen = false") &&
                it.contains("clearParcelAccessAdd()") &&
                it.contains("parcelAccessRequestedAtMs = 0")
        }
    }
    check("sub-view arms: near sit cancels walk") {
        block("a near sit supersedes", 500).let {
            it.contains("cancelWalkToSit()") &&
                it.contains("sendSitOnObject(target, localId)")
        }
    }
    check("sub-view arms: parcel page clamps in render") {
        block("Step 878 — page clamped against the", 600).let {
            it.contains("parcelAccessPage = parcelAccessPage.coerceIn(") &&
                it.contains("listedParcelAccessRows(parcelAccess)")
        }
    }
    check("sub-view arms: panel close clears list filters") {
        block("the list filter too, the\n        // BACK/open set", 400)
            .contains("lureFilterQuery = \"\"") &&
            block("the list filter too, the\n        // lure rule above", 400)
                .contains("teleportRequestFilterQuery = \"\"")
    }
    logDetailArmsChecks(seed)
}
