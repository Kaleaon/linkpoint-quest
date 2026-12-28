package app.linkpoint.quest.xr

import app.linkpoint.core.llsd.asLlsdList
import app.linkpoint.core.llsd.asLlsdMap
import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelInfo
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.ObjectMediaPlayback
import java.util.UUID

/**
 * M6 parity, step 185 — the parcel music player from VR
 * (docs/M6-PARCEL-MUSIC.md).
 *
 * Pure Kotlin, no Android imports: the parcel music
 * feed + the player plan — the flat viewer's parcel
 * audio, carried into VR. The step-183/184 docs named
 * the gap: musicOn / musicVolume rode the model + the
 * store for a player that did not exist, and the MUSIC
 * row said NOT HERE YET. This step lands the player:
 * the parcel's music stream URL (ParcelProperties,
 * caps event) plays whenever the wearer is connected
 * and has music on, and the parcel media plays when
 * it is audio-only and the simulator commands it
 * (ParcelMediaUpdate / ParcelMediaCommandMessage on
 * the circuit) — the flat viewer's
 * `ParcelAudioPlayer` rule, field for field.
 *
 * The feed is the flat viewer's `ViewerSession` rule:
 * the ParcelProperties event carries the parcel
 * (MusicURL + the MediaData block), a media URL
 * change resets the playback state, and the UDP
 * ParcelMediaUpdate / ParcelMediaCommandMessage
 * messages update the media + the playback state
 * after it. The plan is the flat player's `apply`
 * rule as a pure decision: the activity feeds it to
 * the two stream players and nothing else decides.
 *
 * The media stream has no user-play button this
 * step — it plays only on the simulator's command,
 * the flat auto-play. A MEDIA row / play button is
 * the later chunk. Everything here is
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 *
 * M6 step 186 (docs/M6-MEDIA-PLAY.md) landed that
 * chunk: the wearer's [UserMediaControl] — FOLLOW /
 * PLAY / PAUSE — rides the plan, and the MEDIA row
 * on the sound view plays / pauses the audio media
 * from VR. The simulator still drives by default;
 * the wearer's tap is a local override, never a
 * command to the grid.
 */

/** The zero UUID — "no media id", the flat viewer's null-id rule in UUID form. */
private val ZERO_UUID = UUID(0L, 0L)

/**
 * The parcel from a caps ParcelProperties event body,
 * or null when the event carries no ParcelData — the
 * flat viewer's `ViewerSession.onEvent`
 * "ParcelProperties" arm, field for field: LocalID /
 * Name / Desc / Area / OwnerID / MaxPrims /
 * TotalPrims / MusicURL / MediaURL out of ParcelData,
 * the media out of the MediaData block beside it (or
 * alongside, on some grids — the flat `parcelMediaOf`
 * reads each key from the extra block first, then the
 * ParcelData map).
 */
fun parcelInfoOfEvent(body: Map<String, Any?>): ParcelInfo? {
    val d = body["ParcelData"].asLlsdList()?.firstOrNull().asLlsdMap() ?: return null
    val extra = body["MediaData"].asLlsdList()?.firstOrNull().asLlsdMap()
    fun int(k: String) = d[k].wireIntOrNull()
    fun str(k: String) = d[k]?.toString() ?: ""
    return ParcelInfo(
        localId = int("LocalID") ?: -1,
        name = str("Name"),
        description = str("Desc"),
        areaSqm = int("Area") ?: 0,
        ownerId = (d["OwnerID"] as? UUID)?.takeIf { it != ZERO_UUID },
        maxPrims = int("MaxPrims"),
        totalPrims = int("TotalPrims"),
        musicUrl = str("MusicURL"),
        mediaUrl = str("MediaURL"),
        media = parcelMediaOf(d, extra),
    )
}

/**
 * The parcel's media settings from a ParcelProperties
 * event — the flat viewer's `parcelMediaOf`: the URL
 * out of ParcelData's MediaURL, the id out of
 * MediaID (a zero id is no id), the description /
 * size / type / loop out of the MediaData block
 * first, then ParcelData. A blank URL with no id is
 * no media at all, never an empty record.
 */
fun parcelMediaOf(d: Map<String, Any?>, extra: Map<String, Any?>?): ParcelMedia? {
    fun str(k: String) = (extra?.get(k) ?: d[k])?.toString().orEmpty()
    fun int(k: String) = (extra?.get(k) ?: d[k]).wireIntOrNull() ?: 0
    fun bool(k: String) = when (val v = extra?.get(k) ?: d[k]) {
        is Boolean -> v
        is Number -> v.toDouble().let { it.isFinite() && it != 0.0 }
        else -> false
    }
    val url = d["MediaURL"]?.toString().orEmpty()
    val id = (d["MediaID"] as? UUID)?.takeIf { it != ZERO_UUID }
    if (url.isBlank() && id == null) return null
    return ParcelMedia(url, id, bool("MediaAutoScale"), mediaType(str("MediaType")), str("MediaDesc"), int("MediaWidth"), int("MediaHeight"), bool("MediaLoop"))
}

/** Grids send "none/none" for "no type given"; that is the absence of a type, not a type. */
fun mediaType(raw: String): String =
    raw.takeUnless { it.equals("none/none", ignoreCase = true) }.orEmpty()

/**
 * The parcel media from a UDP ParcelMediaUpdate (Low
 * 420) — the flat viewer's `ViewerSession.onMessage`
 * arm: a blank URL with a zero media id is no media
 * (the update unloads it), anything else is a record,
 * the type through the same "none/none" rule.
 */
fun parcelMediaOfUpdate(m: Incoming.ParcelMediaUpdate): ParcelMedia? {
    val id = m.mediaId.takeIf { it != ZERO_UUID }
    if (m.url.isBlank() && id == null) return null
    return ParcelMedia(m.url, id, m.autoScale, mediaType(m.type), m.description, m.width, m.height, m.loop)
}

