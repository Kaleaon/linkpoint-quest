package app.linkpoint.quest.xr

/**
 * M6 parity, step 86 — editing our own profile's about text
 * from VR (docs/M6-OWN-PROFILE-EDIT.md) — and step 87, the
 * profile URL the same way (docs/M6-OWN-PROFILE-URL.md) —
 * and step 98, the first-life about text the same way
 * (docs/M6-OWN-PROFILE-FIRST-LIFE.md) — and step 99, the
 * publish flags the same way
 * (docs/M6-OWN-PROFILE-PUBLISH-FLAGS.md): the two booleans
 * the reply's Flags word carries — allow-publish (bit 0) and
 * mature-publish (bit 1) — become two one-tap toggles
 * flanking BACK on the profile view, the group-notice
 * toggle's shape (M6, step 64): one tap flips the flag and
 * sends the same AvatarPropertiesUpdate carrying the whole
 * record back, the record following the send.
 *
 * Pure Kotlin, no Android imports: the wearer opens their
 * own profile — a group member list names them like any
 * other member, so the member detail's PROFILE button (M6,
 * step 67) opens it — and EDIT ABOUT lets them rewrite the
 * about text the grid shows for them, EDIT URL the profile
 * URL, and — while the first-life tab shows (M6, step 97)
 * — EDIT 1ST LIFE the first-life about text. The edit is the dataserver's AvatarPropertiesUpdate
 * (Low 174), the write the flat viewer owns and VR only read
 * until now: the trunk's `Messages.avatarPropertiesUpdate`
 * builder already carried it, and it is verified field-for-field
 * against Lumiya's `AvatarPropertiesUpdate.PackPayload` — AgentData,
 * then ImageID, FLImageID, AboutText as str2, FLAboutText
 * as str1, AllowPublish, MaturePublish, ProfileURL as str1,
 * reliable — so no trunk change rides the send itself.
 *
 * The send carries the whole record back, never just the
 * edited field: the cached entry's image id, first-life image id,
 * first-life about text and profile URL ride unchanged, and
 * the publish flags ride as the reply's Flags word read
 * them — bit 0 allow-publish, bit 1 mature-publish, the way
 * Lumiya's own about-edit fragment reads them — so an edit
 * can never flip a publish choice the wearer never touched,
 * and can never zero a first-life picture or text the shell
 * never shows. That is why the reply's FL fields are carried
 * now (the trunk used to discard them): the edit needs them
 * even though the panel never draws them.
 *
 * Each arm is the role-description edit's shape (M6, step
 * 75): the first tap latches and opens the VR keyboard
 * prefilled with the current value; DONE leaves the draft
 * standing so the wearer sees the new value before the
 * second tap sends it. A blank draft is a real edit (it
 * clears the field), never a refusal; only an unchanged
 * draft is refused. The draft is trimmed to the wire's
 * field cap as it is typed, so the value the wearer sees
 * is the value the grid gets.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The about text's wire cap — the update's AboutText is a Variable 2 field, 4096 in the builder. */
const val OWN_PROFILE_ABOUT_MAX_LENGTH: Int = 4096

/** The profile URL's wire cap — the update's ProfileURL is a Variable 1 field, 254 in the builder. */
const val OWN_PROFILE_URL_MAX_LENGTH: Int = 254

/**
 * The first-life about text's wire cap — the update's
 * FLAboutText is a Variable 1 field, 254 in the builder
 * (M6, step 98) — unlike the profile about, which is a
 * Variable 2 field at 4096. The first-life text is a short
 * line by the grid's own shape, so the keyboard trims the
 * draft to this cap as it is typed, like the URL's.
 */
const val OWN_PROFILE_FIRST_LIFE_ABOUT_MAX_LENGTH: Int = 254

/**
 * The publish-flags bits on the AvatarPropertiesReply
 * Flags word: bit 0 allow-publish, bit 1 mature-publish —
 * Lumiya's about-edit fragment (`UserAboutTextEditFragment`)
 * reads `Flags & 0x1` for AllowPublish and `Flags & 0x2`
 * for MaturePublish before it sends the update.
 */
const val PROFILE_FLAGS_ALLOW_PUBLISH: Long = 1L
const val PROFILE_FLAGS_MATURE_PUBLISH: Long = 2L

