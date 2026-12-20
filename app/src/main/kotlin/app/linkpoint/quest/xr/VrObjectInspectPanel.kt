package app.linkpoint.quest.xr

import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 81 — the object inspector view
 * (docs/M6-OBJECT-INSPECT.md).
 *
 * Step 82 (docs/M6-OBJECT-INSPECT-PERMS.md) adds the
 * EVERYONE and NEXT OWNER rows in the free band between
 * SALE and BACK — the masks the step-81 record already
 * carried, rendered at last.
 *
 * Step 83 (docs/M6-OBJECT-INSPECT-SALE-TYPE.md) names the
 * sale type on the SALE row — "SALE: L$ <price> (COPY)" while
 * the grid lists the object — the type word verified three
 * ways against the wiki, linkpoint-base and the trunk before
 * it was rendered. No layout change rides this step: the word
 * sits inside the SALE row, clipped to its prefix like every
 * other row.
 *
 * Step 84 (docs/M6-OBJECT-INSPECT-REFRESH.md) refreshes the
 * inspector on reopen — a cached entry re-asks, and the old
 * record stays on the panel while the refresh is in flight or
 * after it fails, so the wearer never loses what they were
 * reading to a spinner; LOADING... and COULD NOT LOAD are
 * first-inspect states now, when no record exists yet.
 *
 * Step 89 (docs/M6-OBJECT-INSPECT-MANUAL-REFRESH.md) adds
 * the manual refresh while the inspector is open — a REFRESH
 * button in the free band between BACK and the status line,
 * the profile view's edit-band geometry, full width. A tap
 * re-sends the same plain request the first inspect sends;
 * while a request is in flight the button is dimmed and the
 * tap is inert (the invite view's in-flight guard), so a
 * refresh can never stack two requests. The status line
 * still reads REFRESHING... / LOADING... while the request is
 * out and keeps the last request's word after it lands — the
 * profile's discipline, shared with the inspector since
 * step 84; the button going teal again is the live idle
 * signal, and clearing the status on landing is a later
 * chunk shared with the profile.
 *
 * Step 95 (docs/M6-OBJECT-BUY.md) adds BUY beside REFRESH
 * while the grid lists the object: the band halves — REFRESH
 * the left half, BUY the right — the profile view's edit-band
 * halving (step 87), so a listed object is bought from the
 * inspector in two taps and an unlisted one keeps REFRESH
 * full width, exactly as before.
 *
 * Step 116 (docs/M6-OBJECT-INSPECT-GROUP-PERMS.md) renders
 * the GROUP PERMS row — the group mask's words, one of the two
 * masks the step-81 record carried that the inspector did not
 * render (the base mask is the other, rendered by step 155) —
 * and re-pitches the field rows from the log's 32 px pitch
 * to the renderer's 28 px line pitch to make room for it:
 * every field row moves, BACK / REFRESH / BUY / PAY / the
 * status line stand exactly where they were, and no hit
 * changes (the inspector has no row hits). The text is 14 px
 * tall in a 28 px pitch, so 14 px of air stays between
 * baselines — the re-pitch is a layout decision, not a squeeze.
 *
 * Step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md) renders
 * the BASE PERMS row — the base mask's words, the last mask
 * the step-81 record carried that the inspector did not
 * render — in the one row the re-pitch left free after GROUP
 * PERMS (y 360, 4 px clear of BACK at 392): no row moves,
 * BACK / REFRESH / BUY / PAY / the status line stand exactly
 * where they were, and no hit changes. The base mask is the
 * ceiling the other masks sit under, not a permission any
 * one party holds — the line reads the full four words on
 * most objects and earns its row exactly when it does not.
 *
 * Step 150 (docs/M6-OBJECT-DERENDER.md) adds HIDE / SHOW in
 * the title row — the friends list's SEARCH geometry, top
 * right, because the band below is full (REFRESH / BUY /
 * PAY) and no existing rect moves for it: a tap hides the
 * object for the rest of the session (the base's derender,
 * local only), and the button reads SHOW while it is hidden,
 * so the inspector is the way to show it again. The button
 * draws only while a record stands — without one there is
 * no object to hide.
 *
 * Step 167 (docs/M6-OBJECT-TAKE.md) adds TAKE for an object
 * the wearer owns: it takes BUY's rect (the band's buy
 * slot — the same halves / thirds the band already knows)
 * and BUY hides while it shows, because buying our own
 * object is refused anyway ("CANNOT BUY YOUR OWN", step
 * 95), so hiding BUY loses nothing and no rect moves for
 * it. The label reads "TAKE" and gains "?" while the arm
 * is pending, the button dims while a take of this object
 * is in flight. An object owned by someone else never
 * shows TAKE, however its masks read.
 *
 * Step 168 (docs/M6-OBJECT-TAKE-COPY.md) adds TAKE COPY
 * for an object the wearer does not own whose next-owner
 * mask grants copy + transfer: it takes its own slot, and
 * BUY never hides for it — the band quarters while TAKE
 * COPY shows with BUY and PAY (the halves of step 95 and
 * the thirds of step 109, one more step in the same
 * progression), thirds while it shows with one of them,
 * halves while it shows alone — because a listed ORIGINAL
 * and a free copy are different goods, and hiding BUY
 * would lose the original. The label reads "TAKE COPY"
 * and gains "?" while the arm is pending. TAKE and TAKE
 * COPY never show together: ownership decides between
 * them, so the two take actions never compete for a slot.
 * There is no in-flight dim for it — the copy leaves the
 * original standing and the grid sends no reply, so the
 * shell keeps no pending copy to dim for.
 *
 * Step 169 (docs/M6-OBJECT-DELETE.md) adds DELETE for an
 * object the wearer owns: it takes its own slot beside
 * TAKE — the band thirds while TAKE and DELETE show
 * (REFRESH / TAKE / DELETE) and quarters while PAY shows
 * too (REFRESH / TAKE / DELETE / PAY) — because a take
 * and a delete are different endings for the same owned
 * object, and hiding either would lose one. The label
 * reads "DELETE" and gains "?" while the arm is pending,
 * dimmed while a delete of this object is in flight.
 * DELETE rides TAKE's presence: the two share the
 * ownership rule, so DELETE never shows without TAKE
 * beside it, and never competes with TAKE COPY, which is
 * others-only.
 *
 * Step 170 (docs/M6-OBJECT-RETURN.md) adds RETURN for an
 * object the wearer does not own: it lives in the title
 * row, left of HIDE — the step-150 precedent, because the
 * band below is full (REFRESH / BUY / TAKE COPY / PAY
 * quarters while all four show) and a fifth would squeeze
 * "TAKE COPY?" past its 180 px label width. The label
 * reads "RETURN" and gains "?" while the arm is pending,
 * dimmed while a return of this object is in flight.
 * RETURN never shows with TAKE or DELETE, which are
 * own-only; it shows beside TAKE COPY whenever the object
 * is another's — a free copy and a return are different
 * endings for the same object, and hiding either would
 * lose one.
 *
 * Step 250 (docs/M6-OBJECT-DESCRIPTION-FILTER.md)
 * pages and filters the DESCRIPTION: it used to cut
 * at two wrapped lines with "..." on the claim 127
 * characters fits two lines at panel width — true
 * only unbroken; explicit breaks / short lines wrap
 * past two lines well inside 127 characters and the
 * tail was unreachable. Now it wraps whole, pages
 * two lines at a time and filters by its displayed
 * wrapped lines, FILTER / PREV / NEXT riding the
 * DESCRIPTION label band (every lower band is spoken
 * for: BACK, REFRESH / BUY / TAKE / PAY, the status
 * line) — the role detail's shape (step 246). They
 * draw only while a record stands; FILTER lit while
 * a query stands, PREV / NEXT dimmed past either end.
 *
 * Step 366 (docs/M6-OBJECT-DUPLICATE.md) adds
 * DUPLICATE for an object the wearer owns: it
 * takes the title-row slot RETURN takes for
 * another's object (widened 16 px left so the
 * 9-char label fits at value type, still clear
 * of the centred title), lit while the arm is
 * pending, the label plain "DUPLICATE" — the arm
 * line names the copy's offset. DUPLICATE and
 * RETURN never show together: ownership decides
 * between them.
 *
 * Step 370 (docs/M6-OBJECT-DELINK.md) adds
 * DELINK for an object the wearer owns that
 * the snapshot proves is a linked root: it
 * rides the NAME row's right span (x 835..975,
 * EDIT's x geometry on the row above the
 * DESCRIPTION band), lit while the arm is
 * pending, the label plain "DELINK"; the NAME
 * line fits into the span left of it while it
 * shows. Another's or an unlinked object
 * never draws it.
 *
 * Step 367 (docs/M6-OBJECT-RENAME.md) adds
 * RENAME for an object the wearer owns: it
 * lives in the title row between CONTENTS and
 * the centred title — the one free title-row
 * span (CONTENTS ends x 240, the title starts
 * about x 440) — lit while its draft stands,
 * the label plain "RENAME"; the first tap opens
 * the keyboard on the standing name, the second
 * sends. Another's object never draws it.
 *
 * Pure Kotlin, no Android imports: the tap on an in-world
 * object (M6 steps 23/24) becomes something the wearer can
 * read while in-world. A tap opens this view for the object
 * the grab recorded — a drag never does, a drag is a move —
 * and BACK closes it again; the view is a layer over the
 * chat view, so Y opening the chat view underneath it leaves
 * the inspector showing until BACK returns to the chat view,
 * and X (the radar toggle) closes the panel with it. The
 * panel is the same quad swapchain, the same panel geometry,
 * the same laser + trigger-click pointer as the form, the
 * keyboard, the capture view, the chat view, the IM view and
 * the rest — no native change rides this step.
 *
 * The view: NAME / DESCRIPTION (wrapped whole, paged
 * two lines at a time and filtered — step 250) /
 * OWNER / GROUP / PERMS / SALE / EVERYONE / NEXT OWNER / GROUP
 * PERMS / BASE PERMS — one line each in the log's area, the offer detail's shape
 * (docs/M6-CHAT.md, step 9), so the detail views can never
 * drift — plus BACK on the form's button rect and REFRESH in
 * the free band below it (M6 step 89), so the wearer re-asks
 * without closing and re-tapping, and BUY beside REFRESH in
 * the same band while the grid lists the object (M6 step 95,
 * docs/M6-OBJECT-BUY.md) — the band halves then, REFRESH on
 * the left, BUY on the right. A blank field reads "-" — never a
 * blank row, and never an invented value: a blank name is no
 * name, a zero group id is no group (the GROUP row reads "-"
 * for it — the row never claims a group the grid did not
 * name), and an unnamed group reads "..." until the grid
 * answers. The owner and group names come from the region
 * connect's display-name and group-name caches at render time
 * (the friends list's and the invite rows' discipline) — an
 * unresolved owner reads "Resident", never a UUID. While the
 * request is in flight the view reads "LOADING..."; a failed
 * request reads "COULD NOT LOAD" — the wearer reopens the
 * view to retry, never a stale error.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the inspector view, as the panel draws it.
 * [entry] the cached properties, or null while they have not
 * arrived; [ownerName] the owner's resolved name ("Resident"
 * while unresolved); [groupName] the group's resolved name
 * ("..." while unresolved, "-" when the object has no group);
 * [loading] while the request is in flight; [failed] when the
 * last request failed. [hover] is the loop thread's live
 * hover. [status] is the one-line confirmation / refusal shown
 * at the bottom. [buyPendingPrice] is the buy arm's price
 * while it is pending on this object (M6 step 95 — the BUY
 * label reads "BUY L$ <price>?" then); [buyInFlight] while a
 * purchase of this object is in flight (BUY dimmed and inert
 * then).
 */
