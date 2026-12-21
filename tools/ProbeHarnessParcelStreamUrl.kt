package app.linkpoint.quest.tools

import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.quest.xr.parcelMusicStatusLine
import app.linkpoint.quest.xr.parcelStreamUrlOrNull
import app.linkpoint.quest.xr.playableParcelMedia
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 643 (M6 step 589)
 * lives in its own file, like sections
 * 332-642. UNVERIFIED-ON-DEVICE.
 *
 * Survey: media/parcel URLs, the
 * remainder step 588 left. The parcel's
 * MusicURL / MediaURL is parcel-owner
 * content and music is on by default;
 * handed to MediaPlayer.setDataSource
 * unchecked, a bare path or file: /
 * content: URL opens a local file on
 * the headset. parcelStreamUrlOrNull
 * now gates the music plan, the audio
 * media rule, the parcel video rule and
 * the MUSIC row: http/https with a
 * non-empty host and a dialable port,
 * content forms (case, userinfo,
 * fragment, no path) bit-for-bit, a
 * refused URL reading as no stream.
 * Safe, left: object-media entry URLs
 * (navigation already http/https-only),
 * trunk Caps.fetch parse (vendored).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-PARCEL-STREAM-URL.md.
 */
internal fun parcelStreamUrlChecks(seed: File) {
    // --- 643. M6, parcel stream URL
    // scheme gate, step 589
    // (docs/M6-PARCEL-STREAM-URL.md).
    val good = listOf(
        "http://example.com/stream.mp3",
        "https://radio.example.invalid:8443/live",
        "HTTP://EXAMPLE.COM/Stream",
        "http://user:pass@host.example.invalid:8000/;",
        "http://host.example.invalid",
        "https://host.example.invalid/path?x=1#frag",
        "http://[2001:db8::1]:8000/stream",
        "http://127.0.0.1:9000/local-stream",
    )
    val bad = listOf(
        "/sdcard/Music/song.mp3",
        "file:///sdcard/Music/song.mp3",
        "content://media/external/audio/1",
        "rtsp://host.example.invalid/stream",
        "data:audio/mpeg;base64,AAAA",
        "javascript:alert(1)",
        "//host.example.invalid/stream",
        "http:///stream",
        "http://:8000/stream",
        "http://host.example.invalid:0/stream",
        "http://host.example.invalid:65536/stream",
        "http://host.example.invalid:abc/stream",
        "http://host.example.invalid/stream name.mp3",
        "http:\\\\host.example.invalid\\stream",
        "",
        "   ",
    )
    check("parcel stream content urls kept bit-for-bit") {
        good.all { parcelStreamUrlOrNull(it) == it }
    }
    check("parcel stream local and other schemes refused") {
        bad.all { parcelStreamUrlOrNull(it) == null }
    }
    check("parcel stream port bounds dialable") {
        parcelStreamUrlOrNull(
            "http://host.example.invalid:1/s",
        ) != null &&
            parcelStreamUrlOrNull(
                "http://host.example.invalid:65535/s",
            ) != null &&
            parcelStreamUrlOrNull(
                "http://host.example.invalid:/s",
            ) == null
    }
    check("parcel stream bracketed host forms") {
        parcelStreamUrlOrNull("http://[::1]/s") != null &&
            parcelStreamUrlOrNull("http://[]/s") == null &&
            parcelStreamUrlOrNull("http://[::1]x/s") == null
    }
    val id = UUID.fromString(
        "11111111-2222-3333-4444-555555555555",
    )
    fun audio(url: String) = ParcelMedia(
        url, id, false, "audio/mpeg", "", 0, 0, false,
    )
    check("parcel audio media follows the gate") {
        playableParcelMedia(
            audio("http://example.com/media.mp3"),
        ) != null &&
            playableParcelMedia(
                audio("file:///sdcard/song.mp3"),
            ) == null &&
            playableParcelMedia(audio("/sdcard/song.mp3")) == null
    }
    check("parcel music row reads refused as no stream") {
        parcelMusicStatusLine(
            true, "file:///sdcard/song.mp3", "PLAYING",
        ) == "NO STREAM" &&
            parcelMusicStatusLine(
                true, "http://example.com/stream.mp3", "PLAYING",
            ) == "PLAYING" &&
            parcelMusicStatusLine(false, null, "IDLE") ==
            "MUSIC OFF"
    }
    check("parcel stream gate at every parcel surface") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "xr/VrParcelMusic.kt",
        ).readText()
        "fun parcelStreamUrlOrNull(" in src &&
            "parcel?.musicUrl?.let(::parcelStreamUrlOrNull)" in src &&
            src.split("parcelStreamUrlOrNull(it.url)").size == 3
    }
    check("parcel stream refused is absent not blank") {
        parcelStreamUrlOrNull("file:///etc/passwd") == null &&
            parcelStreamUrlOrNull("http://example.com") ==
            "http://example.com"
    }
}
