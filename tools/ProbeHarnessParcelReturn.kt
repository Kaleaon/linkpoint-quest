package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.PARCEL_ACCESS_ALLOWED
import app.linkpoint.quest.xr.PARCEL_RETURN_ARM_LINE
import app.linkpoint.quest.xr.PARCEL_RETURN_OTHER
import app.linkpoint.quest.xr.PARCEL_RETURN_SENT_LINE
import app.linkpoint.quest.xr.ParcelAccessPanelHit
import app.linkpoint.quest.xr.ParcelAccessPanelLayout
import app.linkpoint.quest.xr.ParcelAccessPanelState
import app.linkpoint.quest.xr.VrParcelAccess
import app.linkpoint.quest.xr.parcelReturnArm
import app.linkpoint.quest.xr.parcelReturnArmStale
import app.linkpoint.quest.xr.parcelReturnRefusal
import app.linkpoint.quest.xr.renderParcelAccessPanelPixels

/**
 * ProbeHarness section 417 (M6 step 363) lives in
 * its own file, like sections 332-416:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.parcelReturnObjects
 * (ParcelReturnObjects, Low 199) sat vendored
 * with no caller — the shell could return one
 * grabbed object from the inspector but could
 * not clear the standing parcel of other
 * residents' objects, the flat viewer parcel
 * tools' bulk return. Now RETURN quarters the
 * access footer, two taps arm and send Other
 * only, RETURN SENT never RETURNED.
 */
internal fun parcelReturnChecks() {
    val loaded = VrParcelAccess.EMPTY
        .markLoading("Heliotrope", 7, "Home")
        .withReply(7, PARCEL_ACCESS_ALLOWED, emptyList())
    val asking = VrParcelAccess.EMPTY
        .markLoading("Heliotrope", 7, "Home")
    val elsewhere = VrParcelAccess.EMPTY
        .markLoading("Heliotrope", 9, "Next")
    val otherRegion = VrParcelAccess.EMPTY
        .markLoading("Elsewhere", 7, "Home")

    // --- 417. M6, parcel return others, step 363
    // (docs/M6-PARCEL-ACCESS.md).
    check("return type is Other only, never owner or group") {
        PARCEL_RETURN_OTHER == 8L
    }
    check("no parcel named refuses, nothing arms") {
        parcelReturnRefusal(VrParcelAccess.EMPTY) ==
            "NO PARCEL YET" &&
            parcelReturnArm(VrParcelAccess.EMPTY) == null
    }
    check("standing parcel arms carrying region and local id") {
        parcelReturnRefusal(loaded) == null &&
            parcelReturnArm(loaded)?.regionName == "Heliotrope" &&
            parcelReturnArm(loaded)?.parcelLocalId == 7
    }
    check("list ask still out does not refuse the return") {
        asking.loading && parcelReturnRefusal(asking) == null &&
            parcelReturnArm(asking)?.parcelLocalId == 7
    }
    check("arm over the same parcel is not stale") {
        val arm = parcelReturnArm(loaded)
        arm != null && !parcelReturnArmStale(arm, loaded) &&
            !parcelReturnArmStale(arm, asking)
    }
    check("arm over another parcel or region is stale") {
        val arm = parcelReturnArm(loaded)
        arm != null && parcelReturnArmStale(arm, elsewhere) &&
            parcelReturnArmStale(arm, otherRegion) &&
            parcelReturnArmStale(arm, VrParcelAccess.EMPTY)
    }
    check("arm line names the second tap whole") {
        PARCEL_RETURN_ARM_LINE ==
            "TAP AGAIN TO RETURN OTHER OBJECTS"
    }
    check("sent line never claims returned") {
        PARCEL_RETURN_SENT_LINE == "RETURN SENT - GRID DECIDES" &&
            !PARCEL_RETURN_SENT_LINE.contains("RETURNED")
    }
    check("footer quarters hit prev return back next, gaps miss") {
        val l = ParcelAccessPanelLayout
        fun centre(r: app.linkpoint.quest.xr.PanelRect) =
            l.itemAt(r.x + r.w / 2, r.y + r.h / 2)
        centre(l.prevButton) == ParcelAccessPanelHit.Prev &&
            centre(l.returnButton) ==
            ParcelAccessPanelHit.ReturnOthers &&
            centre(l.backButton) == ParcelAccessPanelHit.Back &&
            centre(l.nextButton) == ParcelAccessPanelHit.Next &&
            l.itemAt(
                (l.prevButton.x + l.prevButton.w +
                    l.returnButton.x) / 2,
                l.prevButton.y + l.prevButton.h / 2,
            ) == null &&
            l.itemAt(
                (l.returnButton.x + l.returnButton.w +
                    l.backButton.x) / 2,
                l.prevButton.y + l.prevButton.h / 2,
            ) == null
    }
    check("footer quarters share one row inside the span") {
        val l = ParcelAccessPanelLayout
        l.prevButton.y == l.returnButton.y &&
            l.returnButton.y == l.backButton.y &&
            l.backButton.y == l.nextButton.y &&
            l.prevButton.x == 0.0469f &&
            l.nextButton.x + l.nextButton.w <= 0.9532f &&
            l.prevButton.w == l.returnButton.w &&
            l.returnButton.w == l.backButton.w &&
            l.backButton.w == l.nextButton.w
    }
    check("armed return renders apart from standing") {
        val standing = renderParcelAccessPanelPixels(
            ParcelAccessPanelState(access = loaded), 1024, 512,
        )
        val armed = renderParcelAccessPanelPixels(
            ParcelAccessPanelState(
                access = loaded, returnArmed = true,
            ),
            1024, 512,
        )
        !standing.contentEquals(armed)
    }
    check("return label fits its quarter whole") {
        // RETURN at value type (scale 3, 18 px a
        // char) inside the quarter's 216 px.
        val quarterPx =
            (ParcelAccessPanelLayout.returnButton.w * 1024).toInt()
        "RETURN".length * 18 <= quarterPx
    }
}