/** The reply's Flags word as the update's AllowPublish — bit 0, other bits ignored. */
fun allowPublishOf(flags: Long): Boolean = flags and PROFILE_FLAGS_ALLOW_PUBLISH != 0L

/** The reply's Flags word as the update's MaturePublish — bit 1, other bits ignored. */
fun maturePublishOf(flags: Long): Boolean = flags and PROFILE_FLAGS_MATURE_PUBLISH != 0L

/**
 * The Flags word with allow-publish set or cleared (M6,
 * step 99): bit 0 follows [allowPublish], every other bit
 * stands — a toggle of one flag can never flip the other,
 * or any bit the reply carried that the shell never names.
 */
fun flagsWithAllowPublish(flags: Long, allowPublish: Boolean): Long =
    if (allowPublish) flags or PROFILE_FLAGS_ALLOW_PUBLISH
    else flags and PROFILE_FLAGS_ALLOW_PUBLISH.inv()

/**
 * The Flags word with mature-publish set or cleared (M6,
 * step 99): bit 1 follows [maturePublish], every other bit
 * stands — the allow bit's mirror.
 */
fun flagsWithMaturePublish(flags: Long, maturePublish: Boolean): Long =
    if (maturePublish) flags or PROFILE_FLAGS_MATURE_PUBLISH
    else flags and PROFILE_FLAGS_MATURE_PUBLISH.inv()

/**
 * Whether the profile view shows the publish toggles (M6,
 * step 99 — docs/M6-OWN-PROFILE-PUBLISH-FLAGS.md): exactly
 * while the profile has a record on show ([entry] non-null)
 * and is the wearer's own ([isOwn]) — a peer's publish
 * choices are theirs, never ours to flip, and a profile
 * with no record has no flags to show. The toggles flank
 * BACK on the BACK row, so they draw on both tabs — the
 * flags are the profile's, not the tab's.
 */
fun profilePublishTogglesVisible(entry: ProfileEntry?, isOwn: Boolean): Boolean =
    entry != null && isOwn

/**
 * The PUBLISH toggle's label (M6, step 99): the flag's
 * state in words, so the button reads as its own
 * confirmation — "PUBLISH: ON" is 11 chars, "PUBLISH: OFF"
 * 12, both fitting the toggle's rect at value type.
 */
fun publishToggleLabel(allowPublish: Boolean): String =
    if (allowPublish) "PUBLISH: ON" else "PUBLISH: OFF"

/**
 * The MATURE toggle's label (M6, step 99): the flag's
 * state in words — "MATURE: ON" is 10 chars, "MATURE: OFF"
 * 11, both fitting the toggle's rect at value type.
 */
fun matureToggleLabel(maturePublish: Boolean): String =
    if (maturePublish) "MATURE: ON" else "MATURE: OFF"

/**
 * Refuse an about edit that changes nothing — the grid's
 * record already reads this way, so there is nothing to
 * send. A blank draft is a real edit (it clears the about),
 * never a refusal; an over-long draft is the caller's to
 * trim (the activity trims as typed), never a refusal here.
 */
fun validateOwnAbout(entry: ProfileEntry, draft: String): String? =
    if (draft == entry.aboutText) "ABOUT UNCHANGED" else null

/**
 * Refuse a profile-URL edit that changes nothing — the
 * grid's record already reads this way, so there is nothing
 * to send. A blank draft is a real edit (it clears the URL),
 * never a refusal; an over-long draft is the caller's to
 * trim (the activity trims as typed), never a refusal here.
 * The comparison is exact, not normalised: a URL that
 * differs only by a trailing slash is a different URL to
 * the grid, so it sends.
 */
fun validateOwnUrl(entry: ProfileEntry, draft: String): String? =
    if (draft == entry.profileUrl) "URL UNCHANGED" else null

/**
 * Refuse a first-life about edit that changes nothing (M6,
 * step 98) — the grid's record already reads this way, so
 * there is nothing to send. A blank draft is a real edit (it
 * clears the first-life about), never a refusal; an over-long
 * draft is the caller's to trim (the activity trims as typed),
 * never a refusal here. The comparison is exact, like the
 * URL's: the first-life text is a str1 field, and the grid
 * compares what it receives.
 */
fun validateOwnFirstLifeAbout(entry: ProfileEntry, draft: String): String? =
    if (draft == entry.flAboutText) "1ST LIFE UNCHANGED" else null
