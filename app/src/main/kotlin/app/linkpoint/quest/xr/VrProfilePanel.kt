package app.linkpoint.quest.xr

import app.linkpoint.core.image.TextureData
import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.core.model.AvatarPickDetail
import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 46 — the resident profile view
 * (docs/M6-PROFILE.md).
 *
 * Pure Kotlin, no Android imports: the profile step 46 built
 * ([VrProfile]) becomes something the wearer can read while
 * in-world. The IM thread view gains a PROFILE button —
 * top-right, the chat view's IMS rect, which the thread view
 * hides — that opens the profile for the thread's peer; the
 * view is a sub-view of the IM thread view, so BACK returns
 * to the thread and closing the chat panel closes the profile
 * with it. The panel is the same quad swapchain, the same
 * panel geometry, the same laser + trigger-click pointer as
 * the form, the keyboard, the capture view, the chat view, the
 * IM view and the rest — no native change rides this step.
 *
 * The view: NAME / BORN / PARTNER / ABOUT (wrapped,
 * paged whole four lines at a time and filtered —
 * step 245) / URL — one line each in the log's area, the
 * offer detail's shape (docs/M6-CHAT.md, step 9), so the
 * detail views can never drift — plus the resident's profile
 * picture in the top-right square (M6, step 96 —
 * docs/M6-PROFILE-PICTURE.md), the field rows narrowing to
 * its left edge while a record stands — a tap on it while
 * the open profile is the wearer's own AND the first-life
 * tab shows opens the texture picker for the first-life
 * picture (M6, step 100 —
 * docs/M6-OWN-PROFILE-FIRST-LIFE-PICTURE.md), the stock
 * viewer's own affordance — plus the 1ST LIFE
 * toggle in the title row (M6, step 97 —
 * docs/M6-PROFILE-FIRST-LIFE.md), the stock viewer's
 * separate first-life tab on the same panel: the box carries
 * the resident's first-life picture and the ABOUT block
 * their first-life about text while it shows, and the edit
 * halves hide — they rewrite the profile about and URL,
 * never the first-life text — plus OFFER TELEPORT, MUTE,
 * PAY and ADD FRIEND on the composer row (M6, steps 47, 53,
 * 49 and 80), the invitation to the peer, the mute for them,
 * the gift to them, and the friendship offer — and EDIT ABOUT
 * / EDIT URL in the band below BACK, drawn only while the open
 * profile is the wearer's own (M6, steps 86 and 87), the
 * rewrite of their own about text and profile URL — and EDIT
 * 1ST LIFE full width in that same band, drawn only while the
 * open profile is the wearer's own AND the first-life tab
 * shows (M6, step 98 — docs/M6-OWN-PROFILE-FIRST-LIFE.md),
 * the rewrite of their own first-life about text — and
 * PUBLISH / MATURE flanking BACK on the BACK row, drawn only
 * while the open profile is the wearer's own (M6, step 99 —
 * docs/M6-OWN-PROFILE-PUBLISH-FLAGS.md), the one-tap flip of
 * the publish flags the reply's Flags word carries. A blank field
 * reads "-" — never a blank row, and never an invented
 * value: a blank born-on is no date, a zero partner id is
 * no partner (the PARTNER row reads "-" either way — the
 * row never claims a partner the grid did not name), a
 * blank URL is no link. The display name and the partner's
 * name come from the region connect's display-name cache at
 * render time (the friends list's discipline) — an
 * unresolved name reads "Resident", never a UUID. A tap on
 * the PARTNER row while the grid named a partner opens the
 * partner's profile in place (M6, step 140 —
 * docs/M6-PROFILE-PARTNER-JUMP.md), the member jump's shape
 * (M6, step 67): the partner's name reads teal while a
 * partner stands, so the row reads as the link it is, and
 * BACK returns to the view that opened the first profile —
 * the thread or the member detail — not to the first
 * profile, which stays cached and reopens from there. While the
 * first request is in flight the view reads "LOADING..."; a
 * failed first request reads "COULD NOT LOAD" — and a cached
 * profile stays on show while its refresh is in flight or
 * after one that went nowhere (M6 step 85 —
 * docs/M6-PROFILE-REFRESH.md), so a re-open never loses what
 * the wearer was reading to a spinner. A failed request with
 * no record on show draws RETRY full width in the edit band
 * (M6 step 93 — docs/M6-PROFILE-RETRY.md), so a timed-out or
 * refused first request retries without closing the view —
 * the inspector's REFRESH (M6 step 89) on the profile's
 * side; the edit halves draw only once a record stands, so
 * the two never share the band. A peer's profile with a
 * record on show draws REFRESH full width in the same band
 * (M6 step 94 — docs/M6-PROFILE-MANUAL-REFRESH.md), so an
 * about text or a partner changed after the first open
 * re-asks without closing the view — the same button as the
 * inspector's, on the profile's side; our own profile
 * thirds the band instead (M6 step 122 —
 * docs/M6-OWN-PROFILE-REFRESH.md): EDIT ABOUT / EDIT URL /
 * REFRESH on the profile tab, EDIT 1ST LIFE / REFRESH on
 * the first-life tab, so our own profile re-asks from its
 * own button too — its changes from another viewer no
 * longer wait for a reopen.
 *
 * MUTE (M6 step 53 — docs/M6-MUTE-RESIDENT.md) mutes the
 * peer on the grid (muteType 1) and suppresses their
 * arrivals in VR from the same tap; an already-muted peer
 * reads "MUTED", dimmed and inert, so a second tap can
 * never double-mute them — unmuting rides the mute-list
 * view, the one place unmutes live.
 *
 * ADD FRIEND (M6 step 80 — docs/M6-FRIEND-OFFER.md) offers
 * the peer friendship on the grid (dialog 38); a peer
 * already on the friends list reads "FRIEND", dimmed and
 * inert, so a second tap can never double-offer them — the
 * grid's answer (dialog 39/40) is what joins them to the
 * list, and removing them rides the friends list view, the
 * one place removals live.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the profile view, as the panel draws it.
 * [displayName] is the peer's resolved name ("Resident" while
 * unresolved); [entry] the cached profile, or null while it
 * has not arrived; [partnerName] the partner's resolved name
 * ("Resident" while unresolved, blank when there is no
 * partner); [loading] while the request is in flight;
 * [failed] when the last request failed. [hover] is the loop
 * thread's live hover. [status] is the one-line confirmation /
 * refusal shown at the bottom. [payArmed] while the PAY arm
 * is latched (M6 step 49 — the wearer is entering the L$
 * amount); [payDraft] the amount draft, shown on the PAY
 * button while armed. [muted] while the peer is muted this
 * login (M6 step 53): the MUTE button reads "MUTED",
 * dimmed and inert. [friendArmed] while the ADD FRIEND arm
 * is latched (M6 step 80 — the wearer is entering the
 * friendship message); [isFriend] while the peer is already
 * on the friends list (M6 step 80): the ADD FRIEND button
 * reads "FRIEND", dimmed and inert. [isOwn] while the open
 * profile is the wearer's own (M6 step 86): the EDIT ABOUT
 * button draws, and only then — a peer's profile never
 * offers to rewrite their about — and REFRESH draws only
 * while it is not (M6 step 94): the edit band holds the
 * thirds for our own profile with a record on show (M6 step
 * 122 — docs/M6-OWN-PROFILE-REFRESH.md), the halves while
 * one is still loading, REFRESH full width for a peer's with
 * a record on show. [editAboutArmed] while the
 * own-about arm is latched (M6 step 86 — the wearer is
 * entering the new about text); [aboutDraft] the draft, so
 * the button reads lit while the arm stands. [editUrlArmed]
 * while the own-URL arm is latched (M6 step 87 — the wearer
 * is entering the new profile URL); [urlDraft] the draft, so
 * the button reads lit while the arm stands. The two edit
 * buttons share the band (M6 step 87): EDIT ABOUT the left
 * half, EDIT URL the right half — thirded once a record
 * stands, with REFRESH the right third (M6 step 122).
 * [editFirstLifeArmed] while
 * the own first-life-about arm is latched (M6 step 98 — the
 * wearer is entering the new first-life about text);
 * [firstLifeDraft] the draft, so the button reads lit while
 * the arm stands. The first-life button rides the same band
 * full width, on the first-life tab only — the halves hide
 * there, so the band is free. [picture] is the resident's
 * decoded profile picture (M6 step 96 — docs/M6-PROFILE-PICTURE.md),
 * or null while it has not landed yet; [pictureFailed] while
 * its fetch failed — the box reads "NO PICTURE" then, and
 * "LOADING" while neither stands. Both ride the state so a
 * picture landing (or failing) re-renders the panel the same
 * frame — the activity's pixels cache keys on this state.
 * [showFirstLife] while the first-life tab is showing (M6
 * step 97 — docs/M6-PROFILE-FIRST-LIFE.md): the box carries
 * the resident's first-life picture instead of the profile
 * picture, and the ABOUT block carries their first-life
 * about text instead of the profile about — the stock
 * viewer's separate first-life tab, on the same panel. The
 * NAME / BORN / PARTNER / URL rows never change with the
 * tab — they identify the resident either way — and the
 * edit halves hide while it shows: EDIT ABOUT / EDIT URL
 * rewrite the profile about and URL, never the first-life
 * text, so a first-life tab must not offer them.
 */
data class ProfilePanelState(
    val displayName: String = "",
    val entry: ProfileEntry? = null,
    val partnerName: String = "",
    val loading: Boolean = false,
    val failed: Boolean = false,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val payArmed: Boolean = false,
    val payDraft: String = "",
    val muted: Boolean = false,
    val lureArmed: Boolean = false,
    val friendArmed: Boolean = false,
    val isFriend: Boolean = false,
    val isOwn: Boolean = false,
    val editAboutArmed: Boolean = false,
    val aboutDraft: String = "",
    val editUrlArmed: Boolean = false,
    val urlDraft: String = "",
    val editFirstLifeArmed: Boolean = false,
    val firstLifeDraft: String = "",
    val picture: TextureData? = null,
    val pictureFailed: Boolean = false,
    val showFirstLife: Boolean = false,
    /**
     * The about filter query standing (step 245 —
     * docs/M6-PROFILE-ABOUT-FILTER.md): blank is no
     * filter. One query for the open profile's open
     * tab — the activity clears it on a tab flip, so
     * it never narrows the other tab's text.
     */
    val aboutFilterQuery: String = "",
    /** The about page standing (step 245) — clamped in the renderer and written back by the activity. */
    val aboutPage: Int = 0,
    /**
     * The NOTES tab (step 349 — docs/M6-AVATAR-NOTES.md):
     * while it shows, the ABOUT block carries the
     * wearer's private notes about this resident
     * instead of their about text, labelled "MY
     * NOTES:", wrapped / paged / filtered the same way.
     * [notesText] is the cached notes, or null while the
     * grid never answered; [notesLoading] while an ask
     * is in flight, [notesFailed] when the last ask
     * failed — cached notes win over both, the profile
     * refresh rule. [editNotesArmed] while the notes
     * arm is latched, so EDIT NOTES reads lit.
     */
    val showNotes: Boolean = false,
    val notesText: String? = null,
    val notesLoading: Boolean = false,
    val notesFailed: Boolean = false,
    val editNotesArmed: Boolean = false,
    /**
     * The picks / classifieds list tabs (step 380 —
     * docs/M6-PROFILE-LISTS.md): while one shows, the
     * ABOUT block carries that list's numbered names
     * instead of the about text, wrapped / paged /
     * filtered the same way, and the edit band holds
     * REFRESH full width. [picksNames] /
     * [classifiedsNames] are the cached names, or null
     * while the grid never answered; the loading /
     * failed flags are per list — cached names win
     * over both, the profile refresh rule.
     */
    val listTab: ProfileListTab = ProfileListTab.NONE,
    val picksNames: List<String>? = null,
    val picksLoading: Boolean = false,
    val picksFailed: Boolean = false,
    val classifiedsNames: List<String>? = null,
    val classifiedsLoading: Boolean = false,
    val classifiedsFailed: Boolean = false,
    /**
     * The open pick's detail (step 381 —
     * docs/M6-PICK-DETAIL.md): while [pickDetailOpen]
     * stands, the ABOUT block carries the pick's
     * detail instead of the picks list, labelled
     * "PICK:", wrapped / paged / filtered the same
     * way, and the edit band quarters into BACK /
     * TELEPORT / SNAPSHOT / REFRESH (step 383). [pickDetail] is the reply's
     * record, or null while the grid never answered;
     * [pickDetailLoading] while an ask is in flight,
     * [pickDetailFailed] when the last ask failed —
     * a standing detail wins over both, the profile
     * refresh rule.
     */
    val pickDetailOpen: Boolean = false,
    val pickDetail: AvatarPickDetail? = null,
    val pickDetailLoading: Boolean = false,
    val pickDetailFailed: Boolean = false,
    /** True while a pick teleport's lookup/send is in flight (step 383) — TELEPORT draws dimmed and a second tap is inert. */
    val pickTeleporting: Boolean = false,
    /**
     * The open classified's detail (step 382 —
     * docs/M6-PROFILE-CLASSIFIED-DETAIL.md): while
     * [classifiedDetailOpen] stands, the ABOUT block
     * carries the classified's detail instead of the
     * classifieds list, labelled "CLASSIFIED:",
     * wrapped / paged / filtered the same way, and
     * the edit band quarters into BACK / TELEPORT /
     * SNAPSHOT / REFRESH (step 384). [classifiedDetail] is the reply's
     * record, or null while the grid never answered;
     * [classifiedDetailCreatorName] is the
     * display-name cache's answer for its creator
     * (blank while unresolved, read "-");
     * [classifiedDetailLoading] while an ask is in
     * flight, [classifiedDetailFailed] when the last
     * ask failed — a standing detail wins over both,
     * the profile refresh rule.
     */
    val classifiedDetailOpen: Boolean = false,
    val classifiedDetail: AvatarClassifiedDetail? = null,
    val classifiedDetailCreatorName: String = "",
    val classifiedDetailLoading: Boolean = false,
    val classifiedDetailFailed: Boolean = false,
    /** True while a profile classified teleport's lookup/send is in flight (step 384) — TELEPORT draws dimmed and a second tap is inert. */
    val classifiedTeleporting: Boolean = false,
) {
    // The status, the pay / about / URL /
    // first-life drafts, the about filter query
    // and the wearer's private notes are text
    // typed or kept by the wearer, and the picks /
    // classifieds names and open pick / classified
    // records are another resident's lists: none
    // ride a toString (M6 step 509). The names
    // stand as counts, the records and picture as
    // presence; the entry redacts through its own
    // override; display / partner / creator names
    // and flags stay.
    override fun toString(): String =
        "ProfilePanelState(" +
            "displayName=$displayName, entry=$entry, " +
            "partnerName=$partnerName, " +
            "loading=$loading, failed=$failed, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "payArmed=$payArmed, payDraft=<redacted>, " +
            "muted=$muted, lureArmed=$lureArmed, " +
            "friendArmed=$friendArmed, " +
            "isFriend=$isFriend, isOwn=$isOwn, " +
            "editAboutArmed=$editAboutArmed, " +
            "aboutDraft=<redacted>, " +
            "editUrlArmed=$editUrlArmed, " +
            "urlDraft=<redacted>, " +
            "editFirstLifeArmed=$editFirstLifeArmed, " +
            "firstLifeDraft=<redacted>, " +
            "picture=${if (picture == null) "null" else "<redacted>"}, " +
            "pictureFailed=$pictureFailed, " +
            "showFirstLife=$showFirstLife, " +
            "aboutFilterQuery=<redacted>, " +
            "aboutPage=$aboutPage, " +
            "showNotes=$showNotes, " +
            "notesText=${if (notesText == null) "null" else "<redacted>"}, " +
            "notesLoading=$notesLoading, " +
            "notesFailed=$notesFailed, " +
            "editNotesArmed=$editNotesArmed, " +
            "listTab=$listTab, " +
            "picksNames=${picksNames?.let { "<redacted:${it.size}>" }}, " +
            "picksLoading=$picksLoading, " +
            "picksFailed=$picksFailed, " +
            "classifiedsNames=${classifiedsNames?.let { "<redacted:${it.size}>" }}, " +
            "classifiedsLoading=$classifiedsLoading, " +
            "classifiedsFailed=$classifiedsFailed, " +
            "pickDetailOpen=$pickDetailOpen, " +
            "pickDetail=${if (pickDetail == null) "null" else "<redacted>"}, " +
            "pickDetailLoading=$pickDetailLoading, " +
            "pickDetailFailed=$pickDetailFailed, " +
            "pickTeleporting=$pickTeleporting, " +
            "classifiedDetailOpen=$classifiedDetailOpen, " +
            "classifiedDetail=${if (classifiedDetail == null) "null" else "<redacted>"}, " +
            "classifiedDetailCreatorName=$classifiedDetailCreatorName, " +
            "classifiedDetailLoading=$classifiedDetailLoading, " +
            "classifiedDetailFailed=$classifiedDetailFailed, " +
            "classifiedTeleporting=$classifiedTeleporting)"
}

