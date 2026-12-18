package app.linkpoint.quest.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import app.linkpoint.quest.xr.AudioStreamBuffering
import app.linkpoint.quest.xr.AudioStreamSeek
import app.linkpoint.quest.xr.AudioStreamSeekRequest
import app.linkpoint.quest.xr.audioStreamBuffering
import app.linkpoint.quest.xr.audioStreamCallbackStands
import app.linkpoint.quest.xr.audioStreamSeek
import app.linkpoint.quest.xr.audioStreamEnds
import app.linkpoint.quest.xr.audioStreamMayApply
import app.linkpoint.quest.xr.audioStreamMayConfigure
import app.linkpoint.quest.xr.audioStreamMayStart
import app.linkpoint.quest.xr.audioStreamOpenFailureReleases
import app.linkpoint.quest.xr.audioStreamReplay
import app.linkpoint.quest.xr.audioStreamRetry
import app.linkpoint.quest.xr.audioStreamErrorLog
import app.linkpoint.quest.xr.audioStreamOpenFailureLog
import app.linkpoint.quest.xr.audioStreamSeekFromEndedResumes
import app.linkpoint.quest.xr.audioStreamSeekRequest

enum class StreamStatus { IDLE, PREPARING, PLAYING, BUFFERING, SEEKING, PAUSED, ENDED, ERROR }

/**
 * One internet audio stream (or audio file) behind a [MediaPlayer]: give it the address and whether it should be playing and
 * it does the rest, including starting once the stream is ready. Use from the main thread only (MediaPlayer's own rule).
 * Not exercised on a device from the build environment.
 */
internal class StreamPlayer(private val onChange: (StreamStatus, String?) -> Unit) {
    private var player: MediaPlayer? = null
    private var url: String? = null
    private var prepared = false
    private var wantPlaying = false
    // M6 step 466: a non-looping stream that reached its end stands
    // ended; the per-frame plan must not restart it (docs/M6-AUDIO-STREAM-ENDED.md).
    private var ended = false
    // M6 step 467: a buffering stall stands BUFFERING, not
    // PLAYING through silence (docs/M6-AUDIO-STREAM-BUFFERING.md).
    private var buffering = false
    // M6 step 468: an in-flight seek stands SEEKING, not
    // PLAYING through silence (docs/M6-AUDIO-STREAM-SEEKING.md).
    private var seeking = false
    // M6 step 469: an errored stream retries only when play is
    // asked again, never on the standing want (docs/M6-AUDIO-STREAM-ERROR-RETRY.md).
    private var errored = false
    // M6 step 478: a seek asked before the
    // stream prepares (or while it stands
    // errored for the retry) is held here,
    // latest wins, and issued on prepared —
    // the plan asks each position once, so
    // dropping it desyncs the media for
    // good (docs/M6-AUDIO-STREAM-SEEK-BEFORE-PREPARED.md).
    private var pendingSeekMs: Int? = null
    // M6 step 485: a seek issued from the
    // ended state owes a resume — seekTo
    // does not start a completed player,
    // so seek-complete (or stall-end,
    // whichever stands last) re-applies
    // the want instead of only flipping
    // the word to PLAYING over silence
    // (docs/M6-AUDIO-STREAM-SEEK-FROM-ENDED.md).
    private var seekFromEnded = false
    private var status = StreamStatus.IDLE

    val positionMs: Int get() = if (prepared) player?.currentPosition ?: 0 else 0

    fun update(url: String?, play: Boolean, loop: Boolean, volume: Float) {
        if (url != this.url) {
            release()
            this.url = url
            if (!url.isNullOrBlank()) open(url)
        }
        if (audioStreamReplay(ended, wantPlaying, play)) ended = false
        if (audioStreamRetry(errored, wantPlaying, play)) {
            val address = url
            if (!address.isNullOrBlank()) {
                // M6 step 478: a held seek
                // survives the retry's reopen —
                // release() clears it with the
                // old player, so it is restored
                // onto the fresh one and issued
                // when that stream prepares.
                val held = pendingSeekMs
                release(); this.url = address; open(address); pendingSeekMs = held
            }
        }
        wantPlaying = play
        // M6 step 477: an errored player is
        // retained for the deliberate retry
        // but never configured again — loop
        // and volume on a player in the
        // Error state are outside
        // MediaPlayer's valid-state contract,
        // and a throw here is uncaught in
        // the per-frame plan
        // (docs/M6-AUDIO-STREAM-ERRORED-CONFIGURE.md).
        // The retry above reopened a fresh
        // player, which this same update
        // then configures.
        if (audioStreamMayConfigure(errored)) {
            player?.let { it.isLooping = loop; it.setVolume(volume, volume) }
        }
        apply()
    }

