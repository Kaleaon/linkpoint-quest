package app.linkpoint.quest.xr

import app.linkpoint.core.model.AvatarClassifiedDetail
import java.util.UUID

/**
 * M6 parity, step 361 — a classified's snapshot
 * picture from its detail (docs/M6-CLASSIFIEDS-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the follow-up steps
 * 359-360 named. The detail record already carries the
 * snapshot's asset id (`snapshotId`) — step 359 decoded
 * it and deliberately did not render it ("an id is not
 * a picture"). This step shows the picture: SNAPSHOT on
 * the detail view opens the texture preview's own panel
 * + renderer (step 180, the snapshot preview's panel
 * since step 187) over the detail, fetched over the
 * region's `GetTexture` capability through the trunk's
 * `TextureFetcher` — the profile picture's tick
 * (request once, the fetcher dedups, peek each frame),
 * so the picture lands the frame it decodes and a
 * failed fetch reads "COULD NOT LOAD", retrying on
 * reopen. BACK returns to the detail with its page and
 * status standing; closing the detail, the search, or
 * a fresh login clears the picture with it. No new
 * wire, no trunk change: GetTexture serves an asset by
 * id, and the classified's snapshot id is that id.
 *
 * Honesty rules, all harness-checked:
 * - No detail answered yet refuses "NO DETAIL YET" —
 *   there is no record, so there is no snapshot id to
 *   fetch, and nothing opens.
 * - A record whose snapshot id is the null UUID
 *   refuses "NO SNAPSHOT": the grid sent no picture,
 *   and the null id is never fetched as if it were
 *   one.
 * - The picture is the fetched asset, never a
 *   placeholder: LOADING... until the decode lands,
 *   COULD NOT LOAD when the fetch fails — a snapshot
 *   that never arrives never shows another
 *   classified's picture. The fit is the texture
 *   preview's own, never stretched.
 * - The title is the classified's own name, or
 *   "SNAPSHOT" when the grid sent none — never a
 *   made-up name.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The status line when SNAPSHOT is tapped before the detail record has answered. */
const val CLASSIFIED_SNAPSHOT_STATUS_NO_DETAIL: String = "NO DETAIL YET"

/** The status line when the detail record carries no snapshot picture. */
const val CLASSIFIED_SNAPSHOT_STATUS_NO_SNAPSHOT: String = "NO SNAPSHOT"

/**
 * Why [detail]'s snapshot cannot be shown, or null
 * when it can — the first miss in field order (no
 * record, then no picture), the teleport refusal
 * discipline. A null detail is the ask still out or
 * aged out; it never reads as a picture.
 */
fun classifiedSnapshotRefusal(detail: AvatarClassifiedDetail?): String? {
    if (detail == null) return CLASSIFIED_SNAPSHOT_STATUS_NO_DETAIL
    if (detail.snapshotId == UUID(0L, 0L)) {
        return CLASSIFIED_SNAPSHOT_STATUS_NO_SNAPSHOT
    }
    return null
}

/**
 * The snapshot asset id [detail] names, or null when
 * it names none ([classifiedSnapshotRefusal] says
 * why). A null never means "fetch something near" —
 * nothing is requested.
 */
fun classifiedSnapshotId(detail: AvatarClassifiedDetail?): UUID? =
    if (classifiedSnapshotRefusal(detail) == null) detail?.snapshotId else null

/**
 * The snapshot view's title: the classified's own
 * name as sent, or "SNAPSHOT" when the grid sent none
 * (or no record has answered) — the snapshot
 * preview's blank-name rule.
 */
fun classifiedSnapshotTitle(detail: AvatarClassifiedDetail?): String =
    detail?.name?.ifBlank { "SNAPSHOT" } ?: "SNAPSHOT"