/** What one ParcelMediaCommandMessage (Low 419) does to the playback state. */
data class MediaCommandResult(
    /** The playback state after the command. */
    val playback: MediaPlayback,
    /** True only for UNLOAD (8): the media itself goes with the command. */
    val unload: Boolean = false,
)

/**
 * The flat viewer's `ViewerSession.applyMediaCommand`
 * table, as a pure function: 0 STOP, 1 PAUSE, 2 PLAY,
 * 3 LOOP, 6 TIME (seek — the time clamped at zero),
 * 8 UNLOAD (the state resets AND the media clears),
 * 13 LOOP_SET — anything else (texture / url /
 * agent / align / type / size / desc, which arrive
 * as a ParcelMediaUpdate) leaves the state alone.
 */
fun applyMediaCommand(playback: MediaPlayback, command: Long, time: Float): MediaCommandResult =
    when (command) {
        0L -> MediaCommandResult(MediaPlayback(MediaState.STOPPED, 0f, playback.loop))
        1L -> MediaCommandResult(playback.copy(state = MediaState.PAUSED))
        2L -> MediaCommandResult(playback.copy(state = MediaState.PLAYING))
        3L -> MediaCommandResult(MediaPlayback(MediaState.PLAYING, playback.timeSeconds, true))
        6L -> MediaCommandResult(playback.copy(timeSeconds = time.coerceAtLeast(0f)))
        8L -> MediaCommandResult(MediaPlayback(), unload = true)
        13L -> MediaCommandResult(playback.copy(loop = time != 0f))
        else -> MediaCommandResult(playback)
    }

/**
 * The wearer's local override of the simulator's
 * media command (M6 step 186 — docs/M6-MEDIA-PLAY.md):
 * the simulator drives the parcel media by default
 * (FOLLOW), the wearer pressing PLAY on the MEDIA row
 * plays it even while the simulator says stopped
 * (PLAY), pressing PAUSE silences it even while the
 * simulator says playing (PAUSE). The override is
 * local and stands until the media changes, the
 * region changes, or a fresh login — a new parcel's
 * media is never pre-paused by the last parcel's tap.
 */
enum class UserMediaControl {
    /** The simulator's command decides — the step-185 behaviour. */
    FOLLOW,
    /** The wearer pressed play — the media sounds whatever the simulator says. */
    PLAY,
    /** The wearer pressed pause — the media stays silent whatever the simulator says. */
    PAUSE,
}

/**
 * M6 step 589 — the parcel stream URL the
 * player may open, or null
 * (docs/M6-PARCEL-STREAM-URL.md). The
 * parcel's MusicURL / MediaURL is
 * parcel-owner content, and music is on
 * by default: handed to
 * `MediaPlayer.setDataSource` unchecked,
 * a bare path or `file:` / `content:` URL
 * opens a local file on the headset, and
 * any other scheme (`rtsp:`, `data:`,
 * `javascript:`) reaches a player or
 * WebView that was only ever meant to
 * dial the network. Object-media
 * navigation already refuses non-http(s)
 * (step 418); the parcel surfaces now
 * share the rule. Content forms stay:
 * scheme/host case, userinfo (stream
 * auth), a port, a fragment, no path —
 * only the scheme, a non-empty host, a
 * dialable port, and no space / control /
 * backslash are required. A refused URL
 * reads as no stream, the absent form
 * every consumer already handles.
 */
fun parcelStreamUrlOrNull(url: String): String? {
    if (url.any { it <= ' ' || it == '\\' || it == '\u007f' }) return null
    val rest = when {
        url.startsWith("https://", ignoreCase = true) ->
            url.substring(8)
        url.startsWith("http://", ignoreCase = true) ->
            url.substring(7)
        else -> return null
    }
    val authority = rest.takeWhile { it != '/' && it != '?' && it != '#' }
    val hostPort = authority.substringAfterLast('@')
    if (hostPort.isEmpty()) return null
    val port: String? = if (hostPort.startsWith("[")) {
        val close = hostPort.indexOf(']')
        if (close <= 1) return null
        val tail = hostPort.substring(close + 1)
        when {
            tail.isEmpty() -> null
            tail.startsWith(":") -> tail.substring(1)
            else -> return null
        }
    } else {
        val colon = hostPort.lastIndexOf(':')
        if (colon < 0) {
            null
        } else {
            if (colon == 0) return null
            hostPort.substring(colon + 1)
        }
    }
    if (port != null) {
        if (port.isEmpty() || port.any { it !in '0'..'9' }) return null
        val value = port.toLongOrNull() ?: return null
        if (value !in 1..65535) return null
    }
    return url
}

/**
 * The parcel media the player can actually sound:
 * audio-only with a URL to open. A video, a page, a
 * blank URL, or no media at all is no playable media —
 * the plan and the MEDIA row share this one rule so
 * they can never disagree about what plays.
 */
fun playableParcelMedia(media: ParcelMedia?): ParcelMedia? =
    media?.takeIf { it.isAudioOnly && parcelStreamUrlOrNull(it.url) != null }

/**
 * Whether the media is wanted this frame under the
 * wearer's control — FOLLOW asks the simulator, PLAY
 * always wants it, PAUSE never does.
 */
fun mediaWantedByControl(control: UserMediaControl, simulatorPlays: Boolean): Boolean = when (control) {
    UserMediaControl.FOLLOW -> simulatorPlays
    UserMediaControl.PLAY -> true
    UserMediaControl.PAUSE -> false
}

/** Whether the media effectively plays — playable media whose control wants it. */
fun mediaEffectivelyPlaying(media: ParcelMedia?, playback: MediaPlayback, control: UserMediaControl): Boolean =
    playableParcelMedia(media) != null &&
        mediaWantedByControl(control, playback.state == MediaState.PLAYING)