data class ObjectInspectPanelState(
    val entry: ObjectInspectEntry? = null,
    val ownerName: String = "",
    /** The creator's resolved name (step 357); blank while unresolved or unknown. */
    val creatorName: String = "",
    val groupName: String = "",
    val loading: Boolean = false,
    val failed: Boolean = false,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val buyPendingPrice: Int? = null,
    val buyInFlight: Boolean = false,
    /** While the grid sent a pay price that can pay for this object (M6 step 109 — the PAY button shows then). */
    val payVisible: Boolean = false,
    /** While a payment to this object is in flight (M6 step 109 — PAY dimmed then). */
    val payInFlight: Boolean = false,
    /**
     * While the wearer owns this object (M6 step 167 — the
     * TAKE button shows then, taking BUY's rect, and BUY
     * hides; the activity computes it from the entry's
     * owner id against our own id).
     */
    val takeVisible: Boolean = false,
    /** While the take arm is pending on this object (M6 step 167 — the TAKE label reads "TAKE?" then). */
    val takePending: Boolean = false,
    /** While a take of this object is in flight (M6 step 167 — TAKE dimmed and inert then). */
    val takeInFlight: Boolean = false,
    /**
     * While the wearer does not own this object and its
     * next-owner mask grants copy + transfer (M6 step 168
     * — the TAKE COPY button shows then, in its own slot;
     * the activity computes it from the entry's owner id
     * and next-owner mask against our own id).
     */
    val takeCopyVisible: Boolean = false,
    /** While the take-copy arm is pending on this object (M6 step 168 — the TAKE COPY label reads "TAKE COPY?" then). */
    val takeCopyPending: Boolean = false,
    /**
     * While the wearer owns this object (M6 step 169 —
     * the DELETE button shows then, in its own slot beside
     * TAKE; the activity computes it from the entry's
     * owner id against our own id — the take's rule,
     * shared, so DELETE never shows without TAKE beside
     * it).
     */
    val deleteVisible: Boolean = false,
    /** While the delete arm is pending on this object (M6 step 169 — the DELETE label reads "DELETE?" then). */
    val deletePending: Boolean = false,
    /** While a delete of this object is in flight (M6 step 169 — DELETE dimmed then). */
    val deleteInFlight: Boolean = false,
    /**
     * While the wearer does not own this object (M6 step
     * 170 — the RETURN button shows then, in the title row
     * left of HIDE; the activity computes it from the
     * entry's owner id against our own id — the take's
     * rule, mirrored, so RETURN never shows with TAKE or
     * DELETE, which are own-only).
     */
    val returnVisible: Boolean = false,
    /** While the return arm is pending on this object (M6 step 170 — the RETURN label reads "RETURN?" then). */
    val returnPending: Boolean = false,
    /** While a return of this object is in flight (M6 step 170 — RETURN dimmed then). */
    val returnInFlight: Boolean = false,
    /**
     * While the wearer owns this object (M6 step
     * 366 — the DUPLICATE button shows then, in the
     * title-row slot RETURN takes for another's
     * object; the activity computes it from the
     * entry's owner id against our own id — the
     * take's rule, shared, so DUPLICATE never shows
     * with RETURN).
     */
    val duplicateVisible: Boolean = false,
    /** While the duplicate arm is pending on this object (M6 step 366 — DUPLICATE lit then). */
    val duplicatePending: Boolean = false,
    /**
     * While the wearer owns this object (M6 step
     * 367 — the RENAME button shows then, in the
     * title row between CONTENTS and the centred
     * title; the activity computes it from the
     * entry's owner id against our own id — the
     * take's rule, shared).
     */
    val renameVisible: Boolean = false,
    /** While a rename draft stands on this object (M6 step 367 — RENAME lit then). */
    val renamePending: Boolean = false,
    /**
     * While the wearer owns this object (M6 step
     * 368 — the EDIT button shows then, on the
     * DESCRIPTION label band right of NEXT; the
     * activity computes it from the entry's owner
     * id against our own id — the take's rule,
     * shared with RENAME).
     */
    val descriptionEditVisible: Boolean = false,
    /** While a description draft stands on this object (M6 step 368 — EDIT lit then). */
    val descriptionEditPending: Boolean = false,
    /**
     * While the wearer owns this object and the
     * snapshot proves it a linked root (M6 step
     * 370 — the DELINK button shows then, on the
     * NAME row's right span; the activity
     * computes it from the entry's owner id and
     * the live linkset).
     */
    val delinkVisible: Boolean = false,
    /** While the delink arm is pending on this object (M6 step 370 — DELINK lit then). */
    val delinkPending: Boolean = false,
    /**
     * While this session derendered this object (M6 step
     * 150 — the HIDE button reads SHOW then, so the
     * inspector is the way to show it again).
     */
    val hidden: Boolean = false,
    /**
     * While a record stands (M6 step 189 — the CONTENTS
     * button shows then, in the title row top-left, the
     * HIDE rule: without a record there is no object
     * whose contents to ask for).
     */
    val contentsVisible: Boolean = false,
    /**
     * The object-description filter query standing
     * (step 250 — docs/M6-OBJECT-DESCRIPTION-
     * FILTER.md): blank is no filter. One query for
     * the inspected object's description — the
     * activity clears it when the inspector closes
     * or the object changes, so it never narrows
     * another object's text.
     */
    val descriptionFilterQuery: String = "",
    /** The description page standing (step 250) — clamped in the renderer and written back by the activity. */
    val descriptionPage: Int = 0,
    /**
     * While the object carries a media face
     * with a standing impl (M6 step 417 —
     * docs/M6-MEDIA-CONTROLS-PANEL.md — the
     * MEDIA button shows then, on the BASE
     * PERMS row's right span; the activity
     * computes it from the session's control
     * rows, so the button never shows for a
     * face with nothing to control).
     */
    val mediaVisible: Boolean = false,
) {
    // The object, owner / creator / group names,
    // status, pending price and typed filter query
    // never ride a toString (M6 step 512).
    override fun toString(): String =
        "ObjectInspectPanelState(entry=${if (entry == null) null else "<redacted>"}, " +
            "ownerName=<redacted>, creatorName=<redacted>, " +
            "groupName=<redacted>, loading=$loading, " +
            "failed=$failed, hover=$hover, " +
            "status=<redacted>, statusError=$statusError, " +
            "buyPendingPrice=${if (buyPendingPrice == null) null else "<redacted>"}, " +
            "buyInFlight=$buyInFlight, " +
            "payVisible=$payVisible, " +
            "payInFlight=$payInFlight, " +
            "takeVisible=$takeVisible, " +
            "takePending=$takePending, " +
            "takeInFlight=$takeInFlight, " +
            "takeCopyVisible=$takeCopyVisible, " +
            "takeCopyPending=$takeCopyPending, " +
            "deleteVisible=$deleteVisible, " +
            "deletePending=$deletePending, " +
            "deleteInFlight=$deleteInFlight, " +
            "returnVisible=$returnVisible, " +
            "returnPending=$returnPending, " +
            "returnInFlight=$returnInFlight, " +
            "duplicateVisible=$duplicateVisible, " +
            "duplicatePending=$duplicatePending, " +
            "renameVisible=$renameVisible, " +
            "renamePending=$renamePending, " +
            "descriptionEditVisible=$descriptionEditVisible, " +
            "descriptionEditPending=$descriptionEditPending, " +
            "delinkVisible=$delinkVisible, " +
            "delinkPending=$delinkPending, hidden=$hidden, " +
            "contentsVisible=$contentsVisible, " +
            "descriptionFilterQuery=<redacted>, " +
            "descriptionPage=$descriptionPage, " +
            "mediaVisible=$mediaVisible)"
}

