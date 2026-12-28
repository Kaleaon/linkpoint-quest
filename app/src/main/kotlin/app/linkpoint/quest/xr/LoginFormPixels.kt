package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M4 step 4 — the live login form's pixels (View → texture,
 * docs/M4-TOUCH-LOCOMOTION.md, step 4).
 *
 * Pure Kotlin, no Android imports: the login form the activity
 * shows as platform Views is also the VR panel's content — the
 * wearer cannot see the flat activity, so the panel's quad
 * swapchain image is filled with these pixels instead of the M2
 * placeholder. The activity snapshots the form into a
 * [LoginFormState] on the UI thread (text watchers + checkbox
 * listeners + login state); the panel controller renders that
 * snapshot once per frame (cached while unchanged — see
 * QuestVrActivity.formPixelsForFrame) and hands the RGBA8 bytes
 * to the native quad fill.
 *
 * The layout is the single source of truth for both the pixels
 * and the hit test: [LoginFormLayout] owns the field rects in
 * panel fractions, the rasterizer draws them, and
 * [LoginFormLayout.fieldAt] maps a click's UV to the field —
 * so the drawn form and the clickable form can never drift.
 *
 * The font is the shared 5×7 bitmap font (PanelPixels.kt,
 * ported verbatim from the native placeholder (`xr_quad.cpp`
 * kFont — A–Z, 0–9, space; anything else renders as a space),
 * so the panel keeps the placeholder's look and the two fonts
 * never disagree. It has no lowercase, so values render
 * uppercased — the flat form still shows the true case. The
 * password is never drawn as text: each character is a filled
 * square, so the pixel buffer contains no password glyphs.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest
 * runs it. Clicking a field focuses the real EditText (the
 * system keyboard is the on-device typing route, unverified)
 * and opens the VR keyboard (VrKeyboard.kt, M4 step 5); typing
 * on the flat form still works, and the panel follows the
 * snapshot.
 */

/** A clickable region of the form — one per field, button, and checkbox. */
enum class LoginFormField {
    USERNAME,
    PASSWORD,
    GRID,
    START,
    MFA,
    TOS,
    CRITICAL,
    LOGIN,
    /** Opens the capture-settings view (M5 step 4) — the in-viewer eye/face toggles. */
    CAPTURE,
    /**
     * Opens the saved-accounts picker (M6 step 165) — the
     * logins this shell has made, newest first. A row tap
     * fills the form with that account and returns to the
     * form view, where LOG IN sends it.
     */
    ACCOUNTS,
    /**
     * Opens the sound-settings view (M6 step 183) — the
     * in-viewer sound on/off + volume. A row tap switches
     * the panel to it; DONE returns to the form.
     */
    SOUND,
    /**
     * The chat draft (M6 step 2) — the VR keyboard's field when
     * it types the chat composer's draft. It has no rect on the
     * form: the keyboard opens on it from the chat view, never
     * from a form tap, so [LoginFormLayout.rect] gives it a
     * zero rect and [LoginFormLayout.fieldAt] never returns it.
     */
    CHAT,
    /**
     * The IM draft (M6 step 4) — the VR keyboard's field when
     * it types an IM thread's reply composer. Same discipline
     * as CHAT: no form rect, opened from the thread view,
     * never from a form tap.
     */
    IM,
    /**
     * The group draft (M6 step 6) — the VR keyboard's field
     * when it types a group session's reply composer. Same
     * discipline as CHAT: no form rect, opened from the
     * session view, never from a form tap.
     */
    GROUP,
    /**
     * The teleport region name (M6 step 19) — the VR keyboard's
     * field when it types the teleport view's region. Same
     * discipline as CHAT: no form rect, opened from the teleport
     * view, never from a form tap.
     */
    TELEPORT_REGION,
    /** The teleport X (M6 step 19) — same discipline as CHAT. */
    TELEPORT_X,
    /** The teleport Y (M6 step 19) — same discipline as CHAT. */
    TELEPORT_Y,
    /** The teleport Z (M6 step 19) — same discipline as CHAT. */
    TELEPORT_Z,
    /**
     * The script-dialog draft (M6 step 29) — the VR keyboard's
     * field when it types a textbox dialog's reply composer.
     * Same discipline as CHAT: no form rect, opened from the
     * dialog view, never from a form tap.
     */
    DIALOG,
    /**
     * The rename draft (M6 step 41) — the VR keyboard's field
     * when it types an inventory item's new name. Same
     * discipline as CHAT: no form rect, opened from the
     * inventory view, never from a form tap.
     */
    RENAME,
    /**
     * The role-rename draft (M6 step 73) — the VR keyboard's
     * field when it types a group role's new name. Same
     * discipline as CHAT: no form rect, opened from the role
     * detail, never from a form tap. A separate field from
     * RENAME so the two drafts never share state — a role
     * rename typed after an inventory one starts prefilled
     * with the role's name, not the item's.
     */
    ROLE_NAME,
    /**
     * The role-create draft (M6 step 74) — the VR keyboard's
     * field when it types a new group role's name. Same
     * discipline as CHAT: no form rect, opened from the
     * role-creation composer, never from a form tap. A
     * separate field from ROLE_NAME so the two drafts never
     * share state — a role create typed after a rename
     * starts empty, not prefilled with the renamed role's
     * name.
     */
    ROLE_CREATE_NAME,
    /**
     * The role-description draft (M6 step 75) — the VR
     * keyboard's field when it types a group role's new
     * description. Same discipline as CHAT: no form rect,
     * opened from the role detail, never from a form tap.
     * A separate field from ROLE_NAME so the two drafts
     * never share state — a description typed after a
     * rename starts prefilled with the role's description,
     * not its name.
     */
    ROLE_DESCRIPTION,
    /**
     * The role-title draft (M6 step 75) — the VR
     * keyboard's field when it types a group role's new
     * title. Same discipline as CHAT: no form rect,
     * opened from the role detail, never from a form tap.
     * A separate field from ROLE_NAME and ROLE_DESCRIPTION
     * so the three drafts never share state.
     */
    ROLE_TITLE,
    /**
     * The new-folder draft (M6 step 42) — the VR keyboard's
     * field when it types a new inventory folder's name.
     * Same discipline as CHAT: no form rect, opened from the
     * inventory view, never from a form tap.
     */
    NEW_FOLDER,
    /**
     * The pay amount draft (M6 step 49) — the VR keyboard's
     * field when it types the L$ amount to pay a resident.
     * Same discipline as CHAT: no form rect, opened from the
     * profile view, never from a form tap.
     */
    PAY_AMOUNT,
    /**
     * The pay memo draft (M6 step 107) — the VR keyboard's
     * field when it types the memo a resident payment
     * carries. Same discipline as CHAT: no form rect,
     * opened from the profile view, never from a form tap.
     * A separate field from PAY_AMOUNT so the two drafts
     * never share state — a memo typed after an amount
     * starts empty, not prefilled with the amount. DONE on
     * the amount chains to this field; DONE here returns
     * to the profile view with the payment to apply.
     */
    PAY_MEMO,
    /**
     * The group pay amount draft (M6 step 59) — the VR
     * keyboard's field when it types the L$ amount to pay
     * a group. Same discipline as CHAT: no form rect,
     * opened from the membership detail, never from a form
     * tap. A separate field from PAY_AMOUNT so the two
     * drafts never share state — a group payment typed
     * after a resident one starts empty, not prefilled
     * with the resident's amount.
     */
    GROUP_PAY_AMOUNT,
    /**
     * The group pay memo draft (M6 step 108) — the VR
     * keyboard's field when it types the memo a group
     * payment carries. Same discipline as CHAT: no form
     * rect, opened from the membership detail, never from
     * a form tap. A separate field from GROUP_PAY_AMOUNT
     * so the two drafts never share state — a memo typed
     * after an amount starts empty, not prefilled with
     * the amount. DONE on the amount chains to this field;
     * DONE here returns to the membership detail with the
     * payment to apply. The resident memo's shape (M6
     * step 107, PAY_MEMO), on the group arm.
     */
    GROUP_PAY_MEMO,
    /**
     * The object pay amount draft (M6 step 109) — the VR
     * keyboard's field when it types the L$ amount to pay
     * an inspected object. Same discipline as CHAT: no form
     * rect, opened from the pay view, never from a form tap.
     * A separate field from PAY_AMOUNT so the two drafts
     * never share state — an object payment typed after a
     * resident one starts from the object's default price,
     * not prefilled with the resident's amount. DONE here
     * returns to the pay view with the payment to apply;
     * there is no memo chain — the description is the
     * object's name.
     */
    PAY_OBJECT_AMOUNT,
    /**
     * The notice subject draft (M6 step 61) — the VR
     * keyboard's field when it types a group notice's
     * subject. Same discipline as CHAT: no form rect,
     * opened from the notice composer, never from a form
     * tap.
     */
    NOTICE_SUBJECT,
    /**
     * The notice body draft (M6 step 61) — the VR
     * keyboard's field when it types a group notice's
     * body. Same discipline as CHAT: no form rect, opened
     * from the notice composer, never from a form tap. A
     * separate field from NOTICE_SUBJECT so the two drafts
     * never share state — a body typed after a subject
     * starts empty.
     */
    NOTICE_BODY,
    /**
     * The landmark draft (M6 step 77) — the VR keyboard's
     * field when it types a new landmark's name. Same
     * discipline as CHAT: no form rect, opened from the
     * landmark picker, never from a form tap. A separate
     * field from NEW_FOLDER so the two drafts never share
     * state — a landmark typed after a folder starts
     * prefilled with the region name, not the folder's.
     */
    LANDMARK,
    /**
     * The lure-message draft (M6 step 79) — the VR
     * keyboard's field when it types the message a
     * teleport-lure offer carries. Same discipline as CHAT:
     * no form rect, opened from the profile view, never
     * from a form tap. A separate field from every other
     * draft so the message never shares state — a lure
     * typed after a payment starts prefilled with
     * "Join me", not the amount.
     */
    LURE_MESSAGE,
    /**
     * The request-message draft (M6 step 123) — the VR
     * keyboard's field when it types the message a
     * teleport request carries. Same discipline as CHAT:
     * no form rect, opened from the radar view, never
     * from a form tap. A separate field from LURE_MESSAGE
     * so the two teleport messages never share state — a
     * request typed after a lure starts blank, not
     * prefilled with "Join me" (the request sends no
     * default, the prompt's rule).
     */
    REQUEST_MESSAGE,
    /**
     * The friend-request draft (M6 step 80) — the VR
     * keyboard's field when it types the message a
     * friendship offer carries. Same discipline as CHAT:
     * no form rect, opened from the profile view, never
     * from a form tap. A separate field from LURE_MESSAGE
     * so the two offer messages never share state — a
     * friend request typed after a lure starts prefilled
     * with "Would you like to be my friend?", not
     * "Join me".
     */
    FRIEND_MESSAGE,
    /**
     * The friend-add draft (M6 step 104) — the VR
     * keyboard's field when it types the name to offer
     * friendship to. Same discipline as FRIEND_MESSAGE:
     * no form rect, opened from the friends list, never
     * from a form tap. A separate field from FRIEND_MESSAGE
     * so the two offer drafts never share state — a name
     * typed after a message starts blank, not prefilled
     * with "Would you like to be my friend?".
     */
    FRIEND_ADD_NAME,
    /**
     * The group-search draft (M6 step 117) — the VR
     * keyboard's field when it types the name to search
     * the group directory for. Same discipline as
     * FRIEND_ADD_NAME: no form rect, opened from the
     * membership list, never from a form tap. A separate
     * field from FRIEND_ADD_NAME so the two search drafts
     * never share state — a group name typed after a
     * friend's name starts blank, not prefilled with it.
     */
    GROUP_SEARCH_NAME,
    /**
     * The event-search draft (M6 step 118) — the VR
     * keyboard's field when it types the text to search
     * the events directory for. Same discipline as
     * GROUP_SEARCH_NAME: no form rect, opened from the
     * teleport view, never from a form tap. A separate
     * field from GROUP_SEARCH_NAME so the two search
     * drafts never share state — an event text typed
     * after a group name starts blank, not prefilled
     * with it.
     */
    EVENT_SEARCH_NAME,
    /**
     * The place-search draft (M6 step 119) — the VR
     * keyboard's field when it types the text to search
     * the places directory for. Same discipline as
     * EVENT_SEARCH_NAME: no form rect, opened from the
     * teleport view, never from a form tap. A separate
     * field from EVENT_SEARCH_NAME so the two search
     * drafts never share state — a place text typed
     * after an event text starts blank, not prefilled
     * with it.
     */
    PLACE_SEARCH_NAME,
    /**
     * The classifieds-search draft (M6 step 358) — the
     * VR keyboard's field when it types the text to
     * search the classifieds directory for. Same
     * discipline as PLACE_SEARCH_NAME: no form rect,
     * opened from the teleport view, never from a form
     * tap. A separate field so the search drafts never
     * share state.
     */
    CLASSIFIED_SEARCH_NAME,
    /**
     * The parcel-access add draft (M6 step 362) — the
     * VR keyboard's field when it types the name to
     * add to a parcel access list. Same discipline as
     * FRIEND_ADD_NAME: no form rect, opened from the
     * parcel access view, never from a form tap. A
     * separate field so the resident-name drafts
     * never share state.
     */
    PARCEL_ACCESS_ADD_NAME,
    /**
     * The people-search draft (M6 step 135) — the VR
     * keyboard's field when it types the name to search
     * the people directory for. Same discipline as
     * GROUP_SEARCH_NAME: no form rect, opened from the
     * friends list, never from a form tap. A separate
     * field from FRIEND_ADD_NAME so the two people-search
     * drafts never share state — a name typed after a
     * friend's name starts blank, not prefilled with it.
     */
    PEOPLE_SEARCH_NAME,
    /**
     * The group-invite draft (M6 step 151) — the VR
     * keyboard's field when it types the name to invite to
     * a group. Same discipline as PEOPLE_SEARCH_NAME: no
     * form rect, opened from the group members list, never
     * from a form tap. A separate field from FRIEND_ADD_NAME
     * so the two resident-name drafts never share state —
     * a name typed after a friend's name starts blank, not
     * prefilled with it.
     */
    GROUP_INVITE_NAME,
    /**
     * The area-search name draft (M6 step 143) — the VR
     * keyboard's field when it types the name substring to
     * search the region's objects for. Same discipline as
     * PEOPLE_SEARCH_NAME: no form rect, opened from the
     * area-search form, never from a form tap. A separate
     * field from PEOPLE_SEARCH_NAME so the two searches'
     * drafts never share state — an object name typed
     * after a resident's name starts blank, not prefilled
     * with it.
     */
    AREA_SEARCH_NAME,
    /**
     * The area-search owner draft (M6 step 143) — the VR
     * keyboard's field when it types the owner-name
     * substring to search the region's objects for. Same
     * discipline as AREA_SEARCH_NAME: no form rect, opened
     * from the area-search form, never from a form tap. A
     * separate field from AREA_SEARCH_NAME so the two
     * filters' drafts never share state.
     */
    AREA_SEARCH_OWNER,
    /**
     * The area-search description draft (M6 step 143) — the
     * VR keyboard's field when it types the description
     * substring to search the region's objects for. Same
     * discipline as AREA_SEARCH_NAME: no form rect, opened
     * from the area-search form, never from a form tap. A
     * separate field from AREA_SEARCH_NAME so the two
     * filters' drafts never share state.
     */
    AREA_SEARCH_DESCRIPTION,
    /**
     * The own-about draft (M6 step 86) — the VR
     * keyboard's field when it types our own profile's
     * new about text. Same discipline as CHAT: no form
     * rect, opened from the profile view, never from a
     * form tap. A separate field from every other draft
     * so the about never shares state — an about typed
     * after a lure starts prefilled with the current
     * about, not "Join me".
     */
    PROFILE_ABOUT,
    /**
     * The own-URL draft (M6 step 87) — the VR keyboard's
     * field when it types our own profile's new URL. Same
     * discipline as CHAT: no form rect, opened from the
     * profile view, never from a form tap. A separate field
     * from PROFILE_ABOUT so the URL never shares state —
     * a URL typed after an about starts prefilled with the
     * current URL, not the about.
     */
    PROFILE_URL,
    /**
     * The own first-life about draft (M6 step 98) — the VR
     * keyboard's field when it types our own profile's new
     * first-life about text, from the first-life tab. Same
     * discipline as CHAT: no form rect, opened from the
     * profile view, never from a form tap. A separate field
     * from PROFILE_ABOUT so the first-life text never shares
     * state — a first-life about typed after a profile about
     * starts prefilled with the current first-life text,
     * not the profile about.
     */
    FIRST_LIFE_ABOUT,
    /**
     * The private-notes draft (step 349) — the VR
     * keyboard's field when it types our notes about a
     * resident, from the profile's NOTES tab. Same
     * discipline as CHAT: no form rect, opened from the
     * profile view, never from a form tap. A separate
     * field from PROFILE_ABOUT so the notes never share
     * state — notes typed after an about start prefilled
     * with the current notes, not the about.
     */
    PROFILE_NOTES,
    /**
     * The object-rename draft (step 367) — the VR
     * keyboard's field when it types an own
     * object's new name, from the inspector's
     * RENAME button. Same discipline as
     * PROFILE_NOTES: no form rect, opened from
     * the inspector view, never from a form tap.
     * A separate field from RENAME (the inventory
     * rename) so the two name drafts never share
     * state.
     */
    OBJECT_NAME,
    /**
     * The object-description draft (step 368) —
     * the VR keyboard's field when it types an own
     * object's new description, from the
     * inspector's EDIT button. Same discipline as
     * OBJECT_NAME: no form rect, opened from the
     * inspector view, never from a form tap. A
     * separate field from OBJECT_NAME and from
     * OBJECT_DESCRIPTION_FILTER so the drafts
     * never share state.
     */
    OBJECT_DESCRIPTION,
    /**
     * The classified-name draft (step 372) — the VR
     * keyboard's field when it types our own
     * classified's new name, from the detail view's
     * EDIT button. Same discipline as OBJECT_NAME:
     * no form rect, opened from the detail view,
     * never from a form tap. A separate field from
     * OBJECT_NAME and from CLASSIFIED_SEARCH_NAME
     * so the drafts never share state. DONE chains
     * to CLASSIFIED_DESCRIPTION.
     */
    CLASSIFIED_NAME,
    /**
     * The classified-description draft (step 372) —
     * the VR keyboard's field when it types our own
     * classified's new description, chained from
     * CLASSIFIED_NAME's DONE. Same discipline as
     * CLASSIFIED_NAME: no form rect, opened from
     * the detail view, never from a form tap. A
     * separate field from CLASSIFIED_NAME and from
     * OBJECT_DESCRIPTION so the drafts never share
     * state.
     */
    CLASSIFIED_DESCRIPTION,
    /**
     * The contents-filter draft (M6 step 205) — the VR
     * keyboard's field when it types the name/type
     * query narrowing one object's contents list. Same
     * discipline as GROUP_SEARCH_NAME: no form rect,
     * opened from the contents view, never from a form
     * tap. A separate field from every search draft so
     * the filter never shares state — a query typed
     * after a group search starts blank, not prefilled
     * with it.
     */
    TASK_CONTENTS_FILTER,
    /**
     * The inventory-filter draft (M6 step 206) — the VR
     * keyboard's field when it types the name/type
     * query narrowing one inventory folder. Same
     * discipline as TASK_CONTENTS_FILTER: no form rect,
     * opened from the inventory view, never from a form
     * tap. A separate field from the contents filter so
     * the two never share state — a query typed after a
     * contents filter starts blank, not prefilled with
     * it.
     */
    INVENTORY_FILTER,
    /**
     * The mute-list-filter draft (M6 step 207) — the VR
     * keyboard's field when it types the name/kind
     * query narrowing the mute list. Same discipline as
     * INVENTORY_FILTER: no form rect, opened from the
     * mute-list view, never from a form tap. A separate
     * field from the inventory filter so the two never
     * share state — a query typed after an inventory
     * filter starts blank, not prefilled with it.
     */
    MUTE_LIST_FILTER,
    /**
     * The friends-list-filter draft (M6 step 208) — the
     * VR keyboard's field when it types the name/state
     * query narrowing the friends list. Same discipline
     * as MUTE_LIST_FILTER: no form rect, opened from
     * the friends-list view, never from a form tap. A
     * separate field from the mute-list filter and from
     * PEOPLE_SEARCH_NAME (the directory search) so none
     * of them share state — a query typed here starts
     * blank, not prefilled with another view's.
     */
    FRIEND_LIST_FILTER,
    /**
     * The membership-filter draft (M6 step 209) — the
     * VR keyboard's field when it types the name/mark
     * query narrowing the membership list. Same
     * discipline as FRIEND_LIST_FILTER: no form rect,
     * opened from the membership-list view, never from a
     * form tap. A separate field from the friends-list
     * filter and from GROUP_SEARCH_NAME (the directory
     * search) so none of them share state — a query
     * typed here starts blank, not prefilled with
     * another view's.
     */
    MEMBERSHIP_FILTER,
    /**
     * The IM-list-filter draft (M6 step 210) — the VR
     * keyboard's field when it types the name/message
     * query narrowing the IM thread list. Same
     * discipline as MEMBERSHIP_FILTER: no form rect,
     * opened from the IM-list view, never from a form
     * tap. A separate field from the membership filter
     * and from IM (the reply composer) so none of them
     * share state — a query typed here starts blank,
     * not prefilled with another view's.
     */
    IM_LIST_FILTER,
    /**
     * The group-list-filter draft (M6 step 211) — the VR
     * keyboard's field when it types the name/message
     * query narrowing the group session list. Same
     * discipline as IM_LIST_FILTER: no form rect, opened
     * from the session-list view, never from a form tap.
     * A separate field from the IM-list filter and from
     * GROUP (the reply composer) so none of them share
     * state — a query typed here starts blank, not
     * prefilled with another view's.
     */
    GROUP_LIST_FILTER,
    /**
     * The offer-list-filter draft (M6 step 212) — the VR
     * keyboard's field when it types the name/item/state
     * query narrowing the inventory-offer list. Same
     * discipline as GROUP_LIST_FILTER: no form rect,
     * opened from the offer-list view, never from a form
     * tap. A separate field from the group-list filter
     * so the two never share state — a query typed here
     * starts blank, not prefilled with another view's.
     */
    OFFER_LIST_FILTER,
    /**
     * The friend-request-filter draft (M6 step 213) —
     * the VR keyboard's field when it types the
     * name/message/state query narrowing the
     * friend-request list. Same discipline as
     * OFFER_LIST_FILTER: no form rect, opened from the
     * friend-request-list view, never from a form tap.
     * A separate field from FRIEND_LIST_FILTER (step
     * 208, the friends list) so the two never share
     * state.
     */
    FRIEND_REQUEST_FILTER,
    /**
     * The group-invite-filter draft (M6 step 214) —
     * the VR keyboard's field when it types the
     * group/name/message/state query narrowing the
     * group-invite list. Same discipline as
     * FRIEND_REQUEST_FILTER: no form rect, opened from
     * the group-invite-list view, never from a form
     * tap. A separate field from GROUP_LIST_FILTER
     * (step 211, the group session list) and from
     * GROUP_INVITE_NAME (the invite-sending name) so
     * none of them share state.
     */
    GROUP_INVITE_FILTER,
    /**
     * The landmark-list-filter draft (M6 step 215) —
     * the VR keyboard's field when it types the name
     * query narrowing the landmark picker. Same
     * discipline as GROUP_INVITE_FILTER: no form rect,
     * opened from the landmark picker, never from a
     * form tap. A separate field from LANDMARK (step
     * 77, the create name) so the two never share
     * state — filtering never renames, creating never
     * narrows.
     */
    LANDMARK_LIST_FILTER,
    /**
     * The teleport-history-filter draft (M6 step 216) —
     * the VR keyboard's field when it types the region /
     * coordinate query narrowing the history picker.
     * Same discipline as LANDMARK_LIST_FILTER: no form
     * rect, opened from the history picker, never from a
     * form tap.
     */
    TELEPORT_HISTORY_FILTER,
    /**
     * The teleport-lure-filter draft (M6 step 217) —
     * the VR keyboard's field when it types the
     * sender/message/state query narrowing the
     * teleport-lure list. Same discipline as
     * TELEPORT_HISTORY_FILTER: no form rect, opened
     * from the lure-list view, never from a form tap.
     * A separate field from LURE_MESSAGE (step 79,
     * the offer message) so the two never share
     * state — filtering never sends, sending never
     * narrows.
     */
    TELEPORT_LURE_FILTER,
    /**
     * The teleport-request-filter draft (M6 step
     * 218) — the VR keyboard's field when it types
     * the sender/message/state query narrowing the
     * teleport-request list. Same discipline as
     * TELEPORT_LURE_FILTER: no form rect, opened
     * from the request-list view, never from a form
     * tap. A separate field from REQUEST_MESSAGE
     * (step 123, the ask message) so the two never
     * share state — filtering never sends, sending
     * never narrows.
     */
    TELEPORT_REQUEST_FILTER,
    /**
     * The group-notices-filter draft (M6 step 219)
     * — the VR keyboard's field when it types the
     * subject/sender/date query narrowing the
     * group-notices list. Same discipline as
     * TELEPORT_REQUEST_FILTER: no form rect, opened
     * from the notices-list view, never from a form
     * tap. A separate field from NOTICE_SUBJECT /
     * NOTICE_BODY (step 61, the composer) so the
     * drafts never share state — filtering never
     * sends, sending never narrows.
     */
    GROUP_NOTICES_FILTER,
    /**
     * The group-members-filter draft (M6 step 220)
     * — the VR keyboard's field when it types the
     * name/title/status query narrowing the
     * group-members list. Same discipline as
     * GROUP_NOTICES_FILTER: no form rect, opened
     * from the members-list view, never from a form
     * tap. A separate field from GROUP_INVITE_NAME
     * (step 151, the invitee name) so the drafts
     * never share state — filtering never invites,
     * inviting never narrows.
     */
    GROUP_MEMBERS_FILTER,
    /**
     * The objects-filter draft (M6 step 221) — the VR
     * keyboard's field when it types the kind / hover
     * text / distance / hidden query narrowing the
     * objects list. Same discipline as
     * GROUP_MEMBERS_FILTER: no form rect, opened from
     * the objects-list view, never from a form tap. A
     * separate field from AREA_SEARCH_NAME /
     * AREA_SEARCH_OWNER / AREA_SEARCH_DESCRIPTION
     * (step 143, the Area Search form) so the drafts
     * never share state — filtering never searches,
     * searching never narrows.
     */
    OBJECTS_FILTER,
    /**
     * The group-roles-filter draft (M6 step 222)
     * — the VR keyboard's field when it types the
     * name/title/member-count query narrowing the
     * group-roles list. Same discipline as
     * OBJECTS_FILTER: no form rect, opened from
     * the roles-list view, never from a form tap.
     * A separate field from ROLE_CREATE_NAME
     * (step 74, the new role's name), ROLE_NAME
     * (step 73, the rename) and ROLE_TITLE (step
     * 75, the title edit) so the drafts never
     * share state — filtering never creates,
     * renames or retitles, and none of those
     * narrows.
     */
    GROUP_ROLES_FILTER,
    /**
     * The group-titles-filter draft (M6 step 223)
     * — the VR keyboard's field when it types the
     * title-text/shown-mark query narrowing the
     * group-titles picker. Same discipline as
     * GROUP_ROLES_FILTER: no form rect, opened from
     * the titles-picker view, never from a form
     * tap. A separate field from ROLE_TITLE (step
     * 75, the role's title edit) so the drafts
     * never share state — filtering never retitles,
     * and retitling never narrows.
     */
    GROUP_TITLES_FILTER,
    /**
     * The attachment-point-filter draft (M6 step
     * 224) — the VR keyboard's field when it types
     * the point-label query narrowing the
     * attachment-point picker. Same discipline as
     * GROUP_TITLES_FILTER: no form rect, opened
     * from the point-picker view, never from a
     * form tap.
     */
    ATTACHMENT_POINT_FILTER,
    /**
     * The give-recipient-filter draft (M6 step
     * 225) — the VR keyboard's field when it types
     * the recipient-label query narrowing the
     * give-recipient picker. Same discipline as
     * ATTACHMENT_POINT_FILTER: no form rect,
     * opened from the give-picker view, never
     * from a form tap.
     */
    GIVE_RECIPIENT_FILTER,

    /**
     * The move-folder filter (M6, step 226 —
     * docs/M6-MOVE-FOLDER-FILTER.md) — the VR
     * keyboard's field when it types the
     * folder-label query narrowing the
     * move-folder picker. Same discipline as
     * GIVE_RECIPIENT_FILTER: no form rect,
     * opened from the move-picker view, never
     * from a form tap.
     */
    MOVE_FOLDER_FILTER,

    /**
     * The copy-folder filter (M6, step 227 —
     * docs/M6-COPY-FOLDER-FILTER.md) — the VR
     * keyboard's field when it types the
     * folder-label query narrowing the
     * copy-folder picker. Same discipline as
     * MOVE_FOLDER_FILTER: no form rect, opened
     * from the copy-picker view, never from a
     * form tap.
     */
    COPY_FOLDER_FILTER,

    /**
     * The link-folder filter (M6, step 350 —
     * docs/M6-INVENTORY.md) — the VR keyboard's
     * field when it types the folder-label query
     * narrowing the link destination picker. Same
     * discipline as COPY_FOLDER_FILTER: no form
     * rect, opened from the link-picker view,
     * never from a form tap.
     */
    LINK_FOLDER_FILTER,

    /**
     * The task destination filter (M6, step 228 —
     * docs/M6-TASK-DESTINATION-FILTER.md) — the VR
     * keyboard's field when it types the
     * folder-label query narrowing the task
     * move/copy destination picker. Same
     * discipline as COPY_FOLDER_FILTER: no form
     * rect, opened from the destination-picker
     * view, never from a form tap.
     */
    TASK_DESTINATION_FILTER,

    /**
     * The notice-attach filter (M6, step 229 —
     * docs/M6-GROUP-NOTICE-ATTACH-FILTER.md) — the
     * VR keyboard's field when it types the
     * entry-label query narrowing the
     * notice-attachment picker's current folder.
     * Same discipline as TASK_DESTINATION_FILTER:
     * no form rect, opened from the
     * attachment-picker view, never from a form
     * tap.
     */
    NOTICE_ATTACH_FILTER,

    /**
     * The profile-picture filter (M6, step 230 —
     * docs/M6-PICTURE-PICKER-FILTER.md) — the VR
     * keyboard's field when it types the row-label
     * query narrowing the profile picture picker's
     * current folder. Same discipline as
     * NOTICE_ATTACH_FILTER: no form rect, opened
     * from the profile-picture-picker view, never
     * from a form tap. Its own field (and draft +
     * cursor in the activity) so its query can
     * never leak into the first-life picker.
     */
    PROFILE_PICTURE_FILTER,

    /**
     * The first-life-picture filter (M6, step 230 —
     * docs/M6-PICTURE-PICKER-FILTER.md) — the
     * first-life picker's own field, the profile
     * field's mirror: no form rect, opened from
     * the first-life-picture-picker view, never a
     * form tap, own draft + cursor.
     */
    FIRST_LIFE_PICTURE_FILTER,

    /**
     * The transactions filter (M6, step 231 —
     * docs/M6-TRANSACTIONS-FILTER.md) — the VR
     * keyboard's field when it types the row-text
     * query narrowing the Transactions ledger's
     * current tab. Same discipline as
     * FIRST_LIFE_PICTURE_FILTER: no form rect,
     * opened from the ledger view, never from a
     * form tap.
     */
    TRANSACTIONS_FILTER,

    /**
     * The radar filter (M6, step 233 —
     * docs/M6-RADAR-FILTER.md) — the VR keyboard's
     * field when it types the row-text query
     * narrowing the radar list. Same discipline as
     * TRANSACTIONS_FILTER: no form rect, opened
     * from the radar view, never from a form tap.
     */
    RADAR_FILTER,

    /**
     * The place-search filter (M6, step 234 —
     * docs/M6-PLACE-FILTER.md) — the VR keyboard's
     * field when it types the row-text query
     * narrowing the place-search results. Same
     * discipline as RADAR_FILTER: no form rect,
     * opened from the place-search view, never
     * from a form tap.
     */
    PLACE_SEARCH_FILTER,

    /**
     * The event-search filter (M6, step 235 —
     * docs/M6-EVENT-FILTER.md) — the VR keyboard's
     * field when it types the row-text query
     * narrowing the event-search results. Same
     * discipline as PLACE_SEARCH_FILTER: no form
     * rect, opened from the event-search view,
     * never from a form tap.
     */
    EVENT_SEARCH_FILTER,

    /**
     * The classifieds-search filter (M6, step 358) —
     * the VR keyboard's field when it types the
     * row-text query narrowing the classifieds-search
     * results. Same discipline as EVENT_SEARCH_FILTER:
     * no form rect, opened from the classifieds-search
     * view, never from a form tap.
     */
    CLASSIFIED_SEARCH_FILTER,

    /**
     * The group-search filter (M6, step 236 —
     * docs/M6-GROUP-SEARCH-FILTER.md) — the VR keyboard's
     * field when it types the row-text query
     * narrowing the group-search results. Same
     * discipline as EVENT_SEARCH_FILTER: no form
     * rect, opened from the group-search view,
     * never from a form tap.
     */
    GROUP_SEARCH_FILTER,

    /**
     * The people-search filter (M6, step 237 —
     * docs/M6-PEOPLE-SEARCH-FILTER.md) — the VR keyboard's
     * field when it types the row-text query
     * narrowing the people-search results. Same
     * discipline as GROUP_SEARCH_FILTER: no form
     * rect, opened from the people-search view,
     * never from a form tap.
     */
    PEOPLE_SEARCH_FILTER,

    /**
     * The notecard filter (M6, step 238 —
     * docs/M6-NOTECARD-FILTER.md) — the VR keyboard's
     * field when it types the line-text query
     * narrowing the notecard reader's wrapped lines.
     * Same discipline as PEOPLE_SEARCH_FILTER: no form
     * rect, opened from the notecard reader, never
     * from a form tap.
     */
    NOTECARD_FILTER,

    /**
     * The script filter (M6, step 239 —
     * docs/M6-SCRIPT-FILTER.md) — the VR keyboard's
     * field when it types the line-text query
     * narrowing the script reader's wrapped lines.
     * Same discipline as NOTECARD_FILTER: no form
     * rect, opened from the script reader, never
     * from a form tap.
     */
    SCRIPT_FILTER,

    /**
     * The chat log filter (M6, step 240 —
     * docs/M6-CHAT-LOG-FILTER.md) — the VR keyboard's
     * field when it types the line-text query
     * narrowing the nearby chat log. Same discipline
     * as SCRIPT_FILTER: no form rect, opened from the
     * chat view's scrollback row, never from a form
     * tap. Distinct from CHAT, the composer's field.
     */
    CHAT_LOG_FILTER,

    /**
     * The IM log filter (M6, step 241 —
     * docs/M6-IM-GROUP-LOG-FILTER.md) — the VR
     * keyboard's field when it types the line-text
     * query narrowing the IM thread view's lines. Same
     * discipline as CHAT_LOG_FILTER: no form rect,
     * opened from the thread view's scrollback row,
     * never from a form tap. Distinct from IM, the
     * composer's field, and from IM_LIST_FILTER, the
     * thread list's.
     */
    IM_LOG_FILTER,

    /**
     * The group log filter (M6, step 241 —
     * docs/M6-IM-GROUP-LOG-FILTER.md) — the VR
     * keyboard's field when it types the line-text
     * query narrowing the group session view's lines.
     * Same discipline as CHAT_LOG_FILTER: no form rect,
     * opened from the session view's scrollback row,
     * never from a form tap. Distinct from GROUP, the
     * composer's field, and from GROUP_LIST_FILTER, the
     * session list's.
     */
    GROUP_LOG_FILTER,

    /**
     * The area-search results filter (M6, step 242 —
     * docs/M6-AREA-SEARCH-FILTER.md) — the VR
     * keyboard's field when it types the name / kind
     * / hover text / distance / hidden query
     * narrowing the Area Search results. Same
     * discipline as OBJECTS_FILTER: no form rect,
     * opened from the results view, never from a
     * form tap. Distinct from AREA_SEARCH_NAME /
     * AREA_SEARCH_OWNER / AREA_SEARCH_DESCRIPTION
     * (step 143, the search form) so the drafts
     * never share state — filtering never searches,
     * searching never narrows.
     */
    AREA_SEARCH_FILTER,

    /**
     * The script-dialog message filter (M6, step 243
     * — docs/M6-DIALOG-FILTER.md; textbox dialogs step
     * 249) — the VR keyboard's field when it types the
     * line-text query narrowing a dialog's wrapped
     * message.
     * Same discipline as NOTECARD_FILTER: no form
     * rect, opened from the dialog view, never from a
     * form tap. Distinct from DIALOG, the textbox
     * composer's field, so the drafts never share
     * state — filtering never answers, answering
     * never narrows.
     */
    DIALOG_FILTER,
    /**
     * The notice-body filter (step 244 —
     * docs/M6-NOTICE-BODY-FILTER.md): the group
     * notice detail's FILTER keyboard. Same
     * discipline as DIALOG_FILTER: no form rect,
     * opened from the notice detail, never from a
     * form tap. Distinct from GROUP_NOTICES_FILTER
     * (the list, step 219) and NOTICE_BODY (the
     * composer, step 61), so the drafts never
     * share state.
     */
    NOTICE_BODY_FILTER,
    /**
     * The profile-about filter (step 245 —
     * docs/M6-PROFILE-ABOUT-FILTER.md): the profile
     * view's FILTER keyboard, narrowing the open
     * tab's wrapped about lines. Same discipline as
     * NOTICE_BODY_FILTER: no form rect, opened from
     * the profile view, never from a form tap.
     * Distinct from PROFILE_ABOUT (the own-about
     * edit, step 86) and FIRST_LIFE_ABOUT (step 98),
     * so the drafts never share state — filtering
     * never edits, editing never narrows.
     */
    PROFILE_ABOUT_FILTER,
    /**
     * The role-description filter (step 246 —
     * docs/M6-ROLE-DESCRIPTION-FILTER.md): the role
     * detail's FILTER keyboard, narrowing the open
     * role's wrapped description lines. Same
     * discipline as PROFILE_ABOUT_FILTER: no form
     * rect, opened from the role detail, never from
     * a form tap. Distinct from ROLE_DESCRIPTION
     * (the description edit, step 75) and
     * GROUP_ROLES_FILTER (the role list, step 222),
     * so the drafts never share state — filtering
     * never edits, editing never narrows.
     */
    ROLE_DESCRIPTION_FILTER,
    /**
     * The teleport-lure message filter (step 247 —
     * docs/M6-TELEPORT-MESSAGE-FILTER.md): the lure
     * detail's FILTER keyboard, narrowing the open
     * lure's wrapped message lines. Same discipline
     * as ROLE_DESCRIPTION_FILTER: no form rect,
     * opened from the lure detail, never from a
     * form tap. Distinct from TELEPORT_LURE_FILTER
     * (the lure list, step 217) and LURE_MESSAGE
     * (the offer message, step 79), so the drafts
     * never share state.
     */
    TELEPORT_LURE_MESSAGE_FILTER,
    /**
     * The teleport-request message filter (step
     * 247): the request detail's FILTER keyboard,
     * narrowing the open request's wrapped message
     * lines. Same discipline as
     * TELEPORT_LURE_MESSAGE_FILTER. Distinct from
     * TELEPORT_REQUEST_FILTER (the request list,
     * step 218) and REQUEST_MESSAGE (the request
     * compose, step 80), so the drafts never share
     * state.
     */
    TELEPORT_REQUEST_MESSAGE_FILTER,
    /**
     * The friend-request message filter (step 248 —
     * docs/M6-INVITE-MESSAGE-FILTER.md): the friend
     * detail's FILTER keyboard, narrowing the open
     * request's wrapped message lines. Same
     * discipline as TELEPORT_LURE_MESSAGE_FILTER: no
     * form rect, opened from the friend detail,
     * never from a form tap. Distinct from
     * FRIEND_REQUEST_FILTER (the request list, step
     * 213) and FRIEND_MESSAGE (the request compose,
     * step 80), so the drafts never share state.
     */
    FRIEND_MESSAGE_FILTER,
    /**
     * The group-invite message filter (step 248):
     * the invite detail's FILTER keyboard,
     * narrowing the open invitation's wrapped
     * message lines. Same discipline as
     * FRIEND_MESSAGE_FILTER. Distinct from
     * GROUP_INVITE_FILTER (the invite list, step
     * 214) and GROUP_INVITE_NAME (invite sending),
     * so the drafts never share state.
     */
    GROUP_INVITE_MESSAGE_FILTER,
    /**
     * The object-description filter (step 250 —
     * docs/M6-OBJECT-DESCRIPTION-FILTER.md): the
     * object inspector's FILTER keyboard, narrowing
     * the inspected object's wrapped description
     * lines. Same discipline as
     * GROUP_INVITE_MESSAGE_FILTER: no form rect,
     * opened from the inspector, never from a form
     * tap. Distinct from OBJECTS_FILTER (the nearby
     * objects list) and TASK_CONTENTS_FILTER (the
     * contents sub-view, step 205), so the drafts
     * never share state.
     */
    OBJECT_DESCRIPTION_FILTER,
    /**
     * The notice-preview filter (step 251 —
     * docs/M6-NOTICE-PREVIEW-FILTER.md): the
     * notice composer's FILTER keyboard,
     * narrowing the packed notice's wrapped
     * preview lines. Same discipline as
     * OBJECT_DESCRIPTION_FILTER: no form rect,
     * opened from the composer, never from a form
     * tap. Distinct from NOTICE_BODY_FILTER (the
     * notice detail, step 244), NOTICE_SUBJECT and
     * NOTICE_BODY (the composer drafts, step 61),
     * so the drafts never share state.
     */
    NOTICE_PREVIEW_FILTER,
    /**
     * The event-detail filter (step 252 —
     * docs/M6-EVENT-DETAIL-FILTER.md): the event
     * detail's FILTER keyboard, narrowing the
     * detail's wrapped lines. Same discipline as
     * NOTICE_PREVIEW_FILTER: no form rect, opened
     * from the detail, never from a form tap.
     * Distinct from EVENT_SEARCH_FILTER (the
     * results list, step 235) and
     * EVENT_SEARCH_NAME (the search text), so the
     * drafts never share state.
     */
    EVENT_DETAIL_FILTER,
    /**
     * The place-detail filter (step 253 —
     * docs/M6-PLACE-DETAIL-FILTER.md): the place
     * detail's FILTER keyboard, narrowing the
     * detail's wrapped lines. Same discipline as
     * EVENT_DETAIL_FILTER: no form rect, opened
     * from the detail, never from a form tap.
     * Distinct from PLACE_SEARCH_FILTER (the
     * results list, step 234) and
     * PLACE_SEARCH_NAME (the search text), so the
     * drafts never share state.
     */
    PLACE_DETAIL_FILTER,
    /**
     * The member-detail filter (step 254 —
     * docs/M6-MEMBER-DETAIL-FILTER.md): the member
     * detail's FILTER keyboard, narrowing the
     * detail's wrapped lines. Same discipline as
     * PLACE_DETAIL_FILTER: no form rect, opened
     * from the detail, never from a form tap.
     * Distinct from GROUP_MEMBERS_FILTER (the
     * members list, step 220) and
     * GROUP_INVITE_NAME (the invitee name), so
     * the drafts never share state.
     */
    MEMBER_DETAIL_FILTER,
    /**
     * The offer-detail filter (step 255 —
     * docs/M6-OFFER-DETAIL-FILTER.md): the offer
     * detail's FILTER keyboard, narrowing the
     * detail's wrapped lines. Same discipline as
     * MEMBER_DETAIL_FILTER: no form rect, opened
     * from the detail, never from a form tap.
     * Distinct from OFFER_LIST_FILTER (the offer
     * list, step 212), so the drafts never share
     * state.
     */
    OFFER_DETAIL_FILTER,
    /**
     * The mute-detail filter (step 256 —
     * docs/M6-MUTE-DETAIL-FILTER.md): the mute
     * detail's FILTER keyboard, narrowing the
     * detail's wrapped lines. Same discipline as
     * OFFER_DETAIL_FILTER: no form rect, opened
     * from the detail, never from a form tap.
     * Distinct from MUTE_LIST_FILTER (the mute
     * list, step 207), so the drafts never share
     * state.
     */
    MUTE_DETAIL_FILTER,
    /**
     * The role-picker filter (step 257 —
     * docs/M6-ROLE-PICKER-FILTER.md): the role
     * pickers' FILTER keyboard, narrowing the
     * picker's roles. Same discipline as
     * MUTE_DETAIL_FILTER: no form rect, opened
     * from the picker, never from a form tap.
     * Distinct from GROUP_MEMBERS_FILTER (the
     * members list, step 220) and
     * GROUP_ROLES_FILTER (the roles list, step
     * 222), so the drafts never share state.
     */
    ROLE_PICKER_FILTER,
    /**
     * The saved-accounts filter (step 258 —
     * docs/M6-SAVED-ACCOUNTS-FILTER.md): the
     * saved-accounts picker's FILTER keyboard,
     * narrowing its rows. Same discipline as
     * ROLE_PICKER_FILTER: no form rect, opened
     * from the picker, never from a form tap.
     * Distinct from every other filter field, so
     * the drafts never share state.
     */
    SAVED_ACCOUNTS_FILTER,
    /**
     * The focused media page's field (M6
     * step 415 — docs/M6-MEDIA-KEYBOARD.md):
     * the VR keyboard opened by the page
     * itself reporting a text field in DOM
     * focus after a delivered tap. Same
     * discipline as CHAT: no form rect,
     * never opened from a form tap. Its
     * draft is only a mirror of what was
     * typed into the page this opening —
     * the page field's own text is never
     * read — masked when the field is a
     * password input.
     */
    MEDIA_PAGE,
}

/** A hover in panel UV (u left → right, v top → bottom), or null when no hand hovers. */
data class LoginFormHover(val u: Float, val v: Float)

/**
 * One snapshot of the live login form, as the panel draws it.
 * [password] is the real password — the rasterizer draws only
 * one filled square per character, never the text, and the
 * state is never logged. [hover] is the loop thread's live
 * hover (the snapshot's own hover is stale — the provider
 * overwrites it per frame). [cursors] is each text field's
 * caret position (M4 step 7 — the VR keyboard draws it); a
 * field with no entry reads as the end of its text.
 */
data class LoginFormState(
    val username: String = "",
    val password: String = "",
    val grid: String = "agni",
    val start: String = "last",
    val mfa: String = "",
    val tosAccepted: Boolean = false,
    val criticalRead: Boolean = false,
    val focused: LoginFormField? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val loggingIn: Boolean = false,
    val cursors: Map<LoginFormField, Int> = emptyMap(),
    /**
     * The installed package version (M6 step 909,
     * docs/M6-ABOUT-VERSION.md), drawn under the
     * LINKPOINT title so the wearer can see the build
     * identity in-viewer. "" (the default, before the
     * activity's first snapshot) draws nothing.
     */
    val version: String = "",
) {
    // M6 step 494: the generated toString
    // printed the real password and the MFA
    // code verbatim, against the rule above
    // (docs/M6-LOGIN-FORM-SECRET-TOSTRING.md).
    // The secrets stand redacted; the rest
    // stays for diagnosis.
    override fun toString(): String =
        "LoginFormState(username=$username, " +
            "password=<redacted>, grid=$grid, start=$start, " +
            "mfa=<redacted>, tosAccepted=$tosAccepted, " +
            "criticalRead=$criticalRead, focused=$focused, " +
            "hover=$hover, status=$status, " +
            "statusError=$statusError, loggingIn=$loggingIn, " +
            "cursors=$cursors, version=$version)"
}

/** The caret position of a text field in this snapshot — the end of its text when unrecorded. */
fun LoginFormState.cursorOf(field: LoginFormField): Int =
    cursors[field]?.coerceIn(0, valueOf(field).length) ?: valueOf(field).length

/**
 * The slice of a login field's value its box shows
 * (M6 step 259 — docs/M6-LOGIN-FIELD-WINDOW.md):
 * [shown] is the windowed text, [start] its offset
 * into the whole value, [caretSlot] the caret's slot
 * inside the window (characters before it).
 */
data class LoginFieldWindow(
    val shown: String,
    val start: Int,
    val caretSlot: Int,
) {
    // The shown slice can be the password's —
    // it never rides a toString (M6 step
    // 523); offset and caret stay.
    override fun toString(): String =
        "LoginFieldWindow(shown=<redacted>, " +
            "start=$start, caretSlot=$caretSlot)"
}

/**
 * Windows [value] to its caret for a box [maxChars]
 * characters wide — the teleport / chat-composer /
 * keyboard formula verbatim, so the login form reads
 * like every other editable box in the shell: the
 * window starts at 0 while the caret fits, then
 * follows it, reserving the caret's own slot, so a
 * long grid / start / username tail is reachable by
 * moving the caret instead of clipping to the prefix
 * with the tail unreachable. A cursor outside the
 * value clamps into it first; a box with no room
 * shows nothing and the caret sits at slot 0, never
 * a crash. The password windows the same way — only
 * the shown length is drawn, as squares, never text.
 */
fun loginFieldWindow(value: String, cursor: Int, maxChars: Int): LoginFieldWindow {
    val clamped = cursor.coerceIn(0, value.length)
    if (maxChars <= 0) return LoginFieldWindow("", 0, 0)
    val start = max(0, clamped - maxChars + 1)
    val shown = value.substring(start, minOf(value.length, start + maxChars))
    return LoginFieldWindow(shown, start, clamped - start)
}

/** One rect in panel fractions (x / y / w / h in [0, 1], y top → bottom). */
data class PanelRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
) {
    fun contains(u: Float, v: Float): Boolean =
        u >= x && u < x + w && v >= y && v < y + h
}

