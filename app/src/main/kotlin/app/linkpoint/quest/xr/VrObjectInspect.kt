package app.linkpoint.quest.xr

import app.linkpoint.core.model.ObjectInspectInfo
import app.linkpoint.core.model.ObjectPayPrice
import app.linkpoint.core.net.Incoming
import java.util.UUID

/**
 * M6 parity, step 81 — inspect a touched object from VR
 * (docs/M6-OBJECT-INSPECT.md).
 *
 * Pure Kotlin, no Android imports: a tap on an in-world object
 * (M6 steps 23/24 — a tap is a short hold, a drag is a move)
 * opens the inspector for it — the object's name, description,
 * owner, group, permissions and sale state as the grid sent
 * them, over the trunk's RequestObjectPropertiesFamily
 * (Medium 5) / ObjectPropertiesFamily (Medium 10) pair, the
 * lightweight hover/inspect path the flat viewer's
 * `ViewerSession.requestObjectProperties` rides with
 * requestFlags 0 for a plain request. The panel is the same
 * quad swapchain, the same panel geometry, the same laser +
 * trigger-click pointer as the form, the keyboard, the chat
 * view and the rest — no native change rides this step.
 *
 * The record is the wire fields, by object id: the name, the
 * description, the owner and group ids, the five permission
 * masks, and the sale type + price. The owner and group names
 * are NOT here: names resolve live through the region
 * connect's display-name cache (the friends list's discipline
 * — docs/M6-FRIENDS-LIST.md) and the group-name cache (the
 * invite rows' discipline — docs/M6-GROUP-INVITES.md), so a
 * name resolving while the view is open renames the panel at
 * once, and an unresolved owner reads "Resident", never a
 * UUID. A zero group id means no group — the panel reads "-",
 * never "..." — while an unnamed group reads "..." until the
 * grid answers.
 *
 * The PERMS line reads the owner mask — the object's current
 * owner permissions, the same reading the flat viewer's
 * properties floater leads with. The everyone and next-owner
 * masks ride their own lines now (M6 step 82,
 * docs/M6-OBJECT-INSPECT-PERMS.md): a wearer who wants to
 * know what *they* can do with an object they do not own
 * reads the owner mask here and the everyone mask there.
 * The group mask rides its own line too (M6 step 116,
 * docs/M6-OBJECT-INSPECT-GROUP-PERMS.md), and the base mask
 * rides its own line as well (M6 step 155,
 * docs/M6-OBJECT-INSPECT-BASE-PERMS.md) — the five masks
 * the step-81 record carried are all rendered now.
 *
 * The SALE line reads the price and the sale type — the
 * type word (original / copy / contents) verified three ways
 * before it was rendered (M6 step 83,
 * docs/M6-OBJECT-INSPECT-SALE-TYPE.md): the SL wiki's
 * ObjectProperties Sale Type table (0x00 FS_NOT, 0x01
 * FS_ORIGINAL, 0x02 FS_COPY, 0x03 FS_CONTENTS),
 * linkpoint-base's SALE_TYPE_NAMES ("not" / "orig" / "copy" /
 * "cntn", in wire order, from llsaleinfo.cpp's FOR_SALE_NAMES),
 * and the vendored trunk's ObjectInspectInfo.saleTypeLabel
 * (1 Original / 2 Copy / 3 Contents) — all three agree, so
 * the line reads "SALE: L$ <price> (COPY)" while the grid
 * lists the object and "SALE: NOT FOR SALE" otherwise. An
 * undefined code is not a listing: the line follows the
 * trunk's isForSale rule (saleType in 1..3), so a code the
 * wiki does not define reads NOT FOR SALE instead of a price
 * with no word.
 *
 * The cache is this login's: an object inspected once is kept
 * for the login, a fresh login starts empty, and a failed
 * request stays failed until the wearer reopens the view —
 * the retry is a fresh request, never a stale error. A
 * re-inspect re-asks (M6 step 84,
 * docs/M6-OBJECT-INSPECT-REFRESH.md): the grid's properties
 * CAN change under the wearer — a sale or a perm change after
 * the first inspect — so reopening sends a fresh request and
 * the reply replaces the cached record; the old record stays
 * visible while the refresh is in flight (stale-while-revalidate),
 * and a refresh that goes nowhere keeps the old record too,
 * with the status line naming the miss. A request that went out
 * but was never answered stays loading: the simulator answers
 * every plain request, and a reply that never arrives is a
 * grid problem the shell cannot distinguish from a slow one,
 * so the view says LOADING... until the wearer closes it —
 * the profile's discipline, not a timeout the shell invented.
 *
 * DESCRIPTION FILTER (M6, step 250 — docs/M6-OBJECT-
 * DESCRIPTION-FILTER.md): the inspector used to cap
 * the object's description at two wrapped lines with
 * "..." on the claim 127 characters fits two lines
 * at panel width — true only unbroken: explicit
 * breaks / short lines wrap past two lines well
 * inside 127 characters and the tail was
 * unreachable, the textbox dialog's defect (step
 * 249). Now it wraps whole, pages two lines at a
 * time and filters by its displayed wrapped lines.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many wrapped DESCRIPTION lines one inspect page shows (step 250): the view used to cap the text here with "..." and the rest was unreachable; now it pages whole, two lines a page, and filters. */
