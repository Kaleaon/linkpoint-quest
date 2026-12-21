package app.linkpoint.quest.tools

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.objectMediaEntryUrlOrNull
import app.linkpoint.quest.render.planMediaImpls
import app.linkpoint.quest.session.MediaControlAction
import app.linkpoint.quest.session.MediaControlOutcome
import app.linkpoint.quest.session.decideMediaControl
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 644 (M6 step 590)
 * lives in its own file, like sections
 * 332-643. UNVERIFIED-ON-DEVICE.
 *
 * Survey: object-media entry URLs, the
 * remainder step 589 left. The entry is
 * object-owner content and auto-play is on
 * by default; the trunk maps file: to WEB,
 * so a file:///sdcard/... entry reached a
 * JavaScript-enabled WebView's loadUrl
 * unchecked. objectMediaEntryUrlOrNull now
 * gates the plan and the manual PLAY:
 * http/https through step 589's gate, the
 * self-contained data: page and about:blank
 * step 418 left standing kept, everything
 * else refused like an oversize entry.
 * Safe, left: trunk Caps.fetch parse
 * (vendored). Shell-owned, no SEAM. Docs:
 * docs/M6-OBJECT-MEDIA-ENTRY-URL.md.
 */
internal fun objectMediaEntryUrlChecks(seed: File) {
    // --- 644. M6, object-media entry URL
    // scheme gate, step 590
    // (docs/M6-OBJECT-MEDIA-ENTRY-URL.md).
    val objectId = UUID(0, 5900)
    val mediaId = UUID(0, 5901)
    val diffuseId = UUID(0, 5902)
    fun entry(url: String) = MediaEntry(
        homeUrl = url, currentUrl = url, autoPlay = true,
        widthPx = 640, heightPx = 360,
        permsInteract = ObjectMediaPlayback.PERM_ALL,
        permsControl = ObjectMediaPlayback.PERM_ALL,
    )
    fun prim(url: String) = SimObject(
        localId = 7L, fullId = objectId,
        position = Vec3(10f, 20f, 30f),
        rotation = Quat.IDENTITY,
        textures = TextureEntry(
            FaceAppearance(
                diffuseId, floatArrayOf(1f, 1f, 1f, 1f),
                1f, 1f, 0f,
            ),
            emptyMap(),
        ),
        mediaTextureIds = listOf(mediaId),
        mediaEntries = listOf(entry(url)),
    )
    val good = listOf(
        "https://media.example/watch?v=1",
        "HTTP://EXAMPLE.COM/Page",
        "http://user:pass@host.example.invalid:8000/",
        "data:text/html,<p>hi</p>",
        "DATA:text/html;base64,PHB+aGk8L3A+",
        "about:blank",
    )
    val bad = listOf(
        "file:///sdcard/Download/page.html",
        "FILE:///etc/passwd",
        "content://media/external/file/1",
        "/sdcard/page.html",
        "javascript:alert(1)",
        "intent://scan#Intent;scheme=zxing;end",
        "libvlc://host.example.invalid/stream",
        "rtsp://host.example.invalid/stream",
        "about:config",
        "data:text/html,has space",
        "https:///no-host",
        "",
    )
    check("object media entry content urls kept bit-for-bit") {
        good.all { objectMediaEntryUrlOrNull(it) == it }
    }
    check("object media entry local and other schemes refused") {
        bad.all { objectMediaEntryUrlOrNull(it) == null }
    }
    check("object media refused entry gets no impl") {
        val plan = planMediaImpls(
            listOf(prim("file:///sdcard/page.html")),
            emptyMap(), true, true,
        )
        plan.impls.isEmpty() && plan.refusedEntries == 1
    }
    check("object media refused entry keeps standing impl") {
        val standing = planMediaImpls(
            listOf(prim("https://media.example/home")),
            emptyMap(), true, true,
        )
        val kept = planMediaImpls(
            listOf(prim("file:///sdcard/page.html")),
            standing.impls, true, true,
        )
        kept.impls.values.single().currentUrl ==
            "https://media.example/home" &&
            kept.refusedEntries == 0
    }
    check("object media data entry still loads web") {
        val plan = planMediaImpls(
            listOf(prim("data:text/html,hi")),
            emptyMap(), true, true,
        )
        plan.impls.values.single().plugin == MediaPlugin.WEB &&
            plan.impls.values.single().state ==
            MediaPlaybackState.LOADING
    }
    check("object media manual play refuses refused entry") {
        val idle = ObjectMediaPlayback.newImpl(
            objectId, 0, mediaId,
            entry("file:///sdcard/page.html"),
        )
        val d = decideMediaControl(
            entry("file:///sdcard/page.html"), idle,
            MediaControlAction.PLAY,
            isOwner = false, isGroupMember = false,
        )
        d.outcome == MediaControlOutcome.NO_URL &&
            d.impl.currentUrl.isEmpty()
    }
    check("object media manual play still loads https entry") {
        val idle = ObjectMediaPlayback.newImpl(
            objectId, 0, mediaId,
            entry("https://media.example/home"),
        )
        val d = decideMediaControl(
            entry("https://media.example/home"), idle,
            MediaControlAction.PLAY,
            isOwner = false, isGroupMember = false,
        )
        d.outcome == MediaControlOutcome.APPLIED &&
            d.impl.currentUrl == "https://media.example/home"
    }
    check("object media entry gate at plan and play surfaces") {
        val plan = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "render/MediaPlaybackPlan.kt",
        ).readText()
        val controls = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "session/MediaControls.kt",
        ).readText()
        "fun objectMediaEntryUrlOrNull(" in plan &&
            "objectMediaEntryUrlOrNull(entryUrl) == null" in plan &&
            "objectMediaEntryUrlOrNull(url) == null" in controls
    }
}