/** One hit of the inspector view — BACK, REFRESH (M6 step 89), BUY (M6 step 95), PAY (M6 step 109), TAKE (M6 step 167), TAKE COPY (M6 step 168), DELETE (M6 step 169), RETURN (M6 step 170), HIDE (M6 step 150), CONTENTS (M6 step 189), FILTER, PREV or NEXT (M6 step 250). */
sealed interface ObjectInspectPanelHit {
    /** BACK — closes the inspector, returning to the world (or the chat view underneath it). */
    object Back : ObjectInspectPanelHit
    /**
     * REFRESH — re-asks the grid for this object's
     * properties (M6 step 89): the same plain request the
     * first inspect sends, so a sale or a perm change after
     * the first inspect shows at once without closing and
     * re-tapping. Dimmed and inert while a request is in
     * flight (the invite view's in-flight guard).
     */
    object Refresh : ObjectInspectPanelHit
    /**
     * BUY — buys this object at the listing's price (M6
     * step 95): the first tap arms the two-tap buy arm
     * (the label gains "?", the button lights), the second
     * confirms and sends the ObjectBuy. Drawn only while
     * the grid lists the object ([buyVisible]); dimmed and
     * inert while a purchase of this object is in flight.
     */
    object Buy : ObjectInspectPanelHit
    /**
     * PAY — opens the pay view for this object (M6 step
     * 109): the quick-pay presets and the custom amount,
     * on the pay price the grid sent. Drawn only while a
     * pay price that can pay is cached ([payVisible]);
     * dimmed while a payment to this object is in flight.
     */
    object Pay : ObjectInspectPanelHit
    /**
     * TAKE — takes this object into our own inventory (M6
     * step 167): the first tap arms the two-tap take arm
     * (the label gains "?", the button lights), the second
     * confirms and sends the DeRezObject. Drawn only while
     * the wearer owns the object ([takeVisible]) — in
     * BUY's rect, so BUY hides while TAKE shows — dimmed
     * and inert while a take of this object is in flight.
     */
    object Take : ObjectInspectPanelHit
    /**
     * TAKE COPY — takes a copy of this object into our own
     * inventory (M6 step 168): the first tap arms the
     * two-tap take-copy arm (the label gains "?", the
     * button lights), the second confirms and sends the
     * DeRezObject with the acquire destination. Drawn only
     * while the wearer does not own the object and its
     * next-owner mask grants copy + transfer
     * ([takeCopyVisible]) — in its own slot, so BUY never
     * hides for it: the band quarters while BUY and PAY
     * show with it, thirds while it shows with one of
     * them, halves while it shows alone. TAKE and TAKE COPY
     * never show together — ownership decides between
     * them — so the two take actions never compete for a
     * slot.
     */
    object TakeCopy : ObjectInspectPanelHit
    /**
     * DELETE — deletes this object into the trash (M6 step
     * 169): the first tap arms the two-tap delete arm (the
     * label gains "?", the button lights), the second
     * confirms and sends the DeRezObject with the trash
     * destination. Drawn only while the wearer owns the
     * object ([deleteVisible]) — in its own slot beside
     * TAKE: the right third while TAKE shows with it, the
     * third quarter while PAY shows too — dimmed and inert
     * while a delete of this object is in flight. DELETE
     * rides TAKE's presence: the two share the ownership
     * rule, so DELETE never shows without TAKE beside it,
     * and never competes with TAKE COPY, which is
     * others-only.
     */
    object Delete : ObjectInspectPanelHit
    /**
     * RETURN — returns this object to its owner (M6 step
     * 170): the first tap arms the two-tap return arm (the
     * label gains "?", the button lights), the second
     * confirms and sends the DeRezObject with the
     * return-to-owner destination. Drawn only while the
     * wearer does not own the object ([returnVisible]) —
     * in the title row, left of HIDE, the step-150
     * precedent: the band below is full, and a fifth
     * would squeeze "TAKE COPY?" past its label width —
     * dimmed and inert while a return of this object is in
     * flight. RETURN never shows with TAKE or DELETE,
     * which are own-only; it shows beside TAKE COPY
     * whenever the object is another's.
     */
    object Return : ObjectInspectPanelHit
    /**
     * DUPLICATE — duplicates this object in-world,
     * one metre east (M6 step 366): the first tap
     * arms the two-tap duplicate arm (the button
     * lights, the status names the offset), the
     * second confirms and sends the
     * ObjectDuplicate. Drawn only while the wearer
     * owns the object ([duplicateVisible]) — in the
     * title row, left of HIDE, the slot RETURN
     * takes for another's object, so the two never
     * show together and no band rect moves.
     */
    object Duplicate : ObjectInspectPanelHit
    /**
     * RENAME — renames this object (M6 step 367):
     * the first tap arms it and opens the VR
     * keyboard prefilled with the standing name,
     * DONE returns with the draft standing, the
     * second tap sends the ObjectName. Drawn only
     * while the wearer owns the object
     * ([renameVisible]) — in the title row between
     * CONTENTS and the centred title, so no band
     * rect moves.
     */
    object Rename : ObjectInspectPanelHit
    /**
     * EDIT — edits this object's description (M6
     * step 368): the first tap arms it and opens
     * the VR keyboard prefilled with the standing
     * description, DONE returns with the draft
     * standing, the second tap sends the
     * ObjectDescription. Drawn only while the
     * wearer owns the object
     * ([descriptionEditVisible]) — on the
     * DESCRIPTION label band right of NEXT, so no
     * rect moves.
     */
    object EditDescription : ObjectInspectPanelHit
    /**
     * DELINK — unlinks this object's linkset
     * (M6 step 370): the first tap arms the
     * two-tap delink arm (the button lights, the
     * status names the prim count), the second
     * confirms and sends the ObjectDelink with
     * every member's local id. Drawn only while
     * the wearer owns a linked root
     * ([delinkVisible]) — on the NAME row's
     * right span, so no rect moves.
     */
    object Delink : ObjectInspectPanelHit
    /**
     * HIDE / SHOW — hides this object for the rest of the
     * session, or shows it again (M6 step 150): the
     * base's derender / underender, local only — no wire
     * rides the tap, the world sync stops drawing the id
     * on its next sync. Drawn only while a record stands
     * ([ObjectInspectPanelState.entry] != null); the label
     * reads HIDE while the object shows and SHOW while it
     * is hidden.
     */
    object Hide : ObjectInspectPanelHit
    /**
     * CONTENTS — opens this object's contents (M6 step
     * 189): the scripts and notecards (and everything
     * else) inside it, on the same quad panel. Drawn only
     * while a record stands ([contentsVisible]) — in the
     * title row, top-left, the friends list's SEARCH
     * geometry mirrored left: the band below is full and
     * the title row's right side already holds RETURN +
     * HIDE, while the centred title ("OBJECT", ending at
     * x 584 px at 1024 wide) leaves the left side free.
     * The label "CONTENTS" is 8 characters at value type
     * — 144 px at the panel's scale, inside its 192 px
     * width with room.
     */
    object Contents : ObjectInspectPanelHit
    /**
     * FILTER — opens the keyboard for a description
     * query, or clears the standing one (step 250):
     * the role detail's FILTER (step 246) on the
     * DESCRIPTION label band, narrowing the inspected
     * object's wrapped description lines. It draws
     * only while a record stands, and the hit lands
     * only then too.
     */
    object Filter : ObjectInspectPanelHit
    /** PREV — one description page back (a no-op on the first page, step 250). */
    object Prev : ObjectInspectPanelHit
    /** NEXT — one description page forward (a no-op on the last page, step 250). */
    object Next : ObjectInspectPanelHit
    /**
     * MEDIA — opens the media controls view
     * for this object's media faces (M6 step
     * 417): PLAY / PAUSE / STOP / volume per
     * face, riding the session's controlMedia
     * / setMediaVolume. Drawn only while a
     * media face with a standing impl exists
     * ([ObjectInspectPanelState.mediaVisible])
     * — on the BASE PERMS row's right span,
     * EDIT's x geometry on the last field
     * row, so no rect moves for it.
     */
    object Media : ObjectInspectPanelHit
}

/**
 * The inspector view's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (title at y 20, the
 * fields at y 52..388 — NAME 52, DESCRIPTION label 80, the
 * wrapped DESCRIPTION lines 108..164, OWNER 164, GROUP 192,
 * PERMS 220, SALE 248, EVERYONE 276, NEXT OWNER 304, GROUP
 * PERMS 332, BASE PERMS 360 — BACK at y 392..436, the form's button rect,
 * REFRESH at y 440..472 in the free band between BACK and the
 * status line (M6 step 89), the status line at y 478), so the
 * layout survives any panel size. The rows sit in the log's
 * area, at the renderer's 28 px line pitch since step 116 (the
 * log's 32 px pitch gave way on this one view so the mask rows
 * fit — the text is 14 px tall, so 14 px of air
 * stays between baselines), so the inspector reads as a detail
 * view, not a new shape.
 */
object ObjectInspectPanelLayout {
    /** NAME — the object's name, or "-" when the grid sent none. */
    val nameRow = PanelRect(0.0469f, 0.1015625f, 0.9062f, 0.0547f)
    /** DESCRIPTION — the label row; the wrapped lines live below it. */
    val descriptionLabelRow = PanelRect(0.0469f, 0.15625f, 0.9062f, 0.0547f)
    /** The wrapped DESCRIPTION lines — two lines at 28 px pitch. */
    val descriptionArea = PanelRect(0.0469f, 0.2109375f, 0.9062f, 0.1094f)
    /** OWNER — the owner's resolved name, or "Resident" while unresolved. */
    val ownerRow = PanelRect(0.0469f, 0.3203125f, 0.9062f, 0.0488f)
    /**
     * CREATOR — the creator's resolved name (step
     * 357), "Resident" while unresolved, "-" until
     * the full ObjectProperties answers. The field
     * rows re-pitch 28 -> 25 px from OWNER down to
     * make this row: OWNER 164, CREATOR 189, GROUP
     * 214, PERMS 239, SALE 264, EVERYONE 289, NEXT
     * OWNER 314, GROUP PERMS 339, BASE PERMS 364
     * (ends 389, clear of BACK at 392) — NAME and
     * the DESCRIPTION area stand where they were.
     */
    val creatorRow = PanelRect(0.0469f, 0.369140625f, 0.9062f, 0.0488f)
    /** GROUP — the group's resolved name, "..." while unresolved, "-" when none. */
    val groupRow = PanelRect(0.0469f, 0.41796875f, 0.9062f, 0.0488f)
    /** PERMS — the owner mask's words, or "NONE" when it grants nothing. */
    val permsRow = PanelRect(0.0469f, 0.466796875f, 0.9062f, 0.0488f)
    /** SALE — "L$ <price> (<type>)" while the grid lists it, "NOT FOR SALE" otherwise. */
    val saleRow = PanelRect(0.0469f, 0.515625f, 0.9062f, 0.0488f)
    /** EVERYONE — the everyone mask's words, or "NONE" when it grants nothing. */
    val everyoneRow = PanelRect(0.0469f, 0.564453125f, 0.9062f, 0.0488f)
    /** NEXT OWNER — the next-owner mask's words, or "NONE" when it grants nothing. */
    val nextOwnerRow = PanelRect(0.0469f, 0.61328125f, 0.9062f, 0.0488f)
    /** GROUP PERMS — the group mask's words, or "NONE" when it grants nothing (M6 step 116). */
    val groupPermsRow = PanelRect(0.0469f, 0.662109375f, 0.9062f, 0.0488f)
    /** BASE PERMS — the base mask's words, or "NONE" when it grants nothing (M6 step 155). */
    val basePermsRow = PanelRect(0.0469f, 0.7109375f, 0.9062f, 0.0488f)
    /**
     * REFRESH — the manual refresh (M6 step 89): full width
     * in the free band between BACK and the status line, the
     * profile view's edit-band geometry (step 86's EDIT ABOUT
     * sat full width in this same band before step 87 halved
     * it) — BACK ends at y 0.8516, the status line sits at y
     * 0.935, so this row at y 0.8594, h 0.0625, touches
     * neither. A tap re-asks the grid for this object's
     * properties; dimmed while a request is in flight.
     * While BUY shows (M6 step 95) this rect is not drawn:
     * [refreshButtonHalf] takes its place, so the band
     * halves instead of the two buttons overlapping.
     */
    val refreshButton = PanelRect(0.0469f, 0.8594f, 0.9062f, 0.0625f)