/**
 * The parcel media the decoder source can put on a
 * face (M6 step 412 — docs/M6-PARCEL-VIDEO.md):
 * non-audio media with a URL and a real media id —
 * the texture it replaces on faces that use it
 * ([ParcelMedia.mediaId]). Audio-only media is the
 * parcel music player's, never the decoder's (no
 * double-play); a blank URL, no media id (nowhere
 * to put frames), or a size past the viewer's 2048
 * ceiling (rejected, never clamped — the object
 * media rule) is no candidate. A page is a
 * candidate like a video: the plugin resolution
 * below decides WEB vs VIDEO, and an unknown type
 * on http/https waits for the HEAD probe.
 */
fun parcelVideoMedia(media: ParcelMedia?): ParcelMedia? =
    media?.takeIf {
        !it.isAudioOnly && parcelStreamUrlOrNull(it.url) != null &&
            it.mediaId != null &&
            it.mediaId != ZERO_UUID &&
            it.mediaId != FaceAppearance.BLANK_ID &&
            ObjectMediaPlayback.isValidEntrySize(it.width, it.height)
    }

/**
 * Which decoder plays parcel [media]: the parcel's
 * own type first (video types the MediaPlayer, text/html
 * the WebView — the mime_types.xml mapping the
 * vendored resolver pins), else the URL scheme
 * through [ObjectMediaPlayback.resolvePlugin]
 * (http/https UNKNOWN until the HEAD probe, never
 * guessed). A non-blank type with no plugin (image,
 * application, audio — audio never reaches here)
 * stays UNKNOWN and nothing starts: the type the
 * parcel declared is not overridden by a guess.
 * Whether the official viewer HEAD-probes parcel
 * media whose type is already declared is not
 * pinned in the vendored code; recorded in
 * docs/M6-PARCEL-VIDEO.md.
 */
fun parcelMediaPlugin(
    media: ParcelMedia,
): ObjectMediaPlayback.MediaPlugin {
    val type = media.type.substringBefore(';').trim().lowercase()
    return when {
        type.startsWith("video/") ->
            ObjectMediaPlayback.MediaPlugin.VIDEO
        type == "text/html" ->
            ObjectMediaPlayback.MediaPlugin.WEB
        type.isNotEmpty() ->
            ObjectMediaPlayback.MediaPlugin.UNKNOWN
        else -> ObjectMediaPlayback.resolvePlugin(media.url, null)
    }
}

/** Whether parcel media (audio or video/page) is wanted under [control]. */
fun parcelMediaWanted(
    media: ParcelMedia?,
    playback: MediaPlayback,
    control: UserMediaControl,
): Boolean =
    (playableParcelMedia(media) != null ||
        parcelVideoMedia(media) != null) &&
        mediaWantedByControl(
            control, playback.state == MediaState.PLAYING,
        )

/**
 * The parcel video decoder's standing state, for
 * the MEDIA row (M6 step 412): NONE before any
 * candidate stands, LOADING while wanted with no
 * frame yet (never PLAYING — only a decoded frame
 * earns that), PLAYING / PAUSED once a frame has
 * landed, STOPPED while the simulator/control
 * holds it stopped, FAILED when the decoder's
 * bounded retry ran out.
 */
enum class ParcelVideoState {
    NONE, LOADING, PLAYING, PAUSED, STOPPED, FAILED,
}

/**
 * The MEDIA row's tap: playing media pauses, silent
 * media plays — the toggle, never a set, so the row
 * never needs to know which state it is leaving.
 */
fun mediaControlToggle(control: UserMediaControl, effectivePlaying: Boolean): UserMediaControl =
    if (effectivePlaying) UserMediaControl.PAUSE else UserMediaControl.PLAY

/**
 * The MEDIA row's description line: what the media
 * is doing, or why nothing sounds. A wearer-paused
 * stream reads PAUSED even while the simulator says
 * PLAYING — the line names what the wearer hears,
 * not what the grid commanded.
 */
fun mediaRowStatus(
    media: ParcelMedia?,
    playback: MediaPlayback,
    control: UserMediaControl,
    parcelVideo: ParcelVideoState = ParcelVideoState.NONE,
): String = when {
    media == null -> "NO MEDIA"
    playableParcelMedia(media) != null -> when {
        mediaEffectivelyPlaying(media, playback, control) -> "PLAYING"
        control == UserMediaControl.PAUSE -> "PAUSED"
        playback.state == MediaState.PAUSED -> "PAUSED"
        else -> "STOPPED"
    }
    // Video/page media with no screen (no media id),
    // no URL, or an oversize ask: nothing can play
    // it here, and the row says so (step 412).
    parcelVideoMedia(media) == null -> "VIDEO - NOT PLAYED"
    parcelVideo == ParcelVideoState.FAILED -> "COULD NOT PLAY"
    parcelMediaWanted(media, playback, control) ->
        // Wanted is not playing: PLAYING only once a
        // frame has landed (the session's state).
        if (parcelVideo == ParcelVideoState.PLAYING) {
            "PLAYING"
        } else {
            "LOADING VIDEO..."
        }
    control == UserMediaControl.PAUSE ||
        playback.state == MediaState.PAUSED -> "PAUSED"
    else -> "STOPPED"
}

/**
 * The MEDIA row's action at the right edge: PLAY /
 * PAUSE while playable media stands, nothing when there
 * is nothing to play — the row never offers a button
 * it cannot honour.
 */
fun mediaRowActionLabel(media: ParcelMedia?, playback: MediaPlayback, control: UserMediaControl): String =
    if (playableParcelMedia(media) == null &&
        parcelVideoMedia(media) == null
    ) {
        ""
    } else if (parcelMediaWanted(media, playback, control)) {
        "PAUSE"
    } else {
        "PLAY"
    }

