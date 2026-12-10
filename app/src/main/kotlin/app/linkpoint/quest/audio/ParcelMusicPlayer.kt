package app.linkpoint.quest.audio

import app.linkpoint.quest.xr.ParcelMusicPlan
import app.linkpoint.quest.xr.ParcelStreamPlan

/**
 * M6 parity, step 185 — the parcel music player from VR
 * (docs/M6-PARCEL-MUSIC.md).
 *
 * The shell's parcel audio: two [StreamPlayer]s (the
 * flat viewer's ported stream player) — music (the
 * parcel's music stream URL) and media (the parcel
 * media when it is audio-only) — driven by the pure
 * [ParcelMusicPlan] the activity computes each frame
 * from the region connect's parcel feed. The flat
 * viewer's `ParcelAudioPlayer` is one class with the
 * same two players; this is its shape without the
 * StateFlow combine, because the shell feeds it from
 * the activity's volatiles instead of flows.
 *
 * Main thread only (MediaPlayer's own rule — the
 * activity creates it on the UI thread and applies
 * plans there). The status words are volatile: the
 * frame loop reads them for the MUSIC row while the
 * MediaPlayer callbacks write them. Everything here
 * is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
class ParcelMusicPlayer {
    @Volatile var musicStatus: StreamStatus = StreamStatus.IDLE
        private set
    @Volatile var musicMessage: String? = null
        private set
    @Volatile var mediaStatus: StreamStatus = StreamStatus.IDLE
        private set
    @Volatile var mediaMessage: String? = null
        private set

    private val music = StreamPlayer { s, m -> musicStatus = s; musicMessage = m }
    private val media = StreamPlayer { s, m -> mediaStatus = s; mediaMessage = m }

    /** Applies one pure plan: each stream takes its URL / play / loop / volume, the media seeking once when due. */
    fun apply(plan: ParcelMusicPlan) {
        applyStream(music, plan.music)
        applyStream(media, plan.media)
        plan.mediaSeekMs?.let { media.seekTo(it) }
    }

    private fun applyStream(player: StreamPlayer, stream: ParcelStreamPlan) {
        player.update(stream.url, stream.play, stream.loop, stream.volume)
    }

    /** Stops both streams at once, keeping the players — the region-change / fresh-login / Exit VR shape. */
    fun stop() {
        music.update(null, false, false, 0f)
        media.update(null, false, false, 0f)
    }

    /** Releases both players — onDestroy only. */
    fun release() {
        music.release()
        media.release()
    }
}
