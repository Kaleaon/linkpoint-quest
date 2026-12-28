package app.linkpoint.quest.storage

/**
 * M6 step 928 — the device-storage
 * contract, pure decision half
 * (docs/M6-STORAGE-STATE.md).
 *
 * Steps 921–927 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save.
 * Storage was still unclaimed:
 * nothing read the usable space on
 * the volume the shell writes to.
 * A Quest's storage fills quietly —
 * other apps, captures, downloads —
 * and when it does, this viewer's
 * texture, mesh and cache writes
 * start failing with no word for
 * the cause: immersed, the wearer
 * sees a world that stops loading
 * detail, the same hole the
 * battery and thermal gauges
 * filled, for space instead of
 * charge or heat.
 *
 * The state surfaces, never gates:
 * the flat status line always names
 * it beside power save, with the
 * free space in human size (the
 * login form is where "how much
 * room is left on this headset?"
 * gets asked), and the in-world
 * line speaks only when space runs
 * low or critical — plenty free is
 * the normal state and a standing
 * word for it would bury the lines
 * that matter, the same rule the
 * network, battery, thermal and
 * power-save lines follow.
 *
 * Thresholds: LOW under 1 GiB free,
 * CRITICAL under 256 MiB. A busy
 * region's texture and mesh cache
 * working set is measured in
 * hundreds of megabytes, so under
 * a gigabyte the wearer should
 * hear about it while there is
 * still time to clear space between
 * sessions; under 256 MiB even one
 * region's fetches can start
 * failing mid-session, which is
 * the critical word. Both are
 * reporting thresholds only — tuned
 * on hardware if a real Quest shows
 * they speak too early or too late.
 *
 * Reporting only, honestly: this
 * step does not purge any cache,
 * refuse login, or tear the circuit
 * down when space runs out —
 * claiming a response the shell
 * does not make would be worse
 * than none, and deleting the
 * wearer's cached world unasked
 * would be worse still. The wearer
 * gets the word and can free space
 * themselves in Horizon OS
 * settings.
 *
 * An unread state (a refused or
 * failed read) reads unknown and
 * never alarms — the network,
 * battery, thermal and power-save
 * states' UNKNOWN discipline.
 * Unknown is not OK: a read that
 * could not answer is not evidence
 * there is room.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** Free space under this is CRITICAL: 256 MiB. */
const val STORAGE_CRITICAL_BYTES: Long =
    256L * 1024L * 1024L

/** Free space under this is LOW: 1 GiB. */
const val STORAGE_LOW_BYTES: Long =
    1024L * 1024L * 1024L

/** The storage state, as the shell classifies it. */
enum class StorageState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** Under 256 MiB free; writes can fail now. */
    CRITICAL,

    /** Under 1 GiB free; clear space soon. */
    LOW,

    /** 1 GiB or more free; the normal state. */
    OK,
}

/**
 * Classify one usable-space read.
 * Null — a refused or failed read —
 * and a negative value (no platform
 * reports one; a broken read must
 * not classify as full) are
 * UNKNOWN, never guessed at and
 * never alarmed on. Zero is a real
 * answer — a full volume — and
 * reads CRITICAL.
 */
fun storageState(
    usableBytes: Long?,
): StorageState = when {
    usableBytes == null || usableBytes < 0L ->
        StorageState.UNKNOWN
    usableBytes < STORAGE_CRITICAL_BYTES ->
        StorageState.CRITICAL
    usableBytes < STORAGE_LOW_BYTES ->
        StorageState.LOW
    else -> StorageState.OK
}

/** Whether the state earns the in-world word. */
fun storageIsWarning(
    state: StorageState,
): Boolean =
    state == StorageState.LOW ||
        state == StorageState.CRITICAL

/**
 * The flat status line's storage
 * word, always shown: "unknown"
 * when no read could answer,
 * otherwise the free space in
 * human size — "12.3 GB free",
 * "512 MB free". The size is
 * binary (the thresholds are), the
 * label the short one headsets
 * print. Tenths are built by hand
 * so no locale can turn the point
 * into a comma.
 */
fun storageStatusWord(
    state: StorageState,
    usableBytes: Long?,
): String {
    if (state == StorageState.UNKNOWN ||
        usableBytes == null || usableBytes < 0L
    ) {
        return "unknown"
    }
    val gib = 1024L * 1024L * 1024L
    val mib = 1024L * 1024L
    val kib = 1024L
    return when {
        usableBytes >= gib -> {
            val tenths = usableBytes * 10L / gib
            "${tenths / 10L}.${tenths % 10L} GB free"
        }
        usableBytes >= mib ->
            "${usableBytes / mib} MB free"
        usableBytes >= kib ->
            "${usableBytes / kib} KB free"
        else -> "$usableBytes B free"
    }
}

/**
 * The in-world status suffix: only
 * low or critical space speaks, and
 * critical says so. OK and UNKNOWN
 * say nothing.
 */
fun storageLoopLine(
    state: StorageState,
): String = when (state) {
    StorageState.CRITICAL -> " — STORAGE CRITICAL"
    StorageState.LOW -> " — STORAGE LOW"
    StorageState.UNKNOWN,
    StorageState.OK -> ""
}