/** One stream the player is asked to carry — the address, whether it should sound, its loop, its volume. */
data class ParcelStreamPlan(
    val url: String?,
    val play: Boolean,
    val loop: Boolean,
    val volume: Float,
) {
    // The stream address never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ParcelStreamPlan(" +
            "url=${if (url == null) null else "<redacted>"}, " +
            "play=$play, loop=$loop, volume=$volume)"
}

/** The whole parcel-music decision for one frame: the music stream + the media stream + a seek, if one is due. */
data class ParcelMusicPlan(
    val music: ParcelStreamPlan,
    val media: ParcelStreamPlan,
    /** A seek in milliseconds, applied once — null when no seek is due this frame. */
    val mediaSeekMs: Int?,
) {
    // The stream plans never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ParcelMusicPlan(music=<redacted>, " +
            "media=<redacted>, " +
            "mediaSeekMs=$mediaSeekMs)"
}

/** A plan plus the seek clock the next frame needs — the flat player's `lastSeek`, carried out. */
data class ParcelMusicPlanResult(
    val plan: ParcelMusicPlan,
    /** The playback time the next plan compares against — the flat rule updates it whenever audio stands. */
    val lastSeekSeconds: Float,
    /**
     * The address that clock was asked of (M6 step 480):
     * a seek clock only stands for the stream it was
     * asked of, so a new address at the same commanded
     * time is asked again. Null while no stream stands.
     */
    val lastSeekUrl: String? = null,
    /**
     * The playback state this plan saw (M6
     * step 484): the next plan compares it
     * against the standing state, so a
     * STOP landing after PLAYING / PAUSED
     * at a commanded zero still rewinds —
     * the player advanced past zero while
     * the seek clock stood at zero.
     */
    val lastPlaybackState: MediaState = MediaState.STOPPED,
) {
    // The stream plan and its address never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "ParcelMusicPlanResult(plan=<redacted>, " +
            "lastSeekSeconds=$lastSeekSeconds, " +
            "lastSeekUrl=" +
            "${if (lastSeekUrl == null) null else "<redacted>"}, " +
            "lastPlaybackState=$lastPlaybackState)"
}

/**
 * The flat viewer's `ParcelAudioPlayer.apply` rule as
 * a pure decision, for one frame:
 * - music: wanted while connected, music on, and the
 *   parcel names a non-blank stream URL — a stream
 *   loops forever at the music volume;
 * - media: wanted while connected, music on, the
 *   parcel media is audio-only, and the simulator
 *   commands PLAYING — or the wearer pressed play
 *   ([UserMediaControl.PLAY], M6 step 186), or the
 *   wearer pressed pause ([UserMediaControl.PAUSE])
 *   silencing it even while the simulator commands
 *   PLAYING; the loop is the command's loop or the
 *   media's own;
 * - seek: a new playback time (distinct from the last
 *   one seen, and past zero) seeks the media player
 *   once — the flat rule applies it once per distinct
 *   target time, never every frame.
 * Nothing here touches a player: the activity feeds
 * the plan to the two stream players.
 */
fun parcelMusicPlan(
    connected: Boolean,
    settings: VrAudioSettings,
    parcel: ParcelInfo?,
    media: ParcelMedia?,
    playback: MediaPlayback,
    userMediaControl: UserMediaControl = UserMediaControl.FOLLOW,
    lastSeekSeconds: Float,
    lastSeekUrl: String? = null,
    lastPlaybackState: MediaState = MediaState.STOPPED,
    // M6 step 915 (docs/M6-LIFECYCLE-AUDIO-PAUSE.md):
    // false while the activity is paused (headset off,
    // shell overlay) — no stream is wanted then, exactly
    // as if disconnected, and the seek clock does not
    // advance past a position never asked (step 479).
    // Last parameter: existing positional callers stand.
    foreground: Boolean = true,
): ParcelMusicPlanResult {
    val musicUrl = parcel?.musicUrl?.let(::parcelStreamUrlOrNull)
    val musicWanted = foreground && connected && settings.musicOn && musicUrl != null
    val audio = playableParcelMedia(media)
    val mediaWanted = foreground && connected && settings.musicOn && audio != null &&
        mediaWantedByControl(userMediaControl, playback.state == MediaState.PLAYING)
    val mediaLoop = playback.loop || (audio?.loop == true)
    // M6 step 479: the seek is asked —
    // and its clock advanced — only
    // while the media stream stands
    // (connected, music on, audio media
    // present, the same condition that
    // keeps its URL in the plan below).
    // Asked while silenced, the seek
    // reached a released player and
    // step 478 dropped it, yet the
    // clock still advanced, so turning
    // music back on never re-asked the
    // position and the media restarted
    // from the beginning out of step
    // with the parcel
    // (docs/M6-AUDIO-STREAM-SEEK-WHILE-SILENCED.md).
    val mediaStreamStands = foreground && connected && settings.musicOn && audio != null
    // M6 step 480: the clock stands only
    // for the stream it was asked of. A
    // stream that fell (music off,
    // disconnected, media gone) was
    // released, and a new address opens a
    // fresh player — either way the
    // reopened stream starts from the
    // beginning, so the same commanded
    // time must be asked again instead of
    // reading as already asked
    // (docs/M6-AUDIO-STREAM-SEEK-REOPENED.md).
    // A null last address is the clock's
    // first standing (or a caller that
    // carries no address), never a change.
    val sameStream = lastSeekUrl == null || audio?.url == lastSeekUrl
    val seekMs = if (parcelMediaSeekDue(
            mediaStreamStands, playback.timeSeconds, lastSeekSeconds, sameStream,
            parcelMediaStopRewind(lastPlaybackState, playback),
        )) {
        // M6 step 569: a wire TIME naming
        // milliseconds no Int can hold
        // (infinite, or past ~24.8 days)
        // refuses — Float.toInt() saturated
        // it to Int.MAX_VALUE and the player
        // seeked to a time never commanded,
        // the clock still advancing past it
        // (docs/M6-FLOAT-INT-SATURATION.md).
        val ms = playback.timeSeconds * 1000f
        if (ms.isFinite() && ms < 2147483648f) ms.toInt() else null
    } else {
        null
    }
    val nextSeek = parcelMediaSeekClock(mediaStreamStands, playback.timeSeconds)
    return ParcelMusicPlanResult(
        plan = ParcelMusicPlan(
            // The URL rides only while the stream is wanted
            // (the flat player's rule): an unwanted stream
            // is released, not held paused — a disconnect
            // or a music-off drops the MediaPlayer, and a
            // fresh want re-opens it.
            music = ParcelStreamPlan(if (musicWanted) musicUrl else null, musicWanted, true, settings.musicVolume.coerceIn(0f, 1f)),
            media = ParcelStreamPlan(if (foreground && connected && settings.musicOn) audio?.url else null, mediaWanted, mediaLoop, settings.musicVolume.coerceIn(0f, 1f)),
            mediaSeekMs = seekMs,
        ),
        lastSeekSeconds = nextSeek,
        lastSeekUrl = if (mediaStreamStands) audio?.url else null,
        lastPlaybackState = playback.state,
    )
}