    fun seekTo(ms: Int) {
        // M6 step 478: the plan asks each
        // position once, so a seek the
        // stream cannot take yet is held
        // for prepared instead of dropped;
        // with no stream standing it is
        // dropped, never carried onto the
        // next address
        // (docs/M6-AUDIO-STREAM-SEEK-BEFORE-PREPARED.md).
        when (audioStreamSeekRequest(prepared, player != null || errored)) {
            AudioStreamSeekRequest.NOW -> { pendingSeekMs = null; seekNow(ms) }
            AudioStreamSeekRequest.HELD -> pendingSeekMs = ms.coerceAtLeast(0)
            AudioStreamSeekRequest.DROPPED -> Unit
        }
    }

    private fun seekNow(ms: Int) {
        if (prepared) {
            // A seek is a deliberate move: an ended stream may play from there.
            // Step 485: remember it began ended, so completion can resume it.
            if (ended) { seekFromEnded = true; ended = false; if (status == StreamStatus.ENDED) set(StreamStatus.PAUSED, null) }
            when (audioStreamSeek(false, wantPlaying, ended, buffering)) {
                AudioStreamSeek.SEEKS -> {
                    seeking = true
                    set(StreamStatus.SEEKING, null)
                }
                // M6 step 471: issued while paused, the seek
                // stands pending without the word
                // (docs/M6-AUDIO-STREAM-SEEK-PENDING.md).
                // M6 step 473: issued under a standing
                // stall, likewise pending — BUFFERING
                // keeps precedence
                // (docs/M6-AUDIO-STREAM-SEEK-UNDER-STALL.md).
                AudioStreamSeek.PENDING -> seeking = true
                AudioStreamSeek.RESUMES, AudioStreamSeek.IGNORED -> Unit
            }
            player?.seekTo(ms.coerceAtLeast(0))
        }
    }

    fun release() {
        player?.let { runCatching { it.reset() }; runCatching { it.release() } }
        player = null; prepared = false; url = null; ended = false; buffering = false; seeking = false; errored = false; pendingSeekMs = null; seekFromEnded = false
        set(StreamStatus.IDLE, null)
    }

    private fun open(address: String) {
        // M6 step 476: the created player is
        // remembered outside the try, so a
        // failed open can release it instead
        // of leaking it unreachable
        // (docs/M6-AUDIO-STREAM-OPEN-FAILURE-RELEASE.md).
        var created: MediaPlayer? = null
        try {
            val m = MediaPlayer().also { created = it }
            m.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            // M6 step 475: every listener
            // stands only for the player
            // still current — a replaced
            // player's queued callback must
            // not prepare, end, error, seek
            // or stall the stream that
            // replaced it
            // (docs/M6-AUDIO-STREAM-STALE-CALLBACK.md).
            m.setOnPreparedListener {
                if (callbackStands(m)) {
                    prepared = true
                    // M6 step 478: a seek held
                    // while preparing is issued
                    // now, through the same
                    // seeking/pending word a
                    // live seek stands; apply()
                    // after it cannot start
                    // against the standing seek.
                    pendingSeekMs?.let { pendingSeekMs = null; seekNow(it) }
                    apply()
                }
            }
            m.setOnCompletionListener {
                if (callbackStands(m) && audioStreamEnds(it.isLooping)) {
                    ended = true; buffering = false; seeking = false; seekFromEnded = false
                    set(StreamStatus.ENDED, null)
                }
            }
            m.setOnErrorListener { _, what, extra ->
                if (callbackStands(m)) {
                    // M6 step 487: codes only — the stream
                    // address is compare-only, never logged
                    // (docs/M6-AUDIO-STREAM-ADDRESS-LOG.md).
                    Log.w(TAG, audioStreamErrorLog(what, extra))
                    prepared = false; buffering = false; seeking = false; errored = true; seekFromEnded = false
                    set(StreamStatus.ERROR, "The stream could not be played (error $what)")
                }
                true
            }
            m.setOnSeekCompleteListener {
                if (!callbackStands(m) || !seeking) return@setOnSeekCompleteListener
                seeking = false
                when (audioStreamSeek(true, wantPlaying, ended)) {
                    AudioStreamSeek.RESUMES ->
                        // M6 step 485: a seek from
                        // the ended state resumes
                        // through apply — the
                        // completed player never
                        // started on seekTo. A
                        // standing stall holds the
                        // flag for its end instead.
                        if (audioStreamSeekFromEndedResumes(
                                seekFromEnded, wantPlaying, buffering, seeking,
                            )
                        ) {
                            seekFromEnded = false; apply()
                        } else {
                            set(if (buffering) StreamStatus.BUFFERING else StreamStatus.PLAYING, null)
                        }
                    AudioStreamSeek.SEEKS, AudioStreamSeek.PENDING,
                    AudioStreamSeek.IGNORED ->
                        // Unwanted: the PLAY that
                        // follows starts it — unless
                        // a stall still stands, whose
                        // end then owes the resume.
                        if (!buffering) seekFromEnded = false
                }
            }
            m.setOnInfoListener { _, what, _ ->
                if (!callbackStands(m)) return@setOnInfoListener true
                val started = when (what) {
                    MediaPlayer.MEDIA_INFO_BUFFERING_START -> true
                    MediaPlayer.MEDIA_INFO_BUFFERING_END -> false
                    else -> return@setOnInfoListener false
                }
                // M6 step 474: the rule is told
                // whether the stream is prepared
                // and errored — a stall before
                // prepared stands pending under
                // PREPARING, a stall after error
                // is ignored under ERROR
                // (docs/M6-AUDIO-STREAM-BUFFERING-UNPREPARED.md).
                when (audioStreamBuffering(started, wantPlaying, ended, prepared, errored)) {
                    AudioStreamBuffering.STALLS -> {
                        buffering = true
                        set(StreamStatus.BUFFERING, null)
                    }
                    // M6 step 472: a stall begun while
                    // paused stands pending without
                    // the word
                    // (docs/M6-AUDIO-STREAM-BUFFERING-PENDING.md).
                    // M6 step 474: likewise a stall
                    // begun before prepared.
                    AudioStreamBuffering.PENDING -> buffering = true
                    AudioStreamBuffering.RESUMES -> {
                        buffering = false
                        // M6 step 485: the stall
                        // was the last thing
                        // holding a seek-from-ended
                        // resume — apply starts it.
                        // A seek still standing
                        // keeps the flag for its
                        // completion instead.
                        if (audioStreamSeekFromEndedResumes(
                                seekFromEnded, wantPlaying, buffering, seeking,
                            )
                        ) {
                            seekFromEnded = false; apply()
                        } else {
                            if (!seeking) seekFromEnded = false
                            // Step 474: the word flips
                            // only once prepared — a
                            // pending stall ending
                            // before prepared leaves
                            // PREPARING standing.
                            if (wantPlaying && prepared && !seeking && status == StreamStatus.BUFFERING) {
                                set(StreamStatus.PLAYING, null)
                            }
                        }
                    }
                    AudioStreamBuffering.IGNORED -> Unit
                }
                true
            }
            m.setDataSource(address)
            player = m
            set(StreamStatus.PREPARING, null)
            m.prepareAsync()
        } catch (e: Exception) {
            // M6 step 487: neither the address nor the
            // exception text (which can carry it) is
            // logged or surfaced.
            Log.w(TAG, audioStreamOpenFailureLog())
            // M6 step 476: release the player
            // this open created — player
            // stands null below, so nothing
            // else could ever reach it — and
            // stand the error listener's state.
            if (audioStreamOpenFailureReleases(created != null)) {
                created?.let { runCatching { it.reset() }; runCatching { it.release() } }
            }
            player = null; prepared = false; buffering = false; seeking = false; errored = true; seekFromEnded = false
            set(StreamStatus.ERROR, audioStreamOpenFailureLog())
        }
    }