/** One hit of the profile view — BACK, OFFER TELEPORT, MUTE, PAY, ADD FRIEND, EDIT ABOUT, EDIT URL, EDIT 1ST LIFE, RETRY, REFRESH, 1ST LIFE, PUBLISH, MATURE, PARTNER, FILTER, PREV, NEXT, NOTES, or EDIT NOTES. */
sealed interface ProfilePanelHit {
    /** BACK — returns to the IM thread. */
    object Back : ProfilePanelHit
    /**
     * OFFER TELEPORT — invites the peer to teleport to where
     * we are (M6, step 47): the region connect's StartLure
     * with the flat viewer's "Join me" message — or the
     * message the wearer typed, since step 79: the first tap
     * latches the lure arm and opens the VR keyboard for the
     * message; the second tap, with the draft standing,
     * sends the offer.
     */
    object OfferTeleport : ProfilePanelHit
    /**
     * MUTE — mutes the peer (M6, step 53): the region
     * connect's UpdateMuteListEntry with muteType 1, and
     * the local suppression from the same tap. Inert
     * while the peer is already muted — the button reads
     * "MUTED" then, and unmuting rides the mute-list
     * view.
     */
    object Mute : ProfilePanelHit
    /**
     * PAY — pays the peer L$ (M6, step 49): the first tap
     * latches the pay arm and opens the VR keyboard for the
     * amount; the second tap, with a valid draft standing,
     * sends the gift.
     */
    object Pay : ProfilePanelHit
    /**
     * ADD FRIEND — offers the peer friendship (M6, step 80):
     * the first tap latches the friend-request arm and opens
     * the VR keyboard for the message; the second tap, with
     * the draft standing, sends the dialog-38 offer. Inert
     * while the peer is already a friend — the button reads
     * "FRIEND" then, and removing them rides the friends
     * list view.
     */
    object AddFriend : ProfilePanelHit
    /**
     * EDIT ABOUT — rewrites our own about text (M6, step
     * 86): the first tap latches the own-about arm and opens
     * the VR keyboard prefilled with the current about; the
     * second tap, with the draft standing, sends the
     * AvatarPropertiesUpdate. The button draws only while
     * the open profile is our own — the hit still lands on
     * a peer's profile (the rect is geometry, not state),
     * and the activity answers it with silence, never with
     * an edit.
     */
    object EditAbout : ProfilePanelHit
    /**
     * EDIT URL — rewrites our own profile URL (M6, step
     * 87): the first tap latches the own-URL arm and opens
     * the VR keyboard prefilled with the current URL; the
     * second tap, with the draft standing, sends the
     * AvatarPropertiesUpdate. The button draws only while
     * the open profile is our own — the hit still lands on
     * a peer's profile (the rect is geometry, not state),
     * and the activity answers it with silence, never with
     * an edit.
     */
    object EditUrl : ProfilePanelHit
    /**
     * EDIT 1ST LIFE — rewrites our own first-life about text
     * (M6, step 98): the first tap latches the own
     * first-life-about arm and opens the VR keyboard
     * prefilled with the current first-life about; the
     * second tap, with the draft standing, sends the
     * AvatarPropertiesUpdate. The button draws only while
     * the open profile is our own AND the first-life tab
     * shows — the hit still lands on a peer's profile or on
     * the profile tab (the rect is geometry, not state),
     * and the activity answers it with silence, never with
     * an edit.
     */
    object EditFirstLifeAbout : ProfilePanelHit
    /**
     * RETRY — re-asks the grid for this profile (M6, step
     * 93): the same plain AvatarPropertiesRequest the first
     * open sends, so a timed-out or refused first request
     * retries without closing the view. The button draws
     * only while the profile has no record and has failed —
     * the COULD NOT LOAD state — full width in the edit
     * band, where the edit halves would sit once a record
     * stands; the hit still lands on a loaded profile (the
     * rect is geometry, not state), and the activity
     * answers it with silence, never with a re-ask it did
     * not ask for — the dispatch guards on the same failed
     * flag the renderer draws on.
     */
    object Retry : ProfilePanelHit
    /**
     * 1ST LIFE — flips the profile view to the resident's
     * first-life tab (M6, step 97): the picture box carries
     * their first-life picture and the ABOUT block their
     * first-life about text; a second tap flips back to the
     * profile tab. The button draws only while a record
     * stands, and the hit still lands without one (the rect
     * is geometry, not state), so the activity answers it
     * with silence, never with a tab that has nothing to
     * show — the dispatch guards on the same record rule
     * the renderer draws on.
     */
    object FirstLife : ProfilePanelHit
    /**
     * REFRESH — re-asks the grid for this profile (M6, step
     * 94): the same plain AvatarPropertiesRequest the first
     * open sends, so a peer's about text or partner changed
     * after the first open shows at once without closing the
     * view. The button draws only while the profile has a
     * record on show — full width for a peer's, the right
     * third on our own profile tab and the right half on our
     * own first-life tab (M6, step 122 —
     * docs/M6-OWN-PROFILE-REFRESH.md) — the COULD NOT LOAD
     * state is RETRY's, so the hit still lands on a profile
     * with no record (the rect is geometry, not state), and
     * the activity answers it with silence, never with a
     * re-ask it did not ask for — the dispatch guards on the
     * same record rule the renderer draws on.
     */
    object Refresh : ProfilePanelHit
    /**
     * PUBLISH — flips our own allow-publish flag (M6, step
     * 99): one tap, the group-notice toggle's shape — the
     * AvatarPropertiesUpdate goes out with the flag flipped
     * and the record follows the send, so the button reads
     * its new state the same frame. The button draws only
     * while the open profile is the wearer's own with a
     * record on show — the hit still lands on a peer's
     * profile (the rect is geometry, not state), and the
     * activity answers it with silence, never with a flip
     * of someone else's flags — the dispatch guards on the
     * same own-and-record rule the renderer draws on.
     */
    object TogglePublish : ProfilePanelHit
    /**
     * MATURE — flips our own mature-publish flag (M6, step
     * 99): PUBLISH's mirror, on the flag's bit 1 instead of
     * bit 0 — the same one-tap send, the same draw-only-
     * while-our-own rule, the same silence on a peer.
     */
    object ToggleMaturePublish : ProfilePanelHit
    /**
     * PICTURE — rewrites our own first-life picture (M6,
     * step 100): a tap on the picture box while our own
     * first-life tab shows opens the texture picker, the
     * stock viewer's own affordance — the picture is the
     * thing to tap to change it. The box draws only while
     * a record stands, and the hit lands only while the
     * open profile is our own AND the first-life tab
     * shows — a tap on the box on the profile tab, or on
     * a peer's profile, is silence, never a picture edit
     * of the wrong field: the profile picture (`imageId`)
     * is a separate later chunk, and a peer's picture is
     * never ours to rewrite.
     */
    object Picture : ProfilePanelHit

    /**
     * PARTNER — opens the partner's profile (M6, step 140):
     * a tap on the PARTNER row while the grid named a partner
     * opens that resident's profile in place — the same
     * openProfile the thread's PROFILE button and the member
     * detail's PROFILE button ride, so the view flips to the
     * profile tab and re-asks the grid for the new peer. The
     * row draws only while a record stands, and the hit lands
     * only while the record names a partner (the zero UUID is
     * no partner — the row reads "-" then, and the tap is
     * silence, never a request for the zero UUID). The picture
     * box keeps its own hit where the row runs under it: the
     * box is the picture, the row's text ends at the box's
     * left edge, and a tap on the box is never a jump. BACK
     * returns to the view that opened the first profile, not
     * to the first profile — the member jump's rule (M6, step
     * 67), one profile open at a time.
     */
    object Partner : ProfilePanelHit

    /**
     * FILTER — opens the keyboard for an about query,
     * or clears the standing one (step 245): the
     * notice detail's FILTER (step 244) on the ABOUT
     * label band, narrowing the open tab's wrapped
     * about lines. It draws only while a record
     * stands, and the hit lands only then too — a
     * loading profile has no about to narrow.
     */
    object Filter : ProfilePanelHit

    /** PREV — one about page back (a no-op on the first page, step 245). */
    /**
     * NOTES — the private-notes tab toggle (step 349):
     * flips the ABOUT block between the resident's
     * about and the wearer's notes about them, asking
     * the grid for the notes on the way in. The button
     * draws only while a peer's record stands
     * ([profileNotesVisible]) — our own profile never
     * offers notes about ourselves.
     */
    object Notes : ProfilePanelHit
    /**
     * EDIT NOTES — rewrites our private notes about
     * this resident (step 349): the own-about arm's
     * shape on the notes — first tap opens the VR
     * keyboard prefilled, DONE leaves the draft
     * standing, second tap sends AvatarNotesUpdate.
     * The button draws only while the NOTES tab shows
     * ([profileEditNotesVisible]), halving the band
     * with REFRESH.
     */
    object EditNotes : ProfilePanelHit
    /**
     * PICKS / CLASSIFIEDS / PROFILE — the list-tab
     * cycle (step 380): one title-row button walks
     * the ABOUT block through the resident's picks,
     * then their classifieds, then back to the about,
     * asking the grid for each list on the way in.
     * The label names where the next tap goes. It
     * draws only while a record stands
     * ([profileListsVisible]) — a peer's lists and
     * our own alike.
     */
    object PicksAds : ProfilePanelHit

    /**
     * A numbered list line (step 381): a tap on the
     * ABOUT block's [line] (0..3, the page's drawn
     * lines) while a list tab shows. On the picks
     * tab it opens that line's pick in full; on the
     * classifieds tab (step 382) that line's
     * classified. The hit lands only while a list
     * tab shows and no detail stands over it.
     */
    data class ListRow(val line: Int) : ProfilePanelHit

    /**
     * BACK (step 381, label shortened step 383 when
     * the band quartered): closes the open pick's
     * detail back to the picks list, the left
     * quarter of the band while a detail stands.
     */
    object PickBack : ProfilePanelHit

    /**
     * TELEPORT (step 383): to the open pick's region
     * + position; refusals name themselves on the
     * profile status line. The pick band's second
     * quarter while a detail stands.
     */
    object PickTeleport : ProfilePanelHit

    /**
     * SNAPSHOT (step 383): the open pick's snapshot
     * picture over the profile; refusals name
     * themselves on the profile status line. The
     * pick band's third quarter while a detail
     * stands.
     */
    object PickSnapshot : ProfilePanelHit