/**
 * The form's layout in panel fractions — the one definition the
 * rasterizer draws and [fieldAt] hit-tests. The panel is
 * 1024×512 by default (VrPanelGeometry.DEFAULT); the fractions
 * are the 1024×512 pixel layout (title at y 20, five field rows
 * at y 90 / 142 / 194 / 246 / 298, checkboxes at y 354, the
 * button at y 398..442, the status line at y 454, the CAPTURE
 * button top-right at y 12..44, the ACCOUNTS button top-left at
 * y 12..44, the SOUND button top-left right of ACCOUNTS at
 * y 12..44), so the layout survives any panel size.
 */
object LoginFormLayout {
    val usernameBox = PanelRect(0.3125f, 0.1758f, 0.6406f, 0.0781f)
    val passwordBox = PanelRect(0.3125f, 0.2773f, 0.6406f, 0.0781f)
    val gridBox = PanelRect(0.3125f, 0.3789f, 0.6406f, 0.0781f)
    val startBox = PanelRect(0.3125f, 0.4805f, 0.6406f, 0.0781f)
    val mfaBox = PanelRect(0.3125f, 0.5820f, 0.6406f, 0.0781f)
    val tosBox = PanelRect(0.0469f, 0.6914f, 0.0234f, 0.0469f)
    val criticalBox = PanelRect(0.5078f, 0.6914f, 0.0234f, 0.0469f)
    val loginButton = PanelRect(0.3828f, 0.7773f, 0.2344f, 0.0859f)
    /** The CAPTURE button (M5 step 4): top-right, clear of the centred title. */
    val captureButton = PanelRect(0.8594f, 0.0234f, 0.1172f, 0.0625f)
    /**
     * The ACCOUNTS button (M6 step 165): top-left, the
     * CAPTURE button's mirror — the same size, clear of
     * the centred title, opening the saved-accounts picker.
     */
    val accountsButton = PanelRect(0.0234f, 0.0234f, 0.1172f, 0.0625f)
    /**
     * The SOUND button (M6 step 183): top-left, right of
     * ACCOUNTS — the same size, clear of the centred title
     * (LINKPOINT ends at 0.6055; this button ends at
     * 0.2734), opening the sound-settings view.
     */
    val soundButton = PanelRect(0.1563f, 0.0234f, 0.1172f, 0.0625f)