const val OBJECT_INSPECT_DESCRIPTION_MAX_LINES: Int = 2

/**
 * The SL permission-mask bits (SL wiki, llGetObjectPermMask /
 * llGetInventoryPermMask — PERM_ALL 0x7FFFFFFF is
 * Move/Modify/Copy/Transfer): the four bits a mask can carry.
 * MOVE is 0x80000, not the 0x1000 a reader might guess from
 * the other three — the wiki's table is the authority, and
 * the harness pins all four.
 */
object ObjectPermBits {
    /** Move permission. */
    const val MOVE: Long = 0x00080000L
    /** Modify permission. */
    const val MODIFY: Long = 0x00004000L
    /** Copy permission. */
    const val COPY: Long = 0x00008000L
    /** Transfer permission. */
    const val TRANSFER: Long = 0x00002000L
}

/**
 * One object's inspected properties as the grid sent them:
 * the object id, the owner and group ids, the name and
 * description, the five permission masks, and the sale type
 * (0 = not for sale, 1 original / 2 copy / 3 contents — the
 * wiki's Sale Type table, verified in step 83) + price. A blank name
 * stays blank (the panel reads it as "-"); a zero group id
 * stays zero (the panel reads it as no group).
 */
data class ObjectInspectEntry(
    val objectId: UUID,
    val ownerId: UUID,
    val groupId: UUID,
    val name: String,
    val description: String,
    val baseMask: Long = 0L,
    val ownerMask: Long = 0L,
    val groupMask: Long = 0L,
    val everyoneMask: Long = 0L,
    val nextOwnerMask: Long = 0L,
    val saleType: Int = 0,
    val salePrice: Int = 0,
    /**
     * The creator id (M6 step 357) — only the full
     * ObjectProperties (Medium 9) carries it; the
     * Family reply (Medium 10) does not, so null
     * means "not yet asked / grid sent none", never
     * "nobody made it".
     */
    val creatorId: UUID? = null,
) {
    // The object name and description never ride a
    // toString (M6 step 512).
    override fun toString(): String =
        "ObjectInspectEntry(objectId=$objectId, " +
            "ownerId=$ownerId, groupId=$groupId, " +
            "name=<redacted>, description=<redacted>, " +
            "baseMask=$baseMask, ownerMask=$ownerMask, " +
            "groupMask=$groupMask, " +
            "everyoneMask=$everyoneMask, " +
            "nextOwnerMask=$nextOwnerMask, " +
            "saleType=$saleType, salePrice=$salePrice, " +
            "creatorId=$creatorId)"
}

/**
 * The wire reply as the shell's record — the fields the
 * simulator sent, nothing invented: a blank name stays blank
 * (the panel reads it as "-"), a zero group stays zero (the
 * panel reads it as no group), and the masks ride as the
 * reply carried them.
 */