/**
 * The MUSIC row's description line: what the wearer
 * is hearing (or why nothing sounds) — music off
 * first, then no stream, then the player's own state
 * word. The row's right edge carries the music
 * volume percent, so this line never repeats it.
 */
fun parcelMusicStatusLine(musicOn: Boolean, musicUrl: String?, status: String): String = when {
    !musicOn -> "MUSIC OFF"
    musicUrl == null || parcelStreamUrlOrNull(musicUrl) == null -> "NO STREAM"
    else -> when (status) {
        "PREPARING" -> "LOADING STREAM..."
        "PLAYING" -> "PLAYING"
        "BUFFERING" -> "BUFFERING"
        "SEEKING" -> "SEEKING"
        "PAUSED" -> "PAUSED"
        "ENDED" -> "ENDED"
        "ERROR" -> "COULD NOT PLAY"
        else -> "PARCEL STREAM"
    }
}

/**
 * M6 step 466 — a non-looping parcel
 * audio stream that ends, stands ended
 * (docs/M6-AUDIO-STREAM-ENDED.md).
 * Step 465 reported the VIDEO decoder's
 * completion; survey found the AUDIO
 * stream player's completion standing
 * as PAUSED while the plan is applied
 * every frame — so the next frame's
 * apply saw want-playing and not
 * playing and started it again: a
 * non-looping audio media looped
 * anyway, against its own loop flag,
 * and the status flipped back to
 * PLAYING with no word it had ended.
 * The pure rule: completion ends the
 * stream only when it is not looping
 * (a looping player never completes,
 * the guard states it); an ended
 * stream may not start again while
 * the want stands unchanged; a fresh
 * want — play asked again after not
 * asking — is a deliberate replay and
 * clears the end. A seek or a new
 * address likewise clears it in the
 * player. Nothing is sent to the sim.
 */
fun audioStreamEnds(looping: Boolean): Boolean =
    !looping

/** Whether an ended stream may start: never while ended, never unwanted. */
fun audioStreamMayStart(
    ended: Boolean,
    wantPlaying: Boolean,
): Boolean = wantPlaying && !ended

/** A deliberate replay: play asked again after not asking, on an ended stream. */
fun audioStreamReplay(
    ended: Boolean,
    wasWantPlaying: Boolean,
    wantPlaying: Boolean,
): Boolean = ended && !wasWantPlaying && wantPlaying

/**
 * M6 step 467 — a parcel audio stream
 * that stalls, says so
 * (docs/M6-AUDIO-STREAM-BUFFERING.md).
 * Step 466 stood the ended stream;
 * survey found the same player's info
 * listener absent entirely, so a
 * buffering stall — the platform
 * pausing playback to refill — left
 * the status standing PLAYING through
 * silence, and the per-frame apply
 * could start() against the stall and
 * flip the word straight back. The
 * VIDEO decoder got its buffering
 * report at step 457; the audio
 * stream never did. The pure rule:
 * a stall stands only on a stream
 * wanted playing and not ended, its
 * end resumes only that same stream,
 * and every other info call is
 * ignored — no code, percent or
 * address is read, stored or shown,
 * and nothing is sent to the sim.
 */
enum class AudioStreamBuffering {
    STALLS, PENDING, RESUMES, IGNORED,
}

fun audioStreamBuffering(
    started: Boolean,
    wantPlaying: Boolean,
    ended: Boolean,
    prepared: Boolean = true,
    errored: Boolean = false,
): AudioStreamBuffering = when {
    ended -> AudioStreamBuffering.IGNORED
    // M6 step 474: a stall reported on an
    // errored stream is ignored — the
    // error listener already cleared the
    // flag and stood ERROR, and the info
    // listener must not flip the word to
    // BUFFERING (then PLAYING at stall
    // end) over a dead player apply will
    // never start again
    // (docs/M6-AUDIO-STREAM-BUFFERING-UNPREPARED.md).
    errored -> AudioStreamBuffering.IGNORED
    // M6 step 472: a stall that begins
    // while paused still stands pending
    // — the flag, not the BUFFERING word
    // — so play pressed before it ends
    // cannot start against it or read
    // PLAYING through its silence; its
    // end clears the flag wanted or not
    // (docs/M6-AUDIO-STREAM-BUFFERING-PENDING.md).
    // M6 step 474: a stall that begins
    // before the stream is prepared
    // likewise stands pending — the
    // BUFFERING word must not overwrite
    // PREPARING, nor its end flip to
    // PLAYING before apply may start;
    // prepared arriving under the flag
    // surfaces BUFFERING through apply.
    started ->
        if (wantPlaying && prepared) AudioStreamBuffering.STALLS
        else AudioStreamBuffering.PENDING
    else -> AudioStreamBuffering.RESUMES
}


