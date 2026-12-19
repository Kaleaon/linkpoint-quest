package app.linkpoint.quest.xr

/**
 * M6 parity, step 363 — return other residents'
 * objects from the parcel (docs/M6-PARCEL-ACCESS.md).
 *
 * Pure Kotlin, no Android imports: the parcel
 * owner's bulk-return tool, over the vendored
 * trunk `Messages.parcelReturnObjects`
 * (ParcelReturnObjects, Low 199) — present since
 * the seed, never called by this shell, while the
 * flat viewer's parcel tools return non-owner
 * objects in one action. This shell could return
 * one grabbed object (the inspector's RETURN) but
 * could not clear a parcel of everyone else's
 * things at all.
 *
 * Only the Other return type rides here: Owner
 * (2) and Group (4) returns would send the
 * wearer's own or their group's objects home —
 * a different, sharper tool, deliberately not
 * this step. The grid is the arbiter of whether
 * the wearer may return anything here at all
 * (parcel owner / estate rights): the status
 * reads RETURN SENT, never RETURNED, the
 * access-edit honesty rule.
 *
 * Two taps, the removal discipline: the first
 * arms (the arm carries the region + parcel it
 * was armed for, the add search's rule), the
 * second sends; an arm standing over a different
 * parcel refuses instead of returning objects
 * from a parcel the wearer never armed on.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** ParcelReturnObjects returnType for non-owner objects (the trunk builder's table). */
const val PARCEL_RETURN_OTHER: Long = 8L

/** One armed return: the parcel it was armed for — region name + parcel local id. */
data class ParcelReturnArm(
    val regionName: String,
    val parcelLocalId: Int,
) {
    // The parcel's region never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ParcelReturnArm(regionName=<redacted>, " +
            "parcelLocalId=$parcelLocalId)"
}

/**
 * Why arming a return must refuse, or null when
 * it may arm: no parcel named yet (the access
 * lists were never asked, so there is no parcel
 * to return from). A list ask still out does NOT
 * refuse — the parcel's identity is known the
 * moment the ask went out; only its lists are
 * pending, and a return reads no list.
 */
fun parcelReturnRefusal(access: VrParcelAccess): String? =
    if (access.parcelLocalId < 0) "NO PARCEL YET" else null

/** The arm for the standing parcel, or null when [parcelReturnRefusal] refuses. */
fun parcelReturnArm(access: VrParcelAccess): ParcelReturnArm? =
    if (parcelReturnRefusal(access) != null) {
        null
    } else {
        ParcelReturnArm(access.regionName, access.parcelLocalId)
    }

/**
 * True when [arm] no longer names the standing
 * parcel — the wearer walked or teleported after
 * arming, so confirming would return objects
 * from a parcel never armed on.
 */
fun parcelReturnArmStale(arm: ParcelReturnArm, access: VrParcelAccess): Boolean =
    arm.regionName != access.regionName ||
        arm.parcelLocalId != access.parcelLocalId

/** The first tap's status: what the second tap will do, named whole. */
const val PARCEL_RETURN_ARM_LINE: String =
    "TAP AGAIN TO RETURN OTHER OBJECTS"

/** The sent status: sent, never returned — the grid decides who may return. */
const val PARCEL_RETURN_SENT_LINE: String =
    "RETURN SENT - GRID DECIDES"