    /**
     * BACK (step 382, label shortened step 384 when
     * the band quartered): closes the open
     * classified's detail back to the classifieds
     * list, the left quarter of the band while a
     * detail stands.
     */
    object ClassifiedBack : ProfilePanelHit

    /**
     * TELEPORT (step 384): to the open classified's
     * region + position; refusals name themselves
     * on the profile status line. The classified
     * band's second quarter while a detail stands.
     */
    object ClassifiedTeleport : ProfilePanelHit

    /**
     * SNAPSHOT (step 384): the open classified's
     * snapshot picture over the profile; refusals
     * name themselves on the profile status line.
     * The classified band's third quarter while a
     * detail stands.
     */
    object ClassifiedSnapshot : ProfilePanelHit
    object Prev : ProfilePanelHit

    /** NEXT — one about page forward (a no-op on the last page, step 245). */
    object Next : ProfilePanelHit
}

/**
 * Whether the profile view shows RETRY in the edit band
 * (M6 step 93 — docs/M6-PROFILE-RETRY.md): exactly while
 * the profile has no record on show ([entry] null) and its
 * last request failed ([failed]) — the COULD NOT LOAD
 * state, timed out (M6 step 91) or refused at the send
 * ("NOT CONNECTED"). A cached record never shows it: a
 * failed refresh keeps the record on show, and its retry
 * still rides reopening. Loading never shows it either —
 * the request in flight is the retry already going out.
 */
fun profileRetryVisible(entry: ProfileEntry?, failed: Boolean): Boolean =
    entry == null && failed

/**
 * Whether the profile view's PARTNER row jumps to the
 * partner's profile (M6 step 140 —
 * docs/M6-PROFILE-PARTNER-JUMP.md): exactly while a record
 * stands ([entry] non-null) and the grid named a partner
 * ([entry.partnerId] not the zero UUID). The name resolving
 * is not part of the rule: the id is what the jump opens,
 * and an unresolved name reads "Resident" until the
 * display-name cache answers — the row still jumps. A zero
 * partner id is no partner, so the row reads "-" and the
 * tap is silence. The rule is tab-blind: the PARTNER row
 * draws on the profile tab and the first-life tab alike, so
 * the jump fires from either.
 */
fun profilePartnerJumpable(entry: ProfileEntry?): Boolean =
    entry != null && entry.partnerId != UUID(0, 0)

/**
 * Whether the profile view shows REFRESH in the edit band
 * (M6 step 94 — docs/M6-PROFILE-MANUAL-REFRESH.md): exactly
 * while the profile has a record on show ([entry] non-null)
 * and is not the wearer's own ([isOwn] false) — a peer's
 * about text or partner changed after the first open re-asks
 * from the button, without closing the view. Our own profile
 * never shows it: the band holds the edit halves there, and
 * our own changes ride our own edits, which re-ask already
 * (M6 steps 86/87), and reopening (M6 step 85). A profile
 * with no record never shows it either — that state is
 * RETRY's (M6 step 93). Loading never hides it: the request
 * in flight is the refresh already going out, and the button
 * dims while it runs — so REFRESH and RETRY never show
 * together: RETRY needs no record, REFRESH needs one.
 */
fun profileRefreshVisible(entry: ProfileEntry?, isOwn: Boolean): Boolean =
    entry != null && !isOwn

/**
 * Whether the profile view shows REFRESH for our own
 * profile (M6 step 122 — docs/M6-OWN-PROFILE-REFRESH.md):
 * exactly while the profile has a record on show ([entry]
 * non-null) and is the wearer's own ([isOwn]) — our own
 * profile can change from another viewer while we watch it
 * in VR, and reopening was the only re-ask until now. The
 * button rides the edit band with the edits instead of
 * replacing them: the band goes thirds on the profile tab
 * (EDIT ABOUT / EDIT URL / REFRESH) and halves on the
 * first-life tab (EDIT 1ST LIFE / REFRESH). A profile with
 * no record never shows it — that state is RETRY's (M6 step
 * 93), and the halves draw while one is loading. Loading
 * never hides it: the request in flight is the refresh
 * already going out, and the button dims while it runs.
 * The peer rule ([profileRefreshVisible]) is untouched:
 * the two are disjoint on [isOwn], so one profile shows
 * one REFRESH, never two.
 */
fun profileOwnRefreshVisible(entry: ProfileEntry?, isOwn: Boolean): Boolean =
    entry != null && isOwn

/**
 * Whether the profile view shows the 1ST LIFE toggle (M6
 * step 97 — docs/M6-PROFILE-FIRST-LIFE.md): exactly while
 * a record stands ([entry] non-null) — the tab has nothing
 * to show without one: no first-life picture id, no
 * first-life about text. Loading and failed never show it
 * either — the request in flight is the record the tab
 * would read, and a failed first request owns the rows'
 * area until one lands.
 */
fun profileFirstLifeVisible(entry: ProfileEntry?): Boolean =
    entry != null

/**
 * Whether the profile view shows EDIT 1ST LIFE in the edit
 * band (M6 step 98 — docs/M6-OWN-PROFILE-FIRST-LIFE.md):
 * exactly while the profile has a record on show ([entry]
 * non-null) and is the wearer's own ([isOwn]) and the
 * first-life tab shows ([showFirstLife]) — the first-life
 * about is the tab's text, and only our own record is
 * ours to rewrite. The halves hide on the first-life tab
 * (M6 step 97), so the band is free there; RETRY needs no
 * record and REFRESH needs a peer, so the four never draw
 * together.
 */
fun profileEditFirstLifeVisible(entry: ProfileEntry?, isOwn: Boolean, showFirstLife: Boolean): Boolean =
    entry != null && isOwn && showFirstLife

/**
 * Whether the profile view's picture box opens the
 * first-life picture picker (M6 step 100 —
 * docs/M6-OWN-PROFILE-FIRST-LIFE-PICTURE.md): exactly
 * while the profile has a record on show ([entry]
 * non-null) and is the wearer's own ([isOwn]) and the
 * first-life tab shows ([showFirstLife]) — the box
 * carries the first-life picture there, and only our own
 * record is ours to re-picture. The profile tab's box
 * opens the profile picture picker instead (M6 step 101 —
 * docs/M6-OWN-PROFILE-PICTURE.md), never this one — and a
 * peer's box never opens either. RETRY needs no
 * record and REFRESH needs a peer, so the box never
 * shares its tap with them; the edit band's buttons are
 * below it, so it never shares its tap with those
 * either.
 */
fun profileEditFirstLifePictureVisible(entry: ProfileEntry?, isOwn: Boolean, showFirstLife: Boolean): Boolean =
    entry != null && isOwn && showFirstLife

/**
 * Whether the profile view's picture box opens the
 * profile picture picker (M6 step 101 —
 * docs/M6-OWN-PROFILE-PICTURE.md): exactly while the
 * profile has a record on show ([entry] non-null) and is
 * the wearer's own ([isOwn]) and the profile tab shows
 * (not [showFirstLife]) — the box carries the profile
 * picture there, and only our own record is ours to
 * re-picture. The first-life tab's box opens the
 * first-life picture picker instead (M6 step 100), never
 * this one — and a peer's box never opens either. The two
 * visibility rules are disjoint by tab, so one tap on the
 * box can never open both pickers.
 */
fun profileEditProfilePictureVisible(entry: ProfileEntry?, isOwn: Boolean, showFirstLife: Boolean): Boolean =
    entry != null && isOwn && !showFirstLife

/**
 * The profile view's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (title at y 20, the
 * 1ST LIFE toggle top-left in the title row at x 48..240, y
 * 16..48 — the first-life tab, M6 step 97 — the fields at y
 * 52..292 — NAME 52, BORN 84, PARTNER 116, the ABOUT label 148, the
 * wrapped ABOUT lines 176..260, URL 292
 * — OFFER TELEPORT left, MUTE middle and PAY right at y
 * 320..372, the composer row in thirds (M6, steps 47, 53
 * and 49) — BACK at y 392..436, the form's button rect,
 * PUBLISH at x 48..368 and MATURE at x 656..976 on the same
 * row, flanking BACK by the composer's 24 px gap (M6, step
 * 99 — drawn only while the open profile is our own with a
 * record on show), EDIT ABOUT the left half and EDIT URL
 * the right half at y 440..472 in the free band between BACK
 * and the status line
 * (M6, step 86 for ABOUT, step 87 for URL — drawn only while
 * the open profile is our own), EDIT 1ST LIFE the left half
 * and REFRESH the right half of that same band at y 440..472
 * while the open profile is our own AND the first-life tab
 * shows (M6, step 98 for the edit, step 122 for the refresh
 * joining it — docs/M6-OWN-PROFILE-REFRESH.md), the band
 * thirding on our own profile tab once a record stands
 * (M6, step 122): EDIT ABOUT the left third, EDIT URL the
 * middle, REFRESH the right — so the halves draw only
 * while our own profile tab has no record yet, RETRY full
 * width in that same band at y 440..472 while the profile
 * has no record and has failed (M6, step 93 — the
 * inspector's REFRESH geometry), REFRESH full width in that
 * same band while a peer's profile has a record on show (M6,
 * step 94 — the same rect, the band's occupants never
 * sharing it: RETRY needs no record, REFRESH needs one and
 * a peer, the thirds need our own with a record on the
 * profile tab, the first-life halves need our own with a
 * record on the first-life tab, the halves need our own on
 * the profile tab with no record yet), the status
 * line at y 478), so the layout survives any panel size. The
 * rows sit in the log's area, at the log's 28 px pitch, so the
 * profile reads as a detail view, not a new shape.
 */
object ProfilePanelLayout {
    /** NAME — the peer's resolved name. */
    val nameRow = PanelRect(0.0469f, 0.1016f, 0.9062f, 0.0547f)
    /** BORN — the grid's born-on string, or "-" when blank. */
    val bornRow = PanelRect(0.0469f, 0.1641f, 0.9062f, 0.0547f)
    /** PARTNER — the partner's resolved name, or "-" when none. */
    val partnerRow = PanelRect(0.0469f, 0.2266f, 0.9062f, 0.0547f)
    /** ABOUT — the label row; the wrapped lines live below it. */
    val aboutLabelRow = PanelRect(0.0469f, 0.2891f, 0.9062f, 0.0547f)
    /** The wrapped ABOUT lines — four lines at 28 px pitch. */
    val aboutArea = PanelRect(0.0469f, 0.3438f, 0.9062f, 0.2188f)
    /** URL — the profile URL, or "-" when blank. */
    val urlRow = PanelRect(0.0469f, 0.5703f, 0.9062f, 0.0547f)
    /**
     * The profile picture box (M6 step 96 —
     * docs/M6-PROFILE-PICTURE.md): the top-right square,
     * 152×152 px at the default panel size (x 824..976, y
     * 20..172), its right edge the rows' right edge (within
     * a pixel — the rows' 0.9062 width truncates a pixel
     * short at 1024 wide), its bottom 4 px clear of the ABOUT area (which starts at y
     * 176) — so the NAME / BORN / PARTNER rows and the ABOUT
     * label narrow to its left edge while it shows
     * ([profileFieldMaxChars]), and the ABOUT lines and the
     * URL keep their full width below it. The fractions are
     * exact (824/1024, 20/512, 152/1024, 152/512), so the
     * pixel rect is the same at any panel size the layout
     * scales to. It draws whenever a record stands — the
     * picture, "LOADING", or "NO PICTURE" — and never while
     * the profile itself is loading or failed.
     */
    val pictureBox = PanelRect(0.8046875f, 0.0390625f, 0.1484375f, 0.296875f)
    /**
     * 1ST LIFE — the first-life tab toggle (M6 step 97 —
     * docs/M6-PROFILE-FIRST-LIFE.md): the top-left button
     * in the title row, 192×32 px at the default panel size
     * (x 48..240, y 16..48) — left of the centred "PROFILE"
     * title (7 chars at title type, 168 px wide, x 428..596)
     * and far left of the picture box (x 824..976), so it
     * covers nothing the view already draws. Lit while the
     * first-life tab shows, plain teal on the profile tab.
     * It draws only while a record stands
     * ([profileFirstLifeVisible]).
     */
    val firstLifeButton = PanelRect(0.0469f, 0.0313f, 0.1875f, 0.0625f)
    /**
     * NOTES — the private-notes tab toggle (step 349):
     * the title row's right button, 212x32 px at the
     * default panel size (x 600..812, y 16..48) — right
     * of the centred "PROFILE" title (x 428..596) and
     * 12 px clear of the picture box (x 824), so it
     * covers nothing the view already draws. Lit while
     * the NOTES tab shows, plain teal otherwise. It
     * draws only while a peer's record stands
     * ([profileNotesVisible]).
     */
    val notesButton = PanelRect(0.5859f, 0.0313f, 0.2070f, 0.0625f)
    /**
     * PICKS / CLASSIFIEDS / PROFILE — the list-tab
     * cycle button (step 380): the title row's free
     * span, 164x32 px at the default panel size
     * (x 252..416, y 16..48) — 12 px right of 1ST
     * LIFE (x 48..240) and 12 px left of the centred
     * "PROFILE" title (x 428..596), so it covers
     * nothing the view already draws and no standing
     * rect moves. Lit while a list tab shows, plain
     * teal on the about. It draws only while a record
     * stands ([profileListsVisible]).
     */
    val picksButton = PanelRect(0.2461f, 0.0313f, 0.1602f, 0.0625f)
    /**
     * FILTER / PREV / NEXT — the about paging band
     * (step 245 — docs/M6-PROFILE-ABOUT-FILTER.md):
     * the title row's ends are taken (1ST LIFE
     * top-left, the picture box top-right) and every
     * lower band is spoken for (composer quarters,
     * PUBLISH / BACK / MATURE, the edit band, the
     * status line), so the three ride the ABOUT
     * label band itself — y 144..176 at the default
     * panel size, exactly between the PARTNER row's
     * end (y 144) and the about lines' start (y
     * 176), 32 px tall like the other small buttons.
     * FILTER x 404..524, PREV x 548..668, NEXT x
     * 692..812 — the composer's 24 px gap between
     * them, NEXT 12 px clear of the picture box (x
     * 824), and the label with its counts keeps x
     * 48..380 left of FILTER. They draw only while a
     * record stands; FILTER lit while a query
     * stands, PREV / NEXT dimmed past either end.
     */
    val aboutFilterButton = PanelRect(0.3945f, 0.2813f, 0.1172f, 0.0625f)
    /** PREV — one about page back (step 245), the label band's middle button. */
    val aboutPrevButton = PanelRect(0.5352f, 0.2813f, 0.1172f, 0.0625f)
    /** NEXT — one about page forward (step 245), the label band's right button. */
    val aboutNextButton = PanelRect(0.6758f, 0.2813f, 0.1172f, 0.0625f)
    /**
     * OFFER TELEPORT — the left quarter of the composer row
     * (M6, step 47): the peer's id is known even while the
     * profile is loading, so the button is live whenever the
     * view is up. The second quarter is MUTE (M6, step 53),
     * the third PAY (M6, step 49) and the fourth ADD FRIEND
     * (M6, step 80) — the row went to quarters when ADD
     * FRIEND landed, so no button covers anything the view
     * already draws. The labels step down one size
     * (lineScale, not valueScale) so the longest — "OFFER
     * TELEPORT", 14 chars — still fits its quarter.
     */
    val offerButton = PanelRect(0.0469f, 0.625f, 0.2090f, 0.1016f)
    /**
     * MUTE — the second quarter of the composer row (M6,
     * step 53): mutes the peer on the grid and suppresses
     * their arrivals in VR from the same tap. The button
     * reads "MUTED", dimmed, while the peer is muted —
     * the state, not the hit test, makes it inert (the
     * hit still lands, so the activity can answer "ALREADY
     * MUTED" instead of silence).
     */
    val muteButton = PanelRect(0.2793f, 0.625f, 0.2090f, 0.1016f)
    /**
     * PAY — the third quarter of the composer row (M6, step
     * 49): the same live-whenever-the-view-is-up rule as
     * OFFER TELEPORT (the peer's id is known while the
     * profile loads). Lit while the pay arm is latched, and
     * its label reads "PAY L$ <draft>" while armed, so the
     * wearer sees the amount before the second tap sends it.
     */
    val payButton = PanelRect(0.5117f, 0.625f, 0.2090f, 0.1016f)
    /**
     * ADD FRIEND — the fourth quarter of the composer row
     * (M6, step 80): the same live-whenever-the-view-is-up
     * rule as OFFER TELEPORT. Lit while the friend-request
     * arm is latched, and its label reads "FRIEND", dimmed,
     * while the peer is already a friend — the state, not
     * the hit test, makes it inert (the hit still lands, so
     * the activity can answer "ALREADY FRIENDS" instead of
     * silence).
     */
    val friendButton = PanelRect(0.7441f, 0.625f, 0.2090f, 0.1016f)