    /** The label drawn next to a field ("" for the button — it carries its own text). */
    fun label(field: LoginFormField): String = when (field) {
        LoginFormField.USERNAME -> "USERNAME"
        LoginFormField.PASSWORD -> "PASSWORD"
        LoginFormField.GRID -> "GRID"
        LoginFormField.START -> "START"
        LoginFormField.MFA -> "MFA"
        LoginFormField.TOS -> "I ACCEPT THE TERMS OF SERVICE"
        LoginFormField.CRITICAL -> "I HAVE READ THE CRITICAL MESSAGE"
        LoginFormField.LOGIN -> ""
        LoginFormField.CAPTURE -> "CAPTURE"
        LoginFormField.ACCOUNTS -> "ACCOUNTS"
        LoginFormField.SOUND -> "SOUND"
        LoginFormField.CHAT -> "CHAT"
        LoginFormField.IM -> "IM"
        LoginFormField.GROUP -> "GROUP"
        LoginFormField.TELEPORT_REGION -> "REGION"
        LoginFormField.TELEPORT_X -> "X"
        LoginFormField.TELEPORT_Y -> "Y"
        LoginFormField.TELEPORT_Z -> "Z"
        LoginFormField.DIALOG -> "DIALOG"
        LoginFormField.RENAME -> "RENAME"
        LoginFormField.ROLE_NAME -> "ROLE NAME"
        LoginFormField.ROLE_CREATE_NAME -> "ROLE NAME"
        LoginFormField.ROLE_DESCRIPTION -> "DESCRIPTION"
        LoginFormField.ROLE_TITLE -> "TITLE"
        LoginFormField.NEW_FOLDER -> "NEW FOLDER"
        LoginFormField.PAY_AMOUNT -> "L$ AMOUNT"
        LoginFormField.PAY_MEMO -> "MEMO"
        LoginFormField.GROUP_PAY_AMOUNT -> "L$ AMOUNT"
        LoginFormField.GROUP_PAY_MEMO -> "MEMO"
        LoginFormField.PAY_OBJECT_AMOUNT -> "L$ AMOUNT"
        LoginFormField.NOTICE_SUBJECT -> "SUBJECT"
        LoginFormField.NOTICE_BODY -> "MESSAGE"
        LoginFormField.LANDMARK -> "LANDMARK"
        LoginFormField.LURE_MESSAGE -> "MESSAGE"
        LoginFormField.REQUEST_MESSAGE -> "MESSAGE"
        LoginFormField.FRIEND_MESSAGE -> "MESSAGE"
        LoginFormField.FRIEND_ADD_NAME -> "NAME"
        LoginFormField.GROUP_SEARCH_NAME -> "NAME"
        LoginFormField.EVENT_SEARCH_NAME -> "NAME"
        LoginFormField.PLACE_SEARCH_NAME -> "NAME"
        LoginFormField.CLASSIFIED_SEARCH_NAME -> "NAME"
        LoginFormField.PARCEL_ACCESS_ADD_NAME -> "NAME"
        LoginFormField.PEOPLE_SEARCH_NAME -> "NAME"
        LoginFormField.GROUP_INVITE_NAME -> "NAME"
        LoginFormField.AREA_SEARCH_NAME -> "NAME"
        LoginFormField.AREA_SEARCH_OWNER -> "OWNER"
        LoginFormField.AREA_SEARCH_DESCRIPTION -> "DESCRIPTION"
        LoginFormField.PROFILE_ABOUT -> "ABOUT"
        LoginFormField.PROFILE_URL -> "URL"
        LoginFormField.FIRST_LIFE_ABOUT -> "1ST LIFE"
        LoginFormField.PROFILE_NOTES -> "NOTES"
        LoginFormField.OBJECT_NAME -> "NAME"
        LoginFormField.OBJECT_DESCRIPTION -> "DESC"
        LoginFormField.CLASSIFIED_NAME -> "NAME"
        LoginFormField.CLASSIFIED_DESCRIPTION -> "DESC"
        LoginFormField.TASK_CONTENTS_FILTER -> "FILTER"
        LoginFormField.INVENTORY_FILTER -> "FILTER"
        LoginFormField.MUTE_LIST_FILTER -> "FILTER"
        LoginFormField.FRIEND_LIST_FILTER -> "FILTER"
        LoginFormField.MEMBERSHIP_FILTER -> "FILTER"
        LoginFormField.IM_LIST_FILTER -> "FILTER"
        LoginFormField.GROUP_LIST_FILTER -> "FILTER"
        LoginFormField.OFFER_LIST_FILTER -> "FILTER"
        LoginFormField.FRIEND_REQUEST_FILTER -> "FILTER"
        LoginFormField.GROUP_INVITE_FILTER -> "FILTER"
        LoginFormField.LANDMARK_LIST_FILTER -> "FILTER"
        LoginFormField.TELEPORT_HISTORY_FILTER -> "FILTER"
        LoginFormField.TELEPORT_LURE_FILTER -> "FILTER"
        LoginFormField.TELEPORT_REQUEST_FILTER -> "FILTER"
        LoginFormField.GROUP_NOTICES_FILTER -> "FILTER"
        LoginFormField.GROUP_MEMBERS_FILTER -> "FILTER"
        LoginFormField.OBJECTS_FILTER -> "FILTER"
        LoginFormField.GROUP_ROLES_FILTER -> "FILTER"
        LoginFormField.GROUP_TITLES_FILTER -> "FILTER"
        LoginFormField.ATTACHMENT_POINT_FILTER -> "FILTER"
        LoginFormField.GIVE_RECIPIENT_FILTER -> "FILTER"
        LoginFormField.MOVE_FOLDER_FILTER -> "FILTER"
        LoginFormField.COPY_FOLDER_FILTER -> "FILTER"
        LoginFormField.LINK_FOLDER_FILTER -> "FILTER"
        LoginFormField.TASK_DESTINATION_FILTER -> "FILTER"
        LoginFormField.NOTICE_ATTACH_FILTER -> "FILTER"
        LoginFormField.PROFILE_PICTURE_FILTER -> "FILTER"
        LoginFormField.FIRST_LIFE_PICTURE_FILTER -> "FILTER"
        LoginFormField.TRANSACTIONS_FILTER -> "FILTER"
        LoginFormField.RADAR_FILTER -> "FILTER"
        LoginFormField.PLACE_SEARCH_FILTER -> "FILTER"
        LoginFormField.EVENT_SEARCH_FILTER -> "FILTER"
        LoginFormField.CLASSIFIED_SEARCH_FILTER -> "FILTER"
        LoginFormField.GROUP_SEARCH_FILTER -> "FILTER"
        LoginFormField.PEOPLE_SEARCH_FILTER -> "FILTER"
        LoginFormField.NOTECARD_FILTER -> "FILTER"
        LoginFormField.SCRIPT_FILTER -> "FILTER"
        LoginFormField.CHAT_LOG_FILTER -> "FILTER"
        LoginFormField.IM_LOG_FILTER -> "FILTER"
        LoginFormField.GROUP_LOG_FILTER -> "FILTER"
        LoginFormField.AREA_SEARCH_FILTER -> "FILTER"
        LoginFormField.DIALOG_FILTER -> "FILTER"
        LoginFormField.NOTICE_BODY_FILTER -> "FILTER"
        LoginFormField.PROFILE_ABOUT_FILTER -> "FILTER"
        LoginFormField.ROLE_DESCRIPTION_FILTER -> "FILTER"
        LoginFormField.TELEPORT_LURE_MESSAGE_FILTER -> "FILTER"
        LoginFormField.TELEPORT_REQUEST_MESSAGE_FILTER -> "FILTER"
        LoginFormField.FRIEND_MESSAGE_FILTER -> "FILTER"
        LoginFormField.GROUP_INVITE_MESSAGE_FILTER -> "FILTER"
        LoginFormField.OBJECT_DESCRIPTION_FILTER -> "FILTER"
        LoginFormField.NOTICE_PREVIEW_FILTER -> "FILTER"
        LoginFormField.EVENT_DETAIL_FILTER -> "FILTER"
        LoginFormField.PLACE_DETAIL_FILTER -> "FILTER"
        LoginFormField.MEMBER_DETAIL_FILTER -> "FILTER"
        LoginFormField.OFFER_DETAIL_FILTER -> "FILTER"
        LoginFormField.MUTE_DETAIL_FILTER -> "FILTER"
        LoginFormField.ROLE_PICKER_FILTER -> "FILTER"
        LoginFormField.SAVED_ACCOUNTS_FILTER -> "FILTER"
        LoginFormField.MEDIA_PAGE -> "MEDIA PAGE"
    }