fun objectInspectEntryOf(props: Incoming.ObjectPropertiesFamily): ObjectInspectEntry =
    ObjectInspectEntry(
        objectId = props.objectId,
        ownerId = props.ownerId,
        groupId = props.groupId,
        name = props.name,
        description = props.description,
        baseMask = props.baseMask,
        ownerMask = props.ownerMask,
        groupMask = props.groupMask,
        everyoneMask = props.everyoneMask,
        nextOwnerMask = props.nextOwnerMask,
        saleType = props.saleType,
        salePrice = props.salePrice,
    )

/**
 * The permission words set in [mask], in the wiki's PERM_ALL
 * order — Move, Modify, Copy, Transfer — so a full mask reads
 * "MOVE MODIFY COPY TRANSFER" and a reader comparing against
 * the wiki finds the same order. An empty mask reads no words.
 */
fun permWords(mask: Long): List<String> {
    val words = ArrayList<String>(4)
    if (mask and ObjectPermBits.MOVE != 0L) words += "MOVE"
    if (mask and ObjectPermBits.MODIFY != 0L) words += "MODIFY"
    if (mask and ObjectPermBits.COPY != 0L) words += "COPY"
    if (mask and ObjectPermBits.TRANSFER != 0L) words += "TRANSFER"
    return words
}

/**
 * The PERMS line for [entry] — the owner mask's words, or
 * "PERMS: NONE" when the owner mask grants nothing. The
 * owner mask is the reading: the object's current owner
 * permissions, the same line the flat viewer's properties
 * floater leads with.
 */
fun inspectPermsLine(entry: ObjectInspectEntry): String {
    val words = permWords(entry.ownerMask)
    return if (words.isEmpty()) "PERMS: NONE" else "PERMS: ${words.joinToString(" ")}"
}

/**
 * The EVERYONE line for [entry] — the everyone mask's words,
 * or "EVERYONE: NONE" when it grants nothing. The everyone
 * mask is what a wearer who does not own the object can do
 * with it — the line the flat viewer's properties floater
 * shows beside the owner mask.
 */
fun inspectEveryoneLine(entry: ObjectInspectEntry): String {
    val words = permWords(entry.everyoneMask)
    return if (words.isEmpty()) "EVERYONE: NONE" else "EVERYONE: ${words.joinToString(" ")}"
}

/**
 * The NEXT OWNER line for [entry] — the next-owner mask's
 * words, or "NEXT OWNER: NONE" when it grants nothing. The
 * next-owner mask is what the next owner of the object may do
 * with it once it changes hands — the line the flat viewer's
 * properties floater shows beside the everyone mask.
 */
fun inspectNextOwnerLine(entry: ObjectInspectEntry): String {
    val words = permWords(entry.nextOwnerMask)
    return if (words.isEmpty()) "NEXT OWNER: NONE" else "NEXT OWNER: ${words.joinToString(" ")}"
}

/**
 * The GROUP PERMS line for [entry] — the group mask's words, or
 * "GROUP PERMS: NONE" when it grants nothing (M6 step 116,
 * docs/M6-OBJECT-INSPECT-GROUP-PERMS.md). The group mask is what
 * the object's group may do with it — the line the flat viewer's
 * properties floater shows beside the owner mask, and one of the
 * two masks the step-81 record carried that the inspector did not
 * render (the base mask is the other, rendered by M6 step 155).
 * The label reads GROUP PERMS, not GROUP: the GROUP row
 * already names the group, and this row names what the group may
 * do — the same distinction the PERMS row (the owner mask) keeps
 * from the OWNER row (the owner's name).
 */
fun inspectGroupLine(entry: ObjectInspectEntry): String {
    val words = permWords(entry.groupMask)
    return if (words.isEmpty()) "GROUP PERMS: NONE" else "GROUP PERMS: ${words.joinToString(" ")}"
}