/**
 * M6 step 468 — a parcel audio stream
 * that is seeking, says so
 * (docs/M6-AUDIO-STREAM-SEEKING.md).
 * Steps 466-467 stood the ended and
 * buffering stream; survey found the
 * same player's seek standing silent:
 * seekTo is asynchronous, yet no
 * seek-complete listener stood, so a
 * wanted stream read PLAYING through
 * the seek's silence and the MUSIC row
 * claimed a position not yet reached.
 * The pure rule: a seek stands only on
 * a stream wanted playing and not
 * ended; its completion resumes only
 * that same stream (to BUFFERING if a
 * stall still stands, else PLAYING);
 * an unwanted or ended stream's seek
 * is ignored — no position is read,
 * stored or shown beyond the seek
 * itself, and nothing is sent to the
 * sim.
 */
enum class AudioStreamSeek {
    SEEKS, PENDING, RESUMES, IGNORED,
}

fun audioStreamSeek(
    completed: Boolean,
    wantPlaying: Boolean,
    ended: Boolean,
    buffering: Boolean = false,
): AudioStreamSeek = when {
    ended -> AudioStreamSeek.IGNORED
    completed ->
        if (wantPlaying) AudioStreamSeek.RESUMES
        else AudioStreamSeek.IGNORED
    // M6 step 471: a seek issued while
    // paused still stands pending — the
    // flag, not the SEEKING word — so
    // play pressed before it completes
    // cannot start against it or read
    // PLAYING through its silence
    // (docs/M6-AUDIO-STREAM-SEEK-PENDING.md).
    // M6 step 473: a seek issued under a
    // standing stall likewise stands
    // pending — the flag, not the SEEKING
    // word — so BUFFERING keeps the
    // precedence step 472 gave it; when
    // the stall ends, apply surfaces
    // SEEKING until the seek completes
    // (docs/M6-AUDIO-STREAM-SEEK-UNDER-STALL.md).
    wantPlaying && buffering -> AudioStreamSeek.PENDING
    wantPlaying -> AudioStreamSeek.SEEKS
    else -> AudioStreamSeek.PENDING
}

/**
 * M6 step 469 — a parcel audio stream
 * that errored, retries when asked
 * again (docs/M6-AUDIO-STREAM-ERROR-
 * RETRY.md). Steps 466-468 stood the
 * ended, buffering and seeking stream;
 * survey found the same player's error
 * standing forever: the error listener
 * cleared prepared and stood ERROR, and
 * the per-frame plan only reopens on a
 * new address — so a transient network
 * error silenced the parcel stream
 * until the parcel or its address
 * changed, and toggling music off and
 * on, the wearer's one deliberate
 * remedy, did nothing. The pure rule
 * mirrors step 466's replay: play asked
 * again after not asking, on an errored
 * stream, is a deliberate retry and
 * reopens the same address once; the
 * want merely standing never retries,
 * so the per-frame plan cannot hammer
 * a dead address. Nothing is sent to
 * the sim.
 */
fun audioStreamRetry(
    errored: Boolean,
    wasWantPlaying: Boolean,
    wantPlaying: Boolean,
): Boolean = errored && !wasWantPlaying && wantPlaying

/**
 * M6 step 470 — a parcel audio stream
 * that stops unexpectedly, stands
 * errored (docs/M6-AUDIO-STREAM-
 * UNEXPECTED-STOP.md). Step 469 made
 * an errored stream retry on a
 * deliberate re-want; survey found the
 * one error path that never became
 * errored: apply()'s
 * IllegalStateException catch stood
 * ERROR but left prepared true and
 * errored false, so the per-frame plan
 * re-ran start()/pause() against the
 * dead player every frame, re-firing
 * the error word each time, and
 * toggling music off and on could not
 * reopen it — step 469's retry never
 * saw it. The pure rule: apply may
 * touch the player only while prepared
 * and unerrored; the catch now stands
 * the same errored state the error
 * listener stands (prepared, buffering
 * and seeking cleared), so the stream
 * waits quietly for the deliberate
 * retry. Nothing is sent to the sim.
 */
fun audioStreamMayApply(
    prepared: Boolean,
    errored: Boolean,
): Boolean = prepared && !errored

/**
 * M6 step 475 — a parcel audio stream
 * callback from a replaced player is
 * stale (docs/M6-AUDIO-STREAM-STALE-
 * CALLBACK.md). Steps 466-474 gated
 * each listener on the stream's own
 * state; survey found none gated on
 * WHICH player called: open()
 * registers all five listeners on a
 * fresh MediaPlayer whose callbacks
 * write the shared prepared / ended /
 * buffering / seeking / errored flags
 * and the status word, while a new
 * address and step 469's retry both
 * release() the old player and open()
 * a new one, and stop releases to
 * none. A callback already queued
 * from the replaced player could
 * therefore land on its successor: a
 * stale prepared set prepared before
 * the new stream was ready, so apply
 * started an unprepared player and
 * step 470's catch errored the new
 * stream; a stale error stood ERROR
 * and errored over a healthy
 * PREPARING; a stale completion
 * stood ENDED; stale seek-complete
 * and info flipped the word. The
 * pure rule: a callback stands only
 * from the player still current;
 * every other player's callback is
 * ignored whole. Nothing is read
 * from the stale call beyond its
 * identity, and nothing is sent to
 * the sim.
 */
