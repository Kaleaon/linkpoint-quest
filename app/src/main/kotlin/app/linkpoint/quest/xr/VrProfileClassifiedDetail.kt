package app.linkpoint.quest.xr

import app.linkpoint.core.model.AvatarClassifiedDetail

/**
 * M6 parity, step 382 — one profile classified in
 * full (docs/M6-PROFILE-CLASSIFIED-DETAIL.md).
 *
 * Pure Kotlin, no Android imports: the piece step
 * 381 named. Step 380's classifieds list was
 * read-only — a classified's name stood numbered in
 * the ABOUT block and tapping it did nothing; the
 * standing classified detail (step 359,
 * VrClassifiedDetail) was tied to the classifieds
 * search view. Survey, verified in code: the model
 * (AvatarClassifiedDetail), the ask
 * (RegionConnect.requestClassifiedInfo,
 * ClassifiedInfoRequest Low 43), the reply dispatch
 * (Incoming.ClassifiedInfoReply Low 44 on the
 * onClassifiedInfo listener), the ask-in-flight
 * matching (ClassifiedDetailFetch /
 * classifiedDetailAnswers / classifiedDetailTimedOut,
 * the family's 15 s) and the field renderer
 * (classifiedDetailLines) all already stand — so
 * this step reuses them whole and adds only the
 * profile-side surface: the detail as a sub-state
 * of the classifieds tab on the resident-profile
 * panel, mirroring step 381's pick detail. No trunk
 * change rides this step and no SEAM entry is owed.
 *
 * The detail stands in the ABOUT block labelled
 * "CLASSIFIED:" under the same wrap, four-line
 * paging and filter; the edit band quarters into
 * BACK / TELEPORT / SNAPSHOT / REFRESH (step 384,
 * docs/M6-PROFILE-CLASSIFIED-TELEPORT-SNAPSHOT.md —
 * TELEPORT and SNAPSHOT reuse the standing pure
 * models of steps 360/361 whole). BACK returns
 * to the list; leaving the
 * classifieds tab, the profile or the login clears
 * the detail with it. The line-to-entry mapping is
 * step 381's profileListEntryAtLine, counted over
 * the drawn wrap, filter and page exactly as the
 * renderer draws them.
 *
 * Honesty rules, all harness-checked:
 * - The block is the standing renderer's lines
 *   whole (classifiedDetailLines): only fields the
 *   reply actually carries, as sent — blanks and
 *   non-finite coordinates read "-", the creator is
 *   the display-name cache's answer ("-" while
 *   unresolved, never a made-up name), the parcel
 *   and snapshot ids decoded but not rendered.
 * - A reply answers only the ask in flight, by its
 *   own classified id (classifiedDetailAnswers): a
 *   late reply for a closed or replaced detail —
 *   or for the search view's detail — drops instead
 *   of painting over the open one. An ask
 *   unanswered past the family's 15 s reads failed
 *   and clears; a failed re-ask keeps the standing
 *   detail on show.
 * - While the first ask is in flight with nothing
 *   standing the block reads "LOADING...", a failed
 *   ask with nothing standing "COULD NOT LOAD", and
 *   a standing detail wins over loading and failed
 *   alike (the profile refresh rule).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/**
 * The profile classified detail's block text (step
 * 382): what the ABOUT area reads while a
 * classified stands open over the classifieds tab
 * — the standing detail lines whole, riding the
 * about's wrap, paging and filter. [creatorName]
 * is the display-name cache's answer for the
 * record's creator, blank while unresolved (the
 * lines read it "-").
 */
fun profileClassifiedDetailBlockText(
    detail: AvatarClassifiedDetail?,
    creatorName: String,
    loading: Boolean,
    failed: Boolean,
): String = when {
    detail != null -> classifiedDetailLines(detail, creatorName)
        .joinToString("\n")
    loading -> "LOADING..."
    failed -> "COULD NOT LOAD"
    else -> ""
}