/**
 * The BASE PERMS line for [entry] — the base mask's words, or
 * "BASE PERMS: NONE" when it grants nothing (M6 step 155,
 * docs/M6-OBJECT-INSPECT-BASE-PERMS.md). The base mask is what
 * the object itself may do — the ceiling the owner / group /
 * everyone / next-owner masks sit under, not a permission any
 * one party holds: a base without COPY explains why no mask
 * below it can grant COPY. On most objects the base mask is
 * everything-granted, so the line reads the full four words
 * and earns its row exactly when it does not. The label reads
 * BASE PERMS, not BASE: the row names what the base may do,
 * the same distinction the PERMS row (the owner mask) keeps
 * from the OWNER row (the owner's name).
 */
fun inspectBaseLine(entry: ObjectInspectEntry): String {
    val words = permWords(entry.baseMask)
    return if (words.isEmpty()) "BASE PERMS: NONE" else "BASE PERMS: ${words.joinToString(" ")}"
}

/**
 * The sale-type word for [saleType] — the wiki's Sale Type
 * table, verified three ways before it was rendered (M6 step
 * 83, docs/M6-OBJECT-INSPECT-SALE-TYPE.md): the SL wiki's
 * ObjectProperties table (0x00 FS_NOT, 0x01 FS_ORIGINAL, 0x02
 * FS_COPY, 0x03 FS_CONTENTS), linkpoint-base's SALE_TYPE_NAMES
 * ("not" / "orig" / "copy" / "cntn", in wire order, from
 * llsaleinfo.cpp's FOR_SALE_NAMES), and the vendored trunk's
 * ObjectInspectInfo.saleTypeLabel (1 Original / 2 Copy / 3
 * Contents) — all three agree. Uppercase, the panel's word
 * style (MOVE MODIFY COPY TRANSFER), not the trunk label's
 * title case. Null for 0 and for any code the wiki does not
 * define — an undefined code is not a listing, so the SALE
 * line reads NOT FOR SALE for it instead of a price with no
 * word.
 */
fun saleTypeWord(saleType: Int): String? = when (saleType) {
    1 -> "ORIGINAL"
    2 -> "COPY"
    3 -> "CONTENTS"
    else -> null
}

/**
 * The SALE line for [entry] — "SALE: L$ <price> (<word>)"
 * while the grid lists it, "SALE: NOT FOR SALE" otherwise.
 * Listed follows the trunk's isForSale rule (saleType in
 * 1..3): a code outside that range is not a listing, even
 * with a price on the wire — the step-81 rule (anything but
 * 0 listed) would have read a price with no word for an
 * undefined code.
 */
fun inspectSaleLine(entry: ObjectInspectEntry): String {
    val word = saleTypeWord(entry.saleType)
    return if (word == null) "SALE: NOT FOR SALE" else "SALE: L$ ${entry.salePrice} ($word)"
}

/**
 * The CREATOR line for [entry] (M6 step 357) —
 * "CREATOR: <name>" once the full ObjectProperties
 * named a creator, an unresolved name reading
 * "Resident" (the owner row's discipline, never a
 * UUID), and "CREATOR: -" while no creator is
 * known: the Family reply carries none, so the
 * dash is "not yet answered", never a claim the
 * object made itself.
 */
fun inspectCreatorLine(entry: ObjectInspectEntry, creatorName: String): String =
    if (entry.creatorId == null) "CREATOR: -"
    else "CREATOR: ${creatorName.ifBlank { "Resident" }}"

/**
 * The DESCRIPTION wrapped whole (step 250 — docs/M6-
 * OBJECT-DESCRIPTION-FILTER.md): word-wrapped
 * ([wrapDialogMessage] — the dialog view's wrapper,
 * so the views wrap alike), no cap and no "..." —
 * the panel pages it
 * [OBJECT_INSPECT_DESCRIPTION_MAX_LINES] lines at a
 * time under its label, so a description with
 * explicit breaks is readable to its end. A blank
 * description wraps to nothing — the panel draws
 * "DESCRIPTION: -" for it, unfiltered.
 */
fun objectInspectDescriptionLines(description: String, maxChars: Int): List<String> =
    if (description.isBlank()) emptyList()
    else wrapDialogMessage(description, maxChars)

/**
 * How many characters one description line holds at
 * this panel size (step 250) — the one definition
 * the renderer draws with and the activity clamps /
 * counts with, so the counted lines are the drawn
 * lines. The lines keep the description area's full
 * width, under their label.
 */