    /**
     * The fields drawn on the form — every entry except CHAT,
     * IM, GROUP, DIALOG, RENAME, ROLE_NAME, ROLE_CREATE_NAME, ROLE_DESCRIPTION, ROLE_TITLE, NEW_FOLDER, LANDMARK, LURE_MESSAGE, REQUEST_MESSAGE, FRIEND_MESSAGE, FRIEND_ADD_NAME, GROUP_SEARCH_NAME, EVENT_SEARCH_NAME, PLACE_SEARCH_NAME, PEOPLE_SEARCH_NAME, GROUP_INVITE_NAME, AREA_SEARCH_NAME, AREA_SEARCH_OWNER, AREA_SEARCH_DESCRIPTION, PROFILE_ABOUT, PROFILE_URL, FIRST_LIFE_ABOUT, PAY_AMOUNT, PAY_MEMO, GROUP_PAY_AMOUNT, GROUP_PAY_MEMO, PAY_OBJECT_AMOUNT, NOTICE_SUBJECT, NOTICE_BODY, and the four teleport fields, which
     * have no form rect (the keyboard opens on them from the
     * chat / IM / group / dialog / inventory / profile / membership / teleport / notice-composer / role-detail / role-create / landmark-picker / friends-list / area-search-form views, never from a
     * form tap). [fieldAt] only ever returns one of these, and
     * the layout checks only ever test these.
     */
    val formFields: List<LoginFormField> =
        LoginFormField.entries.filter {
            it != LoginFormField.CHAT && it != LoginFormField.IM && it != LoginFormField.GROUP &&
                it != LoginFormField.DIALOG && it != LoginFormField.RENAME &&
                it != LoginFormField.ROLE_NAME &&
                it != LoginFormField.ROLE_CREATE_NAME &&
                it != LoginFormField.ROLE_DESCRIPTION &&
                it != LoginFormField.ROLE_TITLE &&
                it != LoginFormField.NEW_FOLDER && it != LoginFormField.LANDMARK &&
                it != LoginFormField.LURE_MESSAGE &&
                it != LoginFormField.REQUEST_MESSAGE &&
                it != LoginFormField.FRIEND_MESSAGE &&
                it != LoginFormField.FRIEND_ADD_NAME &&
                it != LoginFormField.GROUP_SEARCH_NAME &&
                it != LoginFormField.EVENT_SEARCH_NAME &&
                it != LoginFormField.PLACE_SEARCH_NAME &&
                it != LoginFormField.CLASSIFIED_SEARCH_NAME &&
                it != LoginFormField.PARCEL_ACCESS_ADD_NAME &&
                it != LoginFormField.PEOPLE_SEARCH_NAME &&
                it != LoginFormField.GROUP_INVITE_NAME &&
                it != LoginFormField.AREA_SEARCH_NAME &&
                it != LoginFormField.AREA_SEARCH_OWNER &&
                it != LoginFormField.AREA_SEARCH_DESCRIPTION &&
                it != LoginFormField.PROFILE_ABOUT &&
                it != LoginFormField.PROFILE_URL &&
                it != LoginFormField.FIRST_LIFE_ABOUT &&
                it != LoginFormField.PROFILE_NOTES &&
                it != LoginFormField.OBJECT_NAME &&
                it != LoginFormField.OBJECT_DESCRIPTION &&
                it != LoginFormField.CLASSIFIED_NAME &&
                it != LoginFormField.CLASSIFIED_DESCRIPTION &&
                it != LoginFormField.TASK_CONTENTS_FILTER &&
                it != LoginFormField.INVENTORY_FILTER &&
                it != LoginFormField.MUTE_LIST_FILTER &&
                it != LoginFormField.FRIEND_LIST_FILTER &&
                it != LoginFormField.MEMBERSHIP_FILTER &&
                it != LoginFormField.IM_LIST_FILTER &&
                it != LoginFormField.GROUP_LIST_FILTER &&
                it != LoginFormField.OFFER_LIST_FILTER &&
                it != LoginFormField.FRIEND_REQUEST_FILTER &&
                it != LoginFormField.GROUP_INVITE_FILTER &&
                it != LoginFormField.LANDMARK_LIST_FILTER &&
                it != LoginFormField.TELEPORT_HISTORY_FILTER &&
                it != LoginFormField.TELEPORT_LURE_FILTER &&
                it != LoginFormField.TELEPORT_REQUEST_FILTER &&
                it != LoginFormField.GROUP_NOTICES_FILTER &&
                it != LoginFormField.GROUP_MEMBERS_FILTER &&
                it != LoginFormField.OBJECTS_FILTER &&
                it != LoginFormField.GROUP_ROLES_FILTER &&
                it != LoginFormField.GROUP_TITLES_FILTER &&
                it != LoginFormField.ATTACHMENT_POINT_FILTER &&
                it != LoginFormField.GIVE_RECIPIENT_FILTER &&
                it != LoginFormField.MOVE_FOLDER_FILTER &&
                it != LoginFormField.COPY_FOLDER_FILTER &&
                it != LoginFormField.LINK_FOLDER_FILTER &&
                it != LoginFormField.TASK_DESTINATION_FILTER &&
                it != LoginFormField.NOTICE_ATTACH_FILTER &&
                it != LoginFormField.PROFILE_PICTURE_FILTER &&
                it != LoginFormField.FIRST_LIFE_PICTURE_FILTER &&
                it != LoginFormField.TRANSACTIONS_FILTER &&
                it != LoginFormField.RADAR_FILTER &&
                it != LoginFormField.PLACE_SEARCH_FILTER &&
                it != LoginFormField.EVENT_SEARCH_FILTER &&
                it != LoginFormField.CLASSIFIED_SEARCH_FILTER &&
                it != LoginFormField.GROUP_SEARCH_FILTER &&
                it != LoginFormField.PEOPLE_SEARCH_FILTER &&
                it != LoginFormField.NOTECARD_FILTER &&
                it != LoginFormField.SCRIPT_FILTER &&
                it != LoginFormField.CHAT_LOG_FILTER &&
                it != LoginFormField.IM_LOG_FILTER &&
                it != LoginFormField.GROUP_LOG_FILTER &&
                it != LoginFormField.AREA_SEARCH_FILTER &&
                it != LoginFormField.DIALOG_FILTER &&
                it != LoginFormField.NOTICE_BODY_FILTER &&
                it != LoginFormField.PROFILE_ABOUT_FILTER &&
                it != LoginFormField.ROLE_DESCRIPTION_FILTER &&
                it != LoginFormField.TELEPORT_LURE_MESSAGE_FILTER &&
                it != LoginFormField.TELEPORT_REQUEST_MESSAGE_FILTER &&
                it != LoginFormField.FRIEND_MESSAGE_FILTER &&
                it != LoginFormField.GROUP_INVITE_MESSAGE_FILTER &&
                it != LoginFormField.OBJECT_DESCRIPTION_FILTER &&
                it != LoginFormField.NOTICE_PREVIEW_FILTER &&
                it != LoginFormField.EVENT_DETAIL_FILTER &&
                it != LoginFormField.PLACE_DETAIL_FILTER &&
                it != LoginFormField.MEMBER_DETAIL_FILTER &&
                it != LoginFormField.OFFER_DETAIL_FILTER &&
                it != LoginFormField.MUTE_DETAIL_FILTER &&
                it != LoginFormField.ROLE_PICKER_FILTER &&
                it != LoginFormField.SAVED_ACCOUNTS_FILTER &&
                it != LoginFormField.MEDIA_PAGE &&
                it != LoginFormField.PAY_AMOUNT &&
                it != LoginFormField.PAY_MEMO &&
                it != LoginFormField.GROUP_PAY_AMOUNT &&
                it != LoginFormField.GROUP_PAY_MEMO &&
                it != LoginFormField.PAY_OBJECT_AMOUNT &&
                it != LoginFormField.NOTICE_SUBJECT && it != LoginFormField.NOTICE_BODY &&
                it != LoginFormField.TELEPORT_REGION && it != LoginFormField.TELEPORT_X &&
                it != LoginFormField.TELEPORT_Y && it != LoginFormField.TELEPORT_Z
        }