    /**
     * PUBLISH — the allow-publish toggle (M6, step 99 —
     * docs/M6-OWN-PROFILE-PUBLISH-FLAGS.md): the left flank
     * of the BACK row, 320×44 px at the default panel size
     * (x 48..368, y 392..436) — BACK spans x 392..632 on the
     * same row, so the toggle clears it by the composer's
     * 24 px gap, and the composer row ends at y 372 while
     * the edit band starts at y 440, so it covers nothing
     * the view already draws. It draws only while the open
     * profile is the wearer's own with a record on show
     * ([profilePublishTogglesVisible]) — the flags are the
     * profile's, not the tab's, so it shows on both tabs.
     * "PUBLISH: OFF" is 12 chars, so it fits at value type
     * like the other buttons' labels.
     */
    val publishButton = PanelRect(0.0469f, 0.7656f, 0.3125f, 0.0859f)

    /**
     * MATURE — the mature-publish toggle (M6, step 99 —
     * docs/M6-OWN-PROFILE-PUBLISH-FLAGS.md): the right flank
     * of the BACK row, 320×44 px at the default panel size
     * (x 656..976, y 392..436) — BACK ends at x 632 on the
     * same row, so the toggle clears it by the composer's
     * 24 px gap, the same rule as PUBLISH on the left. It
     * draws on the same own-and-record rule, on both tabs,
     * and "MATURE: OFF" is 11 chars, so it fits at value
     * type like PUBLISH's label.
     */
    val matureButton = PanelRect(0.6406f, 0.7656f, 0.3125f, 0.0859f)

    /**
     * EDIT ABOUT — the left half of the free band between
     * BACK and the status line (M6, step 86): the band is 42 px
     * at the default panel size, so one 32 px row fits with
     * room on both sides. It draws only while the open profile
     * is the wearer's own — a peer's profile leaves the band
     * empty, as before — and the hit still lands there
     * (the rect is geometry, not state), so the activity
     * answers a peer's tap with silence, never with an edit.
     * The right half is EDIT URL (M6, step 87): the two
     * halves share the composer's 24 px gap, so neither
     * button covers anything the view already draws.
     */
    val editAboutButton = PanelRect(0.0469f, 0.8594f, 0.4414f, 0.0625f)

    /**
     * EDIT URL — the right half of the free band between BACK
     * and the status line (M6, step 87): the same 32 px row as
     * EDIT ABOUT, the same draw-only-while-our-own rule, the
     * same geometry-not-state hit. "EDIT URL" is 8 chars, so
     * it fits its half at value type like "EDIT ABOUT" fits
     * the left half.
     */
    val editUrlButton = PanelRect(0.5117f, 0.8594f, 0.4414f, 0.0625f)

    /**
     * EDIT ABOUT, thirded (M6, step 122 —
     * docs/M6-OWN-PROFILE-REFRESH.md): the left third of the
     * free band between BACK and the status line, 292 px at
     * the default panel size (x 48..340) — the band goes
     * thirds on our own profile tab once a record stands, so
     * REFRESH joins the edits instead of replacing them.
     * "EDIT ABOUT" is 10 chars, 180 px at value type, so it
     * fits its third with room; the thirds share the
     * composer's 24 px gap, so no button covers anything the
     * view already draws.
     */
    val editAboutThirdButton = PanelRect(0.0469f, 0.8594f, 0.2861f, 0.0625f)

    /**
     * EDIT URL, thirded (M6, step 122): the middle third of
     * the free band, 292 px at the default panel size (x
     * 364..656) — the same draw rule as the thirds' left
     * button, the same 24 px gap on both sides. "EDIT URL"
     * is 8 chars, 144 px at value type, so it fits.
     */
    val editUrlThirdButton = PanelRect(0.3564f, 0.8594f, 0.2861f, 0.0625f)

    /**
     * REFRESH, thirded (M6, step 122): the right third of
     * the free band, 293 px at the default panel size (x
     * 681..974) — our own profile's manual refresh, the
     * peer's full-width REFRESH (M6, step 94) on our own
     * side. It draws exactly while our own profile has a
     * record on show ([profileOwnRefreshVisible]), dimmed
     * while a request is in flight; "REFRESH" is 7 chars,
     * 126 px at value type, so it fits.
     */
    val ownRefreshThirdButton = PanelRect(0.6660f, 0.8594f, 0.2871f, 0.0625f)

    /**
     * RETRY — the profile retry (M6, step 93): full width in
     * the free band between BACK and the status line, the
     * inspector's REFRESH geometry (the profile view's
     * edit-band geometry — EDIT ABOUT sat full width in this
     * same band before step 87 halved it) — BACK ends at y
     * 0.8516, the status line sits at y 0.935, so this row
     * at y 0.8594, h 0.0625, touches neither. It draws only
     * while the profile has no record and has failed
     * ([profileRetryVisible]) — the COULD NOT LOAD state —
     * so a tap re-asks the grid for this profile; dimmed
     * while a request is in flight. REFRESH (M6, step 94)
     * rides this same rect — one band rect for the two
     * buttons that never draw together.
     */
    val retryButton = PanelRect(0.0469f, 0.8594f, 0.9062f, 0.0625f)

    /**
     * The pick detail band's quarters (step 383):
     * BACK / TELEPORT / SNAPSHOT / REFRESH quarter
     * the free band the halves held (step 381) —
     * the classified detail band's quarter fractions
     * (x .0469/.2813/.5157/.7501, w .2031) on this
     * band's own y/h, gaps inert. Labels fit their
     * quarter at value type (208 px at the default
     * panel, 18 px a char: TELEPORT/SNAPSHOT 8,
     * REFRESH 7, BACK 4); BACK's destination is the
     * picks list it always returned to.
     */
    val pickBackButton = PanelRect(0.0469f, 0.8594f, 0.2031f, 0.0625f)
    val pickTeleportButton = PanelRect(0.2813f, 0.8594f, 0.2031f, 0.0625f)
    val pickSnapshotButton = PanelRect(0.5157f, 0.8594f, 0.2031f, 0.0625f)
    val pickRefreshButton = PanelRect(0.7501f, 0.8594f, 0.2031f, 0.0625f)

    /**
     * The profile classified detail band's quarters
     * (step 384): BACK / TELEPORT / SNAPSHOT /
     * REFRESH on the pick band's own quarter rects
     * (step 383) — one geometry for both profile
     * details, gaps inert; BACK's destination is
     * the classifieds list it always returned to.
     */
    val classifiedBackButton = pickBackButton
    val classifiedTeleportButton = pickTeleportButton
    val classifiedSnapshotButton = pickSnapshotButton
    val classifiedRefreshButton = pickRefreshButton