fun objectDescriptionMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (ObjectInspectPanelLayout.descriptionArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/**
 * The longest object-description-filter query the
 * keyboard takes (step 250 — docs/M6-OBJECT-
 * DESCRIPTION-FILTER.md): the readers' cap.
 */
const val OBJECT_DESCRIPTION_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped description lines narrowed to [query]
 * (step 250): the role-description filter (step
 * 246) over an object description. A blank query
 * is the identity — every wrapped line, order
 * untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of each
 * displayed wrapped line alone, never concatenated,
 * so a phrase split across a wrap boundary does
 * not match. The NAME / OWNER / GROUP / PERMS /
 * SALE rows are not description lines, never
 * haystacks; the object, owner and group ids never
 * are either; the wrap never changes under a query.
 * Purely local: no wire, no re-fetch.
 */
fun objectDescriptionFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on the inspector's FILTER button means (step 250). */
sealed interface ObjectDescriptionFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : ObjectDescriptionFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : ObjectDescriptionFilterTap
}

/** One FILTER tap, gated (step 250) — blank DONE clears the same way ([objectDescriptionFilterApply]). */
fun objectDescriptionFilterTap(query: String): ObjectDescriptionFilterTap =
    if (query.isBlank()) ObjectDescriptionFilterTap.OpenKeyboard
    else ObjectDescriptionFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 250): the
 * draft trimmed, capped at
 * [OBJECT_DESCRIPTION_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun objectDescriptionFilterApply(draft: String): String =
    draft.trim().take(OBJECT_DESCRIPTION_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 250)
 * — the query and the match count against the
 * whole wrapped description; a blank query reads
 * empty.
 */
fun objectDescriptionFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a wrapped description runs to, at
 * [OBJECT_INSPECT_DESCRIPTION_MAX_LINES] lines a
 * page — at least one, so a short description is
 * one page.
 */
fun objectDescriptionPageCount(lines: List<String>): Int =
    maxOf(1, (lines.size + OBJECT_INSPECT_DESCRIPTION_MAX_LINES - 1) / OBJECT_INSPECT_DESCRIPTION_MAX_LINES)

/** The description lines one page shows — clamped to the first / last page. */
fun objectDescriptionPageLines(lines: List<String>, page: Int): List<String> {
    val pages = objectDescriptionPageCount(lines)
    val p = page.coerceIn(0, pages - 1)
    return lines.drop(p * OBJECT_INSPECT_DESCRIPTION_MAX_LINES).take(OBJECT_INSPECT_DESCRIPTION_MAX_LINES)
}

/**
 * The DESCRIPTION label (step 250): "DESCRIPTION:"
 * with the match counts "(m/t)" first while a query
 * stands, then the description page "(p/n)" when
 * the text pages — the readers' title shape, on
 * the label row, the space the label band leaves
 * left of the FILTER button. A blank description
 * unfiltered is the renderer's dash, never this
 * label's.
 */
fun objectDescriptionLabel(
    query: String,
    matched: Int,
    total: Int,
    page: Int,
    pageCount: Int,
): String {
    val pages = maxOf(1, pageCount)
    val counts = if (query.isNotBlank()) " ($matched/$total)" else ""
    val paging = if (pages > 1) " (${page.coerceIn(0, pages - 1) + 1}/$pages)" else ""
    return "DESCRIPTION:$counts$paging"
}

/**
 * The inspected objects this login, keyed by object id — an
 * immutable value, so one volatile write swaps the whole cache
 * (the profile discipline): the region scope writes it (the
 * object-properties listener) while the loop thread reads it
 * (the pixels provider) and the loop thread writes it too
 * (opening an inspector marks it loading) — no torn reads.
 * [loading] is the ids with a request in flight; [failed] the
 * ids whose last request failed (a failed id retries when the
 * wearer reopens the view — [markLoading] clears the failure,
 * so a retry is never stuck on a stale error). A fresh login
 * starts empty. The pay prices ride the same cache (M6 step
 * 109): a PayPriceReply is cached per object id alongside its
 * properties entry, so the inspector's PAY band button can
 * show without a second round trip.
 */
data class VrObjectInspect(
    val entries: Map<UUID, ObjectInspectEntry> = emptyMap(),
    val loading: Set<UUID> = emptySet(),
    val failed: Set<UUID> = emptySet(),
    val payPrices: Map<UUID, ObjectPayPrice> = emptyMap(),
) {
    // The inspected objects never ride a toString
    // (M6 step 512).
    override fun toString(): String =
        "VrObjectInspect(entries=<redacted:${entries.size}>, " +
            "loading=<redacted:${loading.size}>, " +
            "failed=<redacted:${failed.size}>, " +
            "payPrices=<redacted:${payPrices.size}>)"

    companion object {
        val EMPTY = VrObjectInspect()
    }

    /** The cached properties for [id], or null when none arrived yet. */
    fun entryFor(id: UUID): ObjectInspectEntry? = entries[id]

    /** True while a request for [id] is in flight. */
    fun isLoading(id: UUID): Boolean = id in loading

    /** True when [id]'s last request failed (and no retry is in flight). */
    fun hasFailed(id: UUID): Boolean = id in failed

    /** The cached pay price for [id], or null when none arrived yet. */
    fun payPriceFor(id: UUID): ObjectPayPrice? = payPrices[id]

    /**
     * Mark [id] loading — a fresh request, or a retry after a
     * failure (the failure clears, so the retry is never stuck
     * on the old error). A cached entry stands: a re-request
     * never drops the properties the wearer already saw.
     */
    fun markLoading(id: UUID): VrObjectInspect =
        copy(loading = loading + id, failed = failed - id)

    /**
     * Mark [id] failed — the request had nowhere to go (not
     * connected) — and no longer loading, so the view reads
     * "COULD NOT LOAD" instead of "LOADING..." forever. A
     * cached entry stands: a failed re-request never drops the
     * properties the wearer already saw.
     */
    fun markFailed(id: UUID): VrObjectInspect =
        copy(loading = loading - id, failed = failed + id)

    /**
     * Record [entry], clearing its loading mark (and
     * any failure — the answer arrived). A Family
     * entry carries no creator (step 357), so a
     * standing creator survives a Family refresh —
     * the refresh re-asks the full properties too,
     * but until that lands the creator row must not
     * blank back to unknown.
     */
    fun withEntry(entry: ObjectInspectEntry): VrObjectInspect {
        val kept = if (entry.creatorId == null) {
            entry.copy(creatorId = entries[entry.objectId]?.creatorId)
        } else {
            entry
        }
        return copy(
            entries = entries + (kept.objectId to kept),
            loading = loading - kept.objectId,
            failed = failed - kept.objectId,
        )
    }

    /**
     * Merge one full ObjectProperties record (step
     * 357): the shared fields take the full reply's
     * values (it is the later, fuller answer), the
     * creator lands, and a null owner/group/creator
     * in the full reply keeps the standing value —
     * the decode reads a zero id as null, and a zero
     * the Family reply already named past must not
     * erase it. Loading/failed stand: the Family
     * request owns that narration.
     */
    fun withFullProperties(info: ObjectInspectInfo): VrObjectInspect {
        val old = entries[info.objectId]
        val merged = ObjectInspectEntry(
            objectId = info.objectId,
            ownerId = info.ownerId ?: old?.ownerId ?: UUID(0, 0),
            groupId = info.groupId ?: old?.groupId ?: UUID(0, 0),
            name = info.name,
            description = info.description,
            baseMask = info.baseMask,
            ownerMask = info.ownerMask,
            groupMask = info.groupMask,
            everyoneMask = info.everyoneMask,
            nextOwnerMask = info.nextOwnerMask,
            saleType = info.saleType,
            salePrice = info.salePrice,
            creatorId = info.creatorId ?: old?.creatorId,
        )
        return copy(entries = entries + (merged.objectId to merged))
    }

    /** Cache [payPrice] for its object; a later reply replaces it. */
    fun withPayPrice(payPrice: ObjectPayPrice): VrObjectInspect =
        copy(payPrices = payPrices + (payPrice.objectId to payPrice))
}
