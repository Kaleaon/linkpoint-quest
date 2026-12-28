package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.VOLUME_STREAM_MUSIC
import app.linkpoint.quest.audio.VOLUME_USAGE_GAME
import app.linkpoint.quest.audio.VOLUME_USAGE_MEDIA
import app.linkpoint.quest.audio.volumeStreamForUsage
import app.linkpoint.quest.audio.volumeStreamPercent
import app.linkpoint.quest.audio.volumeStreamWord
import java.io.File

/**
 * ProbeHarness section 978 (M6 step 924)
 * lives in its own file, like sections
 * 332-977. UNVERIFIED-ON-DEVICE.
 *
 * Survey: every sounding surface plays
 * on STREAM_MUSIC (parcel/media
 * USAGE_MEDIA, SoundPool USAGE_GAME)
 * but nothing set volumeControlStream,
 * so hardware volume keys kept the
 * platform-default ring target, and
 * headset volume at zero was
 * indistinguishable from sound
 * settings at zero. Fix: one standing
 * STREAM_MUSIC claim at create +
 * system volume word on the flat
 * status line. Shell-owned, no SEAM,
 * no wire. Docs:
 * docs/M6-AUDIO-VOLUME-STREAM.md.
 */
internal fun volumeStreamChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val backend = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/AndroidSoundBackend.kt",
    )
    val streamPlayer = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/StreamPlayer.kt",
    )
    val decoder = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/media/AndroidMediaDecoderSource.kt",
    )

    // --- 978. M6, volume stream,
    // step 924 (docs/M6-AUDIO-VOLUME-STREAM.md).
    check("volume stream: doc exists") {
        File(seed, "docs/M6-AUDIO-VOLUME-STREAM.md")
            .exists()
    }
    check("volume stream: shell usages route to music") {
        VOLUME_STREAM_MUSIC == 3 &&
            volumeStreamForUsage(VOLUME_USAGE_MEDIA) ==
            VOLUME_STREAM_MUSIC &&
            volumeStreamForUsage(VOLUME_USAGE_GAME) ==
            VOLUME_STREAM_MUSIC &&
            // A usage this viewer never sounds
            // on answers null, never a guess.
            volumeStreamForUsage(0) == null &&
            volumeStreamForUsage(4) == null &&
            volumeStreamForUsage(-1) == null
    }
    check("volume stream: surfaces carry those usages") {
        streamPlayer.contains("USAGE_MEDIA") &&
            decoder.contains("USAGE_MEDIA") &&
            backend.contains("USAGE_GAME")
    }
    check("volume stream: percent clamps and rounds") {
        volumeStreamPercent(0, 15) == 0 &&
            volumeStreamPercent(15, 15) == 100 &&
            volumeStreamPercent(3, 15) == 20 &&
            // Past either end is dust.
            volumeStreamPercent(99, 15) == 100 &&
            volumeStreamPercent(-2, 15) == 0 &&
            volumeStreamPercent(1, 3) == 33 &&
            volumeStreamPercent(2, 3) == 67
    }
    check("volume stream: unanswerable range is null") {
        volumeStreamPercent(0, 0) == null &&
            volumeStreamPercent(5, -1) == null
    }
    check("volume stream: word names muted and unknown") {
        volumeStreamWord(0, 15) == "muted" &&
            volumeStreamWord(15, 15) == "100%" &&
            volumeStreamWord(3, 15) == "20%" &&
            volumeStreamWord(0, 0) == "unknown"
    }
    check("volume stream: claimed once at create") {
        activity.split(
            "volumeControlStream = " +
                "AudioManager.STREAM_MUSIC",
        ).size - 1 == 1 &&
            // Inside onCreate, before the
            // login binding stands up.
            activity.substringAfter(
                "override fun onCreate(",
            ).let { create ->
                create.indexOf(
                    "volumeControlStream",
                ) in 0 until
                    create.indexOf("coreLogin =")
            }
    }
    check("volume stream: no other stream claimed") {
        !activity.contains("STREAM_RING") &&
            !activity.contains("STREAM_ALARM") &&
            !activity.contains("STREAM_NOTIFICATION") &&
            !activity.contains("setStreamVolume")
    }
    check("volume stream: status line reads it live") {
        activity.contains("\"Volume: \" +") &&
            activity.contains("systemVolumeWord()") &&
            activity.contains(
                "am.getStreamVolume(",
            ) &&
            activity.contains(
                "am.getStreamMaxVolume(",
            ) &&
            // A refused read is unknown,
            // never a guessed percent.
            activity.substringAfter(
                "private fun systemVolumeWord()",
            ).contains("\"unknown\"")
    }
    check("volume stream: settings gains untouched") {
        // Step 183 per-surface gains stay
        // gains under the system stream;
        // this step adds no second knob.
        !activity.contains("adjustStreamVolume")
    }
    batteryStateChecks(seed)
}