    fun rect(field: LoginFormField): PanelRect = when (field) {
        LoginFormField.USERNAME -> usernameBox
        LoginFormField.PASSWORD -> passwordBox
        LoginFormField.GRID -> gridBox
        LoginFormField.START -> startBox
        LoginFormField.MFA -> mfaBox
        LoginFormField.TOS -> tosBox
        LoginFormField.CRITICAL -> criticalBox
        LoginFormField.LOGIN -> loginButton
        LoginFormField.CAPTURE -> captureButton
        // ACCOUNTS opens the saved-accounts picker (M6 step
        // 165) — top-left, the CAPTURE button's mirror.
        LoginFormField.ACCOUNTS -> accountsButton
        // SOUND opens the sound-settings view (M6 step 183)
        // — top-left, right of ACCOUNTS, clear of the title.
        LoginFormField.SOUND -> soundButton
        // CHAT has no form rect — a zero rect, so fieldAt never
        // returns it (the keyboard opens on it from the chat
        // view, never from a form tap).
        LoginFormField.CHAT -> PanelRect(0f, 0f, 0f, 0f)
        // IM has no form rect either — same discipline as CHAT
        // (the keyboard opens on it from the IM thread view).
        LoginFormField.IM -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP has no form rect either — same discipline as
        // CHAT (the keyboard opens on it from the group session
        // view).
        LoginFormField.GROUP -> PanelRect(0f, 0f, 0f, 0f)
        // The teleport fields have no form rect either — same
        // discipline as CHAT (the keyboard opens on them from
        // the teleport view, M6 step 19).
        LoginFormField.TELEPORT_REGION -> PanelRect(0f, 0f, 0f, 0f)
        LoginFormField.TELEPORT_X -> PanelRect(0f, 0f, 0f, 0f)
        LoginFormField.TELEPORT_Y -> PanelRect(0f, 0f, 0f, 0f)
        LoginFormField.TELEPORT_Z -> PanelRect(0f, 0f, 0f, 0f)
        // DIALOG has no form rect either — same discipline as
        // CHAT (the keyboard opens on it from the script
        // dialog view, M6 step 29).
        LoginFormField.DIALOG -> PanelRect(0f, 0f, 0f, 0f)
        // RENAME has no form rect either — same discipline as
        // CHAT (the keyboard opens on it from the inventory
        // view, M6 step 41).
        LoginFormField.RENAME -> PanelRect(0f, 0f, 0f, 0f)
        // ROLE NAME has no form rect either — same discipline
        // as CHAT (the keyboard opens on it from the role
        // detail view, M6 step 73).
        LoginFormField.ROLE_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // ROLE CREATE NAME has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the role-creation composer, M6 step 74).
        LoginFormField.ROLE_CREATE_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // ROLE DESCRIPTION has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the role detail view, M6 step 75).
        LoginFormField.ROLE_DESCRIPTION -> PanelRect(0f, 0f, 0f, 0f)
        // ROLE TITLE has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the role detail view, M6 step 75).
        LoginFormField.ROLE_TITLE -> PanelRect(0f, 0f, 0f, 0f)
        // NEW FOLDER has no form rect either — same discipline
        // as CHAT (the keyboard opens on it from the inventory
        // view, M6 step 42).
        LoginFormField.NEW_FOLDER -> PanelRect(0f, 0f, 0f, 0f)
        // PAY AMOUNT has no form rect either — same discipline
        // as CHAT (the keyboard opens on it from the profile
        // view, M6 step 49).
        LoginFormField.PAY_AMOUNT -> PanelRect(0f, 0f, 0f, 0f)
        // PAY MEMO has no form rect either — same discipline
        // as CHAT (the keyboard opens on it from the profile
        // view, M6 step 107 — DONE on the amount chains to it).
        LoginFormField.PAY_MEMO -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP PAY AMOUNT has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the membership detail, M6 step 59).
        LoginFormField.GROUP_PAY_AMOUNT -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP PAY MEMO has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the membership detail, M6 step 108 — DONE on the
        // amount chains to it).
        LoginFormField.GROUP_PAY_MEMO -> PanelRect(0f, 0f, 0f, 0f)
        // PAY OBJECT AMOUNT has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the pay view, M6 step 109 — DONE here returns to
        // the pay view, no memo chain).
        LoginFormField.PAY_OBJECT_AMOUNT -> PanelRect(0f, 0f, 0f, 0f)
        // NOTICE SUBJECT has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the notice composer, M6 step 61).
        LoginFormField.NOTICE_SUBJECT -> PanelRect(0f, 0f, 0f, 0f)
        // NOTICE BODY has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the notice composer, M6 step 61).
        LoginFormField.NOTICE_BODY -> PanelRect(0f, 0f, 0f, 0f)
        // LANDMARK has no form rect either — same discipline
        // as CHAT (the keyboard opens on it from the landmark
        // picker, M6 step 77).
        LoginFormField.LANDMARK -> PanelRect(0f, 0f, 0f, 0f)
        // LURE MESSAGE has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the profile view, M6 step 79).
        LoginFormField.LURE_MESSAGE -> PanelRect(0f, 0f, 0f, 0f)
        // REQUEST MESSAGE has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the radar view, M6 step 123).
        LoginFormField.REQUEST_MESSAGE -> PanelRect(0f, 0f, 0f, 0f)
        // FRIEND MESSAGE has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the profile view, M6 step 80).
        LoginFormField.FRIEND_MESSAGE -> PanelRect(0f, 0f, 0f, 0f)
        // FRIEND ADD NAME has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the friends list, M6 step 104).
        LoginFormField.FRIEND_ADD_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP SEARCH NAME has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the membership list, M6 step 117).
        LoginFormField.GROUP_SEARCH_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // EVENT SEARCH NAME has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the teleport view, M6 step 118).
        LoginFormField.EVENT_SEARCH_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // PLACE SEARCH NAME has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the teleport view, M6 step 119).
        LoginFormField.PLACE_SEARCH_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // CLASSIFIED SEARCH NAME has no form rect either
        // — same discipline as CHAT (the keyboard opens
        // on it from the teleport view, M6 step 358).
        LoginFormField.CLASSIFIED_SEARCH_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // PARCEL ACCESS ADD NAME has no form rect either
        // — same discipline as CHAT (the keyboard opens
        // on it from the parcel access view, M6 step 362).
        LoginFormField.PARCEL_ACCESS_ADD_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // PEOPLE SEARCH NAME has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the friends list, M6 step 135).
        LoginFormField.PEOPLE_SEARCH_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP INVITE NAME has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the group members list, M6 step 151).
        LoginFormField.GROUP_INVITE_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // AREA SEARCH NAME has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the area-search form, M6 step 143).
        LoginFormField.AREA_SEARCH_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // AREA SEARCH OWNER has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the area-search form, M6 step 143).
        LoginFormField.AREA_SEARCH_OWNER -> PanelRect(0f, 0f, 0f, 0f)
        // AREA SEARCH DESCRIPTION has no form rect either —
        // same discipline as CHAT (the keyboard opens on it
        // from the area-search form, M6 step 143).
        LoginFormField.AREA_SEARCH_DESCRIPTION -> PanelRect(0f, 0f, 0f, 0f)
        // PROFILE ABOUT has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the profile view, M6 step 86).
        LoginFormField.PROFILE_ABOUT -> PanelRect(0f, 0f, 0f, 0f)
        // PROFILE URL has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the profile view, M6 step 87).
        LoginFormField.PROFILE_URL -> PanelRect(0f, 0f, 0f, 0f)
        // FIRST LIFE ABOUT has no form rect either — same
        // discipline as CHAT (the keyboard opens on it from
        // the profile view's first-life tab, M6 step 98).
        LoginFormField.FIRST_LIFE_ABOUT -> PanelRect(0f, 0f, 0f, 0f)
        // PROFILE NOTES has no form rect either — same
        // discipline as CHAT (the keyboard opens on it
        // from the profile view's NOTES tab, step 349).
        LoginFormField.PROFILE_NOTES -> PanelRect(0f, 0f, 0f, 0f)
        // OBJECT NAME has no form rect either — same
        // discipline as PROFILE_NOTES (the keyboard
        // opens on it from the inspector's RENAME
        // button, step 367).
        LoginFormField.OBJECT_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // OBJECT DESCRIPTION has no form rect either
        // — same discipline as OBJECT_NAME (the
        // keyboard opens on it from the inspector's
        // EDIT button, step 368).
        LoginFormField.OBJECT_DESCRIPTION -> PanelRect(0f, 0f, 0f, 0f)
        // CLASSIFIED NAME has no form rect either —
        // same discipline as OBJECT_NAME (the
        // keyboard opens on it from the classified
        // detail's EDIT button, step 372).
        LoginFormField.CLASSIFIED_NAME -> PanelRect(0f, 0f, 0f, 0f)
        // CLASSIFIED DESCRIPTION has no form rect
        // either — same discipline as
        // CLASSIFIED_NAME (DONE on the name chains
        // to it, step 372).
        LoginFormField.CLASSIFIED_DESCRIPTION -> PanelRect(0f, 0f, 0f, 0f)
        // TASK CONTENTS FILTER has no form rect either —
        // same discipline as CHAT (the keyboard opens on
        // it from the contents view, M6 step 205).
        LoginFormField.TASK_CONTENTS_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // INVENTORY FILTER has no form rect either — same
        // discipline as CHAT (the keyboard opens on it
        // from the inventory view, M6 step 206).
        LoginFormField.INVENTORY_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // MUTE LIST FILTER has no form rect either — same
        // discipline as CHAT (the keyboard opens on it
        // from the mute-list view, M6 step 207).
        LoginFormField.MUTE_LIST_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // FRIEND LIST FILTER has no form rect either —
        // same discipline as CHAT (the keyboard opens on
        // it from the friends-list view, M6 step 208).
        LoginFormField.FRIEND_LIST_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // MEMBERSHIP FILTER has no form rect either —
        // same discipline as CHAT (the keyboard opens on
        // it from the membership-list view, M6 step 209).
        LoginFormField.MEMBERSHIP_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // IM LIST FILTER has no form rect either — same
        // discipline as CHAT (the keyboard opens on it
        // from the IM-list view, M6 step 210).
        LoginFormField.IM_LIST_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP LIST FILTER has no form rect either — same
        // discipline as CHAT (the keyboard opens on it
        // from the session-list view, M6 step 211).
        LoginFormField.GROUP_LIST_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // OFFER LIST FILTER has no form rect either — same
        // discipline as CHAT (the keyboard opens on it
        // from the offer-list view, M6 step 212).
        LoginFormField.OFFER_LIST_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // FRIEND REQUEST FILTER has no form rect either
        // — same discipline as CHAT (the keyboard opens
        // on it from the friend-request-list view, M6
        // step 213).
        LoginFormField.FRIEND_REQUEST_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP INVITE FILTER has no form rect either
        // — same discipline as CHAT (the keyboard opens
        // on it from the group-invite-list view, M6
        // step 214).
        LoginFormField.GROUP_INVITE_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // LANDMARK LIST FILTER has no form rect either
        // — same discipline as CHAT (the keyboard opens
        // on it from the landmark picker, M6 step 215).
        LoginFormField.LANDMARK_LIST_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // TELEPORT HISTORY FILTER has no form rect either
        // — same discipline as CHAT (the keyboard opens
        // on it from the history picker, M6 step 216).
        LoginFormField.TELEPORT_HISTORY_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // TELEPORT LURE FILTER has no form rect either
        // — same discipline as CHAT (the keyboard opens
        // on it from the lure-list view, M6 step 217).
        LoginFormField.TELEPORT_LURE_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // TELEPORT REQUEST FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the request-list
        // view, M6 step 218).
        LoginFormField.TELEPORT_REQUEST_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP NOTICES FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the notices-list
        // view, M6 step 219).
        LoginFormField.GROUP_NOTICES_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP MEMBERS FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the members-list
        // view, M6 step 220).
        LoginFormField.GROUP_MEMBERS_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // OBJECTS FILTER has no form rect either — same
        // discipline as CHAT (the keyboard opens on it
        // from the objects-list view, M6 step 221).
        LoginFormField.OBJECTS_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP ROLES FILTER has no form rect either
        // — same discipline as CHAT (the keyboard
        // opens on it from the roles-list view, M6
        // step 222).
        LoginFormField.GROUP_ROLES_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP TITLES FILTER has no form rect either
        // — same discipline as CHAT (the keyboard
        // opens on it from the titles-picker view,
        // M6 step 223).
        LoginFormField.GROUP_TITLES_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // ATTACHMENT POINT FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the point-picker
        // view, M6 step 224).
        LoginFormField.ATTACHMENT_POINT_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // GIVE RECIPIENT FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the give-picker
        // view, M6 step 225).
        LoginFormField.GIVE_RECIPIENT_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // MOVE FOLDER FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the move-picker
        // view, M6 step 226).
        LoginFormField.MOVE_FOLDER_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // COPY FOLDER FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the copy-picker
        // view, M6 step 227).
        LoginFormField.COPY_FOLDER_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // LINK FOLDER FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the link-picker
        // view, M6 step 350).
        LoginFormField.LINK_FOLDER_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // TASK DESTINATION FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the task
        // destination-picker view, M6 step 228).
        LoginFormField.TASK_DESTINATION_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // NOTICE ATTACH FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the
        // notice-attachment-picker view, M6 step 229).
        LoginFormField.NOTICE_ATTACH_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // PROFILE PICTURE FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the
        // profile-picture-picker view, M6 step 230).
        LoginFormField.PROFILE_PICTURE_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // FIRST LIFE PICTURE FILTER likewise (the
        // keyboard opens on it from the
        // first-life-picture-picker view, step 230).
        LoginFormField.FIRST_LIFE_PICTURE_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // TRANSACTIONS FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the ledger
        // view, M6 step 231).
        LoginFormField.TRANSACTIONS_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // RADAR FILTER has no form rect either — same
        // discipline as CHAT (the keyboard opens on it
        // from the radar view, M6 step 233).
        LoginFormField.RADAR_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // PLACE SEARCH FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the
        // place-search view, M6 step 234).
        LoginFormField.PLACE_SEARCH_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // EVENT SEARCH FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the
        // event-search view, M6 step 235).
        LoginFormField.EVENT_SEARCH_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // CLASSIFIED SEARCH FILTER has no form rect
        // either — same discipline as CHAT (the keyboard
        // opens on it from the classifieds-search view,
        // M6 step 358).
        LoginFormField.CLASSIFIED_SEARCH_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP SEARCH FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the
        // group-search view, M6 step 236).
        LoginFormField.GROUP_SEARCH_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // PEOPLE SEARCH FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the
        // people-search view, M6 step 237).
        LoginFormField.PEOPLE_SEARCH_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // NOTECARD FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the
        // notecard reader, M6 step 238).
        LoginFormField.NOTECARD_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // SCRIPT FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the
        // script reader, M6 step 239).
        LoginFormField.SCRIPT_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // CHAT LOG FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the chat
        // view's scrollback row, M6 step 240).
        LoginFormField.CHAT_LOG_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // IM LOG FILTER has no form rect either —
        // same discipline as CHAT (the keyboard opens
        // on it from the IM thread view's scrollback
        // row, M6 step 241).
        LoginFormField.IM_LOG_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // GROUP LOG FILTER has no form rect either —
        // same discipline as CHAT (the keyboard opens
        // on it from the group session view's
        // scrollback row, M6 step 241).
        LoginFormField.GROUP_LOG_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // AREA SEARCH FILTER has no form rect either
        // — same discipline as CHAT (the keyboard
        // opens on it from the Area Search results
        // view, M6 step 242).
        LoginFormField.AREA_SEARCH_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // DIALOG FILTER has no form rect either — same
        // discipline as CHAT (the keyboard opens on it
        // from the script dialog view, M6 step 243).
        LoginFormField.DIALOG_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // NOTICE BODY FILTER has no form rect either
        // — same discipline as CHAT (the keyboard
        // opens on it from the notice detail, M6
        // step 244).
        LoginFormField.NOTICE_BODY_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // PROFILE ABOUT FILTER has no form rect either
        // — same discipline as CHAT (the keyboard
        // opens on it from the profile view, M6
        // step 245).
        LoginFormField.PROFILE_ABOUT_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // ROLE DESCRIPTION FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the role detail,
        // M6 step 246).
        LoginFormField.ROLE_DESCRIPTION_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // TELEPORT LURE / REQUEST MESSAGE FILTER
        // have no form rect either — same discipline
        // as CHAT (the keyboard opens on them from
        // the lure / request detail, M6 step 247).
        LoginFormField.TELEPORT_LURE_MESSAGE_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        LoginFormField.TELEPORT_REQUEST_MESSAGE_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // FRIEND / GROUP INVITE MESSAGE FILTER have
        // no form rect either — same discipline as
        // CHAT (the keyboard opens on them from the
        // friend / invite detail, M6 step 248).
        LoginFormField.FRIEND_MESSAGE_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        LoginFormField.GROUP_INVITE_MESSAGE_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // OBJECT DESCRIPTION FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the inspector,
        // M6 step 250).
        LoginFormField.OBJECT_DESCRIPTION_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // NOTICE PREVIEW FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the composer,
        // M6 step 251).
        LoginFormField.NOTICE_PREVIEW_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // EVENT DETAIL FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the event
        // detail, M6 step 252).
        LoginFormField.EVENT_DETAIL_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // PLACE DETAIL FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the place
        // detail, M6 step 253).
        LoginFormField.PLACE_DETAIL_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // MEMBER DETAIL FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the member
        // detail, M6 step 254).
        LoginFormField.MEMBER_DETAIL_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // OFFER DETAIL FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the offer
        // detail, M6 step 255).
        LoginFormField.OFFER_DETAIL_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // MUTE DETAIL FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the mute
        // detail, M6 step 256).
        LoginFormField.MUTE_DETAIL_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // ROLE PICKER FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the role
        // picker, M6 step 257).
        LoginFormField.ROLE_PICKER_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // SAVED ACCOUNTS FILTER has no form rect
        // either — same discipline as CHAT (the
        // keyboard opens on it from the saved-
        // accounts picker, M6 step 258).
        LoginFormField.SAVED_ACCOUNTS_FILTER -> PanelRect(0f, 0f, 0f, 0f)
        // MEDIA PAGE has no form rect either —
        // same discipline as CHAT (the keyboard
        // opens on it from the page's own
        // field focus, M6 step 415).
        LoginFormField.MEDIA_PAGE -> PanelRect(0f, 0f, 0f, 0f)
    }

    /**
     * The field at a click's UV, or null when the click lands on
     * no field (title, gaps, status line). The rects are checked
     * in field order; they do not overlap, so the first hit is
     * the hit. A non-finite UV is no field, never a crash. Only
     * the form's fields are ever returned — CHAT and IM are not
     * among them (they have no form rect).
     */
    fun fieldAt(u: Float, v: Float): LoginFormField? {
        if (!u.isFinite() || !v.isFinite()) return null
        return formFields.firstOrNull { rect(it).contains(u, v) }
    }
}