    /**
     * The profile hit at a click's UV, or null when the click
     * lands on no hit (title, fields, gaps, status line).
     * BACK wins over OFFER TELEPORT, MUTE, PAY and ADD FRIEND — the rects do not
     * overlap, so the order is only a guard. [retryVisible]
     * is the [profileRetryVisible] rule for the open profile:
     * while RETRY shows, its full-width rect covers the two
     * edit halves, so it is checked before them — a tap in
     * the band retries instead of reaching an edit button
     * that is not drawn; while it hides, the halves hit as
     * before. [refreshVisible] is the [profileRefreshVisible]
     * rule for the open profile: while REFRESH shows, its
     * full-width rect — the same band rect RETRY rides —
     * covers the two edit halves, so it is checked before
     * them — a tap in the band refreshes instead of reaching
     * an edit button that is not drawn; while it hides, the
     * halves hit as before. [firstLifeVisible] is the
     * [profileFirstLifeVisible] rule: while the 1ST LIFE
     * toggle shows, a tap in the title row's left button
     * flips the tab; while it hides, the rect is no hit.
     * [editFirstLifeVisible] is the [profileEditFirstLifeVisible]
     * rule for the open profile: while EDIT 1ST LIFE shows, its
     * left-half rect — the same band rect RETRY and REFRESH
     * ride, halved — is the first-life edit, and its right
     * half is our own REFRESH (M6, step 122): a tap in the
     * band edits the first-life text on the left or refreshes
     * on the right, instead of reaching an edit button that
     * is not drawn; while it hides, the halves hit as before.
     * [ownRefreshVisible] is the [profileOwnRefreshVisible]
     * rule for the open profile, and [showFirstLife] the
     * open tab: while our own REFRESH shows on the profile
     * tab, the band is thirds — EDIT ABOUT the left third,
     * EDIT URL the middle, REFRESH the right — so the thirds
     * are checked before the halves, which they overlap, and
     * the halves are guarded while the thirds show, so a tap
     * in a gap between two thirds hits nothing instead of
     * falling through to the half underneath it; on the
     * first-life tab the halves above already carry it,
     * so the thirds never run there. While it hides, the
     * halves hit as before — a loading own profile, with no
     * record yet, still offers its edits in halves.
     * [publishTogglesVisible] is the [profilePublishTogglesVisible]
     * rule for the open profile: while PUBLISH and MATURE show,
     * a tap on their rects — flanking BACK on the BACK row,
     * clear of every other rect — flips the flag; while they
     * hide, the rects are no hit, and BACK still hits between
     * them — the toggles never cover BACK.
     * [editFirstLifePictureVisible] is the
     * [profileEditFirstLifePictureVisible] rule for the open
     * profile: while the picture box opens the picker, a tap
     * on it opens the texture picker; while it hides, the box
     * is no hit — the box never overlaps another rect, so the
     * check's position is only a guard.
     * [editProfilePictureVisible] is the
     * [profileEditProfilePictureVisible] rule for the open
     * profile: the same box, the same hit, on the profile
     * tab instead of the first-life one — the two rules are
     * disjoint by tab, so the box opens one picker or the
     * other, never both, and the hit reads the same either
     * way.
     * The defaults (false) are the loaded states the older
     * checks pin. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float, retryVisible: Boolean = false, refreshVisible: Boolean = false, firstLifeVisible: Boolean = false, editFirstLifeVisible: Boolean = false, publishTogglesVisible: Boolean = false, editFirstLifePictureVisible: Boolean = false, editProfilePictureVisible: Boolean = false, ownRefreshVisible: Boolean = false, showFirstLife: Boolean = false, partnerJumpable: Boolean = false, aboutFilterVisible: Boolean = false, notesVisible: Boolean = false, editNotesVisible: Boolean = false, picksVisible: Boolean = false, listTabShowing: Boolean = false, pickDetailShowing: Boolean = false, classifiedDetailShowing: Boolean = false): ProfilePanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (ImPanelLayout.backButton.contains(u, v)) return ProfilePanelHit.Back
        if (firstLifeVisible && firstLifeButton.contains(u, v)) return ProfilePanelHit.FirstLife
        // NOTES (step 349): the title row's right button,
        // live exactly while a peer's record stands — the
        // rect touches no other hit (the title ends left
        // of it, the picture box starts 12 px right), so
        // the order is only a guard.
        if (notesVisible && notesButton.contains(u, v)) return ProfilePanelHit.Notes
        // PICKS cycle (step 380): the title row's free
        // span, live exactly while a record stands —
        // the rect touches no other hit (1ST LIFE ends
        // 12 px left, the title starts 12 px right),
        // so the order is only a guard.
        if (picksVisible && picksButton.contains(u, v)) return ProfilePanelHit.PicksAds
        // FILTER / PREV / NEXT (step 245): the label
        // band's buttons, live exactly while a record
        // stands — the rects touch no other hit (the
        // PARTNER row ends where they begin, the
        // picture box starts 12 px right of NEXT), so
        // the order is only a guard.
        if (aboutFilterVisible && aboutFilterButton.contains(u, v)) return ProfilePanelHit.Filter
        if (aboutFilterVisible && aboutPrevButton.contains(u, v)) return ProfilePanelHit.Prev
        if (aboutFilterVisible && aboutNextButton.contains(u, v)) return ProfilePanelHit.Next
        if (offerButton.contains(u, v)) return ProfilePanelHit.OfferTeleport
        if (muteButton.contains(u, v)) return ProfilePanelHit.Mute
        if (payButton.contains(u, v)) return ProfilePanelHit.Pay
        if (friendButton.contains(u, v)) return ProfilePanelHit.AddFriend
        if (publishTogglesVisible && publishButton.contains(u, v)) return ProfilePanelHit.TogglePublish
        if (publishTogglesVisible && matureButton.contains(u, v)) return ProfilePanelHit.ToggleMaturePublish
        if ((editFirstLifePictureVisible || editProfilePictureVisible) && pictureBox.contains(u, v)) return ProfilePanelHit.Picture
        // PARTNER (M6 step 140): the row jumps exactly while
        // a partner stands — and never from the picture box,
        // which keeps its own hit where the row runs under
        // it: the box is the picture, the row's text ends at
        // the box's left edge, and a tap on the box is never
        // a jump. The check rides after the box's, so the box
        // wins its own area on our own profile too.
        if (partnerJumpable && partnerRow.contains(u, v) && !pictureBox.contains(u, v)) return ProfilePanelHit.Partner
        if (retryVisible && retryButton.contains(u, v)) return ProfilePanelHit.Retry
        // REFRESH on a list tab (step 380): while a
        // list shows, the band holds REFRESH full
        // width — the edits rewrite the about / URL /
        // notes, never a list — checked before the
        // halves and thirds it overlaps, so a tap in
        // the band refreshes instead of reaching an
        // edit button that is not drawn.
        // Pick detail band (steps 381, 383): while a
        // pick stands open the band quarters — BACK /
        // TELEPORT / SNAPSHOT / REFRESH — checked
        // before the full-width list REFRESH they
        // overlap, so a tap in the band never reaches
        // a button that is not drawn.
        if (pickDetailShowing && pickBackButton.contains(u, v)) return ProfilePanelHit.PickBack
        if (pickDetailShowing && pickTeleportButton.contains(u, v)) return ProfilePanelHit.PickTeleport
        if (pickDetailShowing && pickSnapshotButton.contains(u, v)) return ProfilePanelHit.PickSnapshot
        if (pickDetailShowing && pickRefreshButton.contains(u, v)) return ProfilePanelHit.Refresh
        // The quarters' gaps are inert (step 383): a
        // tap between them never reaches the
        // full-width list REFRESH underneath.
        if (pickDetailShowing && retryButton.contains(u, v)) return null
        // Classified detail band (steps 382, 384):
        // the pick band's mirror — BACK / TELEPORT /
        // SNAPSHOT / REFRESH quarters, checked before
        // the full-width list REFRESH they overlap.
        if (classifiedDetailShowing && classifiedBackButton.contains(u, v)) return ProfilePanelHit.ClassifiedBack
        if (classifiedDetailShowing && classifiedTeleportButton.contains(u, v)) return ProfilePanelHit.ClassifiedTeleport
        if (classifiedDetailShowing && classifiedSnapshotButton.contains(u, v)) return ProfilePanelHit.ClassifiedSnapshot
        if (classifiedDetailShowing && classifiedRefreshButton.contains(u, v)) return ProfilePanelHit.Refresh
        // The quarters' gaps are inert (step 384): a
        // tap between them never reaches the
        // full-width list REFRESH underneath.
        if (classifiedDetailShowing && retryButton.contains(u, v)) return null
        if (listTabShowing && retryButton.contains(u, v)) return ProfilePanelHit.Refresh
        // A numbered list line (step 381): the ABOUT
        // block's four drawn lines, live exactly while
        // a list tab shows and no pick detail stands
        // over it — the block is the list then, and a
        // tap on a line is that entry. The area
        // touches no button rect, so the order is only
        // a guard.
        if (listTabShowing && !pickDetailShowing && !classifiedDetailShowing && aboutArea.contains(u, v)) {
            val line = ((v - aboutArea.y) / (aboutArea.h / PROFILE_ABOUT_MAX_LINES)).toInt()
            return ProfilePanelHit.ListRow(line.coerceIn(0, PROFILE_ABOUT_MAX_LINES - 1))
        }
        // EDIT NOTES + REFRESH (step 349): while the NOTES
        // tab shows, the band halves — EDIT NOTES the left
        // half, REFRESH the right — checked before the
        // full-width REFRESH they overlap, so a tap in the
        // band edits or refreshes instead of reaching the
        // full-width button that is not drawn.
        if (editNotesVisible && editAboutButton.contains(u, v)) return ProfilePanelHit.EditNotes
        if (editNotesVisible && editUrlButton.contains(u, v)) return ProfilePanelHit.Refresh
        if (refreshVisible && retryButton.contains(u, v)) return ProfilePanelHit.Refresh
        if (editFirstLifeVisible && editAboutButton.contains(u, v)) return ProfilePanelHit.EditFirstLifeAbout
        if (editFirstLifeVisible && editUrlButton.contains(u, v)) return ProfilePanelHit.Refresh
        if (ownRefreshVisible && !showFirstLife && editAboutThirdButton.contains(u, v)) return ProfilePanelHit.EditAbout
        if (ownRefreshVisible && !showFirstLife && editUrlThirdButton.contains(u, v)) return ProfilePanelHit.EditUrl
        if (ownRefreshVisible && !showFirstLife && ownRefreshThirdButton.contains(u, v)) return ProfilePanelHit.Refresh
        // The halves (M6 step 122): they run only while the
        // thirds do not — a loading own profile, or the
        // first-life tab, where the halves above already
        // carried the band. Without the guard the thirds'
        // gaps would fall through to the halves they overlap
        // and a tap between two thirds would edit instead of
        // hitting nothing.
        if (!ownRefreshVisible || showFirstLife) {
            if (editAboutButton.contains(u, v)) return ProfilePanelHit.EditAbout
            if (editUrlButton.contains(u, v)) return ProfilePanelHit.EditUrl
        }
        return null
    }
}

/**
 * Renders the profile view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard, the capture
 * view and the chat view, so the upload swizzles R↔B for a BGRA
 * runtime exactly like the copy does. [width] / [height] must
 * be positive (a programming error throws); any size works —
 * the layout is fractional, the font scales with the height.
 *
 * A cached entry wins over loading and failed (M6 step 85 —
 * the refresh): the record stays on show while a refresh is
 * in flight or after one that went nowhere. Loading reads
 * "LOADING..." in the rows' area when no record exists yet; a
 * failed request — or no entry with no request in flight —
 * reads "COULD NOT LOAD", so an empty profile never reads as
 * a broken panel. A loaded profile draws NAME / BORN / PARTNER /
 * ABOUT / URL — one line each, a field longer than the rows'
 * area clipping to its prefix, the ABOUT wrapped whole
 * and paged four lines at a time (step 245). A long NAME /
 * PARTNER line fits whole at a stepped-down scale (step
 * 310), as does a long URL line (step 309), clipping only
 * at the scale-1 floor, as does a long status (step 273).
 */
fun renderProfilePanelPixels(
    state: ProfilePanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    // The composer row holds four actions now (M6 step 80),
    // so its labels step down one size from the other
    // buttons' value type: "OFFER TELEPORT" is 14 chars and
    // a quarter rect is 214 px at the default panel size,
    // so it fits at line type (168 px) and not at value type
    // (252 px). BACK keeps value type.
    val composerScale = pxScale(2, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "PROFILE", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // 1ST LIFE (M6 step 97): the first-life tab toggle,
    // top-left in the title row — drawn only while a record
    // stands, so a loading or failed profile never offers a
    // tab with nothing to show. Lit while the first-life tab
    // shows, plain teal on the profile tab; "1ST LIFE" is 8
    // chars and the rect is 192 px at the default panel size,
    // so it fits at value type.
    if (profileFirstLifeVisible(state.entry)) {
        val (tx, ty, tw, th) = intArrayOf(
            (ProfilePanelLayout.firstLifeButton.x * width).toInt(),
            (ProfilePanelLayout.firstLifeButton.y * height).toInt(),
            (ProfilePanelLayout.firstLifeButton.w * width).toInt(),
            (ProfilePanelLayout.firstLifeButton.h * height).toInt(),
        )
        val firstLifeHovered = state.hover?.let { ProfilePanelLayout.firstLifeButton.contains(it.u, it.v) } ?: false
        val firstLifeFill = if (state.showFirstLife) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, tx, ty, tw, th, if (firstLifeHovered) BUTTON_FILL_HOVER else firstLifeFill)
        if (firstLifeHovered) {
            drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
        }
        val firstLifeY = ty + (th - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "1ST LIFE", valueScale, tx + tw / 2, firstLifeY, BUTTON_TEXT)
    }

    // NOTES (step 349): the private-notes tab toggle,
    // title row right — drawn only while a peer's record
    // stands, so our own profile and a loading profile
    // never offer it. Lit while the NOTES tab shows,
    // plain teal otherwise; "NOTES" is 5 chars and the
    // rect is 212 px at the default panel size, so it
    // fits at value type.
    if (profileNotesVisible(state.entry, state.isOwn)) {
        val (tx, ty, tw, th) = intArrayOf(
            (ProfilePanelLayout.notesButton.x * width).toInt(),
            (ProfilePanelLayout.notesButton.y * height).toInt(),
            (ProfilePanelLayout.notesButton.w * width).toInt(),
            (ProfilePanelLayout.notesButton.h * height).toInt(),
        )
        val notesHovered = state.hover?.let { ProfilePanelLayout.notesButton.contains(it.u, it.v) } ?: false
        val notesFill = if (state.showNotes) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, tx, ty, tw, th, if (notesHovered) BUTTON_FILL_HOVER else notesFill)
        if (notesHovered) {
            drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
        }
        val notesY = ty + (th - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "NOTES", valueScale, tx + tw / 2, notesY, BUTTON_TEXT)
    }