fun audioStreamCallbackStands(
    current: Boolean,
): Boolean = current

/**
 * M6 step 476 — a parcel audio stream
 * whose open fails releases the player
 * it created (docs/M6-AUDIO-STREAM-
 * OPEN-FAILURE-RELEASE.md). Survey
 * after step 475 found open()'s catch
 * discarding the fresh MediaPlayer
 * without releasing it: setDataSource
 * or prepareAsync throwing left a
 * native player unreachable — player
 * stood null, so release() could
 * never reach it — and every failed
 * address and every step-469 retry of
 * a bad address leaked another. The
 * pure rule: a failed open releases
 * exactly when a player was created
 * before the failure; a constructor
 * failure created nothing to release.
 * Nothing is sent to the sim.
 */
fun audioStreamOpenFailureReleases(
    created: Boolean,
): Boolean = created

/**
 * M6 step 477 — a parcel audio stream
 * that errored is not configured again
 * (docs/M6-AUDIO-STREAM-ERRORED-
 * CONFIGURE.md). Step 470 gated
 * apply() so the per-frame plan stops
 * starting or pausing a dead player,
 * but survey found update()'s own
 * per-frame touch ungated: the error
 * listener retains the player (the
 * address stands for step 469's
 * deliberate retry), so every frame
 * after an error still set isLooping
 * and setVolume on a player standing
 * in MediaPlayer's Error state, where
 * only reset and release are valid —
 * an IllegalStateException there is
 * uncaught in the parcel player's
 * apply, crashing the frame instead
 * of standing ERROR until the retry.
 * The pure rule: loop and volume are
 * configured only while the stream is
 * unerrored; a preparing stream still
 * configures (its loop must stand
 * before it can complete), and the
 * retry's reopened player is
 * configured by the same update()
 * that reopened it, so no change is
 * lost. Nothing is sent to the sim.
 */
fun audioStreamMayConfigure(
    errored: Boolean,
): Boolean = !errored

/**
 * M6 step 478 — a parcel audio seek
 * asked before the stream is prepared
 * is held, not dropped
 * (docs/M6-AUDIO-STREAM-SEEK-BEFORE-
 * PREPARED.md). Survey after step 477
 * found seekTo() gated whole on
 * prepared: a seek arriving while the
 * stream still prepares — the normal
 * case joining a parcel whose media
 * already stands partway through,
 * where the same frame's update()
 * has just opened the address — was
 * discarded, and parcelMusicPlan
 * emits each seek once per distinct
 * playback time and advances its
 * seek clock whether or not the
 * player could honour it, so the
 * position was never asked again and
 * the media played from the start,
 * out of step with the parcel, until
 * the simulator commanded a new
 * time. The same drop met a seek
 * asked of an errored stream awaiting
 * step 469's deliberate retry. The
 * pure rule: a seek on a prepared
 * stream goes now; a seek on a
 * stream that stands but is not
 * prepared — preparing, or errored
 * with its address retained — is
 * held (latest wins) and issued the
 * frame the stream prepares, through
 * the same seeking/pending word
 * steps 468/471/473 stand; a seek
 * with no stream standing is
 * dropped, so a stale position can
 * never land on the next address.
 * Nothing is sent to the sim.
 */
enum class AudioStreamSeekRequest {
    NOW, HELD, DROPPED,
}

fun audioStreamSeekRequest(
    prepared: Boolean,
    hasStream: Boolean,
): AudioStreamSeekRequest = when {
    prepared -> AudioStreamSeekRequest.NOW
    hasStream -> AudioStreamSeekRequest.HELD
    else -> AudioStreamSeekRequest.DROPPED
}

/**
 * M6 step 479 — a parcel media seek
 * is asked only while its stream
 * stands (docs/M6-AUDIO-STREAM-SEEK-
 * WHILE-SILENCED.md). Step 478 held a
 * seek asked of a preparing or
 * errored stream, but survey found
 * the plan still asking — and
 * advancing its seek clock — while
 * no media stream stood at all:
 * music off or disconnected releases
 * the media player (its URL leaves
 * the plan), so the seek landed on
 * step 478's DROPPED, yet the clock
 * moved past the position. Turning
 * music back on, or reconnecting,
 * therefore never re-asked it and
 * the media restarted from the
 * beginning, out of step with the
 * parcel, until the simulator
 * commanded a new time — the same
 * desync step 478 closed, one level
 * up. The pure rule: a seek is due
 * only while the stream stands,
 * at a distinct time past zero; the
 * plan advances its clock only
 * under the same standing, so a
 * position commanded while silenced
 * is asked the frame the stream
 * stands again. A stream standing
 * paused under the wearer's PAUSE
 * still takes the seek, as before.
 * Nothing is sent to the sim.
 */
fun parcelMediaSeekDue(
    streamStands: Boolean,
    timeSeconds: Float,
    lastSeekSeconds: Float,
    sameStream: Boolean = true,
    stopRewind: Boolean = false,
): Boolean = streamStands && when {
    timeSeconds > 0f ->
        !sameStream || timeSeconds != lastSeekSeconds
    // M6 step 481: zero is a commanded
    // position too — a TIME to the start,
    // or STOP resetting the time after a
    // nonzero TIME, on the stream that
    // was asked that nonzero time. The
    // > 0 gate dropped it while the
    // clock still advanced to zero, so
    // it was never re-asked and the
    // media played on from where it
    // stood. A fresh or reopened stream
    // already stands at zero (clock NaN,
    // or a new address), and zero asked
    // twice is asked once, so those
    // still seek nothing
    // (docs/M6-AUDIO-STREAM-SEEK-TO-ZERO.md).
    timeSeconds == 0f ->
        sameStream && (lastSeekSeconds > 0f ||
            // M6 step 484: STOP after
            // playing (or pausing) from a
            // commanded zero — the clock
            // stood at zero while the
            // player advanced past it, so
            // the transition itself is the
            // rewind ask. A fresh stream
            // (clock NaN) already stands
            // at zero and seeks nothing
            // (docs/M6-PARCEL-MEDIA-STOP-REWIND.md).
            (stopRewind && lastSeekSeconds == 0f))
    else -> false
}