/**
 * How many wrapped status lines the login form draws
 * (step 262 — docs/M6-LOGIN-STATUS-WRAP.md): the status
 * row under the LOG IN button plus the free row under
 * it, at the other views' status height, clear of the
 * panel's bottom edge. Lines past the second are not
 * drawn.
 */
const val LOGIN_STATUS_MAX_LINES: Int = 2

/**
 * The form's status wrapped whole (step 262): the
 * readers' wrapper ([wrapDialogMessage] — own line
 * breaks stand, a long word hard-splits) over the
 * uppercased status, a blank status wrapping to no
 * lines at all. The form used to clip the status to
 * its centred prefix, so a long grid login-failure
 * reason's tail was unreachable on the very form that
 * must explain the failure.
 */
fun loginStatusLines(status: String, maxChars: Int): List<String> =
    if (status.isBlank()) emptyList()
    else wrapDialogMessage(status.uppercase(), maxChars)

/**
 * The status row's width in characters at this panel
 * size (step 262) — the renderer's own status math,
 * shared so the wrap never breaks at a different
 * width than the draw (the pay name's shape, step
 * 261).
 */
fun loginStatusMaxChars(width: Int, height: Int): Int {
    val statusScale = pxScale(2, height)
    return max(1, width / (6 * statusScale))
}