    // PICKS cycle (step 380): the list-tab button,
    // title row centre-left — drawn only while a
    // record stands, so a loading or failed profile
    // never offers lists with no resident to ask
    // about. Lit while a list tab shows, plain teal
    // on the about; the label names the next tap's
    // destination — "CLASSIFIEDS" (11 chars) steps
    // down to line type in the 164 px span, the
    // shorter labels keep value type.
    if (profileListsVisible(state.entry)) {
        val (tx, ty, tw, th) = intArrayOf(
            (ProfilePanelLayout.picksButton.x * width).toInt(),
            (ProfilePanelLayout.picksButton.y * height).toInt(),
            (ProfilePanelLayout.picksButton.w * width).toInt(),
            (ProfilePanelLayout.picksButton.h * height).toInt(),
        )
        val picksHovered = state.hover?.let { ProfilePanelLayout.picksButton.contains(it.u, it.v) } ?: false
        val picksFill = if (state.listTab != ProfileListTab.NONE) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, tx, ty, tw, th, if (picksHovered) BUTTON_FILL_HOVER else picksFill)
        if (picksHovered) {
            drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
        }
        val picksLabel = profileListButtonLabel(state.listTab)
        val picksScale = if (picksLabel.length * 6 * valueScale <= tw) valueScale else lineScale
        val picksY = ty + (th - 7 * picksScale) / 2
        drawTextCentred(pixels, width, height, picksLabel, picksScale, tx + tw / 2, picksY, BUTTON_TEXT)
    }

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
        // Step 85 — a cached entry wins over loading and
        // failed: a refresh in flight, or a refresh that went
        // nowhere, keeps the record on show; LOADING... and
        // COULD NOT LOAD are first-open states, when no
        // record exists yet.
        entry != null -> {
            val maxChars = max(1, lw / (6 * lineScale))
            // The field rows narrow while the picture box shows
            // (M6 step 96): the NAME / BORN / PARTNER rows and
            // the ABOUT label end at the box's left edge, so no
            // text ever runs under the picture. The ABOUT lines
            // and the URL sit below the box and keep the full
            // width — [maxChars] is theirs, never the rows'.
            val fieldMaxChars = profileFieldMaxChars(width, height, profilePictureVisible(entry))
            // NAME / BORN — one line each, in the layout's
            // rows. A blank born-on reads "-".
            val nameLine = "NAME: ${state.displayName.ifBlank { "Resident" }}"
            val bornLine = "BORN: ${entry.bornOn.ifBlank { "-" }}"
            // NAME fits whole (step 310): the field rows
            // narrow beside the picture box to 776 px at
            // the default panel, holding only 64 chars at
            // line type, while the display name is
            // grid-supplied and uncapped here, so its tail
            // clipped on the very profile the wearer
            // opened to read it. The line steps down via
            // centredTextScale from base type 2 over the
            // 768 px span those 64 chars occupy (never
            // under the picture), capped at that scale's
            // span, vertically centred in the pitch; a
            // line of 64 or fewer draws exactly as before,
            // and a longer line clips only at the scale-1
            // floor (128 held).
            val fieldWidthPx = fieldMaxChars * 6 * lineScale
            val nameScale = centredTextScale(nameLine, fieldWidthPx, height, 2)
            val nameY = (ProfilePanelLayout.nameRow.y * height).toInt() +
                (linePitch - 7 * nameScale) / 2
            drawText(
                pixels, width, height,
                nameLine.take(centredTitleMaxChars(fieldWidthPx, nameScale)),
                nameScale, lx, nameY, VALUE_TEXT,
            )
            // BORN fits whole (step 337): the born-on
            // string is grid-supplied and uncapped on
            // the wire like NAME / PARTNER, so a long
            // one clipped its tail at fixed line type
            // on the very profile opened to read it.
            // It steps down via centredTextScale over
            // the same field span, vertically centred
            // in the pitch; a line inside the row
            // draws exactly as before, and a longer
            // one clips only at the scale-1 floor.
            val bornScale =
                centredTextScale(bornLine, fieldWidthPx, height, 2)
            val bornY = (ProfilePanelLayout.bornRow.y * height).toInt() +
                (linePitch - 7 * bornScale) / 2
            drawText(
                pixels, width, height,
                bornLine.take(
                    centredTitleMaxChars(fieldWidthPx, bornScale),
                ),
                bornScale, lx, bornY, VALUE_TEXT,
            )
            // PARTNER — one line in the layout's row. A
            // partner reads "-" when the grid named none (the
            // zero UUID) — the row never claims a partner the
            // grid did not name. A partner the grid did name
            // reads teal (M6 step 140): the name is a jump, a
            // tap opens the partner's profile, so the row's
            // value wears the link colour while a partner
            // stands — the label stays the value colour, the
            // name carries the teal, capped to what is left
            // of the row after the label.
            if (profilePartnerJumpable(entry)) {
                // PARTNER fits whole (step 310): the same
                // 64-char field row as NAME, while the
                // partner name is grid-supplied and
                // uncapped, so its tail clipped. Label and
                // teal name step down together via
                // centredTextScale over the whole line, so
                // the jump colour survives the fit; a line
                // of 64 or fewer draws exactly as before,
                // longer clips only at the scale-1 floor
                // (128 held).
                val partnerLabel = "PARTNER: "
                val partnerName = state.partnerName.ifBlank { "Resident" }
                val partnerLine = partnerLabel + partnerName
                val partnerScale =
                    centredTextScale(partnerLine, fieldWidthPx, height, 2)
                val partnerCap = centredTitleMaxChars(fieldWidthPx, partnerScale)
                val partnerY = (ProfilePanelLayout.partnerRow.y * height).toInt() +
                    (linePitch - 7 * partnerScale) / 2
                drawText(
                    pixels, width, height, partnerLabel.take(partnerCap),
                    partnerScale, lx, partnerY, VALUE_TEXT,
                )
                drawText(
                    pixels, width, height,
                    partnerName.take(max(1, partnerCap - partnerLabel.length)),
                    partnerScale,
                    lx + partnerLabel.length * 6 * partnerScale, partnerY, BUTTON_FILL,
                )
            } else {
                val partnerY = (ProfilePanelLayout.partnerRow.y * height).toInt() +
                    (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, "PARTNER: -".take(fieldMaxChars),
                    lineScale, lx, partnerY, VALUE_TEXT,
                )
            }
            // ABOUT — the label row, then the wrapped lines in
            // the ABOUT area, paged whole four at a time and
            // filtered by the standing query (step 245 —
            // docs/M6-PROFILE-ABOUT-FILTER.md; the view used
            // to cut at four lines with "..." and the rest
            // was unreachable). A blank about reads "-" on
            // the label row unfiltered and draws no lines
            // below it; under a query it reads NO MATCHES
            // like any about with no matching line. The
            // first-life tab (M6 step 97) swaps both for the
            // resident's first-life about text, labelled
            // "1ST LIFE:" — the same paging, the same
            // filter, the same wrap, the same full width
            // below the picture box. The label carries the
            // match counts "(m/t)" while a query stands and
            // the page "(p/n)" while the text pages, fitted (step 335)
            // to the label space left of FILTER so counts
            // never run under the button.
            // Step 349 — the NOTES tab swaps the block's
            // text for the wearer's private notes (or its
            // loading / failed narration while nothing is
            // cached); the wrap, paging and filter below
            // are the about's, unchanged.
            val aboutText = when {
                // Step 381 — an open pick swaps the
                // block for its detail (or the ask's
                // loading / failed narration while
                // nothing stands); the wrap, paging
                // and filter below are the about's,
                // unchanged.
                state.pickDetailOpen -> pickDetailBlockText(
                    state.pickDetail, state.pickDetailLoading,
                    state.pickDetailFailed,
                )
                // Step 382 — an open classified swaps
                // the block for its detail the same
                // way, the standing detail lines whole.
                state.classifiedDetailOpen -> profileClassifiedDetailBlockText(
                    state.classifiedDetail,
                    state.classifiedDetailCreatorName,
                    state.classifiedDetailLoading,
                    state.classifiedDetailFailed,
                )
                // Step 380 — a list tab swaps the block's
                // text for the list's numbered names (or
                // its loading / failed / none-listed
                // narration); the wrap, paging and
                // filter below are the about's, unchanged.
                state.listTab == ProfileListTab.PICKS -> profileListBlockText(
                    state.picksNames, state.picksLoading, state.picksFailed,
                    "NO PICKS LISTED",
                )
                state.listTab == ProfileListTab.CLASSIFIEDS -> profileListBlockText(
                    state.classifiedsNames, state.classifiedsLoading,
                    state.classifiedsFailed, "NO CLASSIFIEDS LISTED",
                )
                state.showNotes -> avatarNotesBlockText(
                    state.notesText, state.notesLoading, state.notesFailed,
                )
                state.showFirstLife -> entry.flAboutText
                else -> entry.aboutText
            }
            val aboutWrapped = profileAboutLines(aboutText, maxChars)
            val aboutMatched = profileAboutFilter(aboutWrapped, state.aboutFilterQuery)
            val aboutPages = profileAboutPageCount(aboutMatched)
            val aboutLabel = profileAboutLabel(
                state.showFirstLife, state.aboutFilterQuery,
                aboutMatched.size, aboutWrapped.size, state.aboutPage, aboutPages,
                showNotes = state.showNotes,
                showPicks = state.listTab == ProfileListTab.PICKS,
                showClassifieds = state.listTab == ProfileListTab.CLASSIFIEDS,
                showPickDetail = state.pickDetailOpen,
                showClassifiedDetail = state.classifiedDetailOpen,
            )
            // The label fits whole (step 335): the space
            // left of FILTER holds only 29 chars at line
            // type at the default panel, while the
            // counts and page on the label's tail run
            // past that on a long filtered about, so
            // the page tail clipped. It steps down via
            // centredTextScale from base type 2 over
            // that span, capped at that scale's span,
            // vertically centred in the pitch; 29 or
            // fewer draws exactly as before, longer
            // fits whole to the 59-char scale-1 floor.
            val aboutShownLabel =
                if (aboutText.isBlank() && state.aboutFilterQuery.isBlank()) {
                    "$aboutLabel -"
                } else {
                    aboutLabel
                }
            val aboutLabelSpanPx =
                (ProfilePanelLayout.aboutFilterButton.x * width).toInt() - lx
            val aboutLabelScale =
                centredTextScale(aboutShownLabel, aboutLabelSpanPx, height, 2)
            drawText(
                pixels, width, height,
                aboutShownLabel.take(
                    centredTitleMaxChars(aboutLabelSpanPx, aboutLabelScale),
                ),
                aboutLabelScale, lx,
                (ProfilePanelLayout.aboutLabelRow.y * height).toInt() +
                    (linePitch - 7 * aboutLabelScale) / 2,
                VALUE_TEXT,
            )
            if (!(aboutText.isBlank() && state.aboutFilterQuery.isBlank())) {
                val aboutLines = if (
                    state.aboutFilterQuery.isNotBlank() && aboutMatched.isEmpty()
                ) {
                    listOf("NO MATCHES")
                } else {
                    profileAboutPageLines(aboutMatched, state.aboutPage)
                }
                val aboutY = (ProfilePanelLayout.aboutArea.y * height).toInt()
                aboutLines.forEachIndexed { i, line ->
                    val y = aboutY + i * linePitch + (linePitch - 7 * lineScale) / 2
                    drawText(
                        pixels, width, height, line.take(maxChars),
                        lineScale, lx, y, VALUE_TEXT,
                    )
                }
            }
            // FILTER / PREV / NEXT — the label band's
            // buttons (step 245), drawn while a record
            // stands: FILTER lit while a query stands,
            // PREV / NEXT dimmed past either end of the
            // matched pages, the list footer's idiom.
            fun drawAboutButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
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
            val clampedAboutPage = state.aboutPage.coerceIn(0, aboutPages - 1)
            drawAboutButton(
                ProfilePanelLayout.aboutFilterButton, "FILTER",
                lit = state.aboutFilterQuery.isNotBlank(), dimmed = false,
            )
            drawAboutButton(
                ProfilePanelLayout.aboutPrevButton, "PREV",
                lit = false, dimmed = clampedAboutPage <= 0,
            )
            drawAboutButton(
                ProfilePanelLayout.aboutNextButton, "NEXT",
                lit = false, dimmed = clampedAboutPage >= aboutPages - 1,
            )
            // URL — the profile URL, or "-" when the grid sent none.
            // It fits whole (step 309): the rows' area
            // holds only 77 chars at line type at the
            // default panel, while the URL is
            // grid-supplied and uncapped here, so its
            // tail clipped on the very profile the
            // wearer opened to read it. The line steps
            // down via centredTextScale from base type
            // 2, capped at that scale's span,
            // vertically centred in the pitch; a line
            // of 77 or fewer draws exactly as before,
            // and a longer line clips only at the
            // scale-1 floor (154 held). NAME / PARTNER
            // fit whole too (step 310); ABOUT wraps
            // whole.
            val urlLine = "URL: ${entry.profileUrl.ifBlank { "-" }}"
            val urlScale = centredTextScale(urlLine, lw, height, 2)
            val urlY = (ProfilePanelLayout.urlRow.y * height).toInt() +
                (linePitch - 7 * urlScale) / 2
            drawText(
                pixels, width, height,
                urlLine.take(centredTitleMaxChars(lw, urlScale)),
                urlScale, lx, urlY, VALUE_TEXT,
            )
            // The picture box (M6 step 96): the top-right
            // square, drawn after the field rows so it covers
            // any text that would run under it — the rows are
            // capped at its left edge already, so nothing is
            // lost. The outline is the panel's box border; the
            // picture blits inside it, nearest-neighbour from
            // the decoded level-0 pixels. "LOADING" while the
            // fetch is in flight, "NO PICTURE" when the
            // resident has none (a zero image id) or the fetch
            // failed — both fit the box at line type ("NO
            // PICTURE" is 10 chars, 120 px against the 148 px
            // interior at the default panel size). The
            // first-life tab (M6 step 97) shows the tab's
            // picture here: the "NO PICTURE" rule reads the
            // tab's id, so a resident with a profile picture
            // but no first-life picture reads "NO PICTURE" on
            // the first-life tab instead of "LOADING" forever.
            val shownPictureId = if (state.showFirstLife) entry.flImageId else entry.imageId
            val (qx, qy, qw, qh) = intArrayOf(
                (ProfilePanelLayout.pictureBox.x * width).toInt(),
                (ProfilePanelLayout.pictureBox.y * height).toInt(),
                (ProfilePanelLayout.pictureBox.w * width).toInt(),
                (ProfilePanelLayout.pictureBox.h * height).toInt(),
            )
            val outline = pxScale(2, height)
            drawRectOutline(pixels, width, height, qx, qy, qw, qh, outline, BOX_BORDER)
            // The picture edit (M6 steps 100 + 101): the box
            // wears the hover outline while either picture
            // picker is one tap away — our own first-life tab
            // or our own profile tab — so the wearer sees
            // the picture is tappable before tapping it. A
            // peer's box never wears it: the box is
            // display-only there.
            val pictureEditable = profileEditFirstLifePictureVisible(entry, state.isOwn, state.showFirstLife) ||
                profileEditProfilePictureVisible(entry, state.isOwn, state.showFirstLife)
            val pictureHovered = pictureEditable &&
                (state.hover?.let { ProfilePanelLayout.pictureBox.contains(it.u, it.v) } ?: false)
            if (pictureHovered) {
                drawRectOutline(pixels, width, height, qx, qy, qw, qh, pxScale(2, height), HOVER_OUTLINE)
            }
            val boxLabelY = qy + (qh - 7 * lineScale) / 2
            when {
                state.picture != null -> blitTextureData(
                    pixels, width, height, state.picture,
                    qx + outline, qy + outline, qw - 2 * outline, qh - 2 * outline,
                )
                state.pictureFailed || shownPictureId == UUID(0, 0) -> drawTextCentred(
                    pixels, width, height, "NO PICTURE", lineScale,
                    qx + qw / 2, boxLabelY, LABEL_TEXT,
                )
                else -> drawTextCentred(
                    pixels, width, height, "LOADING", lineScale,
                    qx + qw / 2, boxLabelY, LABEL_TEXT,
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

    // OFFER TELEPORT: teal, the left quarter of the composer
    // row — the peer's id is known even while the profile
    // is loading, so the button is live whenever the view
    // is up. Lit while the lure arm is latched (M6 step 79
    // — the inventory buttons' discipline), so the wearer
    // sees the second tap is the send. The label draws at
    // composer type (M6 step 80): "OFFER TELEPORT" is 14
    // chars and the quarter rect is 214 px at the default
    // panel size, so it fits at composer type and not at
    // value type.
    val (ox, oy, ow, oh) = intArrayOf(
        (ProfilePanelLayout.offerButton.x * width).toInt(),
        (ProfilePanelLayout.offerButton.y * height).toInt(),
        (ProfilePanelLayout.offerButton.w * width).toInt(),
        (ProfilePanelLayout.offerButton.h * height).toInt(),
    )
    val offerHovered = state.hover?.let { ProfilePanelLayout.offerButton.contains(it.u, it.v) } ?: false
    val offerFill = if (state.lureArmed) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, ox, oy, ow, oh, if (offerHovered) BUTTON_FILL_HOVER else offerFill)
    if (offerHovered) {
        drawRectOutline(pixels, width, height, ox, oy, ow, oh, pxScale(2, height), HOVER_OUTLINE)
    }
    val offerY = oy + (oh - 7 * composerScale) / 2
    drawTextCentred(pixels, width, height, "OFFER TELEPORT", composerScale, ox + ow / 2, offerY, BUTTON_TEXT)

    // MUTE: teal, the second quarter of the composer row —
    // the same live-whenever-the-view-is-up rule as OFFER
    // TELEPORT. Dimmed and reading "MUTED" while the peer
    // is muted (the answered-offer dim, BUTTON_FILL_BUSY),
    // so a muted peer never reads as mutable from here;
    // the hit still lands, so the activity can answer
    // "ALREADY MUTED" instead of silence.
    val (mx, my, mw, mh) = intArrayOf(
        (ProfilePanelLayout.muteButton.x * width).toInt(),
        (ProfilePanelLayout.muteButton.y * height).toInt(),
        (ProfilePanelLayout.muteButton.w * width).toInt(),
        (ProfilePanelLayout.muteButton.h * height).toInt(),
    )
    val muteHovered = !state.muted &&
        (state.hover?.let { ProfilePanelLayout.muteButton.contains(it.u, it.v) } ?: false)
    fillRect(
        pixels, width, height, mx, my, mw, mh,
        when {
            state.muted -> BUTTON_FILL_BUSY
            muteHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        },
    )
    if (muteHovered) {
        drawRectOutline(pixels, width, height, mx, my, mw, mh, pxScale(2, height), HOVER_OUTLINE)
    }
    val muteY = my + (mh - 7 * composerScale) / 2
    drawTextCentred(
        pixels, width, height, if (state.muted) "MUTED" else "MUTE",
        composerScale, mx + mw / 2, muteY, BUTTON_TEXT,
    )

    // PAY: teal, the third quarter of the composer row — the
    // same live-whenever-the-view-is-up rule as OFFER
    // TELEPORT. Lit while the pay arm is latched (the
    // inventory buttons' discipline), and its label reads
    // "PAY L$ <draft>" while armed, so the wearer sees the
    // amount before the second tap sends it; a blank draft
    // reads plain "PAY".
    val (px, py, pw, ph) = intArrayOf(
        (ProfilePanelLayout.payButton.x * width).toInt(),
        (ProfilePanelLayout.payButton.y * height).toInt(),
        (ProfilePanelLayout.payButton.w * width).toInt(),
        (ProfilePanelLayout.payButton.h * height).toInt(),
    )
    val payHovered = state.hover?.let { ProfilePanelLayout.payButton.contains(it.u, it.v) } ?: false
    val payFill = if (state.payArmed) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, px, py, pw, ph, if (payHovered) BUTTON_FILL_HOVER else payFill)
    if (payHovered) {
        drawRectOutline(pixels, width, height, px, py, pw, ph, pxScale(2, height), HOVER_OUTLINE)
    }
    val payLabel = if (state.payArmed && state.payDraft.isNotBlank()) {
        "PAY L$ ${state.payDraft}"
    } else {
        "PAY"
    }
    val payY = py + (ph - 7 * composerScale) / 2
    drawTextCentred(pixels, width, height, payLabel, composerScale, px + pw / 2, payY, BUTTON_TEXT)

    // ADD FRIEND: teal, the fourth quarter of the composer
    // row (M6 step 80) — the same live-whenever-the-view-is-
    // up rule as OFFER TELEPORT. Lit while the friend-request
    // arm is latched (the inventory buttons' discipline),
    // so the wearer sees the second tap is the send.
    // Dimmed and reading "FRIEND" while the peer is already
    // a friend (the answered-offer dim, BUTTON_FILL_BUSY),
    // so a friend never reads as addable from here; the hit
    // still lands, so the activity can answer "ALREADY
    // FRIENDS" instead of silence.
    val (fx, fy, fw, fh) = intArrayOf(
        (ProfilePanelLayout.friendButton.x * width).toInt(),
        (ProfilePanelLayout.friendButton.y * height).toInt(),
        (ProfilePanelLayout.friendButton.w * width).toInt(),
        (ProfilePanelLayout.friendButton.h * height).toInt(),
    )
    val friendHovered = !state.isFriend &&
        (state.hover?.let { ProfilePanelLayout.friendButton.contains(it.u, it.v) } ?: false)
    fillRect(
        pixels, width, height, fx, fy, fw, fh,
        when {
            state.isFriend -> BUTTON_FILL_BUSY
            state.friendArmed -> BUTTON_FILL_HOVER
            friendHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        },
    )
    if (friendHovered) {
        drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
    }
    val friendY = fy + (fh - 7 * composerScale) / 2
    drawTextCentred(
        pixels, width, height, if (state.isFriend) "FRIEND" else "ADD FRIEND",
        composerScale, fx + fw / 2, friendY, BUTTON_TEXT,
    )

    // PUBLISH / MATURE (M6 step 99): teal, flanking BACK on
    // the BACK row — the left and right flanks of the row
    // BACK centres. Drawn only while the open profile is the
    // wearer's own with a record on show, so a peer's profile
    // leaves the flanks empty and BACK reads centred, as
    // before — and on both tabs, the flags being the
    // profile's, not the tab's. The labels read the flags'
    // state ("PUBLISH: ON" / "MATURE: OFF"), so each button
    // is its own confirmation; dimmed while a request is in
    // flight — the tap is inert then (the activity's dispatch
    // guards on the same loading flag), so the button never
    // promises a flip it will not make.
    if (profilePublishTogglesVisible(entry, state.isOwn) && entry != null) {
        val allowPublish = allowPublishOf(entry.flags)
        val maturePublish = maturePublishOf(entry.flags)
        val (tx, ty, tw, th) = intArrayOf(
            (ProfilePanelLayout.publishButton.x * width).toInt(),
            (ProfilePanelLayout.publishButton.y * height).toInt(),
            (ProfilePanelLayout.publishButton.w * width).toInt(),
            (ProfilePanelLayout.publishButton.h * height).toInt(),
        )
        val publishHovered = state.hover?.let { ProfilePanelLayout.publishButton.contains(it.u, it.v) } ?: false
        val publishFill = when {
            state.loading -> BUTTON_FILL_BUSY
            publishHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, tx, ty, tw, th, publishFill)
        if (publishHovered && !state.loading) {
            drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
        }
        val publishY = ty + (th - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, publishToggleLabel(allowPublish), valueScale, tx + tw / 2, publishY, BUTTON_TEXT)
        val (nx, ny, nw, nh) = intArrayOf(
            (ProfilePanelLayout.matureButton.x * width).toInt(),
            (ProfilePanelLayout.matureButton.y * height).toInt(),
            (ProfilePanelLayout.matureButton.w * width).toInt(),
            (ProfilePanelLayout.matureButton.h * height).toInt(),
        )
        val matureHovered = state.hover?.let { ProfilePanelLayout.matureButton.contains(it.u, it.v) } ?: false
        val matureFill = when {
            state.loading -> BUTTON_FILL_BUSY
            matureHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, nx, ny, nw, nh, matureFill)
        if (matureHovered && !state.loading) {
            drawRectOutline(pixels, width, height, nx, ny, nw, nh, pxScale(2, height), HOVER_OUTLINE)
        }
        val matureY = ny + (nh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, matureToggleLabel(maturePublish), valueScale, nx + nw / 2, matureY, BUTTON_TEXT)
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

    // RETRY (M6 step 93): full width in the free band
    // between BACK and the status line, the inspector's
    // REFRESH geometry. Teal while idle, dimmed while a
    // request is in flight — the tap is inert then (the
    // activity's dispatch guards on the same loading flag),
    // so the button never promises a send it will not make.
    // It draws exactly while the profile has no record and
    // has failed — the COULD NOT LOAD state — so a timed-out
    // or refused first request retries without closing the
    // view; the edit halves draw only once a record stands,
    // so the two never share the band. "RETRY" is 5 chars,
    // so it fits the full-width rect at value type.
    // One quarter of a profile detail band (steps
    // 383/384): BACK / TELEPORT / SNAPSHOT / REFRESH
    // draw through this one helper for both the pick
    // and the classified detail — dimmed while its
    // verb is in flight, hover outline only live.
    fun drawDetailBandButton(rect: PanelRect, label: String, dimmed: Boolean) {
        val (bx2, by2, bw2, bh2) = intArrayOf(
            (rect.x * width).toInt(), (rect.y * height).toInt(),
            (rect.w * width).toInt(), (rect.h * height).toInt(),
        )
        val hovered = !dimmed &&
            state.hover?.let { rect.contains(it.u, it.v) } ?: false
        val fill = when {
            dimmed -> BUTTON_FILL_BUSY
            hovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, bx2, by2, bw2, bh2, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, bx2, by2, bw2, bh2, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = by2 + (bh2 - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, bx2 + bw2 / 2, labelY, BUTTON_TEXT)
    }
    if (profileRetryVisible(state.entry, state.failed)) {
        val (rx, ry, rw, rh) = intArrayOf(
            (ProfilePanelLayout.retryButton.x * width).toInt(),
            (ProfilePanelLayout.retryButton.y * height).toInt(),
            (ProfilePanelLayout.retryButton.w * width).toInt(),
            (ProfilePanelLayout.retryButton.h * height).toInt(),
        )
        val retryHovered = state.hover?.let { ProfilePanelLayout.retryButton.contains(it.u, it.v) } ?: false
        val retryFill = when {
            state.loading -> BUTTON_FILL_BUSY
            retryHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, rx, ry, rw, rh, retryFill)
        if (retryHovered && !state.loading) {
            drawRectOutline(pixels, width, height, rx, ry, rw, rh, pxScale(2, height), HOVER_OUTLINE)
        }
        val retryY = ry + (rh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "RETRY", valueScale, rx + rw / 2, retryY, BUTTON_TEXT)
    } else if (state.entry != null && state.pickDetailOpen) {
        // BACK / TELEPORT / SNAPSHOT / REFRESH
        // (step 383): the free band quarters while a
        // pick's detail stands — BACK to the picks
        // list, TELEPORT to the pick (dimmed while
        // its lookup/send is in flight), SNAPSHOT
        // its picture, REFRESH re-asks (dimmed while
        // a profile or detail request is in flight).
        // The halves step 381 drew give way; no other
        // rect moves.
        drawDetailBandButton(ProfilePanelLayout.pickBackButton, "BACK", false)
        drawDetailBandButton(
            ProfilePanelLayout.pickTeleportButton, "TELEPORT",
            state.pickTeleporting,
        )
        drawDetailBandButton(ProfilePanelLayout.pickSnapshotButton, "SNAPSHOT", false)
        drawDetailBandButton(
            ProfilePanelLayout.pickRefreshButton, "REFRESH",
            state.loading || state.pickDetailLoading,
        )
    } else if (state.entry != null && state.classifiedDetailOpen) {
        // BACK / TELEPORT / SNAPSHOT / REFRESH
        // (step 384): the pick band's mirror while a
        // classified's detail stands — BACK to the
        // classifieds list, TELEPORT to the
        // classified (dimmed while its lookup/send
        // is in flight), SNAPSHOT its picture,
        // REFRESH re-asks (dimmed while a profile or
        // detail request is in flight). The halves
        // step 382 drew give way; no other rect moves.
        drawDetailBandButton(ProfilePanelLayout.classifiedBackButton, "BACK", false)
        drawDetailBandButton(
            ProfilePanelLayout.classifiedTeleportButton, "TELEPORT",
            state.classifiedTeleporting,
        )
        drawDetailBandButton(ProfilePanelLayout.classifiedSnapshotButton, "SNAPSHOT", false)
        drawDetailBandButton(
            ProfilePanelLayout.classifiedRefreshButton, "REFRESH",
            state.loading || state.classifiedDetailLoading,
        )
    } else if (state.entry != null && state.listTab != ProfileListTab.NONE) {
        // REFRESH on a list tab (step 380): full width
        // in the free band while a list shows — the
        // edits rewrite the about / URL / notes, never
        // a list, so the band's occupants give way to
        // the one button that re-asks the profile and
        // the standing list together. Dimmed while a
        // profile or list request is in flight.
        val (rx, ry, rw, rh) = intArrayOf(
            (ProfilePanelLayout.retryButton.x * width).toInt(),
            (ProfilePanelLayout.retryButton.y * height).toInt(),
            (ProfilePanelLayout.retryButton.w * width).toInt(),
            (ProfilePanelLayout.retryButton.h * height).toInt(),
        )
        val listRefreshBusy = state.loading ||
            (state.listTab == ProfileListTab.PICKS && state.picksLoading) ||
            (state.listTab == ProfileListTab.CLASSIFIEDS && state.classifiedsLoading)
        val refreshHovered = state.hover?.let { ProfilePanelLayout.retryButton.contains(it.u, it.v) } ?: false
        val refreshFill = when {
            listRefreshBusy -> BUTTON_FILL_BUSY
            refreshHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, rx, ry, rw, rh, refreshFill)
        if (refreshHovered && !listRefreshBusy) {
            drawRectOutline(pixels, width, height, rx, ry, rw, rh, pxScale(2, height), HOVER_OUTLINE)
        }
        val refreshY = ry + (rh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "REFRESH", valueScale, rx + rw / 2, refreshY, BUTTON_TEXT)
    } else if (profileEditNotesVisible(state.entry, state.isOwn, state.showNotes)) {
        // EDIT NOTES + REFRESH (step 349): the two halves
        // of the free band while the NOTES tab shows —
        // EDIT NOTES the left half, REFRESH the right,
        // the first-life band's shape. The edit lit while
        // its arm is latched, REFRESH dimmed while a
        // profile or notes request is in flight. On the
        // profile tab the band keeps REFRESH full width
        // below. "EDIT NOTES" is 10 chars, so it fits its
        // half at value type, and "REFRESH" 7.
        val (ex, ey, ew, eh) = intArrayOf(
            (ProfilePanelLayout.editAboutButton.x * width).toInt(),
            (ProfilePanelLayout.editAboutButton.y * height).toInt(),
            (ProfilePanelLayout.editAboutButton.w * width).toInt(),
            (ProfilePanelLayout.editAboutButton.h * height).toInt(),
        )
        val editNotesHovered = state.hover?.let { ProfilePanelLayout.editAboutButton.contains(it.u, it.v) } ?: false
        val editNotesFill = if (state.editNotesArmed) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, ex, ey, ew, eh, if (editNotesHovered) BUTTON_FILL_HOVER else editNotesFill)
        if (editNotesHovered) {
            drawRectOutline(pixels, width, height, ex, ey, ew, eh, pxScale(2, height), HOVER_OUTLINE)
        }
        val editNotesY = ey + (eh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "EDIT NOTES", valueScale, ex + ew / 2, editNotesY, BUTTON_TEXT)
        val (rx, ry, rw, rh) = intArrayOf(
            (ProfilePanelLayout.editUrlButton.x * width).toInt(),
            (ProfilePanelLayout.editUrlButton.y * height).toInt(),
            (ProfilePanelLayout.editUrlButton.w * width).toInt(),
            (ProfilePanelLayout.editUrlButton.h * height).toInt(),
        )
        val notesRefreshBusy = state.loading || state.notesLoading
        val refreshHovered = state.hover?.let { ProfilePanelLayout.editUrlButton.contains(it.u, it.v) } ?: false
        val refreshFill = when {
            notesRefreshBusy -> BUTTON_FILL_BUSY
            refreshHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, rx, ry, rw, rh, refreshFill)
        if (refreshHovered && !notesRefreshBusy) {
            drawRectOutline(pixels, width, height, rx, ry, rw, rh, pxScale(2, height), HOVER_OUTLINE)
        }
        val refreshY = ry + (rh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "REFRESH", valueScale, rx + rw / 2, refreshY, BUTTON_TEXT)
    } else if (profileRefreshVisible(state.entry, state.isOwn)) {
        // REFRESH (M6 step 94): full width in the free band
        // between BACK and the status line, the inspector's
        // REFRESH geometry — the same rect RETRY rides, the
        // two never drawing together. Teal while idle, dimmed
        // while a request is in flight — the tap is inert then
        // (the activity's dispatch guards on the same loading
        // flag), so the button never promises a send it will
        // not make. It draws exactly while a peer's profile
        // has a record on show, so an about text or a partner
        // changed after the first open re-asks without closing
        // the view; our own profile keeps the edit halves
        // there instead. "REFRESH" is 7 chars, so it fits the
        // full-width rect at value type.
        val (rx, ry, rw, rh) = intArrayOf(
            (ProfilePanelLayout.retryButton.x * width).toInt(),
            (ProfilePanelLayout.retryButton.y * height).toInt(),
            (ProfilePanelLayout.retryButton.w * width).toInt(),
            (ProfilePanelLayout.retryButton.h * height).toInt(),
        )
        val refreshHovered = state.hover?.let { ProfilePanelLayout.retryButton.contains(it.u, it.v) } ?: false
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
    } else if (profileEditFirstLifeVisible(state.entry, state.isOwn, state.showFirstLife)) {
        // EDIT 1ST LIFE + REFRESH (M6 step 98 for the edit,
        // step 122 for the refresh): the two halves of the
        // free band between BACK and the status line — EDIT
        // 1ST LIFE the left half, REFRESH the right half, the
        // halves' rects and the composer's 24 px gap between
        // them. Teal while idle, the edit lit while its arm
        // is latched (the inventory buttons' discipline), so
        // the wearer sees the second tap is the send, and
        // REFRESH dimmed while a request is in flight. They
        // draw exactly while the open profile is our own AND
        // the first-life tab shows — the halves hide there,
        // so the band is free; a peer's profile, or our own
        // on the profile tab, leaves the band to the halves,
        // the thirds, or empty. "EDIT 1ST LIFE" is 13 chars,
        // so it fits its half at value type, and "REFRESH" 7.
        val (ex, ey, ew, eh) = intArrayOf(
            (ProfilePanelLayout.editAboutButton.x * width).toInt(),
            (ProfilePanelLayout.editAboutButton.y * height).toInt(),
            (ProfilePanelLayout.editAboutButton.w * width).toInt(),
            (ProfilePanelLayout.editAboutButton.h * height).toInt(),
        )
        val firstLifeHovered = state.hover?.let { ProfilePanelLayout.editAboutButton.contains(it.u, it.v) } ?: false
        val firstLifeFill = if (state.editFirstLifeArmed) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, ex, ey, ew, eh, if (firstLifeHovered) BUTTON_FILL_HOVER else firstLifeFill)
        if (firstLifeHovered) {
            drawRectOutline(pixels, width, height, ex, ey, ew, eh, pxScale(2, height), HOVER_OUTLINE)
        }
        val firstLifeY = ey + (eh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "EDIT 1ST LIFE", valueScale, ex + ew / 2, firstLifeY, BUTTON_TEXT)
        val (rx, ry, rw, rh) = intArrayOf(
            (ProfilePanelLayout.editUrlButton.x * width).toInt(),
            (ProfilePanelLayout.editUrlButton.y * height).toInt(),
            (ProfilePanelLayout.editUrlButton.w * width).toInt(),
            (ProfilePanelLayout.editUrlButton.h * height).toInt(),
        )
        val refreshHovered = state.hover?.let { ProfilePanelLayout.editUrlButton.contains(it.u, it.v) } ?: false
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
    } else if (profileOwnRefreshVisible(state.entry, state.isOwn) && !state.showFirstLife) {
        // EDIT ABOUT / EDIT URL / REFRESH (M6 step 122): teal,
        // the three thirds of the free band between BACK and
        // the status line — EDIT ABOUT the left third, EDIT
        // URL the middle, REFRESH the right, the composer's
        // 24 px gap between them. They draw exactly while
        // the open profile is our own with a record on show,
        // on the profile tab — the record is what earns the
        // third, so a loading own profile still draws the
        // halves below, and the layout never shifts under a
        // tap already in flight. The edits are lit while
        // their arms are latched (the inventory buttons'
        // discipline), and REFRESH is dimmed while a request
        // is in flight. All three labels fit their thirds
        // at value type: "EDIT ABOUT" 10 chars, "EDIT URL"
        // 8, "REFRESH" 7, against 293 px a third at the
        // default panel size.
        val (ex, ey, ew, eh) = intArrayOf(
            (ProfilePanelLayout.editAboutThirdButton.x * width).toInt(),
            (ProfilePanelLayout.editAboutThirdButton.y * height).toInt(),
            (ProfilePanelLayout.editAboutThirdButton.w * width).toInt(),
            (ProfilePanelLayout.editAboutThirdButton.h * height).toInt(),
        )
        val editHovered = state.hover?.let { ProfilePanelLayout.editAboutThirdButton.contains(it.u, it.v) } ?: false
        val editFill = if (state.editAboutArmed) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, ex, ey, ew, eh, if (editHovered) BUTTON_FILL_HOVER else editFill)
        if (editHovered) {
            drawRectOutline(pixels, width, height, ex, ey, ew, eh, pxScale(2, height), HOVER_OUTLINE)
        }
        val editY = ey + (eh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "EDIT ABOUT", valueScale, ex + ew / 2, editY, BUTTON_TEXT)
        val (ux, uy, uw, uh) = intArrayOf(
            (ProfilePanelLayout.editUrlThirdButton.x * width).toInt(),
            (ProfilePanelLayout.editUrlThirdButton.y * height).toInt(),
            (ProfilePanelLayout.editUrlThirdButton.w * width).toInt(),
            (ProfilePanelLayout.editUrlThirdButton.h * height).toInt(),
        )
        val urlHovered = state.hover?.let { ProfilePanelLayout.editUrlThirdButton.contains(it.u, it.v) } ?: false
        val urlFill = if (state.editUrlArmed) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, ux, uy, uw, uh, if (urlHovered) BUTTON_FILL_HOVER else urlFill)
        if (urlHovered) {
            drawRectOutline(pixels, width, height, ux, uy, uw, uh, pxScale(2, height), HOVER_OUTLINE)
        }
        val urlY = uy + (uh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "EDIT URL", valueScale, ux + uw / 2, urlY, BUTTON_TEXT)
        val (rx, ry, rw, rh) = intArrayOf(
            (ProfilePanelLayout.ownRefreshThirdButton.x * width).toInt(),
            (ProfilePanelLayout.ownRefreshThirdButton.y * height).toInt(),
            (ProfilePanelLayout.ownRefreshThirdButton.w * width).toInt(),
            (ProfilePanelLayout.ownRefreshThirdButton.h * height).toInt(),
        )
        val refreshHovered = state.hover?.let { ProfilePanelLayout.ownRefreshThirdButton.contains(it.u, it.v) } ?: false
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
    } else if (state.isOwn && !state.showFirstLife) {
        // EDIT ABOUT / EDIT URL: teal, the two halves of the
        // free band between BACK and the status line (M6 step 86
        // for ABOUT, step 87 for URL — the band went to halves
        // when EDIT URL landed, so neither button covers
        // anything the view already draws) — drawn only while
        // the open profile is the wearer's own, so a peer's
        // profile leaves the band empty, as before — and never
        // while the first-life tab shows (M6 step 97): the
        // halves rewrite the profile about and URL, never the
        // first-life text, so a first-life tab must not offer
        // them — and never once a record stands (M6 step 122):
        // the thirds above take the band then, so the halves
        // are the loading shape now, the layout the wearer
        // sees while their own profile is still on its way.
        // Lit while
        // the arm is latched (the inventory buttons'
        // discipline), so the wearer sees the second tap is the
        // send. Both labels fit their halves at value type:
        // "EDIT ABOUT" is 10 chars, "EDIT URL" 8, and a half
        // rect is 452 px at the default panel size.
        val (ex, ey, ew, eh) = intArrayOf(
            (ProfilePanelLayout.editAboutButton.x * width).toInt(),
            (ProfilePanelLayout.editAboutButton.y * height).toInt(),
            (ProfilePanelLayout.editAboutButton.w * width).toInt(),
            (ProfilePanelLayout.editAboutButton.h * height).toInt(),
        )
        val editHovered = state.hover?.let { ProfilePanelLayout.editAboutButton.contains(it.u, it.v) } ?: false
        val editFill = if (state.editAboutArmed) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, ex, ey, ew, eh, if (editHovered) BUTTON_FILL_HOVER else editFill)
        if (editHovered) {
            drawRectOutline(pixels, width, height, ex, ey, ew, eh, pxScale(2, height), HOVER_OUTLINE)
        }
        val editY = ey + (eh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "EDIT ABOUT", valueScale, ex + ew / 2, editY, BUTTON_TEXT)
        val (ux, uy, uw, uh) = intArrayOf(
            (ProfilePanelLayout.editUrlButton.x * width).toInt(),
            (ProfilePanelLayout.editUrlButton.y * height).toInt(),
            (ProfilePanelLayout.editUrlButton.w * width).toInt(),
            (ProfilePanelLayout.editUrlButton.h * height).toInt(),
        )
        val urlHovered = state.hover?.let { ProfilePanelLayout.editUrlButton.contains(it.u, it.v) } ?: false
        val urlFill = if (state.editUrlArmed) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, ux, uy, uw, uh, if (urlHovered) BUTTON_FILL_HOVER else urlFill)
        if (urlHovered) {
            drawRectOutline(pixels, width, height, ux, uy, uw, uh, pxScale(2, height), HOVER_OUTLINE)
        }
        val urlY = uy + (uh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "EDIT URL", valueScale, ux + uw / 2, urlY, BUTTON_TEXT)
    }

    // The status line, centred at the bottom — red when it is an error.
    // A long status steps down a size so it fits whole
    // (step 273): the resident-pay apply line carries the
    // amount, the peer's name and the typed memo (up to
    // the 254-char PAY_MEMO cap), far past the 85 chars
    // status type holds at the default panel, and
    // clipping to the centred prefix lost the memo's
    // tail — exactly what a confirmation exists to
    // show. The lure offer line likewise carries the
    // typed message. There is no free row under the
    // status to wrap onto, so the smaller glyphs centre
    // vertically in the old line height; a short status
    // draws exactly as before. A status longer than
    // even scale 1 holds (170 at the default panel)
    // still clips to its prefix at the draw.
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