    /**
     * REFRESH, halved — the left half of the free band while
     * BUY shows (M6 step 95): the profile view's edit-band
     * halving (step 87), the two halves sharing the
     * composer's 24 px gap, so neither button covers
     * anything the view already draws. The same row as
     * [refreshButton], the same draw and dim rules — only
     * the width changes, so a tap on the left half
     * refreshes whether or not the object is listed.
     */
    val refreshButtonHalf = PanelRect(0.0469f, 0.8594f, 0.4414f, 0.0625f)

    /**
     * BUY — the right half of the free band while the grid
     * lists the object (M6 step 95): the same 32 px row as
     * REFRESH, the same band, the composer's 24 px gap
     * between the halves. "BUY L$ 250" fits its half at
     * value type with room for the largest price the wire
     * carries; the label gains "?" while the arm is
     * pending. Drawn only while [buyVisible] holds — an
     * unlisted object leaves the band to REFRESH alone.
     */
    val buyButton = PanelRect(0.5117f, 0.8594f, 0.4414f, 0.0625f)

    /**
     * REFRESH, thirded — the left third of the free band
     * while BUY and PAY both show (M6 step 109): the band
     * thirds instead of halving, the two 24 px gaps shared
     * between the three buttons, so none covers anything
     * the view already draws. The same row as
     * [refreshButton], the same draw and dim rules — only
     * the width changes.
     */
    val refreshButtonThird = PanelRect(0.0469f, 0.8594f, 0.2864f, 0.0625f)

    /**
     * BUY, thirded — the middle third of the free band
     * while BUY and PAY both show (M6 step 109): the same
     * 32 px row as REFRESH, the same band, the 24 px gaps
     * on both sides. "BUY L$ 250" fits its third at value
     * type with room for the largest price the wire
     * carries; the label gains "?" while the arm is
     * pending. Drawn only while [buyVisible] holds.
     */
    val buyButtonThird = PanelRect(0.3567f, 0.8594f, 0.2864f, 0.0625f)

    /**
     * PAY — the right third of the free band while BUY
     * and PAY both show (M6 step 109), or the right half
     * — [buyButton]'s rect — while PAY shows alone: the
     * same 32 px row as REFRESH, the same band, the 24 px
     * gap on its left. Drawn only while [payVisible]
     * holds — an object with no pay price leaves the band
     * to REFRESH (and BUY, when listed).
     */
    val payButtonThird = PanelRect(0.6665f, 0.8594f, 0.2864f, 0.0625f)

    /**
     * The band, quartered — the four quarters while BUY,
     * TAKE COPY and PAY all show (M6 step 168): REFRESH
     * first, BUY second, TAKE COPY third, PAY fourth — the
     * same 32 px row as [refreshButton], the same 24 px
     * gaps shared between the four buttons (0.0234 each),
     * so none covers anything the view already draws.
     * "TAKE COPY?" is 10 characters at value type — 180 px
     * at the panel's scale, inside its 214 px quarter with
     * room. The halves of step 95 and the thirds of step
     * 109, one more step in the same progression: the band
     * quarters only while all three action buttons show,
     * and no rect moves for it — the quarters are new
     * rects, the halves and thirds stand exactly as they
     * were.
     */
    val refreshButtonQuarter = PanelRect(0.0469f, 0.8594f, 0.2090f, 0.0625f)
    /** BUY, quartered — the second quarter while BUY, TAKE COPY and PAY all show (M6 step 168). */
    val buyButtonQuarter = PanelRect(0.2793f, 0.8594f, 0.2090f, 0.0625f)
    /** TAKE COPY, quartered — the third quarter while BUY, TAKE COPY and PAY all show (M6 step 168). */
    val takeCopyButtonQuarter = PanelRect(0.5117f, 0.8594f, 0.2090f, 0.0625f)
    /** PAY, quartered — the fourth quarter while BUY, TAKE COPY and PAY all show (M6 step 168). */
    val payButtonQuarter = PanelRect(0.7441f, 0.8594f, 0.2090f, 0.0625f)

    /**
     * DELETE, thirded — the right third of the free band
     * while TAKE and DELETE show (M6 step 169): the same
     * 32 px row as [refreshButton], the same 24 px gaps
     * shared between the three buttons, the same fractions
     * as [payButtonThird] — the right third is the slot
     * PAY takes when TAKE shows alone, and DELETE takes
     * it when TAKE shows with DELETE instead. The label
     * "DELETE?" is 7 characters at value type — 126 px at
     * the panel's scale, inside its 293 px third with room.
     */
    val deleteButtonThird = PanelRect(0.6665f, 0.8594f, 0.2864f, 0.0625f)

    /**
     * DELETE, quartered — the third quarter of the free
     * band while TAKE, DELETE and PAY all show (M6 step
     * 169): REFRESH first, TAKE second, DELETE third, PAY
     * fourth — the same 32 px row as [refreshButton], the
     * same 24 px gaps shared between the four buttons, the
     * same fractions as [takeCopyButtonQuarter] — the third
     * quarter is the slot TAKE COPY takes when BUY and PAY
     * show with it, and DELETE takes it when TAKE and PAY
     * show with it instead. "DELETE?" is 7 characters at
     * value type — 126 px at the panel's scale, inside its
     * 214 px quarter with room.
     */
    val deleteButtonQuarter = PanelRect(0.5117f, 0.8594f, 0.2090f, 0.0625f)

    /**
     * HIDE / SHOW — top-right in the title row (M6 step
     * 150): the friends list's SEARCH geometry (M6 step
     * 117: 192×32 px at x 784..976, y 16..48) — the band
     * below is full (REFRESH / BUY / PAY), so the hide
     * lives where the lists' SEARCH lives, beside the
     * centred title, never over it (the title, "OBJECT",
     * ends well left of it). Drawn only while a record
     * stands; the label reads HIDE while the object
     * shows and SHOW while it is hidden.
     */
    val hideButton = PanelRect(0.7656f, 0.0312f, 0.1875f, 0.0625f)

    /**
     * RETURN — top-right in the title row, left of HIDE
     * (M6 step 170): the step-150 precedent — the band
     * below is full (REFRESH / BUY / TAKE COPY / PAY),
     * so the return lives where the hide lives, beside the
     * centred title, never over it (the title, "OBJECT",
     * ends at x 584 px at 1024 wide; this rect starts at
     * x 608, a 24 px gap, and ends at x 767, a 17 px gap
     * to HIDE). The fractions are exact dyadic values
     * (19/32, 5/32, 1/32, 1/16), so the rect chain is
     * exact. The label "RETURN?" is 7 characters at value
     * type — 126 px at the panel's scale, inside its 159 px
     * width with room. Drawn only while
     * [ObjectInspectPanelState.returnVisible] holds.
     */
    val returnButton = PanelRect(0.5938f, 0.0312f, 0.1562f, 0.0625f)

    /**
     * DUPLICATE — top-right in the title row, left
     * of HIDE (M6 step 366): RETURN's slot for an
     * object the wearer owns, widened 16 px left
     * (x 592..767 at 1024 wide) so the 9-character
     * label — 162 px at value type — fits its
     * 175 px width; the centred title ("OBJECT",
     * ending at x 584) keeps an 8 px gap, and HIDE
     * keeps its 17 px gap. Drawn only while
     * [ObjectInspectPanelState.duplicateVisible]
     * holds; RETURN and DUPLICATE never draw
     * together, so the wider rect never covers a
     * drawn RETURN.
     */
    val duplicateButton = PanelRect(0.5781f, 0.0312f, 0.1709f, 0.0625f)

    /**
     * RENAME — title row between CONTENTS and the
     * centred title (M6 step 367): x 264..416 at
     * 1024 wide — CONTENTS ends x 240 (24 px gap),
     * the centred title starts about x 440 (24 px
     * gap) — the same 32 px row as the other
     * title-row buttons. The label "RENAME" is 6
     * characters at value type — 108 px inside its
     * 152 px width. Drawn only while
     * [ObjectInspectPanelState.renameVisible]
     * holds; the band below never moves for it.
     */
    val renameButton = PanelRect(0.2578f, 0.0312f, 0.1484f, 0.0625f)