/**
 * Renders the live login form into RGBA8 pixels, top row first —
 * the same convention as the native placeholder pixels, so the
 * upload swizzles R↔B for a BGRA runtime exactly like the copy
 * does. [width] / [height] must be positive (a programming error
 * throws); any size works — the layout is fractional, the font
 * scales with the height. Values longer than their box window
 * to the field's caret (M6 step 259 — the snapshot has carried
 * the carets since M4 step 7, but this renderer clipped to the
 * prefix and drew no caret, so a long value's tail was
 * unreachable on the form itself); a status longer than the
 * panel wraps whole over the status row and the free row
 * under it (M6 step 262 — it used to clip to its centred
 * prefix, hiding a long login-failure reason's tail), at
 * most [LOGIN_STATUS_MAX_LINES] lines drawn.
 */
fun renderLoginFormPixels(
    state: LoginFormState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val labelScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "LINKPOINT", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The build version under the title (M6 step 909,
    // docs/M6-ABOUT-VERSION.md) — the installed package
    // version the activity snapshotted, in the free row
    // between the title (ends ~0.094 of height) and the
    // first field row (0.1758), clear of the top-corner
    // buttons. Blank draws nothing, so a snapshot taken
    // before the version is known renders as before.
    // Not a field: no rect, no click — onPanelClick is
    // untouched.
    if (state.version.isNotBlank()) {
        drawTextCentred(
            pixels, width, height,
            "VERSION " + state.version.trim(),
            labelScale,
            width / 2, (0.109f * height).toInt(), LABEL_TEXT,
        )
    }

    // The five text fields: label + box + value (or password squares).
    drawTextField(pixels, width, height, state, LoginFormField.USERNAME, state.username, labelScale, valueScale)
    drawTextField(pixels, width, height, state, LoginFormField.PASSWORD, null, labelScale, valueScale)
    drawTextField(pixels, width, height, state, LoginFormField.GRID, state.grid, labelScale, valueScale)
    drawTextField(pixels, width, height, state, LoginFormField.START, state.start, labelScale, valueScale)
    drawTextField(pixels, width, height, state, LoginFormField.MFA, state.mfa, labelScale, valueScale)

    // The two checkboxes: box + check + label.
    drawCheckbox(pixels, width, height, state, LoginFormField.TOS, state.tosAccepted, labelScale)
    drawCheckbox(pixels, width, height, state, LoginFormField.CRITICAL, state.criticalRead, labelScale)

    // The LOG IN button (LOGGING IN while a login is in flight).
    drawButton(pixels, width, height, state, valueScale)

    // The CAPTURE button (M5 step 4): opens the capture-settings
    // view — the in-viewer eye/face toggles.
    drawCaptureButton(pixels, width, height, state, labelScale)

    // The ACCOUNTS button (M6 step 165): opens the
    // saved-accounts picker — the logins this shell has made.
    drawAccountsButton(pixels, width, height, state, labelScale)

    // The SOUND button (M6 step 183): opens the
    // sound-settings view — on/off + volume.
    drawSoundButton(pixels, width, height, state, labelScale)

    // The status, centred at the bottom — red when it is
    // an error — wrapped whole over its row and the free
    // row under it (step 262 — the form used to clip it
    // to its centred prefix, so a long login-failure
    // reason's tail was unreachable). At most
    // LOGIN_STATUS_MAX_LINES lines draw, the second at
    // the other views' status height, clear of the LOG
    // IN button above and the panel's bottom edge; a
    // short status draws exactly as before, on the
    // status row alone.
    loginStatusLines(state.status, loginStatusMaxChars(width, height))
        .take(LOGIN_STATUS_MAX_LINES)
        .forEachIndexed { i, line ->
            if (line.isEmpty()) return@forEachIndexed
            drawTextCentred(
                pixels, width, height, line, statusScale,
                width / 2,
                ((if (i == 0) 0.8867f else 0.935f) * height).toInt(),
                if (state.statusError) STATUS_ERROR else STATUS_TEXT,
            )
        }
    return pixels
}

private fun rectPx(rect: PanelRect, width: Int, height: Int): IntArray {
    return intArrayOf(
        (rect.x * width).toInt(),
        (rect.y * height).toInt(),
        (rect.w * width).toInt(),
        (rect.h * height).toInt(),
    )
}

private fun hovered(state: LoginFormState, field: LoginFormField): Boolean {
    val hover = state.hover ?: return false
    return LoginFormLayout.rect(field).contains(hover.u, hover.v)
}

private fun drawTextField(
    pixels: ByteArray, width: Int, height: Int,
    state: LoginFormState, field: LoginFormField,
    value: String?, labelScale: Int, valueScale: Int,
) {
    val rect = LoginFormLayout.rect(field)
    val (x0, y0, w, h) = rectPx(rect, width, height)
    val isHovered = hovered(state, field)
    val isFocused = state.focused == field
    // The box: hover lightens the fill; focus is the teal ring.
    fillRect(pixels, width, height, x0, y0, w, h, if (isHovered) BOX_FILL_HOVER else BOX_FILL)
    drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(1, height), BOX_BORDER)
    if (isHovered) {
        drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    if (isFocused) {
        val ring = pxScale(3, height)
        drawRectOutline(pixels, width, height, x0 - ring, y0 - ring, w + 2 * ring, h + 2 * ring, ring, BORDER)
    }
    // The label, vertically centred on the box, left of it.
    val labelY = y0 + (h - 7 * labelScale) / 2
    drawText(pixels, width, height, LoginFormLayout.label(field), labelScale, (0.0469f * width).toInt(), labelY, LABEL_TEXT)
    // The value, windowed to the field's caret (M6
    // step 259) — or the password squares, windowed
    // the same way by count alone, never text. The
    // padding is width-proportional (8 px at 1024 wide).
    val padding = max(2, (8 * width + 512) / 1024)
    val valueY = y0 + (h - 7 * valueScale) / 2
    val maxChars = max(0, (w - 2 * padding) / (6 * valueScale))
    val window = loginFieldWindow(
        if (field == LoginFormField.PASSWORD) state.password else value ?: "",
        state.cursorOf(field),
        maxChars,
    )
    if (field == LoginFormField.PASSWORD) {
        drawPasswordMask(pixels, width, height, window.shown.length, valueScale, x0 + padding, valueY, VALUE_TEXT)
    } else if (window.shown.isNotEmpty()) {
        drawText(pixels, width, height, window.shown.uppercase(), valueScale, x0 + padding, valueY, VALUE_TEXT)
    }
    // The caret: a vertical bar at the caret's slot —
    // the keyboard's bar — drawn only on the focused
    // field, so five boxes never show five carets and
    // the wearer sees where typing lands next to the
    // focus ring. It draws even for an empty value.
    if (isFocused) {
        val caretX = x0 + padding + window.caretSlot * 6 * valueScale
        fillRect(pixels, width, height, caretX, valueY, max(2, valueScale), 7 * valueScale, VALUE_TEXT)
    }
}

private fun drawCheckbox(
    pixels: ByteArray, width: Int, height: Int,
    state: LoginFormState, field: LoginFormField, checked: Boolean, labelScale: Int,
) {
    val rect = LoginFormLayout.rect(field)
    val (x0, y0, w, h) = rectPx(rect, width, height)
    val isHovered = hovered(state, field)
    val isFocused = state.focused == field
    fillRect(pixels, width, height, x0, y0, w, h, if (isHovered) BOX_FILL_HOVER else BOX_FILL)
    drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(1, height), BOX_BORDER)
    if (isHovered) {
        drawRectOutline(pixels, width, height, x0, y0, w, h, pxScale(2, height), HOVER_OUTLINE)
    }
    if (isFocused) {
        val ring = pxScale(3, height)
        drawRectOutline(pixels, width, height, x0 - ring, y0 - ring, w + 2 * ring, h + 2 * ring, ring, BORDER)
    }
    if (checked) {
        // A teal X inside the box.
        val inset = pxScale(5, height)
        val thick = pxScale(2, height)
        val inner = minOf(w, h) - 2 * inset
        for (i in 0 until inner) {
            fillRect(pixels, width, height, x0 + inset + i, y0 + inset + i, thick, thick, BORDER)
            fillRect(pixels, width, height, x0 + inset + inner - 1 - i, y0 + inset + i, thick, thick, BORDER)
        }
    }
    val labelX = if (field == LoginFormField.TOS) (0.0859f * width).toInt() else (0.5469f * width).toInt()
    val labelY = y0 + (h - 7 * labelScale) / 2
    drawText(pixels, width, height, LoginFormLayout.label(field), labelScale, labelX, labelY, LABEL_TEXT)
}

