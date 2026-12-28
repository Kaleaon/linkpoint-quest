package app.linkpoint.quest.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.SystemClock
import android.os.Looper
import android.util.Log
import app.linkpoint.core.audio.SoundBackend
import app.linkpoint.core.audio.SoundFetcher
import java.io.File
import java.util.UUID

/**
 * Plays [app.linkpoint.core.audio.SoundScene] channels with Android's [SoundPool]: one sample per sound, one stream per
 * channel, with left and right volume set independently (that is how the 3D placement reaches the speakers).
 *
 * SoundPool wants files and loads them asynchronously, so a channel started before its sample is ready waits for it and
 * then starts with the volumes it has by then. It does not say when a one-shot ends, so the end is scheduled from the
 * length found in the Ogg header and reported through [onFinished].
 *
 * Not exercised on a device from the build environment; the logic around it (what plays, where, how loud) is covered by
 * the core tests with a recording backend.
 *
 * M6 step 917: the activity foreground gates the pool per stream (docs/M6-WORLD-SOUND-LIFECYCLE.md) — [setForeground]
 * pauses each sounding stream and claims each waiting channel under the pure [soundLifecycle] decision, so a looping
 * attached sound or a preview never sounds through an activity pause and a load completing while backgrounded defers.
 * Per-stream, not autoPause/autoResume: the return resumes only what the gate claimed, never a finished or
 * commanded-stopped channel. A one-shot's finish timer suspends with its stream and re-posts with the time left.
 *
 * M6 step 919: the parcel streams' audio-focus gate (step 918) reaches this pool too
 * (docs/M6-AUDIO-FOCUS-SURFACES.md) — [setAudioFocus] ducks every stream's commanded left/right volumes and a
 * focus pause closes the same combined gate as the foreground (audioFocusGateOpen), so either closing silences
 * and both must clear before a claimed channel resumes. Commanded volumes are stored unducked, never rewritten.
 * M6 step 920: a looping channel is focus-worthy on its own (docs/M6-AUDIO-FOCUS-STANDALONE.md) —
 * [hasLoopingChannel] answers it and [onChannelsChanged] tells the activity to re-ask who holds focus
 * whenever a channel starts, stops, finishes or the pool is released. One-shots (preview included) never ask.
 * UNVERIFIED-ON-DEVICE.
 */
class AndroidSoundBackend(context: Context, private val sounds: SoundFetcher) : SoundBackend {
    private val dir = File(context.cacheDir, "sounds").apply { mkdirs() }
    private val main = Handler(Looper.getMainLooper())
    private val lock = Any()
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .build()

    /** Sounds that have been handed to the pool, least recently used first. */
    private val samples = LinkedHashMap<UUID, Int>(32, 0.75f, true)
    private val readySamples = HashSet<Int>()
    private class Chan(val soundId: UUID, val loop: Boolean, var left: Float, var right: Float) {
        var stream = 0
        var finish: Runnable? = null
        /** Claimed by the lifecycle gate (step 917): stream paused, or start deferred, until the foreground return. */
        var gatePaused = false
        /** Uptime deadline the finish timer was posted for; the gate suspends it against this. */
        var finishDeadlineMs = 0L
        var finishRemainingMs: Long? = null
    }

    /** The activity foreground the gate reads (step 917); seeded at creation, then onPause/onResume. Guarded by [lock]. */
    private var activityForeground = true

    /** The focus gate's claims (step 919); seeded at creation, then every focus change. Guarded by [lock]. */
    private var focusDucked = false
    private var focusPaused = false
    private val channels = HashMap<Int, Chan>()

    /** Called (on any thread) when a one-shot has finished, so the scene can free the channel. */
    @Volatile var onFinished: (Int) -> Unit = {}

    /**
     * Called (on any thread, never under [lock]) after a channel starts, stops, finishes or the pool is
     * released (M6 step 920), so the activity can re-ask whether a looping sound wants audio focus held.
     */
    @Volatile var onChannelsChanged: () -> Unit = {}

