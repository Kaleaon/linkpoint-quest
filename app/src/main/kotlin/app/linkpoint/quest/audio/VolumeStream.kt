package app.linkpoint.quest.audio

/**
 * M6 step 924 — the volume-stream
 * contract, pure decision half
 * (docs/M6-AUDIO-VOLUME-STREAM.md).
 *
 * Every sounding surface in the
 * shell plays on the music stream:
 * parcel streams and object-media
 * decoders carry USAGE_MEDIA, the
 * SoundPool world/preview sounds
 * carry USAGE_GAME, and Android
 * routes both usages to
 * STREAM_MUSIC. But nothing ever
 * told the activity that, so the
 * hardware volume keys kept the
 * platform default target (the ring
 * stream) — pressing volume up on
 * the headset or a paired keyboard
 * while parcel music played could
 * move a stream nothing in the
 * viewer sounds on, and the wearer
 * had no word of the system volume
 * at all: headset volume at zero
 * read exactly like sound settings
 * at zero, though the two are
 * different knobs.
 *
 * The fix is one standing claim,
 * made at create and never moved:
 * the volume keys target
 * STREAM_MUSIC whether or not
 * anything is sounding right now,
 * so the wearer can set the level
 * before login, while silent, or
 * mid-stream and it is always the
 * stream the viewer will sound on.
 * The in-viewer sound/music volumes
 * (step 183) stay what they were —
 * per-surface gains under the system
 * stream, never a second system
 * volume.
 *
 * The flat status line also names
 * the system volume it read, so a
 * silent headset is diagnosable at
 * the login form. A read that cannot
 * answer (no stream range) reads
 * "unknown", never a guessed
 * percent; zero reads "muted",
 * because that is the word that
 * explains the silence.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** AudioManager.STREAM_MUSIC, mirrored. */
const val VOLUME_STREAM_MUSIC: Int = 3

/** AudioAttributes.USAGE_MEDIA, mirrored. */
const val VOLUME_USAGE_MEDIA: Int = 1

/** AudioAttributes.USAGE_GAME, mirrored. */
const val VOLUME_USAGE_GAME: Int = 14

/**
 * The stream Android routes one
 * playback usage to, for the usages
 * this shell sounds on. MEDIA and
 * GAME both land on STREAM_MUSIC;
 * anything else is not a surface
 * this viewer plays, and answers
 * null rather than a guessed stream.
 */
fun volumeStreamForUsage(usage: Int): Int? =
    when (usage) {
        VOLUME_USAGE_MEDIA,
        VOLUME_USAGE_GAME -> VOLUME_STREAM_MUSIC
        else -> null
    }

/**
 * The system volume as a percent of
 * the stream's range, or null when
 * the range cannot answer (max at
 * or below zero). The index clamps
 * into the range — a platform read
 * past either end is dust, not a
 * percent over 100 or under 0.
 */
fun volumeStreamPercent(
    index: Int,
    maxIndex: Int,
): Int? {
    if (maxIndex <= 0) return null
    val clamped = index.coerceIn(0, maxIndex)
    return (clamped * 100 + maxIndex / 2) / maxIndex
}

/**
 * The flat status line's volume
 * word: "unknown" when the read
 * could not answer, "muted" at
 * zero (the word that explains a
 * silent headset), the percent
 * otherwise.
 */
fun volumeStreamWord(
    index: Int,
    maxIndex: Int,
): String =
    when (val percent = volumeStreamPercent(index, maxIndex)) {
        null -> "unknown"
        0 -> "muted"
        else -> "$percent%"
    }
