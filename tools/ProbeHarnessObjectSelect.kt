package app.linkpoint.quest.tools

import app.linkpoint.core.model.ObjectInspectInfo
import app.linkpoint.quest.xr.ObjectInspectEntry
import app.linkpoint.quest.xr.ObjectInspectPanelLayout
import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.VrObjectInspect
import app.linkpoint.quest.xr.inspectCreatorLine
import app.linkpoint.quest.xr.renderObjectInspectPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 411 (M6 step 357) lives in
 * its own file, like sections 332-410:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: the inspector rode only the Family pair
 * (Medium 5/10), which never carries the creator;
 * `Messages.objectSelect` (Low 110) /
 * `objectDeselect` (Low 111) and the full
 * ObjectProperties (Medium 9) decode sat vendored
 * with no caller and no dispatch. Now a refresh
 * selects, the full record merges (creator lands),
 * and closing deselects.
 */
internal fun objectSelectChecks() {
    val obj = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val owner = UUID.fromString("22222222-2222-2222-2222-222222222222")
    val creator = UUID.fromString("33333333-3333-3333-3333-333333333333")
    val group = UUID.fromString("44444444-4444-4444-4444-444444444444")
    val family = ObjectInspectEntry(
        objectId = obj, ownerId = owner, groupId = group,
        name = "Chair", description = "Sit",
        ownerMask = 0x7FFFFFFFL, saleType = 2, salePrice = 250,
    )
    val full = ObjectInspectInfo(
        objectId = obj, creatorId = creator, ownerId = owner,
        groupId = group, ownerMask = 0x7FFFFFFFL,
        saleType = 2, salePrice = 250,
        name = "Chair", description = "Sit",
    )

    // --- 411. M6, object select full properties,
    // step 357 (docs/M6-OBJECT-SELECT.md).
    check("full properties land the creator on the standing entry") {
        val merged = VrObjectInspect.EMPTY.withEntry(family)
            .withFullProperties(full).entryFor(obj)
        merged?.creatorId == creator && merged.name == "Chair" &&
            merged.ownerId == owner && merged.salePrice == 250
    }
    check("full properties with no standing entry stand alone") {
        val merged = VrObjectInspect.EMPTY.withFullProperties(full)
            .entryFor(obj)
        merged?.creatorId == creator && merged.ownerId == owner &&
            merged.groupId == group
    }
    check("full null owner/group/creator keep the standing values") {
        val standing = family.copy(creatorId = creator)
        val merged = VrObjectInspect.EMPTY.withEntry(standing)
            .withFullProperties(
                full.copy(
                    creatorId = null, ownerId = null, groupId = null,
                    name = "Chair Mk2",
                ),
            ).entryFor(obj)
        merged?.creatorId == creator && merged.ownerId == owner &&
            merged.groupId == group && merged.name == "Chair Mk2"
    }
    check("a family refresh never blanks a landed creator") {
        val merged = VrObjectInspect.EMPTY.withEntry(family)
            .withFullProperties(full)
            .withEntry(family.copy(name = "Chair Mk2"))
            .entryFor(obj)
        merged?.creatorId == creator && merged.name == "Chair Mk2"
    }
    check("full merge leaves loading and failed narration standing") {
        val loading = VrObjectInspect.EMPTY.markLoading(obj)
            .withFullProperties(full)
        loading.isLoading(obj) && !loading.hasFailed(obj) &&
            loading.entryFor(obj)?.creatorId == creator
    }
    check("full merge touches only its own object") {
        val other = UUID.fromString("55555555-5555-5555-5555-555555555555")
        val cache = VrObjectInspect.EMPTY
            .withEntry(family.copy(objectId = other))
            .withFullProperties(full)
        cache.entryFor(other)?.creatorId == null &&
            cache.entryFor(obj)?.creatorId == creator
    }
    check("creator line reads dash until known, Resident unresolved") {
        inspectCreatorLine(family, "") == "CREATOR: -" &&
            inspectCreatorLine(family, "Pyn") == "CREATOR: -" &&
            inspectCreatorLine(family.copy(creatorId = creator), "") ==
            "CREATOR: Resident" &&
            inspectCreatorLine(family.copy(creatorId = creator), "Pyn") ==
            "CREATOR: Pyn"
    }
    check("creator row sits between owner and group at the 25 px pitch") {
        val ownerRow = ObjectInspectPanelLayout.ownerRow
        val creatorRow = ObjectInspectPanelLayout.creatorRow
        val groupRow = ObjectInspectPanelLayout.groupRow
        val baseRow = ObjectInspectPanelLayout.basePermsRow
        val pitch = 25f / 512f
        kotlin.math.abs((creatorRow.y - ownerRow.y) - pitch) < 1e-4f &&
            kotlin.math.abs((groupRow.y - creatorRow.y) - pitch) < 1e-4f &&
            creatorRow.x == ownerRow.x && creatorRow.w == ownerRow.w &&
            baseRow.y + baseRow.h <= 392f / 512f
    }
    check("field rows keep one 25 px pitch owner to base, clear of back") {
        val rows = listOf(
            ObjectInspectPanelLayout.ownerRow,
            ObjectInspectPanelLayout.creatorRow,
            ObjectInspectPanelLayout.groupRow,
            ObjectInspectPanelLayout.permsRow,
            ObjectInspectPanelLayout.saleRow,
            ObjectInspectPanelLayout.everyoneRow,
            ObjectInspectPanelLayout.nextOwnerRow,
            ObjectInspectPanelLayout.groupPermsRow,
            ObjectInspectPanelLayout.basePermsRow,
        )
        val pitch = 25f / 512f
        rows.zipWithNext().all { (a, b) ->
            kotlin.math.abs((b.y - a.y) - pitch) < 1e-4f &&
                a.h == b.h && a.x == b.x && a.w == b.w
        }
    }
    check("name and description rows stand where they were") {
        val name = ObjectInspectPanelLayout.nameRow
        val desc = ObjectInspectPanelLayout.descriptionArea
        kotlin.math.abs(name.y - 52f / 512f) < 1e-4f &&
            kotlin.math.abs(desc.y - 108f / 512f) < 1e-4f &&
            kotlin.math.abs(
                ObjectInspectPanelLayout.ownerRow.y - 164f / 512f,
            ) < 1e-4f
    }
    check("inspector render draws the creator line from creator alone") {
        val known = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = family.copy(creatorId = creator),
                ownerName = "Joe", creatorName = "Pyn",
                groupName = "Builders",
            ), 1024, 512,
        )
        val unknown = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = family, ownerName = "Joe",
                groupName = "Builders",
            ), 1024, 512,
        )
        val again = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = family.copy(creatorId = creator),
                ownerName = "Joe", creatorName = "Pyn",
                groupName = "Builders",
            ), 1024, 512,
        )
        !known.contentEquals(unknown) && known.contentEquals(again)
    }
    check("a long creator name fits whole by stepping down") {
        val long = "A".repeat(90)
        val pixels = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = family.copy(creatorId = creator),
                ownerName = "Joe", creatorName = long,
                groupName = "Builders",
            ), 1024, 512,
        )
        val short = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = family.copy(creatorId = creator),
                ownerName = "Joe", creatorName = "Pyn",
                groupName = "Builders",
            ), 1024, 512,
        )
        pixels.size == 1024 * 512 * 4 && !pixels.contentEquals(short)
    }
}