    /** Whether a looping, commanded-audible channel stands (M6 step 920) — the standalone focus holder. */
    fun hasLoopingChannel(): Boolean = synchronized(lock) {
        channels.values.any { audioFocusLoopingSoundWorthy(it.loop, it.left, it.right) }
    }

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            synchronized(lock) {
                if (status != 0) {
                    Log.w(TAG, "SoundPool could not load sample $sampleId (status $status)")
                } else {
                    readySamples += sampleId
                    for ((channel, c) in channels.toMap()) if (c.stream == 0 && samples[c.soundId] == sampleId) start(channel, c)
                }
            }
        }
    }

    override fun play(channel: Int, soundId: UUID, loop: Boolean, left: Float, right: Float) {
        synchronized(lock) {
            // A play replacing a standing channel stops the old stream whole — gate-paused or sounding, it must
            // never be orphaned for the foreground return to restart (step 917).
            channels.remove(channel)?.let { old ->
                old.finish?.let { main.removeCallbacks(it) }
                if (old.stream != 0) pool.stop(old.stream)
            }
            val c = Chan(soundId, loop, left, right)
            channels[channel] = c
            val sample = sampleFor(soundId)
            if (sample == null) finishNow(channel)
            else if (sample in readySamples) start(channel, c)
        }
        onChannelsChanged()
    }

    override fun setVolume(channel: Int, left: Float, right: Float) {
        synchronized(lock) {
            val c = channels[channel] ?: return
            c.left = left; c.right = right
            if (c.stream != 0) pool.setVolume(
                c.stream,
                audioFocusVolume(left, focusDucked),
                audioFocusVolume(right, focusDucked),
            )
        }
    }

    override fun stop(channel: Int) {
        synchronized(lock) {
            val c = channels.remove(channel) ?: return
            c.finish?.let { main.removeCallbacks(it) }
            if (c.stream != 0) pool.stop(c.stream)
        }
        onChannelsChanged()
    }

    /**
     * The lifecycle gate (M6 step 917): backgrounding pauses every sounding stream in place and claims every
     * channel still waiting for its sample, so nothing sounds to an empty headset; foregrounding resumes/starts
     * only what the gate claimed. A commanded [stop] while backgrounded removes its channel whole and stands.
     * Idempotent — a repeated word holds. Called on the UI thread; every pool verb runs under [lock] with the
     * play/stop/load paths, so a load completing mid-gate cannot slip a start past it.
     */
    fun setForeground(foreground: Boolean) {
        synchronized(lock) {
            activityForeground = foreground
            applyGateLocked()
        }
    }

    /**
     * The focus gate (M6 step 919): a duck re-volumes every sounding stream at the duck factor of its commanded
     * left/right (stored unducked, so the unduck restores exactly); a focus pause closes the combined gate
     * exactly like backgrounding — sounding streams pause in place, waiting channels defer, finish timers
     * suspend — and the gain reopens it only if the activity also stands foreground. Idempotent.
     */
    fun setAudioFocus(ducked: Boolean, paused: Boolean) {
        synchronized(lock) {
            val duckChanged = ducked != focusDucked
            focusDucked = ducked
            focusPaused = paused
            if (duckChanged) {
                for (c in channels.values) {
                    if (c.stream != 0) pool.setVolume(
                        c.stream,
                        audioFocusVolume(c.left, focusDucked),
                        audioFocusVolume(c.right, focusDucked),
                    )
                }
            }
            applyGateLocked()
        }
    }

    /** One combined-gate pass (steps 917+919); caller holds [lock]. */
    private fun applyGateLocked() {
        val gateOpen = audioFocusGateOpen(activityForeground, focusPaused)
        for ((channel, c) in channels.toMap()) {
            val action = soundLifecycle(
                foreground = gateOpen,
                streamStarted = c.stream != 0,
                gatePaused = c.gatePaused,
                waitingForSample = c.stream == 0,
            )
            c.gatePaused = soundLifecycleGatePausedAfter(action, c.gatePaused)
            when (action) {
                SoundLifecycle.PAUSE_STREAM -> {
                    pool.pause(c.stream)
                    c.finish?.let { finish ->
                        main.removeCallbacks(finish)
                        c.finishRemainingMs = soundFinishRemainingMs(c.finishDeadlineMs, SystemClock.uptimeMillis())
                    }
                }
                SoundLifecycle.RESUME_STREAM -> {
                    pool.resume(c.stream)
                    val finish = c.finish
                    val remaining = c.finishRemainingMs
                    if (finish != null && remaining != null) {
                        c.finishDeadlineMs = SystemClock.uptimeMillis() + remaining
                        main.postDelayed(finish, remaining)
                    }
                    c.finishRemainingMs = null
                }
                SoundLifecycle.START_DEFERRED -> {
                    val sample = samples[c.soundId]
                    if (sample != null && sample in readySamples) start(channel, c)
                    // Sample not ready yet: the claim is dropped and the load-complete starts it,
                    // now that the activity is foreground again.
                }
                SoundLifecycle.DEFER_START, SoundLifecycle.HOLD -> Unit
            }
        }
    }

    /** Stops everything and gives the pool's memory back; the backend cannot be used afterwards. */
    fun release() {
        synchronized(lock) {
            for (c in channels.values) { c.finish?.let { main.removeCallbacks(it) }; if (c.stream != 0) pool.stop(c.stream) }
            channels.clear(); samples.clear(); readySamples.clear()
            pool.release()
        }
        onChannelsChanged()
    }

    private fun start(channel: Int, c: Chan) {
        // A start ordered or load-completed while backgrounded defers under the gate (step 917) — the
        // foreground return starts it whole, finish timer included.
        if (!soundStartAllowed(audioFocusGateOpen(activityForeground, focusPaused))) { c.gatePaused = true; return }
        val sample = samples[c.soundId] ?: return
        c.stream = pool.play(
            sample,
            audioFocusVolume(c.left, focusDucked),
            audioFocusVolume(c.right, focusDucked),
            1, if (c.loop) -1 else 0, 1f,
        )
        if (c.stream == 0) { Log.w(TAG, "SoundPool refused to play ${c.soundId}"); finishNow(channel); return }
        if (!c.loop) {
            val ms = (sounds.peek(c.soundId)?.info?.durationMs ?: 3_000L) + 150L
            val r = Runnable {
                synchronized(lock) {
                    // Identity, not presence: a replaced channel's timer never finishes its successor,
                    // and a finished channel is gone — the gate never restarts it (step 917).
                    if (channels[channel] === c) { channels.remove(channel); onFinished(channel) }
                }
                onChannelsChanged()
            }
            c.finish = r
            c.finishDeadlineMs = SystemClock.uptimeMillis() + ms
            c.finishRemainingMs = null
            main.postDelayed(r, ms)
        }
    }

    private fun finishNow(channel: Int) { channels.remove(channel); onFinished(channel) }

    /** The pool's id for [soundId], writing the file and starting the load the first time; null if the data is not available. */
    private fun sampleFor(soundId: UUID): Int? {
        samples[soundId]?.let { return it }
        val data = sounds.peek(soundId) ?: return null
        trim()
        val file = File(dir, "$soundId.ogg")
        return try {
            if (!file.exists() || file.length() != data.bytes.size.toLong()) file.writeBytes(data.bytes)
            pool.load(file.absolutePath, 1).also { samples[soundId] = it }
        } catch (e: Exception) { Log.w(TAG, "Could not load sound $soundId: ${e.message}"); null }
    }

    /**
     * Shed every loaded sample no channel is using, under OS memory
     * pressure (M6 step 921 — docs/M6-MEMORY-TRIM.md). A sample a
     * standing channel names — sounding, gate-paused or waiting on its
     * load — is never unloaded under it; the next play of a shed sound
     * reloads it through [sampleFor] once the fetcher holds it again.
     */
    fun trimMemory() {
        synchronized(lock) {
            val busy = channels.values.map { it.soundId }.toSet()
            val it = samples.entries.iterator()
            while (it.hasNext()) {
                val (id, sample) = it.next()
                if (id in busy) continue
                pool.unload(sample); readySamples.remove(sample); it.remove()
                File(dir, "$id.ogg").delete()
            }
        }
    }

    /** Keep the number of loaded samples bounded: unload the least recently used ones that are not playing. */
    private fun trim() {
        if (samples.size < MAX_SAMPLES) return
        val busy = channels.values.map { it.soundId }.toSet()
        val it = samples.entries.iterator()
        while (samples.size >= MAX_SAMPLES && it.hasNext()) {
            val (id, sample) = it.next()
            if (id in busy) continue
            pool.unload(sample); readySamples.remove(sample); it.remove()
            File(dir, "$id.ogg").delete()
        }
    }

    private companion object {
        const val TAG = "SoundBackend"
        const val MAX_STREAMS = 16
        const val MAX_SAMPLES = 48
    }
}
