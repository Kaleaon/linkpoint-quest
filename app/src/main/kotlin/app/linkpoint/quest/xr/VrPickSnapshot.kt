package app.linkpoint.quest.xr

import app.linkpoint.core.model.AvatarPickDetail
import java.util.UUID

/**
 * M6 parity, step 383 — a pick's snapshot picture
 * from its profile detail
 * (docs/M6-PICK-TELEPORT-SNAPSHOT.md).
 *
 * Pure Kotlin, no Android imports: the follow-up
 * steps 381-382 named. The pick record already
 * carries the snapshot's asset id (`snapshotId`) —
 * step 381 decoded it and deliberately did not
 * render it ("an id is not a picture"). This step
 * shows the picture: SNAPSHOT on the pick detail
 * opens the texture preview's own panel + renderer
 * (step 180, the snapshot preview's panel since step
 * 187) over the profile, fetched over the region's
 * `GetTexture` capability through the trunk's
 * `TextureFetcher` — the classified snapshot's tick
 * (step 361: request once, the fetcher dedups, peek
 * each frame), so the picture lands the frame it
 * decodes and a failed fetch reads "COULD NOT LOAD",
 * retrying on reopen. BACK returns to the pick
 * detail standing; closing the detail, the profile,
 * or a fresh login clears the picture with it. No
 * new wire, no trunk change: GetTexture serves an
 * asset by id, and the pick's snapshot id is that
 * id.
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
 *   that never arrives never shows another pick's
 *   picture. The fit is the texture preview's own,
 *   never stretched.
 * - The title is the pick's own name, or "SNAPSHOT"
 *   when the grid sent none — never a made-up name.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The status line when SNAPSHOT is tapped before the pick record has answered. */
const val PICK_SNAPSHOT_STATUS_NO_DETAIL: String = "NO DETAIL YET"

/** The status line when the pick record carries no snapshot picture. */
const val PICK_SNAPSHOT_STATUS_NO_SNAPSHOT: String = "NO SNAPSHOT"

/**
 * Why [detail]'s snapshot cannot be shown, or null
 * when it can — the first miss in field order (no
 * record, then no picture), the teleport refusal
 * discipline. A null detail is the ask still out or
 * aged out; it never reads as a picture.
 */
fun pickSnapshotRefusal(detail: AvatarPickDetail?): String? {
    if (detail == null) return PICK_SNAPSHOT_STATUS_NO_DETAIL
    if (detail.snapshotId == UUID(0L, 0L)) {
        return PICK_SNAPSHOT_STATUS_NO_SNAPSHOT
    }
    return null
}

/**
 * The snapshot asset id [detail] names, or null when
 * it names none ([pickSnapshotRefusal] says why). A
 * null never means "fetch something near" — nothing
 * is requested.
 */
fun pickSnapshotId(detail: AvatarPickDetail?): UUID? =
    if (pickSnapshotRefusal(detail) == null) detail?.snapshotId else null

/**
 * The snapshot view's title: the pick's own name as
 * sent, or "SNAPSHOT" when the grid sent none (or no
 * record has answered) — the snapshot preview's
 * blank-name rule.
 */
fun pickSnapshotTitle(detail: AvatarPickDetail?): String =
    detail?.name?.ifBlank { "SNAPSHOT" } ?: "SNAPSHOT"