    /**
     * CONTENTS — top-left in the title row (M6 step 189):
     * the friends list's SEARCH geometry (M6 step 117:
     * 192×32 px at x 784..976, y 16..48) mirrored left —
     * the band below is full (REFRESH / BUY / TAKE COPY /
     * PAY) and the title row's right side already holds
     * RETURN + HIDE, so the contents lives where the
     * hide lives, beside the centred title, never over it
     * (the title, "OBJECT", ends at x 584 px at 1024
     * wide; this rect ends at x 240). The label
     * "CONTENTS" is 8 characters at value type — 144 px
     * at the panel's scale, inside its 192 px width with
     * room. Drawn only while [ObjectInspectPanelState
     * .contentsVisible] holds.
     */
    val contentsButton = PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)

    /**
     * FILTER / PREV / NEXT — the description paging
     * band (step 250 — docs/M6-OBJECT-DESCRIPTION-
     * FILTER.md): every lower band is spoken for
     * (BACK, REFRESH / BUY / TAKE / PAY, the status
     * line), so the three ride the DESCRIPTION label
     * band itself — y 80..108 at the default panel
     * size, the label row between NAME (ending y 80)
     * and the description lines (starting y 108),
     * 28 px tall, the row's own pitch. FILTER x
     * 404..524, PREV x 548..668, NEXT x 692..812 —
     * the role label band's x geometry (step 246),
     * the composer's 24 px gap between them, and the
     * label with its counts keeps x 48..380 left of
     * FILTER. They draw only while a record stands;
     * FILTER lit while a query stands, PREV / NEXT
     * dimmed past either end.
     */
    val descriptionFilterButton = PanelRect(0.3945f, 0.15625f, 0.1172f, 0.0547f)
    /** PREV — one description page back (step 250), the label band's middle button. */
    val descriptionPrevButton = PanelRect(0.5352f, 0.15625f, 0.1172f, 0.0547f)
    /** NEXT — one description page forward (step 250), the label band's right button. */
    val descriptionNextButton = PanelRect(0.6758f, 0.15625f, 0.1172f, 0.0547f)
    /**
     * EDIT — the description edit (M6 step 368):
     * the DESCRIPTION label band's free span right
     * of NEXT — x 836..976 at 1024 wide, the
     * composer's 24 px gap after NEXT (ending x
     * 812), ending at the rows' right edge (976),
     * the label band's own y and 28 px height.
     * The label "EDIT" is 4 characters at value
     * type — 72 px inside its 140 px width. Drawn
     * only while [ObjectInspectPanelState
     * .descriptionEditVisible] holds; the title
     * row and the band below never move for it.
     */
    val descriptionEditButton = PanelRect(0.8164f, 0.15625f, 0.1367f, 0.0547f)
    /**
     * DELINK — the delink (M6 step 370): the
     * NAME row's right span — x 835..975 at
     * 1024 wide, EDIT's x geometry one row up
     * (the NAME row's y 52..80 and 28 px
     * height). The label "DELINK" is 6
     * characters at value type — 108 px inside
     * its 140 px width. The NAME line fits
     * into the span left of it (24 px gap)
     * while it shows; drawn only while
     * [ObjectInspectPanelState.delinkVisible]
     * holds, so no rect moves for it.
     */
    val delinkButton = PanelRect(0.8164f, 0.1015625f, 0.1367f, 0.0547f)
    /**
     * MEDIA — the media controls view (M6 step
     * 417): the BASE PERMS row's right span —
     * x 836..976 at 1024 wide, EDIT's x
     * geometry on the last field row (y
     * 364..389, the row's own height, clear
     * of BACK at 392). The BASE PERMS line is
     * a short fixed line and fits left of it.
     * The label "MEDIA" is 5 characters at
     * value type — 90 px inside its 140 px
     * width. Drawn only while
     * [ObjectInspectPanelState.mediaVisible]
     * holds, so no rect moves for it.
     */
    val mediaButton = PanelRect(0.8164f, 0.7109375f, 0.1367f, 0.0488f)

    /**
     * The inspector hit at a click's UV, or null when the click
     * lands on no hit (title, fields, gaps, status line).
     * BACK is checked first — the rects do not overlap, so
     * the order is only a guard. [buyVisible] is the
     * [buyVisible] rule for the open entry: while BUY shows,
     * its right-half rect is checked before REFRESH's left
     * half, so a tap on BUY buys instead of reaching a
     * REFRESH that is not drawn there; while it hides,
     * REFRESH keeps its full-width rect, as before. [payVisible]
     * is the [payObjectVisible] rule for the open entry:
     * while PAY and BUY both show, the band thirds — PAY
     * takes the right third, BUY the middle, REFRESH the
     * left; while PAY shows alone, it takes BUY's right
     * half and REFRESH the left; while it hides, the band
     * is as before. [takeVisible] is the [takeVisible] rule
     * for the open entry: while TAKE shows it takes BUY's
     * rect in every band layout — the halves and the thirds
     * — and the tap reads Take instead of Buy, so BUY never
     * answers a tap on a button that is not drawn; while it
     * hides, the band is as before. [takeCopyVisible] is the
     * [takeCopyVisible] rule for the open entry: while TAKE
     * COPY shows it takes its own slot and BUY never hides
     * for it — the band quarters while BUY and PAY show
     * with it (REFRESH / BUY / TAKE COPY / PAY), thirds
     * while it shows with one of them (REFRESH / BUY /
     * TAKE COPY, or REFRESH / TAKE COPY / PAY), halves
     * while it shows alone (REFRESH / TAKE COPY) — and the
     * tap reads TakeCopy instead of Buy or Pay on a slot
     * that is not drawn; TAKE and TAKE COPY never show
     * together, so their slots never collide. [deleteVisible] is the [deleteVisible] rule
     * for the open entry: while DELETE shows it takes its
     * own slot beside TAKE — the band quarters while TAKE
     * and PAY show with it (REFRESH / TAKE / DELETE / PAY),
     * thirds while TAKE shows with it alone (REFRESH /
     * TAKE / DELETE) — and the tap reads Delete instead of
     * Pay on a slot that is not drawn; DELETE rides TAKE's
     * presence, so it never answers a tap without TAKE
     * beside it, and never competes with TAKE COPY, which
     * is others-only. [returnVisible] is the [returnVisible]
     * rule for the open entry: while RETURN shows it takes
     * its title-row rect left of HIDE — the band never
     * moves for it — and the tap reads Return instead of
     * Hide on a rect that is not drawn; RETURN never shows
     * with TAKE or DELETE, which are own-only. [hideVisible] is whether
     * a record stands: while it hides, the title-row button
     * is not drawn and a tap there is no hit. [contentsVisible] is whether
     * a record stands: while it hides, the title-row button
     * is not drawn and a tap there is no hit — the HIDE rule,
     * mirrored left. A non-finite UV
     * is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float, buyVisible: Boolean = false, payVisible: Boolean = false, hideVisible: Boolean = false, takeVisible: Boolean = false, takeCopyVisible: Boolean = false, deleteVisible: Boolean = false, returnVisible: Boolean = false, contentsVisible: Boolean = false, descriptionFilterVisible: Boolean = false, duplicateVisible: Boolean = false, renameVisible: Boolean = false, descriptionEditVisible: Boolean = false, delinkVisible: Boolean = false, mediaVisible: Boolean = false): ObjectInspectPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (ImPanelLayout.backButton.contains(u, v)) return ObjectInspectPanelHit.Back
        if (hideVisible && hideButton.contains(u, v)) return ObjectInspectPanelHit.Hide
        if (returnVisible && returnButton.contains(u, v)) return ObjectInspectPanelHit.Return
        if (duplicateVisible && duplicateButton.contains(u, v)) return ObjectInspectPanelHit.Duplicate
        if (renameVisible && renameButton.contains(u, v)) return ObjectInspectPanelHit.Rename
        if (contentsVisible && contentsButton.contains(u, v)) return ObjectInspectPanelHit.Contents
        // FILTER / PREV / NEXT (step 250): the label
        // band's buttons, live exactly while a record
        // stands — the rects touch no other hit (the
        // NAME row ends where they begin, the
        // description lines start where they end), so
        // the order is only a guard.
        if (descriptionFilterVisible && descriptionFilterButton.contains(u, v)) return ObjectInspectPanelHit.Filter
        if (descriptionFilterVisible && descriptionPrevButton.contains(u, v)) return ObjectInspectPanelHit.Prev
        if (descriptionFilterVisible && descriptionNextButton.contains(u, v)) return ObjectInspectPanelHit.Next
        if (descriptionEditVisible && descriptionEditButton.contains(u, v)) return ObjectInspectPanelHit.EditDescription
        if (delinkVisible && delinkButton.contains(u, v)) return ObjectInspectPanelHit.Delink
        if (mediaVisible && mediaButton.contains(u, v)) return ObjectInspectPanelHit.Media
        val actionShows = takeVisible || buyVisible
        if (takeCopyVisible && buyVisible && payVisible) {
            if (payButtonQuarter.contains(u, v)) return ObjectInspectPanelHit.Pay
            if (takeCopyButtonQuarter.contains(u, v)) return ObjectInspectPanelHit.TakeCopy
            if (buyButtonQuarter.contains(u, v)) return if (takeVisible) ObjectInspectPanelHit.Take else ObjectInspectPanelHit.Buy
            if (refreshButtonQuarter.contains(u, v)) return ObjectInspectPanelHit.Refresh
            return null
        }
        if (takeCopyVisible && (buyVisible || payVisible)) {
            if (payButtonThird.contains(u, v)) return if (payVisible) ObjectInspectPanelHit.Pay else ObjectInspectPanelHit.TakeCopy
            if (buyButtonThird.contains(u, v)) return if (payVisible) ObjectInspectPanelHit.TakeCopy else if (takeVisible) ObjectInspectPanelHit.Take else ObjectInspectPanelHit.Buy
            if (refreshButtonThird.contains(u, v)) return ObjectInspectPanelHit.Refresh
            return null
        }
        if (takeCopyVisible) {
            if (buyButton.contains(u, v)) return ObjectInspectPanelHit.TakeCopy
            if (refreshButtonHalf.contains(u, v)) return ObjectInspectPanelHit.Refresh
            return null
        }
        if (deleteVisible && takeVisible && payVisible) {
            if (payButtonQuarter.contains(u, v)) return ObjectInspectPanelHit.Pay
            if (deleteButtonQuarter.contains(u, v)) return ObjectInspectPanelHit.Delete
            if (buyButtonQuarter.contains(u, v)) return ObjectInspectPanelHit.Take
            if (refreshButtonQuarter.contains(u, v)) return ObjectInspectPanelHit.Refresh
            return null
        }
        if (deleteVisible && takeVisible) {
            if (deleteButtonThird.contains(u, v)) return ObjectInspectPanelHit.Delete
            if (buyButtonThird.contains(u, v)) return ObjectInspectPanelHit.Take
            if (refreshButtonThird.contains(u, v)) return ObjectInspectPanelHit.Refresh
            return null
        }
        if (actionShows && payVisible) {
            if (payButtonThird.contains(u, v)) return ObjectInspectPanelHit.Pay
            if (buyButtonThird.contains(u, v)) return if (takeVisible) ObjectInspectPanelHit.Take else ObjectInspectPanelHit.Buy
            if (refreshButtonThird.contains(u, v)) return ObjectInspectPanelHit.Refresh
            return null
        }
        if (payVisible) {
            if (buyButton.contains(u, v)) return ObjectInspectPanelHit.Pay
            if (refreshButtonHalf.contains(u, v)) return ObjectInspectPanelHit.Refresh
            return null
        }
        if (actionShows) {
            if (buyButton.contains(u, v)) return if (takeVisible) ObjectInspectPanelHit.Take else ObjectInspectPanelHit.Buy
            if (refreshButtonHalf.contains(u, v)) return ObjectInspectPanelHit.Refresh
            return null
        }
        if (refreshButton.contains(u, v)) return ObjectInspectPanelHit.Refresh
        return null
    }
}

/**
 * Renders the inspector view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard, the capture
 * view and the chat view, so the upload swizzles R↔B for a BGRA
 * runtime exactly like the copy does. [width] / [height] must
 * be positive (a programming error throws); any size works —
 * the layout is fractional, the font scales with the height.
 *
 * Loading reads "LOADING..." in the rows' area; a failed
 * request — or no entry with no request in flight — reads
 * "COULD NOT LOAD", so an empty inspector never reads as a
 * broken panel. A loaded entry draws NAME / DESCRIPTION /
 * OWNER / GROUP / PERMS / SALE / EVERYONE / NEXT OWNER / GROUP
 * PERMS / BASE PERMS — one line each, NAME / OWNER / GROUP
 * stepping down to fit whole (step 328), the DESCRIPTION wrapped whole, paged
 * two lines at a time and filtered (step 250). A status longer than the panel clips to its
 * centred prefix. A cached entry wins over loading and
 * failed (M6 step 84): while a refresh is in flight, or
 * after a refresh that went nowhere, the panel keeps showing
 * the record it has — LOADING... / COULD NOT LOAD are
 * first-inspect states, when no record exists yet.
 */