    // M6 step 475: a callback stands
    // only from the current player;
    // release() and the retry/address
    // reopen replace it, and a queued
    // callback from the old one is
    // stale (docs/M6-AUDIO-STREAM-STALE-CALLBACK.md).
    private fun callbackStands(m: MediaPlayer): Boolean =
        audioStreamCallbackStands(player === m)

    private fun apply() {
        val m = player ?: return
        // M6 step 470: an errored stream is never applied
        // against again (docs/M6-AUDIO-STREAM-UNEXPECTED-STOP.md).
        if (!audioStreamMayApply(prepared, errored)) return
        try {
            if (!buffering && !seeking && audioStreamMayStart(ended, wantPlaying) && !m.isPlaying) { m.start(); set(StreamStatus.PLAYING, null) }
            // M6 step 472: play asked while a stall stands
            // pending reads BUFFERING until it ends; the
            // start above stays gated on the flag.
            else if (wantPlaying && buffering && status != StreamStatus.BUFFERING) set(StreamStatus.BUFFERING, null)
            // M6 step 471: play asked while a seek stands
            // pending reads SEEKING until it completes; the
            // start above stays gated on the flag.
            else if (wantPlaying && seeking && !buffering && status != StreamStatus.SEEKING) set(StreamStatus.SEEKING, null)
            // Pausing never clears a pending seek or stall:
            // only completion / stall end (or end / error /
            // release) does.
            else if (!wantPlaying && m.isPlaying) { m.pause(); set(StreamStatus.PAUSED, null) }
            else if (!wantPlaying && (status == StreamStatus.BUFFERING || status == StreamStatus.SEEKING)) { set(StreamStatus.PAUSED, null) }
            else if (!wantPlaying && status == StreamStatus.PREPARING) set(StreamStatus.PAUSED, null)
        } catch (e: IllegalStateException) {
            // Stand errored like the error listener, so the
            // per-frame plan stops re-applying against the dead
            // player and step 469's deliberate retry can reopen.
            prepared = false; buffering = false; seeking = false; errored = true; seekFromEnded = false
            set(StreamStatus.ERROR, "The player stopped unexpectedly")
        }
    }

    private fun set(s: StreamStatus, message: String?) {
        if (s != status || message != null) { status = s; onChange(s, message) }
    }

    private companion object { const val TAG = "StreamPlayer" }
}