private fun drawButton(
    pixels: ByteArray, width: Int, height: Int,
    state: LoginFormState, textScale: Int,
) {
    val rect = LoginFormLayout.loginButton
    val (x0, y0, w, h) = rectPx(rect, width, height)
    val isHovered = hovered(state, LoginFormField.LOGIN)
    val isFocused = state.focused == LoginFormField.LOGIN
    val fill = when {
        state.loggingIn -> BUTTON_FILL_BUSY
        isHovered -> BUTTON_FILL_HOVER
        else -> BUTTON_FILL
    }
    fillRect(pixels, width, height, x0, y0, w, h, fill)
    if (isFocused) {
        val ring = pxScale(3, height)
        drawRectOutline(pixels, width, height, x0 - ring, y0 - ring, w + 2 * ring, h + 2 * ring, ring, TITLE_TEXT)
    }
    val text = if (state.loggingIn) "LOGGING IN" else "LOG IN"
    val textY = y0 + (h - 7 * textScale) / 2
    drawTextCentred(pixels, width, height, text, textScale, x0 + w / 2, textY, BUTTON_TEXT)
}

/** The CAPTURE button (M5 step 4): the small teal button top-right that opens the capture view. */
private fun drawCaptureButton(
    pixels: ByteArray, width: Int, height: Int,
    state: LoginFormState, textScale: Int,
) {
    val rect = LoginFormLayout.captureButton
    val (x0, y0, w, h) = rectPx(rect, width, height)
    val isHovered = hovered(state, LoginFormField.CAPTURE)
    val isFocused = state.focused == LoginFormField.CAPTURE
    fillRect(pixels, width, height, x0, y0, w, h, if (isHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (isFocused) {
        val ring = pxScale(3, height)
        drawRectOutline(pixels, width, height, x0 - ring, y0 - ring, w + 2 * ring, h + 2 * ring, ring, TITLE_TEXT)
    }
    val textY = y0 + (h - 7 * textScale) / 2
    drawTextCentred(pixels, width, height, "CAPTURE", textScale, x0 + w / 2, textY, BUTTON_TEXT)
}

/** The SOUND button (M6 step 183): the small teal button top-left, right of ACCOUNTS, that opens the sound view. */
private fun drawSoundButton(
    pixels: ByteArray, width: Int, height: Int,
    state: LoginFormState, textScale: Int,
) {
    val rect = LoginFormLayout.soundButton
    val (x0, y0, w, h) = rectPx(rect, width, height)
    val isHovered = hovered(state, LoginFormField.SOUND)
    val isFocused = state.focused == LoginFormField.SOUND
    fillRect(pixels, width, height, x0, y0, w, h, if (isHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (isFocused) {
        val ring = pxScale(3, height)
        drawRectOutline(pixels, width, height, x0 - ring, y0 - ring, w + 2 * ring, h + 2 * ring, ring, TITLE_TEXT)
    }
    val textY = y0 + (h - 7 * textScale) / 2
    drawTextCentred(pixels, width, height, "SOUND", textScale, x0 + w / 2, textY, BUTTON_TEXT)
}

/** The ACCOUNTS button (M6 step 165): the small teal button top-left that opens the saved-accounts picker. */
private fun drawAccountsButton(
    pixels: ByteArray, width: Int, height: Int,
    state: LoginFormState, textScale: Int,
) {
    val rect = LoginFormLayout.accountsButton
    val (x0, y0, w, h) = rectPx(rect, width, height)
    val isHovered = hovered(state, LoginFormField.ACCOUNTS)
    val isFocused = state.focused == LoginFormField.ACCOUNTS
    fillRect(pixels, width, height, x0, y0, w, h, if (isHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (isFocused) {
        val ring = pxScale(3, height)
        drawRectOutline(pixels, width, height, x0 - ring, y0 - ring, w + 2 * ring, h + 2 * ring, ring, TITLE_TEXT)
    }
    val textY = y0 + (h - 7 * textScale) / 2
    drawTextCentred(pixels, width, height, "ACCOUNTS", textScale, x0 + w / 2, textY, BUTTON_TEXT)
}

