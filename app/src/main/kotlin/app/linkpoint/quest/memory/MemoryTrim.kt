package app.linkpoint.quest.memory

/**
 * M6 step 921 — the OS memory-pressure
 * trim decision, pure half
 * (docs/M6-MEMORY-TRIM.md).
 *
 * The trunk fetchers already knew how to
 * shed: MeshFetcher, TextureFetcher and
 * MaterialFetcher each carry a
 * trimMemory() that drops completed
 * decoded entries while the disk cache
 * keeps the raw payloads, so a texture
 * or mesh still on screen re-decodes
 * without hitting the network. Nothing
 * ever called them. The activity
 * implemented neither onTrimMemory nor
 * onLowMemory, so when Horizon OS asked
 * for memory back the viewer held every
 * decoded pixel, mesh and material it
 * had ever fetched — and the platform's
 * next answer to that is killing the
 * process, dropping the wearer out of
 * the world mid-session.
 *
 * The level codes mirror
 * ComponentCallbacks2 so this half stays
 * pure and the harness needs no Android.
 * The answer is graded, not binary:
 * moderate running pressure sheds only
 * the decoded caches (the expensive,
 * re-decodable half); critical running
 * pressure, a hidden UI, or a cached
 * process sheds everything sheddable,
 * sound bytes and idle SoundPool samples
 * included. In-flight downloads and
 * remembered failures are never shed —
 * dropping a failure would re-hammer the
 * grid under exactly the pressure that
 * asked us to back off, and dropping an
 * in-flight entry orphans its waiter.
 * Scene state, chat, inventory and the
 * circuit are never shed: they are the
 * session, not a cache.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE. */
const val MEMORY_TRIM_RUNNING_MODERATE: Int = 5

/** ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW. */
const val MEMORY_TRIM_RUNNING_LOW: Int = 10

/** ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL. */
const val MEMORY_TRIM_RUNNING_CRITICAL: Int = 15

/** ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN. */
const val MEMORY_TRIM_UI_HIDDEN: Int = 20

/** ComponentCallbacks2.TRIM_MEMORY_BACKGROUND. */
const val MEMORY_TRIM_BACKGROUND: Int = 40

/** ComponentCallbacks2.TRIM_MEMORY_MODERATE. */
const val MEMORY_TRIM_MODERATE: Int = 60

/** ComponentCallbacks2.TRIM_MEMORY_COMPLETE. */
const val MEMORY_TRIM_COMPLETE: Int = 80

/** What the shell sheds on a trim level. */
enum class MemoryTrimAction {
    /** Leave every cache as it stands. */
    HOLD,

    /** Drop completed decoded entries; disk keeps the raw payloads. */
    SHED_DECODED,

    /** Decoded caches plus sound bytes and idle pool samples. */
    SHED_ALL,
}

/**
 * One trim level's answer. Thresholds,
 * not an exact-code table: a level the
 * platform adds between the known codes
 * sheds at least as much as the code
 * below it, never less. A non-positive
 * level is no request at all and holds.
 */
fun memoryTrimAction(level: Int): MemoryTrimAction = when {
    level >= MEMORY_TRIM_RUNNING_CRITICAL ->
        MemoryTrimAction.SHED_ALL
    level >= MEMORY_TRIM_RUNNING_MODERATE ->
        MemoryTrimAction.SHED_DECODED
    else -> MemoryTrimAction.HOLD
}

/**
 * The legacy onLowMemory callback has no
 * level; the platform sends it when the
 * process is about to be killed for
 * memory, so it sheds everything.
 */
fun memoryTrimLowMemoryAction(): MemoryTrimAction =
    MemoryTrimAction.SHED_ALL