/**
 * M6 step 484 — a STOP transition is
 * a rewind ask (docs/M6-PARCEL-MEDIA-
 * STOP-REWIND.md). Steps 481–483
 * rewound a zero commanded after a
 * nonzero TIME, but a STOP after
 * playing from zero with no TIME
 * ever commanded asked nothing: the
 * commanded time stood at zero the
 * whole play, the seek clock read
 * zero as already asked, and PLAY
 * resumed where the player stood
 * instead of restarting. The pure
 * rule reads the transition, not
 * the time: PLAYING or PAUSED into
 * STOPPED at zero. STOPPED into
 * STOPPED is no transition, and a
 * stopped state carrying a nonzero
 * time is not the command table's
 * STOP shape. Shared by the audio
 * plan and the parcel-video feed.
 * Nothing is sent to the sim.
 */
fun parcelMediaStopRewind(
    previousState: MediaState,
    playback: MediaPlayback,
): Boolean =
    previousState != MediaState.STOPPED &&
        playback.state == MediaState.STOPPED &&
        playback.timeSeconds == 0f

/**
 * M6 step 480 — a reopened parcel
 * media stream is asked its position
 * again (docs/M6-AUDIO-STREAM-SEEK-
 * REOPENED.md). Step 479 froze the
 * seek clock while no stream stood,
 * which re-asked a position
 * commanded while silenced — but
 * survey found the unchanged
 * position never re-asked: music
 * toggled off and on, a disconnect
 * and reconnect, or an UNLOAD and
 * return all release the player, so
 * the reopened stream starts from
 * the beginning, yet the frozen
 * clock read the standing commanded
 * time as already asked and no seek
 * was due. A ParcelMediaUpdate
 * naming a new address at the same
 * commanded time (the update does
 * not reset playback) met the same
 * silence on its fresh player. The
 * pure rules: the clock resets to
 * its first-standing NaN whenever
 * no stream stands, so the returning
 * stream is asked whatever time
 * then stands; and a seek is due on
 * a stream the clock was not asked
 * of, at the same time or any other
 * past zero. A stream standing
 * throughout still asks each
 * position once. Nothing is sent to
 * the sim.
 */
fun parcelMediaSeekClock(
    streamStands: Boolean,
    timeSeconds: Float,
): Float = if (streamStands) timeSeconds else Float.NaN

/**
 * M6 step 485 — a parcel audio seek
 * from the ended state resumes
 * playback (docs/M6-AUDIO-STREAM-
 * SEEK-FROM-ENDED.md). Step 466
 * stood a non-looping stream ended
 * while the simulator still
 * commands PLAYING, and seekNow
 * already cleared that end for a
 * deliberate move — but a player in
 * MediaPlayer's PlaybackCompleted
 * state does not start on seekTo,
 * and the seek-complete listener
 * only flipped the word to PLAYING.
 * The plan is applied on parcel
 * events, not per frame, and the
 * want never toggled, so a TIME
 * commanded after the end seeked a
 * silent player and claimed PLAYING
 * over the silence until some later
 * event re-applied the plan. The
 * pure rule: a seek that began from
 * the ended state resumes through
 * the player's own apply once the
 * seek completes — wanted, with no
 * stall or seek still standing. A
 * stall standing at seek-complete
 * holds the resume for its end; a
 * seek still standing at stall-end
 * holds it for seek-complete. An
 * ordinary seek (never ended) needs
 * no resume: the playing player
 * carries on platform-side, and an
 * unwanted seek stays paused for
 * the PLAY that follows. Nothing
 * is sent to the sim.
 */
fun audioStreamSeekFromEndedResumes(
    seekFromEnded: Boolean,
    wantPlaying: Boolean,
    buffering: Boolean,
    seeking: Boolean,
): Boolean = seekFromEnded && wantPlaying &&
    !buffering && !seeking

/**
 * M6 step 487 — a parcel audio
 * stream's address is never logged
 * (docs/M6-AUDIO-STREAM-ADDRESS-
 * LOG.md). The ported StreamPlayer
 * logged the full stream address on
 * a player error and on a failed
 * open, and surfaced the open
 * exception's own message as the
 * status word — a setDataSource
 * failure message can carry the
 * address it refused. Media
 * addresses are compare-only in
 * this shell (they identify the
 * parcel's stream, which is the
 * parcel owner's to publish in-world,
 * not ours to write to the device
 * log), so both log lines and the
 * status word are built here from
 * the error codes alone: the codes
 * stay for diagnosis, the address
 * and the exception text never
 * leave the player. Nothing is
 * sent to the sim.
 */
fun audioStreamErrorLog(
    what: Int,
    extra: Int,
): String = "Stream error $what/$extra"

/**
 * M6 step 487 — the failed-open
 * line, likewise address-free: it
 * serves as both the log line and
 * the status word, replacing the
 * exception message the port
 * surfaced verbatim.
 */
fun audioStreamOpenFailureLog(): String =
    "Could not open the stream"

/**
 * Whether an activity pause/resume should re-apply the
 * parcel-music plan (M6 step 915): only once something
 * exists to silence or restart — a started player or a
 * live session. A cold start's first onResume must not
 * create the lazy player a silent region never opens,
 * and a pause before login has nothing to silence.
 */
fun parcelMusicLifecycleReapply(
    playerStarted: Boolean,
    sessionStarted: Boolean,
): Boolean = playerStarted || sessionStarted