fun renderObjectInspectPanelPixels(
    state: ObjectInspectPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "OBJECT", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The rows' area — the log's area, so the loading / failed
    // hint sits where the fields will.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    val entry = state.entry
    when {
        // Step 84 — a cached entry wins over loading and
        // failed: a refresh in flight, or a refresh that went
        // nowhere, keeps the record on show; LOADING... and
        // COULD NOT LOAD are first-inspect states, when no
        // record exists yet.
        entry != null -> {
            val maxChars = max(1, lw / (6 * lineScale))
            // NAME / OWNER / GROUP / PERMS / SALE / EVERYONE /
            // NEXT OWNER / GROUP PERMS / BASE PERMS — one line each, in the
            // layout's rows. A blank name reads "-";
            // the owner reads "Resident" while unresolved (the
            // state carries the resolved name, never a UUID);
            // the group reads "..." while unresolved and "-"
            // when the object has no group (the state carries
            // the distinction, never an invented name).
            val nameLine = "NAME: ${entry.name.ifBlank { "-" }}"
            val ownerLine = "OWNER: ${state.ownerName.ifBlank { "Resident" }}"
            val groupLine = "GROUP: ${state.groupName.ifBlank { "..." }}"
            val fieldLines = listOf(
                ObjectInspectPanelLayout.nameRow to nameLine,
                ObjectInspectPanelLayout.ownerRow to ownerLine,
                ObjectInspectPanelLayout.creatorRow to
                    inspectCreatorLine(entry, state.creatorName),
                ObjectInspectPanelLayout.groupRow to groupLine,
                ObjectInspectPanelLayout.permsRow to inspectPermsLine(entry),
                ObjectInspectPanelLayout.saleRow to inspectSaleLine(entry),
                ObjectInspectPanelLayout.everyoneRow to inspectEveryoneLine(entry),
                ObjectInspectPanelLayout.nextOwnerRow to inspectNextOwnerLine(entry),
                ObjectInspectPanelLayout.groupPermsRow to inspectGroupLine(entry),
                ObjectInspectPanelLayout.basePermsRow to inspectBaseLine(entry),
            )
            fieldLines.forEachIndexed { i, (row, line) ->
                // NAME / OWNER / GROUP fit whole (step
                // 328): the rows' area holds only 77 chars
                // at line type at the default panel, while
                // the object, owner and group names are
                // grid-supplied and uncapped, so their
                // tails clipped on the very detail the
                // wearer opened to read them. Those lines
                // step down via centredTextScale from base
                // type 2, capped at that scale's span,
                // vertically centred in the pitch; a line
                // of 77 or fewer draws exactly as before,
                // and a longer line clips only at the
                // scale-1 floor (154 held), as the
                // membership detail's NAME line does (step
                // 327). PERMS / SALE / EVERYONE / NEXT
                // OWNER / GROUP PERMS / BASE PERMS keep
                // line type — all short fixed lines.
                // NAME fits left of DELINK while it
                // shows (step 370): the button takes
                // the row's right span, so the name
                // steps down over the span left of
                // it (24 px gap) instead of running
                // under the button.
                val rowSpan = if (i == 0 && state.delinkVisible) {
                    (ObjectInspectPanelLayout.delinkButton.x * width).toInt() - lx - 24
                } else {
                    lw
                }
                val scale = if (i <= 3) {
                    centredTextScale(line, rowSpan, height, 2)
                } else {
                    lineScale
                }
                val shown = if (i <= 3) {
                    line.take(centredTitleMaxChars(rowSpan, scale))
                } else {
                    line.take(maxChars)
                }
                val y = (row.y * height).toInt() +
                    (linePitch - 7 * scale) / 2
                drawText(
                    pixels, width, height, shown,
                    scale, lx, y, VALUE_TEXT,
                )
            }
            // DESCRIPTION — the label row, then the wrapped lines
            // in the DESCRIPTION area, whole and paged two
            // at a time under the standing filter (step
            // 250 — docs/M6-OBJECT-DESCRIPTION-FILTER.md;
            // the view used to cut at two lines with
            // "..." and the rest was unreachable). A blank
            // description reads "-" on the label row
            // unfiltered and draws no lines below it;
            // under a query it reads NO MATCHES like any
            // description with no matching line. The
            // label carries the match counts "(m/t)"
            // while a query stands and the page "(p/n)"
            // while the text pages, fitted (step 335) to the label
            // space left of FILTER so counts never run
            // under the button.
            val descriptionMaxChars = objectDescriptionMaxChars(width, height)
            val descriptionWrapped = objectInspectDescriptionLines(entry.description, descriptionMaxChars)
            val descriptionMatched = objectDescriptionFilter(
                descriptionWrapped, state.descriptionFilterQuery,
            )
            val descriptionPages = objectDescriptionPageCount(descriptionMatched)
            val descriptionLabel = objectDescriptionLabel(
                state.descriptionFilterQuery,
                descriptionMatched.size, descriptionWrapped.size,
                state.descriptionPage, descriptionPages,
            )
            // The label fits whole (step 335): the space
            // left of FILTER holds only 29 chars at line
            // type at the default panel, while
            // "DESCRIPTION:" plus its counts and page
            // run past that on a long filtered
            // description, so the page tail clipped.
            // It steps down via centredTextScale from
            // base type 2 over that span, capped at
            // that scale's span, vertically centred in
            // the pitch; 29 or fewer draws exactly as
            // before, longer fits whole to the 59-char
            // scale-1 floor.
            val descriptionShownLabel =
                if (entry.description.isBlank() &&
                    state.descriptionFilterQuery.isBlank()
                ) {
                    "$descriptionLabel -"
                } else {
                    descriptionLabel
                }
            val descriptionLabelSpanPx =
                (ObjectInspectPanelLayout.descriptionFilterButton.x * width).toInt() - lx
            val descriptionLabelScale = centredTextScale(
                descriptionShownLabel, descriptionLabelSpanPx, height, 2,
            )
            val descriptionLabelY = (ObjectInspectPanelLayout.descriptionLabelRow.y * height).toInt() +
                (linePitch - 7 * descriptionLabelScale) / 2
            drawText(
                pixels, width, height,
                descriptionShownLabel.take(
                    centredTitleMaxChars(
                        descriptionLabelSpanPx, descriptionLabelScale,
                    ),
                ),
                descriptionLabelScale, lx, descriptionLabelY, VALUE_TEXT,
            )
            val descriptionLines = when {
                entry.description.isBlank() &&
                    state.descriptionFilterQuery.isBlank() -> emptyList()
                state.descriptionFilterQuery.isNotBlank() &&
                    descriptionMatched.isEmpty() -> listOf("NO MATCHES")
                else -> objectDescriptionPageLines(descriptionMatched, state.descriptionPage)
            }
            val descriptionY = (ObjectInspectPanelLayout.descriptionArea.y * height).toInt()
            descriptionLines.forEachIndexed { i, line ->
                val y = descriptionY + i * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, line.take(descriptionMaxChars),
                    lineScale, lx, y, VALUE_TEXT,
                )
            }
            // FILTER / PREV / NEXT — the label band's
            // buttons (step 250), drawn while a record
            // stands: FILTER lit while a query stands,
            // PREV / NEXT dimmed past either end of the
            // matched pages, the list footer's idiom.
            fun drawDescriptionButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
                val (gx, gy, gw, gh) = intArrayOf(
                    (rect.x * width).toInt(), (rect.y * height).toInt(),
                    (rect.w * width).toInt(), (rect.h * height).toInt(),
                )
                val hovered = !dimmed &&
                    (state.hover?.let { rect.contains(it.u, it.v) } ?: false)
                val fill = when {
                    dimmed -> BUTTON_FILL_BUSY
                    lit || hovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                }
                fillRect(pixels, width, height, gx, gy, gw, gh, fill)
                if (hovered) {
                    drawRectOutline(pixels, width, height, gx, gy, gw, gh, pxScale(2, height), HOVER_OUTLINE)
                }
                val labelY = gy + (gh - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, label, valueScale, gx + gw / 2, labelY, BUTTON_TEXT)
            }
            val clampedDescriptionPage = state.descriptionPage.coerceIn(0, descriptionPages - 1)
            drawDescriptionButton(
                ObjectInspectPanelLayout.descriptionFilterButton, "FILTER",
                lit = state.descriptionFilterQuery.isNotBlank(), dimmed = false,
            )
            drawDescriptionButton(
                ObjectInspectPanelLayout.descriptionPrevButton, "PREV",
                lit = false, dimmed = clampedDescriptionPage <= 0,
            )
            drawDescriptionButton(
                ObjectInspectPanelLayout.descriptionNextButton, "NEXT",
                lit = false, dimmed = clampedDescriptionPage >= descriptionPages - 1,
            )
            // EDIT (M6 step 368): the label band's
            // free span right of NEXT, drawn only for
            // an object the wearer owns; lit while a
            // description draft stands on it; the
            // label stays plain "EDIT" — the status
            // line names the draft.
            if (state.descriptionEditVisible) {
                drawDescriptionButton(
                    ObjectInspectPanelLayout.descriptionEditButton, "EDIT",
                    lit = state.descriptionEditPending, dimmed = false,
                )
            }
            // MEDIA (M6 step 417): the BASE PERMS
            // row's right span, drawn only while
            // a media face with a standing impl
            // exists; opens the controls view.
            if (state.mediaVisible) {
                drawDescriptionButton(
                    ObjectInspectPanelLayout.mediaButton, "MEDIA",
                    lit = false, dimmed = false,
                )
            }
        }
        state.loading -> {
            drawTextCentred(
                pixels, width, height, "LOADING...", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        }
        else -> {
            drawTextCentred(
                pixels, width, height, "COULD NOT LOAD", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        }
    }

    // BACK: teal, centred under the rows.
    val (bx, by, bw, bh) = intArrayOf(
        (ImPanelLayout.backButton.x * width).toInt(),
        (ImPanelLayout.backButton.y * height).toInt(),
        (ImPanelLayout.backButton.w * width).toInt(),
        (ImPanelLayout.backButton.h * height).toInt(),
    )
    val backHovered = state.hover?.let { ImPanelLayout.backButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (backHovered) {
        drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
    }
    val backY = by + (bh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)

    // REFRESH (M6 step 89): in the free band between BACK
    // and the status line, the profile view's edit-band
    // geometry. Teal while idle, dimmed while a request is
    // in flight — the tap is inert then (the activity's
    // dispatch guards on the same loading flag), so the
    // button never promises a send it will not make. A
    // failed first inspect ("COULD NOT LOAD") still shows
    // it teal: REFRESH is the retry that needs no reopen.
    // While BUY shows (M6 step 95) REFRESH takes the left
    // half of the band and BUY the right — the profile
    // view's edit-band halving — so the two never overlap;
    // while BUY hides, REFRESH keeps its full width, as
    // before. While PAY shows too (M6 step 109) the band
    // thirds — REFRESH left, BUY middle, PAY right — and
    // while PAY shows alone it takes BUY's right half.
    // While TAKE COPY shows (M6 step 168) it takes its own
    // slot and BUY never hides for it — the band quarters
    // while BUY and PAY show with it, thirds while it shows
    // with one of them, halves while it shows alone — so a
    // listed ORIGINAL stays buyable beside the free copy.
    // While TAKE shows (M6 step 167) it takes BUY's slot
    // in every band layout, so the band halves and thirds
    // exactly as with BUY — only the label in the slot
    // changes. While DELETE shows (M6 step 169) it takes
    // its own slot beside TAKE — the band thirds while TAKE
    // shows with it (REFRESH / TAKE / DELETE) and quarters
    // while PAY shows too (REFRESH / TAKE / DELETE / PAY):
    // DELETE rides TAKE's presence, so it draws only while
    // TAKE shows beside it, and never competes with TAKE
    // COPY, which is others-only. While RETURN shows (M6
    // step 170) it takes no band slot at all — it lives in
    // the title row, left of HIDE, so the band never moves
    // for it and no quarter becomes a fifth.
    val buyShows = buyVisible(state.entry)
    val takeShows = state.takeVisible
    val takeCopyShows = state.takeCopyVisible
    val deleteShows = state.deleteVisible && takeShows
    val actionShows = takeShows || buyShows
    val payShows = state.payVisible
    val quarters = (takeCopyShows && buyShows && payShows) || (deleteShows && payShows)
    val thirds = !quarters && ((takeCopyShows && (buyShows || payShows)) || (actionShows && payShows) || deleteShows)
    val halves = !quarters && !thirds && (takeCopyShows || actionShows || payShows)
    val refreshRect = when {
        quarters -> ObjectInspectPanelLayout.refreshButtonQuarter
        thirds -> ObjectInspectPanelLayout.refreshButtonThird
        halves -> ObjectInspectPanelLayout.refreshButtonHalf
        else -> ObjectInspectPanelLayout.refreshButton
    }
    val buyRect = when {
        quarters -> ObjectInspectPanelLayout.buyButtonQuarter
        thirds && actionShows -> ObjectInspectPanelLayout.buyButtonThird
        else -> ObjectInspectPanelLayout.buyButton
    }
    val takeCopyRect = when {
        quarters -> ObjectInspectPanelLayout.takeCopyButtonQuarter
        thirds && buyShows -> ObjectInspectPanelLayout.payButtonThird
        thirds && payShows -> ObjectInspectPanelLayout.buyButtonThird
        else -> ObjectInspectPanelLayout.buyButton
    }
    val deleteRect = when {
        quarters -> ObjectInspectPanelLayout.deleteButtonQuarter
        else -> ObjectInspectPanelLayout.deleteButtonThird
    }
    val payRect = when {
        quarters -> ObjectInspectPanelLayout.payButtonQuarter
        payShows && (buyShows || takeCopyShows) -> ObjectInspectPanelLayout.payButtonThird
        else -> ObjectInspectPanelLayout.buyButton
    }
    val (rx, ry, rw, rh) = intArrayOf(
        (refreshRect.x * width).toInt(),
        (refreshRect.y * height).toInt(),
        (refreshRect.w * width).toInt(),
        (refreshRect.h * height).toInt(),
    )
    val refreshHovered = state.hover?.let { refreshRect.contains(it.u, it.v) } ?: false
    val refreshFill = when {
        state.loading -> BUTTON_FILL_BUSY
        refreshHovered -> BUTTON_FILL_HOVER
        else -> BUTTON_FILL
    }
    fillRect(pixels, width, height, rx, ry, rw, rh, refreshFill)
    if (refreshHovered && !state.loading) {
        drawRectOutline(pixels, width, height, rx, ry, rw, rh, pxScale(2, height), HOVER_OUTLINE)
    }
    val refreshY = ry + (rh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "REFRESH", valueScale, rx + rw / 2, refreshY, BUTTON_TEXT)

    // BUY (M6 step 95): the right half of the band, drawn
    // only while the grid lists the object — and never while
    // TAKE shows (M6 step 167): TAKE takes this slot for an
    // object we own, and buying our own object is refused
    // anyway. Teal while idle, lit while the arm is pending
    // (the inventory arms' rule — the wearer sees the arm
    // is live before tapping it to confirm), dimmed while a
    // purchase of this object is in flight — the tap is
    // inert then (the activity's dispatch guards on the same
    // in-flight flag), so the button never promises a send
    // it will not make. The label carries the listing's
    // price, and "?" while the arm is pending, so the
    // confirm's price is the price on the button.
    if (buyShows && !takeShows) {
        val label = buyLabel(state.entry, state.buyPendingPrice) ?: ""
        val (bx2, by2, bw2, bh2) = intArrayOf(
            (buyRect.x * width).toInt(),
            (buyRect.y * height).toInt(),
            (buyRect.w * width).toInt(),
            (buyRect.h * height).toInt(),
        )
        val buyHovered = state.hover?.let { buyRect.contains(it.u, it.v) } ?: false
        val buyFill = when {
            state.buyInFlight -> BUTTON_FILL_BUSY
            state.buyPendingPrice != null || buyHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, bx2, by2, bw2, bh2, buyFill)
        if (buyHovered && !state.buyInFlight) {
            drawRectOutline(pixels, width, height, bx2, by2, bw2, bh2, pxScale(2, height), HOVER_OUTLINE)
        }
        // The label fits whole (step 341): the price is
        // a wire Int, so "BUY L$ <price>?" runs to 18
        // chars (19 for a negative), while the quartered
        // button holds only 12 at value type at the
        // default panel and the thirded 16 — a six-digit
        // listing already ran past both quarter edges,
        // the price about to be paid clipped by its own
        // button. It steps down via centredTextScale
        // from base type 3 over the button width, capped
        // at that scale's span, vertically centred; a
        // label the button already holds draws exactly
        // as before, and the 18-char maximum stands
        // whole at scale 2 in the quarter (18 held).
        val buyScale = centredTextScale(label, bw2, height, 3)
        val shownLabel = label.take(centredTitleMaxChars(bw2, buyScale))
        val buyY = by2 + (bh2 - 7 * buyScale) / 2
        drawTextCentred(pixels, width, height, shownLabel, buyScale, bx2 + bw2 / 2, buyY, BUTTON_TEXT)
    }

    // TAKE (M6 step 167): BUY's slot — the right half of
    // the band, or the middle third while PAY shows too —
    // drawn only while the wearer owns the object. Teal
    // while idle, lit while the arm is pending (the
    // inventory arms' rule), dimmed while a take of this
    // object is in flight — the tap is inert then (the
    // activity's dispatch guards on the same in-flight
    // flag), so the button never promises a send it will
    // not make. The label is plain "TAKE", and "TAKE?"
    // while the arm is pending, so the confirm's tap is
    // the tap on the button.
    if (takeShows) {
        val label = takeLabel(state.takePending)
        val (tx2, ty2, tw2, th2) = intArrayOf(
            (buyRect.x * width).toInt(),
            (buyRect.y * height).toInt(),
            (buyRect.w * width).toInt(),
            (buyRect.h * height).toInt(),
        )
        val takeHovered = state.hover?.let { buyRect.contains(it.u, it.v) } ?: false
        val takeFill = when {
            state.takeInFlight -> BUTTON_FILL_BUSY
            state.takePending || takeHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, tx2, ty2, tw2, th2, takeFill)
        if (takeHovered && !state.takeInFlight) {
            drawRectOutline(pixels, width, height, tx2, ty2, tw2, th2, pxScale(2, height), HOVER_OUTLINE)
        }
        val takeY = ty2 + (th2 - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, tx2 + tw2 / 2, takeY, BUTTON_TEXT)
    }

    // TAKE COPY (M6 step 168): its own slot — the third
    // quarter while BUY and PAY show too, the right third
    // while BUY shows with it, the middle third while PAY
    // shows with it, BUY's right half while it shows alone
    // — drawn only while the wearer does not own the
    // object and its next-owner mask grants copy +
    // transfer. Teal while idle, lit while the arm is
    // pending (the inventory arms' rule), never dimmed for
    // an in-flight copy — the copy leaves the original
    // standing and the grid sends no reply, so the shell
    // keeps no pending copy to dim for. The label is plain
    // "TAKE COPY", and "TAKE COPY?" while the arm is
    // pending, so the confirm's tap is the tap on the
    // button.
    if (takeCopyShows) {
        val label = takeCopyLabel(state.takeCopyPending)
        val (cx2, cy2, cw2, ch2) = intArrayOf(
            (takeCopyRect.x * width).toInt(),
            (takeCopyRect.y * height).toInt(),
            (takeCopyRect.w * width).toInt(),
            (takeCopyRect.h * height).toInt(),
        )
        val takeCopyHovered = state.hover?.let { takeCopyRect.contains(it.u, it.v) } ?: false
        val takeCopyFill = when {
            state.takeCopyPending || takeCopyHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, cx2, cy2, cw2, ch2, takeCopyFill)
        if (takeCopyHovered) {
            drawRectOutline(pixels, width, height, cx2, cy2, cw2, ch2, pxScale(2, height), HOVER_OUTLINE)
        }
        val takeCopyY = cy2 + (ch2 - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, cx2 + cw2 / 2, takeCopyY, BUTTON_TEXT)
    }

    // DELETE (M6 step 169): its own slot beside TAKE —
    // the right third while TAKE shows with it, the third
    // quarter while PAY shows too — drawn only while the
    // wearer owns the object and TAKE shows beside it.
    // Teal while idle, lit while the arm is pending (the
    // inventory arms' rule), dimmed while a delete of this
    // object is in flight — the tap is inert then (the
    // activity's dispatch guards on the same in-flight
    // flag), so the button never promises a send it will
    // not make. The label is plain "DELETE", and "DELETE?"
    // while the arm is pending, so the confirm's tap is
    // the tap on the button.
    if (deleteShows) {
        val label = deleteLabel(state.deletePending)
        val (dx2, dy2, dw2, dh2) = intArrayOf(
            (deleteRect.x * width).toInt(),
            (deleteRect.y * height).toInt(),
            (deleteRect.w * width).toInt(),
            (deleteRect.h * height).toInt(),
        )
        val deleteHovered = state.hover?.let { deleteRect.contains(it.u, it.v) } ?: false
        val deleteFill = when {
            state.deleteInFlight -> BUTTON_FILL_BUSY
            state.deletePending || deleteHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, dx2, dy2, dw2, dh2, deleteFill)
        if (deleteHovered && !state.deleteInFlight) {
            drawRectOutline(pixels, width, height, dx2, dy2, dw2, dh2, pxScale(2, height), HOVER_OUTLINE)
        }
        val deleteY = dy2 + (dh2 - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, dx2 + dw2 / 2, deleteY, BUTTON_TEXT)
    }

    // PAY (M6 step 109): the right third of the band while
    // BUY shows too, BUY's right half while PAY shows
    // alone — drawn only while a pay price that can pay is
    // cached. Teal while idle, dimmed while a payment to
    // this object is in flight — the tap still opens the
    // pay view (the activity's dispatch guards the send,
    // not the view), so the button never promises a send it
    // will not make. The label is plain "PAY": the amounts
    // live on the pay view's presets.
    if (payShows) {
        val (px2, py2, pw2, ph2) = intArrayOf(
            (payRect.x * width).toInt(),
            (payRect.y * height).toInt(),
            (payRect.w * width).toInt(),
            (payRect.h * height).toInt(),
        )
        val payHovered = state.hover?.let { payRect.contains(it.u, it.v) } ?: false
        val payFill = when {
            state.payInFlight -> BUTTON_FILL_BUSY
            payHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, px2, py2, pw2, ph2, payFill)
        if (payHovered && !state.payInFlight) {
            drawRectOutline(pixels, width, height, px2, py2, pw2, ph2, pxScale(2, height), HOVER_OUTLINE)
        }
        val payY = py2 + (ph2 - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "PAY", valueScale, px2 + pw2 / 2, payY, BUTTON_TEXT)
    }

    // HIDE / SHOW (M6 step 150): top-right in the title
    // row, the friends list's SEARCH geometry — drawn only
    // while a record stands. Teal while idle, the hover
    // fill + outline on hover; the label reads HIDE while
    // the object shows and SHOW while it is hidden, so the
    // button always names what the tap will do.
    if (entry != null) {
        val (hx2, hy2, hw2, hh2) = intArrayOf(
            (ObjectInspectPanelLayout.hideButton.x * width).toInt(),
            (ObjectInspectPanelLayout.hideButton.y * height).toInt(),
            (ObjectInspectPanelLayout.hideButton.w * width).toInt(),
            (ObjectInspectPanelLayout.hideButton.h * height).toInt(),
        )
        val hideHovered = state.hover?.let { ObjectInspectPanelLayout.hideButton.contains(it.u, it.v) } ?: false
        val hideFill = if (hideHovered) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, hx2, hy2, hw2, hh2, hideFill)
        if (hideHovered) {
            drawRectOutline(pixels, width, height, hx2, hy2, hw2, hh2, pxScale(2, height), HOVER_OUTLINE)
        }
        val hideY = hy2 + (hh2 - 7 * valueScale) / 2
        drawTextCentred(
            pixels, width, height, if (state.hidden) "SHOW" else "HIDE",
            valueScale, hx2 + hw2 / 2, hideY, BUTTON_TEXT,
        )
    }

    // RETURN (M6 step 170): top-right in the title row,
    // left of HIDE — the step-150 precedent, because the
    // band below is full and a fifth would squeeze "TAKE
    // COPY?" past its label width — drawn only while the
    // wearer does not own the object. Teal while idle, lit
    // while the arm is pending (the inventory arms' rule),
    // dimmed while a return of this object is in flight —
    // the tap is inert then (the activity's dispatch guards
    // on the same in-flight flag), so the button never
    // promises a send it will not make. The label is plain
    // "RETURN", and "RETURN?" while the arm is pending, so
    // the confirm's tap is the tap on the button.
    if (state.returnVisible) {
        val label = returnLabel(state.returnPending)
        val (rx2, ry2, rw2, rh2) = intArrayOf(
            (ObjectInspectPanelLayout.returnButton.x * width).toInt(),
            (ObjectInspectPanelLayout.returnButton.y * height).toInt(),
            (ObjectInspectPanelLayout.returnButton.w * width).toInt(),
            (ObjectInspectPanelLayout.returnButton.h * height).toInt(),
        )
        val returnHovered = state.hover?.let { ObjectInspectPanelLayout.returnButton.contains(it.u, it.v) } ?: false
        val returnFill = when {
            state.returnInFlight -> BUTTON_FILL_BUSY
            state.returnPending || returnHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, rx2, ry2, rw2, rh2, returnFill)
        if (returnHovered && !state.returnInFlight) {
            drawRectOutline(pixels, width, height, rx2, ry2, rw2, rh2, pxScale(2, height), HOVER_OUTLINE)
        }
        val returnY = ry2 + (rh2 - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, rx2 + rw2 / 2, returnY, BUTTON_TEXT)
    }

    // DUPLICATE (M6 step 366): top-right in the
    // title row, left of HIDE — RETURN's slot for
    // an object the wearer owns, drawn only then.
    // Teal while idle, lit while the arm is pending
    // (the inventory arms' rule); the label stays
    // plain "DUPLICATE" — the arm line names the
    // offset, so the confirm's tap is the tap on
    // the lit button. No in-flight dim: the grid
    // sends no reply and the copy arrives as a new
    // snapshot object.
    if (state.duplicateVisible) {
        val (dx2, dy2, dw2, dh2) = intArrayOf(
            (ObjectInspectPanelLayout.duplicateButton.x * width).toInt(),
            (ObjectInspectPanelLayout.duplicateButton.y * height).toInt(),
            (ObjectInspectPanelLayout.duplicateButton.w * width).toInt(),
            (ObjectInspectPanelLayout.duplicateButton.h * height).toInt(),
        )
        val duplicateHovered = state.hover?.let { ObjectInspectPanelLayout.duplicateButton.contains(it.u, it.v) } ?: false
        val duplicateFill = if (state.duplicatePending || duplicateHovered) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, dx2, dy2, dw2, dh2, duplicateFill)
        if (duplicateHovered) {
            drawRectOutline(pixels, width, height, dx2, dy2, dw2, dh2, pxScale(2, height), HOVER_OUTLINE)
        }
        val duplicateY = dy2 + (dh2 - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "DUPLICATE", valueScale, dx2 + dw2 / 2, duplicateY, BUTTON_TEXT)
    }

    // RENAME (M6 step 367): title row between
    // CONTENTS and the centred title, drawn only
    // while the wearer owns the object. Teal while
    // idle, lit while a draft stands on it (the
    // duplicate arm's rule); the label stays plain
    // "RENAME" — the status line names the draft
    // to apply, so the confirm's tap is the tap on
    // the lit button.
    if (state.renameVisible) {
        val (rnx, rny, rnw, rnh) = intArrayOf(
            (ObjectInspectPanelLayout.renameButton.x * width).toInt(),
            (ObjectInspectPanelLayout.renameButton.y * height).toInt(),
            (ObjectInspectPanelLayout.renameButton.w * width).toInt(),
            (ObjectInspectPanelLayout.renameButton.h * height).toInt(),
        )
        val renameHovered = state.hover?.let { ObjectInspectPanelLayout.renameButton.contains(it.u, it.v) } ?: false
        val renameFill = if (state.renamePending || renameHovered) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, rnx, rny, rnw, rnh, renameFill)
        if (renameHovered) {
            drawRectOutline(pixels, width, height, rnx, rny, rnw, rnh, pxScale(2, height), HOVER_OUTLINE)
        }
        val renameY = rny + (rnh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "RENAME", valueScale, rnx + rnw / 2, renameY, BUTTON_TEXT)
    }

    // DELINK (M6 step 370): the NAME row's right
    // span, drawn only while the wearer owns a
    // linked root. Teal while idle, lit while
    // the arm is pending (the duplicate arm's
    // rule); the label stays plain "DELINK" —
    // the arm line names the prim count, so the
    // confirm's tap is the tap on the lit
    // button. No in-flight dim: the grid sends
    // no reply and the prims arrive as separate
    // snapshot objects.
    if (state.delinkVisible) {
        val (dlx, dly, dlw, dlh) = intArrayOf(
            (ObjectInspectPanelLayout.delinkButton.x * width).toInt(),
            (ObjectInspectPanelLayout.delinkButton.y * height).toInt(),
            (ObjectInspectPanelLayout.delinkButton.w * width).toInt(),
            (ObjectInspectPanelLayout.delinkButton.h * height).toInt(),
        )
        val delinkHovered = state.hover?.let { ObjectInspectPanelLayout.delinkButton.contains(it.u, it.v) } ?: false
        val delinkFill = if (state.delinkPending || delinkHovered) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, dlx, dly, dlw, dlh, delinkFill)
        if (delinkHovered) {
            drawRectOutline(pixels, width, height, dlx, dly, dlw, dlh, pxScale(2, height), HOVER_OUTLINE)
        }
        val delinkY = dly + (dlh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "DELINK", valueScale, dlx + dlw / 2, delinkY, BUTTON_TEXT)
    }

    // CONTENTS (M6 step 189): top-left in the title row —
    // the SEARCH geometry mirrored left — drawn only while
    // a record stands. Teal, with the hover fill + outline
    // while hovered; a tap opens the object's contents.
    if (state.contentsVisible) {
        val (cx2, cy2, cw2, ch2) = intArrayOf(
            (ObjectInspectPanelLayout.contentsButton.x * width).toInt(),
            (ObjectInspectPanelLayout.contentsButton.y * height).toInt(),
            (ObjectInspectPanelLayout.contentsButton.w * width).toInt(),
            (ObjectInspectPanelLayout.contentsButton.h * height).toInt(),
        )
        val contentsHovered = state.hover?.let { ObjectInspectPanelLayout.contentsButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, cx2, cy2, cw2, ch2, if (contentsHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (contentsHovered) {
            drawRectOutline(pixels, width, height, cx2, cy2, cw2, ch2, pxScale(2, height), HOVER_OUTLINE)
        }
        val contentsY = cy2 + (ch2 - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "CONTENTS", valueScale, cx2 + cw2 / 2, contentsY, BUTTON_TEXT)
    }

    // The status line, centred at the bottom — red
    // when it is an error. It fits whole (step 322):
    // the description filter status quotes the typed query (up to 63 chars) with the matched / total counts,
    // while status type holds only 85 chars at the
    // default panel, so a long query's counts tail
    // clipped. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the transactions status already
    // does (step 321).
    if (state.status.isNotEmpty()) {
        val status = state.status.uppercase()
        val fittedScale = centredTextScale(status, width, height, 2)
        val shown = status.take(centredTitleMaxChars(width, fittedScale))
        drawTextCentred(
            pixels, width, height, shown, fittedScale,
            width / 2,
            (0.935f * height).toInt() + (7 * statusScale - 7 * fittedScale) / 2,
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}
