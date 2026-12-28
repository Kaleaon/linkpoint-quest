package app.linkpoint.quest.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageFormat
import android.media.AudioAttributes
import android.media.ImageReader
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.textclassifier.TextClassifier
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebSettings
import android.os.Message
import android.webkit.GeolocationPermissions
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.net.http.SslError
import android.webkit.ClientCertRequest
import android.webkit.ConsoleMessage
import android.webkit.SafeBrowsingResponse
import android.webkit.ServiceWorkerController
import android.webkit.TracingController
import android.webkit.WebViewDatabase
import android.webkit.HttpAuthHandler
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebStorage
import android.webkit.WebViewClient
import android.webkit.WebViewRenderProcess
import android.webkit.WebViewRenderProcessClient
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaFrame
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.session.MEDIA_FIELD_PROBE_JS
import app.linkpoint.quest.session.MediaClickDelivery
import app.linkpoint.quest.session.MediaDispositionProber
import app.linkpoint.quest.session.MediaHeadDisposition
import app.linkpoint.quest.session.MediaHistoryDirection
import app.linkpoint.quest.session.MediaHistoryMove
import app.linkpoint.quest.session.MediaNewWindow
import app.linkpoint.quest.session.MediaWindowClose
import app.linkpoint.quest.session.mediaWindowClose
import app.linkpoint.quest.session.MediaJsDialog
import app.linkpoint.quest.session.MediaJsDialogKind
import app.linkpoint.quest.session.mediaJsDialog
import app.linkpoint.quest.session.MediaPermission
import app.linkpoint.quest.session.MediaPermissionKind
import app.linkpoint.quest.session.mediaPermission
import app.linkpoint.quest.session.mediaPermissionKind
import app.linkpoint.quest.session.MediaFileChooser
import app.linkpoint.quest.session.mediaFileChooser
import app.linkpoint.quest.session.MediaBeforeUnload
import app.linkpoint.quest.session.mediaBeforeUnload
import app.linkpoint.quest.session.MediaRendererGone
import app.linkpoint.quest.session.mediaRendererGone
import app.linkpoint.quest.session.MediaSslError
import app.linkpoint.quest.session.MediaSslErrorKind
import app.linkpoint.quest.session.mediaSslError
import app.linkpoint.quest.session.mediaSslErrorKind
import app.linkpoint.quest.session.MediaHttpAuth
import app.linkpoint.quest.session.mediaHttpAuth
import app.linkpoint.quest.session.MediaClientCert
import app.linkpoint.quest.session.mediaClientCert
import app.linkpoint.quest.session.MediaFormResubmission
import app.linkpoint.quest.session.mediaFormResubmission
import app.linkpoint.quest.session.MediaSafeBrowsing
import app.linkpoint.quest.session.MediaSafeBrowsingKind
import app.linkpoint.quest.session.mediaSafeBrowsing
import app.linkpoint.quest.session.mediaSafeBrowsingKind
import app.linkpoint.quest.session.MediaFullscreen
import app.linkpoint.quest.session.mediaFullscreen
import app.linkpoint.quest.session.MediaRedirectLoop
import app.linkpoint.quest.session.mediaRedirectLoop
import app.linkpoint.quest.session.MediaHttpError
import app.linkpoint.quest.session.mediaHttpError
import app.linkpoint.quest.session.MediaConsole
import app.linkpoint.quest.session.mediaConsole
import app.linkpoint.quest.session.MediaLoginRequest
import app.linkpoint.quest.session.mediaLoginRequest
import app.linkpoint.quest.session.MediaTitle
import app.linkpoint.quest.session.mediaTitle
import app.linkpoint.quest.session.mediaTitleText
import app.linkpoint.quest.session.MediaProgress
import app.linkpoint.quest.session.mediaProgress
import app.linkpoint.quest.session.mediaProgressBucket
import app.linkpoint.quest.session.MediaIcon
import app.linkpoint.quest.session.mediaIcon
import app.linkpoint.quest.session.MediaTouchIconUrl
import app.linkpoint.quest.session.mediaTouchIconUrl
import app.linkpoint.quest.session.MediaFocusRequest
import app.linkpoint.quest.session.mediaFocusRequest
import app.linkpoint.quest.session.MediaPageCommitVisible
import app.linkpoint.quest.session.mediaPageCommitVisible
import app.linkpoint.quest.session.MediaScaleChange
import app.linkpoint.quest.session.mediaScaleChange
import app.linkpoint.quest.session.mediaScalePercent
import app.linkpoint.quest.session.MediaResourceLoad
import app.linkpoint.quest.session.mediaResourceLoad
import app.linkpoint.quest.session.MediaUnhandledKey
import app.linkpoint.quest.session.mediaUnhandledKey
import app.linkpoint.quest.session.MediaPermissionCanceled
import app.linkpoint.quest.session.mediaPermissionCanceled
import app.linkpoint.quest.session.MediaKeyOverride
import app.linkpoint.quest.session.mediaKeyOverride
import app.linkpoint.quest.session.MediaQuotaExceeded
import app.linkpoint.quest.session.mediaQuotaExceeded
import app.linkpoint.quest.session.MediaVideoPoster
import app.linkpoint.quest.session.mediaVideoPoster
import app.linkpoint.quest.session.MediaVideoProgress
import app.linkpoint.quest.session.mediaVideoProgress
import app.linkpoint.quest.session.MediaVisitedHistory
import app.linkpoint.quest.session.mediaVisitedHistory
import app.linkpoint.quest.session.MediaJsTimeout
import app.linkpoint.quest.session.mediaJsTimeout
import app.linkpoint.quest.session.MediaInterceptRequest
import app.linkpoint.quest.session.mediaInterceptRequest
import app.linkpoint.quest.session.MediaRenderUnresponsive
import app.linkpoint.quest.session.mediaRenderUnresponsive
import app.linkpoint.quest.session.MediaPlayerInfo
import app.linkpoint.quest.session.mediaPlayerInfo
import app.linkpoint.quest.session.MediaBuffering
import app.linkpoint.quest.session.mediaBuffering
import app.linkpoint.quest.session.MediaVideoSize
import app.linkpoint.quest.session.mediaVideoSize
import app.linkpoint.quest.session.MediaTimedText
import app.linkpoint.quest.session.mediaTimedText
import app.linkpoint.quest.session.MediaEnded
import app.linkpoint.quest.session.mediaEnded
import app.linkpoint.quest.session.MediaDrmInfo
import app.linkpoint.quest.session.mediaDrmInfo
import app.linkpoint.quest.session.MediaRoutingChange
import app.linkpoint.quest.session.mediaRoutingChange
import app.linkpoint.quest.session.MediaTimeDiscontinuity
import app.linkpoint.quest.session.mediaTimeDiscontinuity
import app.linkpoint.quest.session.MediaSubtitleData
import app.linkpoint.quest.session.mediaSubtitleData
import app.linkpoint.quest.session.MediaTimedMetadata
import app.linkpoint.quest.session.mediaTimedMetadata
import app.linkpoint.quest.session.MediaProbedNavigation
import app.linkpoint.quest.session.UrlConnectionMediaHeadProber
import app.linkpoint.quest.session.mediaLinkProbeOwed
import app.linkpoint.quest.session.mediaProbedNavigation
import app.linkpoint.quest.session.mediaDecoderHistory
import app.linkpoint.quest.session.mediaHistoryMove
import app.linkpoint.quest.session.MediaPageNavigation
import app.linkpoint.quest.session.mediaNewWindow
import app.linkpoint.quest.session.PARCEL_MEDIA_KEY
import app.linkpoint.quest.session.mediaDownloadRefusal
import app.linkpoint.quest.session.mediaPageNavigation
import app.linkpoint.quest.session.MediaKeyAction
import app.linkpoint.quest.session.MediaKeyDelivery
import app.linkpoint.quest.session.MediaTouchPhase
import app.linkpoint.quest.session.MediaDecoderCommand
import app.linkpoint.quest.session.MediaDecoderSource
import app.linkpoint.quest.session.MediaYuvPlane
import app.linkpoint.quest.session.WEB_CAPTURE_INTERVAL_MS
import app.linkpoint.quest.session.VIDEO_FRAME_INTERVAL_MS
import app.linkpoint.quest.session.mediaCallbackCurrent
import app.linkpoint.quest.session.mediaDecoderSize
import app.linkpoint.quest.session.mediaDecoderVolume
import app.linkpoint.quest.session.mediaFrameDue
import app.linkpoint.quest.session.mediaDecoderSeekFromEndedResumes
import app.linkpoint.quest.session.MediaDecoderLifecycle
import app.linkpoint.quest.session.mediaDecoderEffectivelyPaused
import app.linkpoint.quest.session.mediaDecoderGatePausedAfter
import app.linkpoint.quest.session.mediaDecoderLifecycle
import app.linkpoint.quest.session.mediaSeekMs
import app.linkpoint.quest.session.packArgbMediaFrame
import app.linkpoint.quest.session.packYuv420MediaFrame
import app.linkpoint.quest.audio.audioFocusGateOpen
import app.linkpoint.quest.audio.audioFocusMediaSounding
import app.linkpoint.quest.audio.audioFocusVolume

/**
 * M6 step 410 — the Android media decoder
 * platform half (docs/M6-MEDIA-DECODER-PLATFORM.md).
 *
 * Step 409 ordered decoder sessions through
 * [MediaDecoderSource] and packed frames
 * purely; this is the source that actually
 * decodes: a WebView drawn to a Bitmap for
 * WEB, a MediaPlayer feeding an ImageReader
 * (YUV_420_888) for VIDEO. Frames pack
 * through step 409's `MediaFramePack` and
 * report through [onFrame] (the activity
 * forwards to `ViewerSession
 * .submitMediaFrame` — only a real frame
 * makes an impl PLAYING); decoder deaths
 * report through [onFailure] with the URL
 * the decoder was on (the activity forwards
 * to `reportMediaDecoderFailure`, whose
 * bounded retry decides what happens next).
 * Parcel video shares this source when its
 * caller lands; parcel audio stays the
 * parcel music player's.
 *
 * Threading: [apply] may be called from the
 * snapshot thread; every command marshals
 * to the main thread (WebView and
 * MediaPlayer are main-thread), and every
 * callback fires there. The activity owns
 * the lifetime like the parcel music
 * player's: created lazily, [release] on
 * destroy.
 *
 * Honesty rules, recorded not faked:
 * - A WEB face submits no frame until the
 *   page finishes loading — a blank
 *   pre-load capture must not switch the
 *   face or claim PLAYING. After that,
 *   captures ride [WEB_CAPTURE_INTERVAL_MS];
 *   a page that never finishes submits
 *   nothing and the impl sits LOADING.
 * - A VIDEO face submits only frames the
 *   ImageReader actually delivered, capped
 *   at [VIDEO_FRAME_INTERVAL_MS]; a stream
 *   that errors reports failure, a stream
 *   that ends (no loop) keeps its last
 *   frame and reports nothing.
 * - Pause/volume/seek/stop are honoured
 *   where the platform has the verb:
 *   MediaPlayer takes all four; a WebView
 *   pauses (capture stops, `onPause`) and
 *   stops (destroy), but has no volume or
 *   seek verb — those commands are dropped
 *   for WEB, recorded here, not faked.
 *   Start-paused video still produces its
 *   first frame (start, then pause on that
 *   frame) so the face can switch while
 *   playback waits, step 407's rule.
 * - The lifecycle gate (M6 step 916)
 *   pauses playing decoders while the
 *   activity stands backgrounded and
 *   resumes only what it paused; the
 *   commanded word is never rewritten
 *   (docs/M6-MEDIA-DECODER-LIFECYCLE.md).
 * - Every Start takes a fresh generation;
 *   late callbacks from a stopped/replaced
 *   decoder are dropped whole
 *   (`mediaCallbackCurrent`).
 * - URLs are user content: never logged
 *   here (no Log calls at all).
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it: offscreen WebView draw,
 * ImageReader YUV support and capture
 * timing are exactly what a device run
 * decides.
 */
class AndroidMediaDecoderSource(
    private val context: Context,
    private val onFrame: (
        key: MediaFaceKey,
        url: String,
        frame: MediaFrame,
    ) -> Unit,
    private val onFailure: (
        key: MediaFaceKey,
        url: String,
    ) -> Unit,
    /**
     * A delivered tap lifted on a live
     * page and the field probe answered
     * (M6 step 415): the face, its URL,
     * and the probe's raw answer for
     * `mediaFieldKind` to parse. The
     * probe reads the active element's
     * kind only, never a value.
     */
    private val onFieldFocus: (
        key: MediaFaceKey,
        url: String,
        probe: String?,
    ) -> Unit = { _, _, _ -> },
    /**
     * The page tried to navigate its main
     * frame to a different http/https
     * document (M6 step 418 —
     * docs/M6-MEDIA-PAGE-NAVIGATE.md): the
     * face, the URL its decoder stands
     * on, and the candidate. The load is
     * already stopped here; the activity
     * forwards to `ViewerSession
     * .navigateMedia`, whose whitelist /
     * perms decision moves the impl and
     * the snapshot reconcile replaces
     * (or keeps) this decoder. Parcel
     * media never reports — it has no
     * entry to gate.
     */
    private val onPageNavigation: (
        key: MediaFaceKey,
        standingUrl: String,
        candidateUrl: String,
    ) -> Unit = { _, _, _ -> },
    /**
     * A VIDEO decoder's reported position
     * (M6 step 419 — docs/M6-MEDIA-SEEK.md):
     * the face, its URL, and MediaPlayer's
     * currentPosition / duration in ms
     * (duration -1 when unknown). Reported
     * on delivered frames, on seek-complete
     * and on pause — the moments the truth
     * moves or settles. A WEB decoder never
     * reports: a page has no position this
     * shell can claim.
     */
    private val onPosition: (
        key: MediaFaceKey,
        url: String,
        positionMs: Int,
        durationMs: Int,
    ) -> Unit = { _, _, _, _ -> },
    /**
     * The page offered a download (M6
     * step 420 — docs/M6-MEDIA-DOWNLOAD.md):
     * the face, whether it is object
     * media (false only for the parcel
     * key), and the candidate URL for
     * `mediaDownloadRefusal` to classify.
     * Nothing is downloaded here — no
     * file, no external app, no sim
     * POST; the activity only reports
     * the refusal. The standing page
     * keeps standing.
     */
    private val onDownload: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        candidateUrl: String?,
    ) -> Unit = { _, _, _ -> },
    /**
     * A new-window request was refused
     * or blocked (M6 step 421 —
     * docs/M6-MEDIA-NEW-WINDOW.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. A candidate that
     * may load never reaches here: it
     * reports through [onPageNavigation]
     * (object) or loads in the standing
     * WebView (parcel / same document).
     * No second window is ever created
     * as a surface.
     */
    private val onNewWindow: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaNewWindow,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page called
     * `window.close()` (M6 step 424 —
     * docs/M6-MEDIA-WINDOW-CLOSE.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. The page is the
     * wearer's media surface, not the
     * page's to close, so nothing is
     * destroyed, stopped or navigated
     * here and the sim is never told;
     * the activity only reports the
     * refusal. Before this step the
     * chrome client had no close
     * handling and the call vanished
     * silently.
     */
    private val onWindowClose: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaWindowClose,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page asked for a
     * JavaScript dialog (M6 step 425 —
     * docs/M6-MEDIA-JS-DIALOG.md): the
     * face, whether it is object media,
     * which dialog, and the pure
     * decision for the status line. No
     * dialog is shown and the script is
     * resumed at once with the refusal
     * answer (alert acknowledged,
     * confirm no, prompt nothing); the
     * dialog text and page URL are
     * never read, shown or logged, and
     * the sim is never told. Before
     * this step the platform default
     * showed its own dialog on the
     * offscreen WebView and suspended
     * the script behind it.
     */
    private val onJsDialog: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        kind: MediaJsDialogKind,
        decision: MediaJsDialog,
    ) -> Unit = { _, _, _, _ -> },
    /**
     * The standing page asked for a
     * permission (M6 step 426 —
     * docs/M6-MEDIA-PERMISSION.md): the
     * face, whether it is object media,
     * the coarse kind asked for, and
     * the pure decision for the status
     * line. Nothing is ever granted —
     * the wearer's camera, microphone
     * and location are not handed to a
     * media-prim page, and no grant
     * path exists — the origin is never
     * read for display or logging, and
     * the sim is never told. Before
     * this step the platform default
     * denied silently and the wearer
     * never learned the page had asked.
     */
    private val onPermissionRequest: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        kind: MediaPermissionKind,
        decision: MediaPermission,
    ) -> Unit = { _, _, _, _ -> },
    /**
     * The standing page asked for a
     * file chooser (M6 step 427 —
     * docs/M6-MEDIA-FILE-CHOOSER.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. No chooser is
     * ever shown and no file is handed
     * to a media-prim page — no picker
     * path exists — the accepted types
     * and any filename are never read,
     * shown or logged, and the sim is
     * never told. Before this step the
     * platform default refused silently
     * and the wearer never learned the
     * page had asked for a file.
     */
    private val onFileChooser: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaFileChooser,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page's beforeunload
     * guard fired (M6 step 428 —
     * docs/M6-MEDIA-BEFOREUNLOAD.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. The guard never
     * holds the wearer — the unload is
     * confirmed to proceed — no dialog
     * is shown, the URL and the
     * handler's message are never read,
     * shown or logged, and the sim is
     * never told. Before this step the
     * platform default showed its own
     * dialog or suspended the script
     * behind the offscreen WebView, so
     * the page could block a navigation
     * the wearer ordered.
     */
    private val onBeforeUnload: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaBeforeUnload,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page's renderer
     * process died (M6 step 429 —
     * docs/M6-MEDIA-RENDERER-GONE.md):
     * the face, whether it is object
     * media, and the pure crash/killed
     * classification for the status
     * line. Fires before [onFailure]
     * retires the decoder, so the
     * wearer hears why the face went
     * dark; the bounded retry behind
     * [onFailure] decides what stands
     * next. Before this step the
     * platform default killed the
     * whole app process with the
     * renderer. The page URL is never
     * read for the report.
     */
    private val onRendererGone: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        gone: MediaRendererGone,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page's TLS certificate
     * failed validation (M6 step 430 —
     * docs/M6-MEDIA-SSL-AUTH.md): the
     * face, whether it is object media,
     * the coarse error kind, and the pure
     * decision for the status line. The
     * load is always cancelled — proceed
     * is never called, a media-prim page
     * does not get to talk the wearer
     * past TLS — the URL, host and
     * certificate are never read for
     * display or logging, and the sim is
     * never told. Before this step the
     * platform default cancelled silently.
     */
    private val onSslError: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        kind: MediaSslErrorKind,
        decision: MediaSslError,
    ) -> Unit = { _, _, _, _ -> },
    /**
     * The standing page answered an HTTP
     * authentication challenge (M6 step
     * 430): the face, whether it is
     * object media, and the pure decision
     * for the status line. The challenge
     * is always cancelled — no credential
     * is ever supplied to a media-prim
     * page — the host and realm are never
     * read, and the sim is never told.
     * Before this step the platform
     * default cancelled silently.
     */
    private val onHttpAuth: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaHttpAuth,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page's server asked
     * for a client certificate (M6 step
     * 431 — docs/M6-MEDIA-CLIENT-CERT.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. The request is
     * always cancelled — no certificate
     * is ever presented to a media-prim
     * page — the host, port, key types
     * and issuers are never read, and
     * the sim is never told. Before this
     * step the platform default
     * cancelled silently.
     */
    private val onClientCert: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaClientCert,
    ) -> Unit = { _, _, _ -> },
    /**
     * A history move landed on a POST
     * result (M6 step 432 — docs/M6-
     * MEDIA-FORM-SAFEBROWSING.md): the
     * face, whether it is object media,
     * and the pure decision for the
     * status line. dontResend is always
     * sent — form data is never replayed
     * — the URL and form data are never
     * read, and the sim is never told.
     * Before this step the platform
     * default refused silently.
     */
    private val onFormResubmission: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaFormResubmission,
    ) -> Unit = { _, _, _ -> },
    /**
     * Safe Browsing flagged the standing
     * page (M6 step 432): the face,
     * whether it is object media, the
     * coarse threat kind, and the pure
     * decision. backToSafety is always
     * sent — never proceed, never the
     * platform interstitial — the URL is
     * never read, and the sim is never
     * told. Before this step the
     * platform default showed its
     * interstitial on the offscreen face.
     */
    private val onSafeBrowsing: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        kind: MediaSafeBrowsingKind,
        decision: MediaSafeBrowsing,
    ) -> Unit = { _, _, _, _ -> },
    /**
     * The standing page asked for HTML5
     * fullscreen (M6 step 433 — docs/M6-
     * MEDIA-FULLSCREEN.md): the face,
     * whether it is object media, and
     * the pure decision for the status
     * line. The prim face is the
     * surface, so the ask is always
     * refused — onCustomViewHidden is
     * invoked and the custom view is
     * never retained or shown — the URL
     * is never read, and the sim is
     * never told. Before this step the
     * platform default answered with no
     * report.
     */
    private val onFullscreen: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaFullscreen,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page looped through
     * redirects past the platform limit
     * (M6 step 434 — docs/M6-MEDIA-
     * REDIRECT-LOOP.md): the face,
     * whether it is object media, and
     * the pure decision for the status
     * line. The loop is always refused
     * — the cancel message is sent and
     * the continue message never is —
     * the URL is never read, and the
     * sim is never told. Before this
     * step the platform default
     * cancelled with no report.
     */
    private val onRedirectLoop: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaRedirectLoop,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page answered with
     * an HTTP error status (M6 step
     * 435 — docs/M6-MEDIA-HTTP-
     * ERROR.md): the face, whether it
     * is object media, the numeric
     * status code, and the pure
     * decision for the status line.
     * Only a main-frame 4xx/5xx
     * reports; the decoder is not
     * stopped — the error body renders
     * as the platform gives it — the
     * URL, reason phrase, headers and
     * body are never read, and the sim
     * is never told. Before this step
     * the platform default rendered
     * with no report.
     */
    private val onHttpError: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        statusCode: Int,
        decision: MediaHttpError,
    ) -> Unit = { _, _, _, _ -> },
    /**
     * The standing page's script logged
     * a console error (M6 step 436 —
     * docs/M6-MEDIA-CONSOLE.md): the
     * face, whether it is object
     * media, and the pure decision for
     * the status line. Only the ERROR
     * level reports; every other level
     * is chatter and reports nothing.
     * The decoder is not stopped — a
     * script error does not end the
     * page — the message text, source
     * id and line number are never
     * read, and the sim is never told.
     * Before this step the platform
     * default left console output
     * unhandled, to its own logging of
     * page content, with no report.
     */
    private val onConsoleError: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaConsole,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page asked the
     * platform to log it in
     * automatically (M6 step 437 —
     * docs/M6-MEDIA-LOGIN-REQUEST.md):
     * the face, whether it is object
     * media, and the pure decision
     * for the status line. The
     * request is always refused — no
     * auto-login is attempted and no
     * credential is supplied — the
     * decoder is not stopped (the
     * page continues
     * unauthenticated), the realm,
     * account and args are never
     * read, and the sim is never
     * told. Before this step the
     * platform default could try an
     * auto-login through the device
     * account store, with no report.
     */
    private val onLoginRequest: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaLoginRequest,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page announced its
     * title (M6 step 438 —
     * docs/M6-MEDIA-TITLE.md): the
     * face, whether it is object
     * media, the sanitised title text,
     * and the pure decision for the
     * status line. Only a non-blank
     * title reports; a blank or absent
     * one is silent. The decoder is
     * not stopped — a title is
     * information, not a refusal. The
     * title is page content shown only
     * on the wearer's own status line:
     * never logged, never reported to
     * the grid, and the sim is never
     * told. Before this step the
     * platform default dropped the
     * title silently.
     */
    private val onTitle: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        title: String,
        decision: MediaTitle,
    ) -> Unit = { _, _, _, _ -> },
    /**
     * The standing page's loading
     * progress crossed into a new
     * bucket (M6 step 439 —
     * docs/M6-MEDIA-PROGRESS.md): the
     * face, whether it is object
     * media, the bucket reached
     * (0/25/50/75/100), and the pure
     * decision for the status line.
     * Only a bucket different from
     * the one last reported for the
     * decoder reports; repeats inside
     * a bucket and invalid values are
     * silent. The decoder is not
     * stopped — progress is
     * information, not a refusal.
     * Only the numeric progress is
     * read; no URL, title or page
     * content, and the sim is never
     * told. Before this step the
     * platform default dropped
     * progress silently.
     */
    private val onProgress: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        bucket: Int,
        decision: MediaProgress,
    ) -> Unit = { _, _, _, _ -> },
    /**
     * The standing page announced its
     * first usable icon (M6 step 440 —
     * docs/M6-MEDIA-ICON.md): the face,
     * whether it is object media, the
     * icon's dimensions, and the pure
     * decision for the status line.
     * Only the first icon per decoder
     * reports; repeats and degenerate
     * icons are silent. The bitmap
     * itself is never retained, shown
     * or logged — only its width and
     * height are read. The decoder is
     * not stopped — an icon is
     * information, not a refusal — and
     * the sim is never told. Before
     * this step the platform default
     * dropped the icon silently.
     */
    private val onIcon: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        width: Int,
        height: Int,
        decision: MediaIcon,
    ) -> Unit = { _, _, _, _, _ -> },
    /**
     * The standing page announced its
     * first touch-icon URL (M6 step 441
     * — docs/M6-MEDIA-TOUCH-ICON.md):
     * the face, whether it is object
     * media, whether the platform calls
     * the icon precomposed, and the pure
     * decision for the status line.
     * Only the first announcement per
     * decoder reports; repeats and blank
     * URLs are silent. The URL itself is
     * never retained, shown, logged or
     * fetched — only its non-blankness
     * is read. The decoder is not
     * stopped — a touch icon is
     * information, not a refusal — and
     * the sim is never told. Before
     * this step the platform default
     * dropped the announcement silently.
     */
    private val onTouchIconUrl: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        precomposed: Boolean,
        decision: MediaTouchIconUrl,
    ) -> Unit = { _, _, _, _ -> },
    /**
     * The standing page asked for
     * focus (M6 step 442 —
     * docs/M6-MEDIA-FOCUS-REQUEST.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. Only the first
     * request per decoder reports;
     * repeats are silent. Focus is NOT
     * granted — the VR face has no
     * focus surface to hand over, and
     * granting it is a deliberate
     * future decision — and the
     * decoder is not stopped: asking
     * is information, not a refusal.
     * The sim is never told. Before
     * this step the platform default
     * dropped the request silently.
     */
    private val onFocusRequest: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaFocusRequest,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page's content first
     * became visible (M6 step 443 —
     * docs/M6-MEDIA-PAGE-VISIBLE.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. Only the first
     * visible commit per decoder
     * reports; repeats are silent. The
     * page address the platform hands
     * over is never read, retained or
     * logged, and the decoder is not
     * stopped: becoming visible is
     * information, not a refusal. The
     * sim is never told. Before this
     * step the platform default dropped
     * the moment silently.
     */
    private val onPageVisible: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaPageCommitVisible,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page's scale moved
     * (M6 step 444 —
     * docs/M6-MEDIA-SCALE.md): the
     * face, whether it is object media,
     * the new scale, and the pure
     * decision for the status line.
     * Only a rounded percent different
     * from the one last reported for
     * the decoder reports; repeats,
     * sub-percent jitter and invalid
     * values are silent. Only the
     * numeric new scale is read; no
     * address or page content, and the
     * decoder is not stopped: a scale
     * change is information, not a
     * refusal. The sim is never told.
     * Before this step the platform
     * default dropped scale changes
     * silently.
     */
    private val onScaleChange: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        newScale: Float,
        decision: MediaScaleChange,
    ) -> Unit = { _, _, _, _ -> },
    /**
     * The standing page announced a
     * resource load (M6 step 445 —
     * docs/M6-MEDIA-RESOURCE-LOAD.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. Only the first
     * non-blank announcement a decoder
     * makes reports; the platform fires
     * per subresource, and repeats
     * would flood the status line with
     * identical content-free lines.
     * Only the announcement's
     * non-blankness is read; the
     * address text is never retained,
     * shown, logged or fetched, and
     * the decoder is not stopped:
     * loading a resource is
     * information, not a refusal. The
     * sim is never told. Before this
     * step the platform default dropped
     * resource announcements silently.
     */
    private val onResourceLoad: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaResourceLoad,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page left a key
     * unhandled (M6 step 446 —
     * docs/M6-MEDIA-UNHANDLED-KEY.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. Only the first
     * present event a decoder reports
     * is shown; the platform may fire
     * per key press, and repeats would
     * restate the identical
     * content-free line. Only the
     * event's presence is read; which
     * key it was is never read,
     * retained, shown or logged, and
     * the decoder is not stopped: an
     * unhandled key is information,
     * not a refusal. The sim is never
     * told. Before this step the
     * platform default dropped
     * unhandled keys silently.
     */
    private val onUnhandledKey: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaUnhandledKey,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page's permission
     * request was canceled (M6 step
     * 447 — docs/M6-MEDIA-PERMISSION-
     * CANCELED.md): the face, whether
     * it is object media, and the
     * pure decision for the status
     * line. Only the first present
     * request a decoder reports is
     * shown; the platform may fire
     * per canceled request, and
     * repeats would restate the
     * identical content-free line.
     * Only the request's presence is
     * read; its origin and resources
     * are never read, retained, shown
     * or logged, and the decoder is
     * not stopped: a canceled request
     * is information, not a refusal.
     * Step 426's refusal of each ask
     * stands unchanged. The sim is
     * never told. Before this step
     * the platform default dropped
     * canceled requests silently.
     */
    private val onPermissionCanceled: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaPermissionCanceled,
    ) -> Unit = { _, _, _ -> },
    /**
     * The platform offered the standing
     * page's key to the host first (M6
     * step 448 —
     * docs/M6-MEDIA-KEY-OVERRIDE.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. Only the first
     * present event a decoder reports
     * is shown; the platform may fire
     * per key press, and repeats would
     * restate the identical
     * content-free line. Only the
     * event's presence is read; which
     * key it was is never read,
     * retained, shown or logged, the
     * answer stays the default false
     * so the page still gets the key,
     * and the decoder is not stopped:
     * an offered key is information,
     * not a refusal. The sim is never
     * told. Before this step the
     * platform default answered
     * silently.
     */
    private val onKeyOverride: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaKeyOverride,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page's storage
     * quota was exceeded (M6 step
     * 449 — docs/M6-MEDIA-QUOTA-
     * EXCEEDED.md): the face, whether
     * it is object media, and the
     * pure decision for the status
     * line. Only the first present
     * updater a decoder reports is
     * shown; the platform may fire
     * per exceeded request, and
     * repeats would restate the
     * identical content-free line.
     * Only the updater's presence is
     * read; the site, database and
     * sizes are never read, retained,
     * shown or logged, the updater
     * is never called so no new
     * quota is granted, and the
     * decoder is not stopped: an
     * exceeded quota is information,
     * not a refusal. The sim is never
     * told. Before this step the
     * platform default answered
     * silently.
     */
    private val onQuotaExceeded: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaQuotaExceeded,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page asked for
     * a default video poster (M6
     * step 450 — docs/M6-MEDIA-
     * VIDEO-POSTER.md): the face,
     * whether it is object media,
     * and the pure decision for
     * the status line. Only the
     * first ask a decoder makes
     * is shown; the platform may
     * ask per video element, and
     * repeats would restate the
     * identical content-free line.
     * The getter takes no
     * argument, so nothing about
     * the video is read, retained,
     * shown or logged, no poster
     * is supplied — null, exactly
     * the platform default — and
     * the decoder is not stopped:
     * a missing poster is
     * information, not a refusal.
     * The sim is never told.
     * Before this step the
     * platform default answered
     * silently.
     */
    private val onVideoPoster: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaVideoPoster,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page asked for
     * a video loading progress
     * view (M6 step 451 — docs/
     * M6-MEDIA-VIDEO-PROGRESS.md):
     * the face, whether it is
     * object media, and the pure
     * decision for the status
     * line. Only the first ask a
     * decoder makes is shown; the
     * platform may ask per video
     * element, and repeats would
     * restate the identical
     * content-free line. The
     * getter takes no argument,
     * so nothing about the video
     * is read, retained, shown or
     * logged, no view is supplied
     * — null, exactly the platform
     * default — and the decoder
     * is not stopped: no progress
     * view is information, not a
     * refusal. The sim is never
     * told. Before this step the
     * platform default answered
     * silently.
     */
    private val onVideoProgress: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaVideoProgress,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page asked for
     * the visited history (M6 step
     * 452 — docs/M6-MEDIA-VISITED-
     * HISTORY.md): the face,
     * whether it is object media,
     * and the pure decision for
     * the status line. Only the
     * first ask a decoder makes
     * is shown; repeats would
     * restate the identical
     * content-free line, and an
     * absent callback is not an
     * ask at all. Only the
     * callback's presence is read;
     * no URL is read, retained,
     * shown or logged, the
     * callback is not invoked —
     * exactly the platform
     * default, no history supplied
     * — and the decoder is not
     * stopped: an unanswered ask
     * is information, not a
     * refusal. The sim is never
     * told. Before this step the
     * platform default answered
     * silently.
     */
    private val onVisitedHistory: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaVisitedHistory,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page's script
     * timed out (M6 step 453 —
     * docs/M6-MEDIA-JS-TIMEOUT.md):
     * the face, whether it is
     * object media, and the pure
     * decision for the status
     * line. Only the first
     * timeout a decoder reports
     * is shown; repeats would
     * restate the identical
     * content-free line. The
     * callback takes no argument,
     * so nothing is read,
     * retained, shown or logged,
     * the answer returned is
     * false — exactly the
     * platform default, the
     * script is interrupted as
     * before — and the decoder is
     * not stopped: a timeout is
     * information, not a refusal.
     * The sim is never told.
     * Before this step the
     * platform default answered
     * silently.
     */
    private val onJsTimeout: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaJsTimeout,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page's load was
     * offered for interception (M6
     * step 454 — docs/M6-MEDIA-
     * INTERCEPT-REQUEST.md): the
     * face, whether it is object
     * media, and the pure decision
     * for the status line. Only the
     * first present request a
     * decoder reports is shown;
     * repeats would restate the
     * identical content-free line
     * at load cadence. Only the
     * request's presence is read —
     * never its address, method or
     * headers — so nothing is
     * retained, shown or logged,
     * the answer returned is null,
     * exactly the platform default,
     * so the load proceeds as
     * before, and the decoder is
     * not stopped: an offered load
     * is information, not a
     * refusal. The platform asks
     * off the main thread, so the
     * report is posted back to it.
     * The sim is never told.
     * Before this step the
     * platform default answered
     * silently.
     */
    private val onInterceptRequest: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaInterceptRequest,
    ) -> Unit = { _, _, _ -> },
    /**
     * The standing page's renderer
     * went unresponsive (M6 step
     * 455 — docs/M6-MEDIA-RENDER-
     * UNRESPONSIVE.md): the face,
     * whether it is object media,
     * and the pure decision for
     * the status line. Only the
     * first call a decoder reports
     * is shown; the platform
     * repeats the call while the
     * renderer stays unresponsive,
     * and repeats would restate
     * the identical content-free
     * line. The renderer argument
     * is never read, so nothing is
     * retained, shown or logged;
     * it is not ended either, and
     * the decoder is not stopped:
     * an unresponsive renderer is
     * information, not a refusal,
     * and the page stands free to
     * become responsive again.
     * The sim is never told.
     * Before this step no client
     * stood and the word went
     * nowhere.
     */
    private val onRenderUnresponsive: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaRenderUnresponsive,
    ) -> Unit = { _, _, _ -> },
    /**
     * A VIDEO decoder's player had an
     * info or a warning (M6 step 456 —
     * docs/M6-MEDIA-PLAYER-INFO.md):
     * the face, whether it is object
     * media, and the pure decision
     * for the status line. Only the
     * first call a decoder reports is
     * shown; the platform may repeat
     * the call for one decoder, and
     * repeats would restate the
     * identical content-free line.
     * The info and extra codes are
     * never read, so nothing is
     * retained, shown or logged; the
     * listener still answers false,
     * discarding the info exactly as
     * having no listener did, and
     * the decoder is not stopped: a
     * player info is information, not
     * a refusal, and playback stands
     * as it did. The sim is never
     * told. Before this step no info
     * listener stood and the word was
     * discarded silently.
     */
    private val onPlayerInfo: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaPlayerInfo,
    ) -> Unit = { _, _, _ -> },
    /**
     * A VIDEO decoder's player is
     * buffering (M6 step 457 —
     * docs/M6-MEDIA-BUFFERING.md):
     * the face, whether it is object
     * media, and the pure decision
     * for the status line. Only the
     * first update a decoder reports
     * is shown; the platform repeats
     * the call as buffering climbs,
     * and repeats would restate the
     * identical content-free line.
     * The buffered value the call
     * carries is never read, so
     * nothing is retained, shown or
     * logged, and the decoder is not
     * stopped: buffering is
     * information, not a refusal,
     * and playback stands as it did.
     * The sim is never told. Before
     * this step no such listener
     * stood and the word went
     * nowhere.
     */
    private val onBuffering: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaBuffering,
    ) -> Unit = { _, _, _ -> },
    /**
     * A VIDEO decoder's player reported
     * a video size (M6 step 458 —
     * docs/M6-MEDIA-VIDEO-SIZE.md):
     * the face, whether it is object
     * media, and the pure decision
     * for the status line. Only the
     * first size a decoder reports
     * is shown; the platform may
     * repeat the call as the size
     * settles or changes, and repeats
     * would restate the identical
     * content-free line. The
     * dimensions the call carries are
     * never read, so nothing is
     * retained, shown or logged, and
     * the decoder is not stopped:
     * a video size is information,
     * not a refusal, and playback
     * stands as it did. The sim is
     * never told. Before this step no
     * such listener stood and the
     * word went nowhere.
     */
    private val onVideoSize: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaVideoSize,
    ) -> Unit = { _, _, _ -> },
    /**
     * A VIDEO decoder's player reported
     * timed text (M6 step 459 —
     * docs/M6-MEDIA-TIMED-TEXT.md):
     * the face, whether it is object
     * media, and the pure decision
     * for the status line. Only the
     * first timed text a decoder
     * reports is shown; the platform
     * may repeat the call as captions
     * advance, and repeats would
     * restate the identical
     * content-free line. The text the
     * call carries is never read, so
     * nothing is retained, shown or
     * logged, and the decoder is not
     * stopped: timed text is
     * information, not a refusal, and
     * playback stands as it did. The
     * sim is never told. Before this
     * step no such listener stood and
     * the word went nowhere.
     */
    private val onTimedText: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaTimedText,
    ) -> Unit = { _, _, _ -> },
    /**
     * A VIDEO decoder's player reached
     * the end of its stream (M6 step
     * 465 — docs/M6-MEDIA-ENDED.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. Only the first
     * completion a decoder reports is
     * shown; repeats would restate the
     * identical content-free line. The
     * call carries nothing to read, so
     * nothing is retained, shown or
     * logged, the last frame stands,
     * and the decoder is not stopped
     * or released: ended is
     * information, not a refusal, and
     * the error listener remains
     * transport death. The sim is
     * never told. Before this step the
     * completion listener stood empty
     * and the word went nowhere.
     */
    private val onEnded: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaEnded,
    ) -> Unit = { _, _, _ -> },
    /**
     * A VIDEO decoder's player reported
     * DRM info (M6 step 464 —
     * docs/M6-MEDIA-DRM-INFO.md): the
     * face, whether it is object media,
     * and the pure decision for the
     * status line. Only the first call
     * a decoder reports is shown;
     * repeats would restate the
     * identical content-free line. The
     * info the call carries is never
     * read, so nothing is retained,
     * shown or logged, no DRM
     * preparation is started, and the
     * decoder is not stopped: DRM info
     * is information, not a refusal,
     * and playback stands as it did.
     * The sim is never told. Before
     * this step no such listener stood
     * and the word went nowhere.
     */
    private val onDrmInfo: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaDrmInfo,
    ) -> Unit = { _, _, _ -> },
    /**
     * A VIDEO decoder's player reported
     * a routing change (M6 step 463 —
     * docs/M6-MEDIA-ROUTING-CHANGE.md):
     * the face, whether it is object
     * media, and the pure decision for
     * the status line. Only the first
     * call a decoder reports is shown;
     * repeats would restate the
     * identical content-free line. The
     * router the call carries is never
     * read, so nothing is retained,
     * shown or logged, and the decoder
     * is not stopped: a route change is
     * information, not a refusal, and
     * playback stands as it did. The
     * sim is never told. Before this
     * step no such listener stood and
     * the word went nowhere.
     */
    private val onRoutingChange: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaRoutingChange,
    ) -> Unit = { _, _, _ -> },
    /**
     * A VIDEO decoder's player reported
     * a media-time discontinuity (M6
     * step 462 — docs/M6-MEDIA-TIME-
     * DISCONTINUITY.md): the face,
     * whether it is object media, and
     * the pure decision for the status
     * line. Only the first call a
     * decoder reports is shown; repeats
     * would restate the identical
     * content-free line. The timestamp
     * the call carries is never read,
     * so nothing is retained, shown or
     * logged, and the decoder is not
     * stopped: a clock jump is
     * information, not a refusal, and
     * playback stands as it did. The
     * sim is never told. Before this
     * step no such listener stood and
     * the word went nowhere.
     */
    private val onTimeDiscontinuity: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaTimeDiscontinuity,
    ) -> Unit = { _, _, _ -> },
    /**
     * A VIDEO decoder's player reported
     * subtitle data (M6 step 461 —
     * docs/M6-MEDIA-SUBTITLE-DATA.md):
     * the face, whether it is object
     * media, and the pure decision
     * for the status line. Only the
     * first subtitle data a decoder
     * reports is shown; the platform
     * may repeat the call as subtitles
     * advance, and repeats would
     * restate the identical
     * content-free line. The data
     * the call carries is never read,
     * so nothing is retained, shown
     * or logged, and the decoder is
     * not stopped: subtitle data is
     * information, not a refusal, and
     * playback stands as it did. The
     * sim is never told. Before this
     * step no such listener stood and
     * the word went nowhere.
     */
    private val onSubtitleData: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaSubtitleData,
    ) -> Unit = { _, _, _ -> },
    /**
     * A VIDEO decoder's player reported
     * timed metadata (M6 step 460 —
     * docs/M6-MEDIA-TIMED-METADATA.md):
     * the face, whether it is object
     * media, and the pure decision
     * for the status line. Only the
     * first timed metadata a decoder
     * reports is shown; the platform
     * may repeat the call as metadata
     * advances, and repeats would
     * restate the identical
     * content-free line. The metadata
     * the call carries is never read,
     * so nothing is retained, shown
     * or logged, and the decoder is
     * not stopped: timed metadata is
     * information, not a refusal, and
     * playback stands as it did. The
     * sim is never told. Before this
     * step no such listener stood and
     * the word went nowhere.
     */
    private val onTimedMetadata: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        decision: MediaTimedMetadata,
    ) -> Unit = { _, _, _ -> },
    /**
     * A WEB decoder's reported history
     * (M6 step 422 — docs/M6-MEDIA-
     * HISTORY.md): the face, its URL,
     * the platform's can-go words and
     * the neighbouring entries' URLs
     * from its back-forward list.
     * Reported when a page finishes and
     * when the visited history updates
     * (fragment moves included) — the
     * moments the list's truth moves.
     * A VIDEO decoder never reports: it
     * has no page history to claim.
     */
    private val onHistory: (
        key: MediaFaceKey,
        url: String,
        canGoBack: Boolean,
        canGoForward: Boolean,
        backUrl: String?,
        forwardUrl: String?,
    ) -> Unit = { _, _, _, _, _, _ -> },
    /**
     * An ordered in-place history move
     * refused on the fresh list (M6
     * step 422): the list moved under
     * the order, so the page did not
     * move at all — reported, never
     * silent, and the fresh history
     * rides [onHistory] beside it.
     */
    private val onHistoryRefused: (
        key: MediaFaceKey,
        objectMedia: Boolean,
        direction: MediaHistoryDirection,
        move: MediaHistoryMove,
    ) -> Unit = { _, _, _, _ -> },
    /**
     * The link-candidate disposition
     * probe (M6 step 423 — docs/M6-
     * MEDIA-LINK-PROBE.md): before an
     * object-media link candidate
     * reports to the session gate, its
     * target is HEAD-probed; an
     * attachment refuses through
     * [onDownload] (step 420's refusal)
     * and never navigates, anything
     * else — inline, absent, or the
     * probe itself failed — reports
     * exactly as before. Blocking, run
     * off the main thread here.
     */
    private val dispositionProber: MediaDispositionProber =
        UrlConnectionMediaHeadProber(
            LINK_PROBE_TIMEOUT_MS,
        ),
) : MediaDecoderSource {

    private val handler = Handler(Looper.getMainLooper())

    /** One standing decoder, either kind. Main thread only. */
    private sealed interface Standing {
        val key: MediaFaceKey
        val url: String
        val generation: Int
        val textureWidth: Int
        val textureHeight: Int
        var paused: Boolean

        /**
         * Whether the lifecycle gate
         * (M6 step 916) holds this
         * decoder paused — shell-owned,
         * layered over [paused] (the
         * grid/wearer word) and never
         * rewriting it, so a foreground
         * return resumes only what the
         * gate paused.
         */
        var gatePaused: Boolean
        var lastFrameMs: Long?
    }

    private class WebStanding(
        override val key: MediaFaceKey,
        override val url: String,
        override val generation: Int,
        override val textureWidth: Int,
        override val textureHeight: Int,
        override var paused: Boolean,
        val webView: WebView,
        val bitmap: Bitmap,
        val pixels: IntArray,
    ) : Standing {
        override var gatePaused: Boolean = false
        override var lastFrameMs: Long? = null
        var pageFinished: Boolean = false
        var capturePosted: Boolean = false
        /** Down time of the standing wearer touch (M6 step 414), null when no press stands. */
        var touchDownMs: Long? = null
        /**
         * The link candidate whose
         * disposition probe is out (M6
         * step 423), null when none. A
         * newer click supersedes it: the
         * stale probe's answer is
         * dropped, never reported over
         * the newer candidate.
         */
        var linkProbeCandidate: String? = null
        /**
         * The loading-progress bucket
         * last reported for this
         * decoder (M6 step 439), null
         * when none has. Per-decoder by
         * construction: a replaced
         * decoder (an accepted
         * navigation, step 418) starts
         * fresh and its first bucket
         * reports; an in-place load on
         * this decoder (parcel,
         * reload, history) drops back
         * to a lower bucket, which
         * reports again on the drop.
         */
        var lastProgressBucket: Int? = null
        /**
         * Whether this decoder has
         * already reported a page icon
         * (M6 step 440). Per-decoder by
         * construction: a replaced
         * decoder starts fresh and its
         * first icon reports; repeats on
         * this decoder stay silent. Only
         * the fact stands — the bitmap
         * is never retained.
         */
        var iconReported: Boolean = false
        /**
         * Whether this decoder has
         * already reported a touch-icon
         * announcement (M6 step 441).
         * Per-decoder by construction: a
         * replaced decoder starts fresh
         * and its first announcement
         * reports; repeats on this
         * decoder stay silent. Only the
         * fact stands — the URL is never
         * retained.
         */
        var touchIconReported: Boolean = false
        /**
         * Whether this decoder has
         * already reported a page focus
         * request (M6 step 442).
         * Per-decoder by construction: a
         * replaced decoder starts fresh
         * and its first request reports;
         * repeats on this decoder stay
         * silent. Only the fact stands.
         */
        var focusReported: Boolean = false
        /**
         * Whether this decoder has
         * already reported a first
         * visible commit (M6 step 443).
         * Per-decoder by construction: a
         * replaced decoder starts fresh
         * and its first commit reports;
         * repeats on this decoder stay
         * silent. Only the fact stands.
         */
        var pageVisibleReported: Boolean = false
        /**
         * The scale percent last
         * reported for this decoder
         * (M6 step 444), null when none
         * has. Per-decoder by
         * construction: a replaced
         * decoder starts fresh and its
         * first valid scale reports;
         * repeats and sub-percent jitter
         * on this decoder stay silent.
         */
        var lastScalePercent: Int? = null
        /**
         * Whether this decoder has
         * reported its first resource-
         * load announcement (M6 step
         * 445). Per-decoder by
         * construction: a replaced
         * decoder starts fresh and its
         * first non-blank announcement
         * reports; repeats on this
         * decoder stay silent. Only the
         * fact stands — no address is
         * retained.
         */
        var resourceLoadReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first unhandled
         * key (M6 step 446).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first present
         * event reports; repeats on
         * this decoder stay silent.
         * Only the fact stands — which
         * key it was is never retained.
         */
        var unhandledKeyReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first canceled
         * permission request (M6 step
         * 447). Per-decoder by
         * construction: a replaced
         * decoder starts fresh and its
         * first present request
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — the
         * request itself is never
         * retained.
         */
        var permissionCanceledReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first offered
         * key (M6 step 448).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first present
         * event reports; repeats on
         * this decoder stay silent.
         * Only the fact stands — which
         * key it was is never retained.
         */
        var keyOverrideReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first exceeded
         * quota (M6 step 449).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first present
         * updater reports; repeats on
         * this decoder stay silent.
         * Only the fact stands — the
         * site and sizes are never
         * retained.
         */
        var quotaExceededReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first
         * default-poster ask (M6
         * step 450). Per-decoder by
         * construction: a replaced
         * decoder starts fresh and
         * its first ask reports;
         * repeats on this decoder
         * stay silent. Only the
         * fact stands — nothing
         * about any video is ever
         * retained.
         */
        var videoPosterReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first
         * progress-view ask (M6
         * step 451). Per-decoder by
         * construction: a replaced
         * decoder starts fresh and
         * its first ask reports;
         * repeats on this decoder
         * stay silent. Only the
         * fact stands — nothing
         * about any video is ever
         * retained.
         */
        var videoProgressReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first
         * visited-history ask (M6
         * step 452). Per-decoder by
         * construction: a replaced
         * decoder starts fresh and
         * its first ask reports;
         * repeats on this decoder
         * stay silent. Only the
         * fact stands — no visited
         * URL is ever retained.
         */
        var visitedHistoryReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first script
         * timeout (M6 step 453).
         * Per-decoder by
         * construction: a replaced
         * decoder starts fresh and
         * its first timeout
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — no
         * script content is ever
         * retained.
         */
        var jsTimeoutReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first offered
         * load (M6 step 454).
         * Per-decoder by
         * construction: a replaced
         * decoder starts fresh and
         * its first present request
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — nothing
         * about any request is ever
         * retained. Claimed under
         * this decoder's lock: the
         * platform asks off the main
         * thread, possibly for many
         * loads at once.
         */
        var interceptRequestReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first
         * unresponsive renderer (M6
         * step 455). Per-decoder by
         * construction: a replaced
         * decoder starts fresh and
         * its first call reports;
         * repeats on this decoder
         * stay silent. Only the fact
         * stands — nothing about any
         * renderer is ever retained.
         */
        var renderUnresponsiveReported: Boolean = false
    }

    private class VideoStanding(
        override val key: MediaFaceKey,
        override val url: String,
        override val generation: Int,
        override val textureWidth: Int,
        override val textureHeight: Int,
        override var paused: Boolean,
        val player: MediaPlayer,
        val reader: ImageReader,
    ) : Standing {
        override var gatePaused: Boolean = false
        override var lastFrameMs: Long? = null
        var prepared: Boolean = false
        /**
         * The commanded volume (M6 step
         * 919), stored unducked so a focus
         * duck scales it and the unduck
         * restores it exactly; null until
         * a volume word lands.
         */
        var commandedVolume: Float? = null
        var pendingSeekMs: Int? = null
        var pauseAfterFirstFrame: Boolean = false
        /**
         * Whether this decoder has
         * reported its first player
         * info (M6 step 456).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first call
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — the info
         * and extra codes are never
         * retained.
         */
        var playerInfoReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first buffering
         * update (M6 step 457).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first call
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — the value
         * the call carries is never
         * retained.
         */
        var bufferingReported: Boolean = false
        /**
         * Whether this decoder has
         * reported its first video
         * size (M6 step 458).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first call
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — the
         * dimensions the call carries
         * are never retained.
         */
        var videoSizeReported: Boolean = false

        /**
         * Whether this decoder has
         * reported its first timed
         * text (M6 step 459).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first call
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — the text
         * the call carries is never
         * retained.
         */
        var timedTextReported: Boolean = false

        /**
         * Whether this decoder has
         * reported its first timed
         * metadata (M6 step 460).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first call
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — the
         * metadata the call carries
         * is never retained.
         */
        /**
         * Whether this decoder has
         * reported its first DRM info
         * (M6 step 464). Per-decoder
         * by construction: a replaced
         * decoder starts fresh and its
         * first call reports; repeats
         * on this decoder stay silent.
         * Only the fact stands — the
         * info the call carries is
         * never retained.
         */
        /**
         * Whether this decoder has
         * reported its first ended
         * playback (M6 step 465).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first call
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — the call
         * carries nothing to retain.
         */
        var drmInfoReported: Boolean = false
        var endedReported: Boolean = false
        /**
         * Whether this decoder's player
         * stands completed (M6 step 486
         * — docs/M6-PARCEL-VIDEO-SEEK-
         * FROM-ENDED.md): set on every
         * completion (unlike the
         * report-once flag above, a
         * resumed stream that ends again
         * stands ended again), cleared
         * by the seek or resume that
         * leaves the completed state.
         */
        var ended: Boolean = false
        /**
         * Whether the standing seek began
         * from the ended state and owes a
         * resume on seek-complete (step
         * 486): seekTo does not start a
         * completed player, so without
         * this the commanded position
         * stands frozen under PLAYING.
         */
        var seekFromEnded: Boolean = false

        /**
         * Whether this decoder has
         * reported its first routing
         * change (M6 step 463).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first call
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — the
         * router the call carries
         * is never retained.
         */
        var routingChangeReported: Boolean = false

        /**
         * Whether this decoder has
         * reported its first media-time
         * discontinuity (M6 step 462).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first call
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — the
         * timestamp the call carries
         * is never retained.
         */
        var timeDiscontinuityReported: Boolean = false

        /**
         * Whether this decoder has
         * reported its first subtitle
         * data (M6 step 461).
         * Per-decoder by construction:
         * a replaced decoder starts
         * fresh and its first call
         * reports; repeats on this
         * decoder stay silent. Only
         * the fact stands — the
         * data the call carries
         * is never retained.
         */
        var subtitleDataReported: Boolean = false

        var timedMetadataReported: Boolean = false
    }

    private val standing = HashMap<MediaFaceKey, Standing>()
    private var nextGeneration = 1
    private var released = false

    /**
     * Whether the activity stands in the
     * foreground (M6 step 916 —
     * docs/M6-MEDIA-DECODER-LIFECYCLE.md).
     * Starts true; the activity seeds it
     * at creation (a source first created
     * while paused stands backgrounded)
     * and moves it on pause/resume.
     * Main thread only, like [standing].
     */
    private var activityForeground = true

    /**
     * The focus gate's claims (M6 step
     * 919); seeded at creation, then
     * every focus change. Main thread
     * only, like [standing].
     */
    private var focusDucked = false
    private var focusPaused = false

    /**
     * Called on the main thread after
     * commands land, a decoder ends or
     * dies, or the source is released
     * (M6 step 920 —
     * docs/M6-AUDIO-FOCUS-STANDALONE.md),
     * so the activity can re-ask whether
     * a sounding object-media decoder
     * wants audio focus held on its own.
     */
    @Volatile var onSoundingChanged: () -> Unit = {}

    /**
     * Whether an object-media decoder
     * stands sounding for focus (M6
     * step 920): not commanded paused,
     * not ended, not commanded to zero
     * volume. The parcel decoder is
     * excluded — the parcel streams
     * already hold focus for it (step
     * 918). Main thread only, like
     * [standing]; the gate's own pause
     * claim is not read, so a decoder
     * the focus gate silenced still
     * wants the request held.
     */
    fun hasSoundingDecoder(): Boolean =
        standing.values.any { decoder ->
            decoder.key != PARCEL_MEDIA_KEY &&
                audioFocusMediaSounding(
                    commandedPaused = decoder.paused,
                    ended = (decoder as? VideoStanding)
                        ?.ended ?: false,
                    commandedVolume =
                        (decoder as? VideoStanding)
                            ?.commandedVolume,
                )
        }

    /** The combined lifecycle+focus gate (steps 916+919). */
    private fun gateOpen(): Boolean =
        audioFocusGateOpen(activityForeground, focusPaused)

    override fun apply(commands: List<MediaDecoderCommand>) {
        if (commands.isEmpty()) return
        handler.post {
            if (released) return@post
            for (command in commands) applyOne(command)
            // Step 920: the batch may have
            // started/stopped/paused/resumed
            // a sounding decoder.
            onSoundingChanged()
        }
    }

    /**
     * The lifecycle gate (M6 step 916):
     * backgrounding pauses every playing
     * decoder (WebView `onPause`,
     * MediaPlayer `pause` where prepared
     * — an unprepared player is claimed
     * and its prepared listener does not
     * start it), foregrounding resumes
     * only what the gate claimed. The
     * pure decision is
     * [mediaDecoderLifecycle]; the
     * commanded pause word is never
     * rewritten, so media the grid or
     * the wearer paused — or a player
     * that ended — is never started by
     * a foreground return.
     * `WebView.pauseTimers` is
     * deliberately not used: it is
     * global to every WebView in the
     * process, while this gate is
     * per-decoder like the commanded
     * pause verb step 410 pinned.
     * Marshals to the main thread in
     * order with the commands, so a
     * Start ordered before the pause
     * gates after it stands.
     */
    override fun setForeground(foreground: Boolean) {
        handler.post {
            if (released) return@post
            this.activityForeground = foreground
            applyGate()
        }
    }

    /**
     * The focus gate (M6 step 919): a
     * focus pause closes the combined
     * gate exactly like backgrounding —
     * playing decoders pause behind it,
     * decoders ordered under it stand
     * claimed — and the gain reopens it
     * only if the activity also stands
     * foreground. A duck scales each
     * VIDEO decoder's commanded volume
     * (stored unducked; WEB has no
     * volume verb and stands, not
     * faked). Commanded pause/volume
     * words are never rewritten; ended
     * players are never restarted.
     * Marshals in order with commands,
     * like [setForeground].
     */
    override fun setAudioFocus(ducked: Boolean, paused: Boolean) {
        handler.post {
            if (released) return@post
            this.focusDucked = ducked
            this.focusPaused = paused
            for (decoder in standing.values.toList()) {
                if (decoder is VideoStanding) {
                    decoder.commandedVolume?.let { volume ->
                        val scaled = audioFocusVolume(volume, focusDucked)
                        runCatching { decoder.player.setVolume(scaled, scaled) }
                    }
                }
            }
            applyGate()
        }
    }

    /** One combined-gate pass (steps 916+919); main thread only. */
    private fun applyGate() {
        for (decoder in standing.values.toList()) {
            val action = mediaDecoderLifecycle(
                foreground = gateOpen(),
                commandedPaused = decoder.paused,
                gatePaused = decoder.gatePaused,
                ended = (decoder as? VideoStanding)
                    ?.ended ?: false,
            )
            decoder.gatePaused =
                mediaDecoderGatePausedAfter(
                    action, decoder.gatePaused,
                )
            when (action) {
                MediaDecoderLifecycle.PAUSE ->
                    gatePause(decoder)
                MediaDecoderLifecycle.RESUME ->
                    gateResume(decoder)
                MediaDecoderLifecycle.HOLD -> Unit
            }
        }
    }

    /** Pause one decoder for the gate; claim already set. */
    private fun gatePause(decoder: Standing) {
        when (decoder) {
            is WebStanding -> decoder.webView.onPause()
            is VideoStanding -> {
                decoder.pauseAfterFirstFrame = false
                if (decoder.prepared) {
                    runCatching { decoder.player.pause() }
                    // The settled position stands
                    // while the gate holds it, as
                    // on a commanded pause.
                    reportPosition(decoder)
                }
            }
        }
    }

    /** Start one decoder the gate paused; claim already dropped. */
    private fun gateResume(decoder: Standing) {
        when (decoder) {
            is WebStanding -> {
                decoder.webView.onResume()
                postCapture(decoder)
            }
            is VideoStanding -> {
                decoder.pauseAfterFirstFrame = false
                // Starting leaves the completed
                // state and any owed
                // seek-from-ended resume behind
                // (step 486's rule, resume's
                // shape).
                decoder.ended = false
                decoder.seekFromEnded = false
                if (decoder.prepared) {
                    runCatching { decoder.player.start() }
                        .onFailure { fail(decoder) }
                }
            }
        }
    }

    /**
     * One wearer touch phase into the live
     * page (M6 steps 411/414 —
     * docs/M6-MEDIA-DRAG-SCROLL.md).
     * Marshals to the main thread like every
     * command; lookup and dispatch are one
     * main-thread step, so the standing
     * decoder at dispatch is the current
     * generation by construction. Dropped
     * whole when the face has no standing
     * WEB decoder or the decoder was
     * replaced (URL moved since the press).
     * DOWN/MOVE also drop when the page has
     * not finished (the face has not
     * switched to it yet) or stands paused
     * (capture stopped, page frozen); a
     * VIDEO face has no page to touch.
     * UP/CANCEL only need the standing
     * decoder on the pinned URL — a press
     * the page took must be released even
     * if the page paused under the hold.
     * MOVE/UP/CANCEL with no standing press
     * (the DOWN dropped) drop too: the
     * page never sees half a gesture. The
     * DOWN's time rides every later phase,
     * as MotionEvent gesture identity
     * requires.
     */
    override fun deliverTouch(delivery: MediaClickDelivery) {
        handler.post {
            if (released) return@post
            val decoder = standing[delivery.key]
                as? WebStanding ?: return@post
            if (!current(decoder)) return@post
            if (decoder.url != delivery.url) return@post
            val now = SystemClock.uptimeMillis()
            val action = when (delivery.phase) {
                MediaTouchPhase.DOWN -> {
                    if (!decoder.pageFinished ||
                        mediaDecoderEffectivelyPaused(
                            decoder.paused, decoder.gatePaused,
                        )
                    ) {
                        return@post
                    }
                    decoder.touchDownMs = now
                    MotionEvent.ACTION_DOWN
                }
                MediaTouchPhase.MOVE -> {
                    if (decoder.touchDownMs == null) return@post
                    if (!decoder.pageFinished ||
                        mediaDecoderEffectivelyPaused(
                            decoder.paused, decoder.gatePaused,
                        )
                    ) {
                        return@post
                    }
                    MotionEvent.ACTION_MOVE
                }
                MediaTouchPhase.UP -> {
                    if (decoder.touchDownMs == null) return@post
                    MotionEvent.ACTION_UP
                }
                MediaTouchPhase.CANCEL -> {
                    if (decoder.touchDownMs == null) return@post
                    MotionEvent.ACTION_CANCEL
                }
            }
            val event = MotionEvent.obtain(
                decoder.touchDownMs ?: now, now, action,
                delivery.point.xPx, delivery.point.yPx, 0,
            )
            try {
                decoder.webView.dispatchTouchEvent(event)
            } finally {
                event.recycle()
            }
            if (delivery.phase == MediaTouchPhase.UP ||
                delivery.phase == MediaTouchPhase.CANCEL
            ) {
                decoder.touchDownMs = null
            }
            // A lifted tap may have focused a
            // text field (M6 step 415): ask the
            // page what holds DOM focus, kind
            // only, never a value. UP only — a
            // CANCEL is a hold taken away, not
            // a field the wearer chose. The
            // answer drops whole if the decoder
            // was replaced meanwhile.
            if (delivery.phase == MediaTouchPhase.UP &&
                decoder.pageFinished && !decoder.paused
            ) {
                decoder.webView.evaluateJavascript(
                    MEDIA_FIELD_PROBE_JS,
                ) { probe ->
                    if (!released && current(decoder) &&
                        decoder.url == delivery.url
                    ) {
                        onFieldFocus(
                            decoder.key, decoder.url, probe,
                        )
                    }
                }
            }
            // The page may have reacted; do not
            // make the face wait out the capture
            // cadence to show it.
            decoder.lastFrameMs = null
            postCapture(decoder)
        }
    }

    /**
     * One keyboard action into the live
     * page field (M6 step 415 —
     * docs/M6-MEDIA-KEYBOARD.md).
     * Marshals to the main thread like
     * every command; the touch DOWN
     * guards stand — standing WEB
     * decoder, URL pinned, page finished,
     * not paused — and anything else
     * drops whole. Characters ride
     * KeyCharacterMap's own event
     * sequence (the IME-less injection
     * Android defines: real keycodes +
     * meta, down and up), so the page
     * sees the same keys a hardware
     * keyboard sends; a character the map
     * cannot produce drops, never a
     * guessed keycode. Backspace and the
     * caret moves are their keycodes,
     * down+up. The WebView takes focus
     * first — offscreen and unattached,
     * whether Chromium routes keys to
     * the DOM field is exactly the device
     * check this step records. Typed text
     * is never logged; the capture
     * refreshes at once so the face shows
     * the keystroke without waiting out
     * the cadence.
     */
    override fun deliverKey(delivery: MediaKeyDelivery) {
        handler.post {
            if (released) return@post
            val decoder = standing[delivery.key]
                as? WebStanding ?: return@post
            if (!current(decoder)) return@post
            if (decoder.url != delivery.url) return@post
            if (!decoder.pageFinished ||
                mediaDecoderEffectivelyPaused(
                    decoder.paused, decoder.gatePaused,
                )
            ) {
                return@post
            }
            val events: Array<KeyEvent> = when (
                val action = delivery.action
            ) {
                is MediaKeyAction.Char ->
                    KeyCharacterMap.load(
                        KeyCharacterMap.VIRTUAL_KEYBOARD,
                    ).getEvents(charArrayOf(action.ch))
                        ?: return@post
                MediaKeyAction.Backspace ->
                    keyPair(KeyEvent.KEYCODE_DEL)
                MediaKeyAction.CursorLeft ->
                    keyPair(KeyEvent.KEYCODE_DPAD_LEFT)
                MediaKeyAction.CursorRight ->
                    keyPair(KeyEvent.KEYCODE_DPAD_RIGHT)
                MediaKeyAction.Enter ->
                    keyPair(KeyEvent.KEYCODE_ENTER)
            }
            decoder.webView.isFocusable = true
            decoder.webView.isFocusableInTouchMode = true
            decoder.webView.requestFocus()
            for (event in events) {
                decoder.webView.dispatchKeyEvent(event)
            }
            decoder.lastFrameMs = null
            postCapture(decoder)
        }
    }

    /** One keycode's down+up pair, stamped now. */
    private fun keyPair(keyCode: Int): Array<KeyEvent> {
        val now = SystemClock.uptimeMillis()
        return arrayOf(
            KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0),
            KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0),
        )
    }

    /**
     * One ordered in-place history move
     * (M6 step 422). Marshals to the
     * main thread; the standing WEB
     * decoder on the pinned URL re-reads
     * its back-forward list and re-gates
     * the fresh target through
     * [mediaHistoryMove] BEFORE
     * `goBack` / `goForward` is called —
     * only a fresh GO_IN_PLACE moves
     * the page. Anything else (no
     * decoder, URL moved, page
     * unfinished, list changed under
     * the order) refuses whole: the
     * page stands, the refusal reports,
     * and the fresh history reports
     * beside it. A different object
     * document never reaches here — the
     * session reported it to its gate.
     */
    override fun moveHistory(
        key: MediaFaceKey,
        url: String,
        direction: MediaHistoryDirection,
    ) {
        handler.post {
            if (released) return@post
            val decoder = standing[key] as? WebStanding
            if (decoder == null || !current(decoder) ||
                decoder.url != url || !decoder.pageFinished
            ) {
                onHistoryRefused(
                    key, key != PARCEL_MEDIA_KEY, direction,
                    MediaHistoryMove.NO_HISTORY,
                )
                return@post
            }
            val history = freshHistory(decoder)
            val move = mediaHistoryMove(
                decoder.url, history, direction,
                objectMedia = key != PARCEL_MEDIA_KEY,
                paused = decoder.paused,
            )
            if (move != MediaHistoryMove.GO_IN_PLACE) {
                reportHistory(decoder)
                onHistoryRefused(
                    key, key != PARCEL_MEDIA_KEY, direction, move,
                )
                return@post
            }
            when (direction) {
                MediaHistoryDirection.BACK ->
                    decoder.webView.goBack()
                MediaHistoryDirection.FORWARD ->
                    decoder.webView.goForward()
            }
            decoder.lastFrameMs = null
            postCapture(decoder)
        }
    }

    /**
     * The decoder's back-forward list as
     * the pure model reads it (M6 step
     * 422): can-go words from the
     * platform, neighbour URLs from the
     * list entries beside the current
     * index. Main thread only.
     */
    private fun freshHistory(
        decoder: WebStanding,
    ) = runCatching {
        val list = decoder.webView.copyBackForwardList()
        val index = list.currentIndex
        fun entryUrl(at: Int): String? =
            if (at in 0 until list.size) {
                list.getItemAtIndex(at)?.url
            } else {
                null
            }
        mediaDecoderHistory(
            decoder.url,
            decoder.webView.canGoBack(),
            decoder.webView.canGoForward(),
            entryUrl(index - 1),
            entryUrl(index + 1),
        )
    }.getOrNull()

    /** Report the standing history, if the list reads (M6 step 422). */
    private fun reportHistory(decoder: WebStanding) {
        if (!current(decoder)) return
        val history = freshHistory(decoder) ?: return
        onHistory(
            decoder.key, decoder.url,
            history.canGoBack, history.canGoForward,
            history.backUrl, history.forwardUrl,
        )
    }

    override fun release() {
        handler.post {
            if (released) return@post
            released = true
            for (decoder in standing.values.toList()) {
                teardown(decoder)
            }
            standing.clear()
            onSoundingChanged()
        }
    }

    private fun applyOne(command: MediaDecoderCommand) {
        when (command) {
            is MediaDecoderCommand.Start -> start(command)
            is MediaDecoderCommand.Stop ->
                standing.remove(command.key)?.let { teardown(it) }
            is MediaDecoderCommand.Pause ->
                standing[command.key]?.let { pause(it) }
            is MediaDecoderCommand.Resume ->
                standing[command.key]?.let { resume(it) }
            is MediaDecoderCommand.Seek ->
                standing[command.key]?.let { seek(it, command.seconds) }
            is MediaDecoderCommand.SetVolume ->
                standing[command.key]?.let {
                    setVolume(it, command.volume)
                }
        }
    }

    private fun start(command: MediaDecoderCommand.Start) {
        // A Start for a face already standing
        // replaces it whole (the manager stops
        // first, but tolerate either order).
        standing.remove(command.key)?.let { teardown(it) }
        val size = mediaDecoderSize(
            command.textureWidth, command.textureHeight,
        )
        if (size == null || command.plugin == MediaPlugin.UNKNOWN) {
            // Nothing honest to open: report the
            // death so the bounded retry/retire
            // decides, never a guessed decoder.
            onFailure(command.key, command.url)
            return
        }
        val generation = nextGeneration++
        try {
            when (command.plugin) {
                MediaPlugin.WEB -> startWeb(command, generation)
                MediaPlugin.VIDEO -> startVideo(command, generation)
                MediaPlugin.UNKNOWN -> Unit
            }
        } catch (e: Exception) {
            standing.remove(command.key)?.let { teardown(it) }
            onFailure(command.key, command.url)
        }
    }

    // M6 step 591: file/content access
    // off, including the file-URL origin
    // relaxations, on every media
    // WebView this source creates.
    private fun lockDownLocalAccess(
        webView: WebView,
    ) {
        webView.settings.allowFileAccess = false
        webView.settings.allowContentAccess = false
        @Suppress("DEPRECATION")
        webView.settings.allowFileAccessFromFileURLs =
            false
        @Suppress("DEPRECATION")
        webView.settings
            .allowUniversalAccessFromFileURLs = false
    }

    // M6 step 592: no mixed content and
    // no third-party cookies on every
    // media WebView this source creates.
    private fun lockDownNetworkPrivacy(
        webView: WebView,
    ) {
        webView.settings.mixedContentMode =
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        CookieManager.getInstance()
            .setAcceptThirdPartyCookies(webView, false)
    }

    // M6 step 593: no saved form data
    // and no saved passwords on every
    // media WebView this source creates.
    private fun lockDownFormSaving(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.settings.saveFormData = false
        @Suppress("DEPRECATION")
        webView.settings.savePassword = false
    }

    // M6 step 594: geolocation and the
    // Web SQL database off on every
    // media WebView this source creates.
    private fun lockDownLocationDatabase(
        webView: WebView,
    ) {
        webView.settings.setGeolocationEnabled(false)
        @Suppress("DEPRECATION")
        webView.settings.databaseEnabled = false
    }

    // M6 step 595: no HTTP cache on
    // every media WebView this source
    // creates.
    private fun lockDownCache(
        webView: WebView,
    ) {
        webView.settings.cacheMode =
            WebSettings.LOAD_NO_CACHE
    }

    // M6 step 596: Safe Browsing on,
    // explicitly, on every media
    // WebView this source creates.
    private fun lockDownSafeBrowsing(
        webView: WebView,
    ) {
        webView.settings.safeBrowsingEnabled =
            true
    }

    // M6 step 597: no page zoom on
    // every media WebView this source
    // creates.
    private fun lockDownZoom(
        webView: WebView,
    ) {
        webView.settings.setSupportZoom(false)
        webView.settings.builtInZoomControls = false
        webView.settings.displayZoomControls = false
    }

    // M6 step 598: no long-press on
    // every media WebView this source
    // creates.
    private fun lockDownLongPress(
        webView: WebView,
    ) {
        webView.isLongClickable = false
        webView.setOnLongClickListener { true }
    }

    // M6 step 599: no scrollbars and
    // no overscroll glow on every media
    // WebView this source creates.
    private fun lockDownScrollChrome(
        webView: WebView,
    ) {
        webView.isHorizontalScrollBarEnabled = false
        webView.isVerticalScrollBarEnabled = false
        webView.overScrollMode = View.OVER_SCROLL_NEVER
    }

    // M6 step 600: no Android Autofill
    // on every media WebView this source
    // creates.
    private fun lockDownAutofill(
        webView: WebView,
    ) {
        webView.importantForAutofill =
            View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }

    // M6 step 601: no Android content
    // capture on every media WebView
    // this source creates.
    private fun lockDownContentCapture(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.R
        ) {
            webView.importantForContentCapture =
                View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        }
    }

    // M6 step 602: no text-selection
    // action-mode menu items on every
    // media WebView this source
    // creates. (There is no MENU_ITEM_ALL
    // in the platform stub; the three
    // item flags below are the whole set.)
    private fun lockDownActionModeMenu(
        webView: WebView,
    ) {
        webView.settings.disabledActionModeMenuItems =
            WebSettings.MENU_ITEM_SHARE or
                WebSettings.MENU_ITEM_WEB_SEARCH or
                WebSettings.MENU_ITEM_PROCESS_TEXT
    }

    // M6 step 603: no platform text
    // classifier on every media WebView
    // this source creates.
    private fun lockDownTextClassifier(
        webView: WebView,
    ) {
        webView.setTextClassifier(TextClassifier.NO_OP)
    }

    // M6 step 604: no platform click
    // sound or haptic feedback on
    // every media WebView this source
    // creates.
    private fun lockDownFeedback(
        webView: WebView,
    ) {
        webView.isSoundEffectsEnabled = false
        webView.isHapticFeedbackEnabled = false
    }

    // M6 step 605: no context click
    // (secondary-button / stylus) flat
    // context menu on every media
    // WebView this source creates.
    private fun lockDownContextClick(
        webView: WebView,
    ) {
        webView.isContextClickable = false
        webView.setOnContextClickListener { true }
    }

    // M6 step 606: no platform drag-and-drop
    // on every media WebView this source
    // creates.
    private fun lockDownDragDrop(
        webView: WebView,
    ) {
        webView.setOnDragListener { _, _ -> false }
    }

    // M6 step 607: no platform darkening
    // of the page on every media WebView
    // this source creates.
    private fun lockDownDarkening(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {
            webView.settings
                .setAlgorithmicDarkeningAllowed(false)
        } else {
            @Suppress("DEPRECATION")
            webView.settings.setForceDark(
                WebSettings.FORCE_DARK_OFF,
            )
        }
    }

    // M6 step 609: web-contents
    // debugging off. The switch is
    // app-global (one static for every
    // WebView in the app) and rode its
    // default; nothing here turns it on,
    // but a debug change or a library
    // initialiser flipping it would make
    // every object-owner media page —
    // including what the wearer types
    // into it — inspectable over the
    // DevTools protocol. Pin it off
    // where the media WebViews are made.
    private fun lockDownWebContentsDebugging() {
        WebView.setWebContentsDebuggingEnabled(false)
    }

    // M6 step 608: service workers get
    // the step-591/595 pins too. Their
    // settings are a separate platform
    // object (app-global; the two media
    // WebViews are this app's only
    // WebViews), so pinning the page's
    // settings left the worker context
    // on its defaults.
    private fun lockDownServiceWorker() {
        val swSettings = ServiceWorkerController
            .getInstance()
            .serviceWorkerWebSettings
        swSettings.allowFileAccess = false
        swSettings.allowContentAccess = false
        swSettings.cacheMode =
            WebSettings.LOAD_NO_CACHE
    }

    // M6 step 610: no fading edges or
    // scrollbar fading on every media
    // WebView this source creates.
    private fun lockDownFadingEdges(
        webView: WebView,
    ) {
        webView.isVerticalFadingEdgeEnabled = false
        webView.isHorizontalFadingEdgeEnabled = false
        webView.isScrollbarFadingEnabled = false
    }

    // M6 step 611: no platform default
    // focus highlight on every media
    // WebView this source creates.
    private fun lockDownFocusHighlight(
        webView: WebView,
    ) {
        webView.setDefaultFocusHighlightEnabled(false)
    }

    // M6 step 612: no instance-state
    // saving on every media WebView
    // this source creates.
    private fun lockDownStateSaving(
        webView: WebView,
    ) {
        webView.isSaveEnabled = false
        webView.isSaveFromParentEnabled = false
    }

    // M6 step 613: obscured touches
    // filtered on every media WebView
    // this source creates.
    private fun lockDownObscuredTouches(
        webView: WebView,
    ) {
        webView.filterTouchesWhenObscured = true
    }

    // M6 step 614: view-level force dark
    // off on every media WebView this
    // source creates. Step 607 pinned the
    // WebSettings darkening switches; the
    // View property is a separate switch.
    private fun lockDownForceDark(
        webView: WebView,
    ) {
        webView.isForceDarkAllowed = false
    }

    // M6 step 615: no automatic stylus
    // handwriting initiation on every
    // media WebView this source creates
    // (API 33+; older runtimes have no
    // such switch).
    private fun lockDownHandwriting(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {
            webView.setAutoHandwritingEnabled(false)
        }
    }

    // M6 step 616: no nested scrolling
    // on every media WebView this source
    // creates.
    private fun lockDownNestedScrolling(
        webView: WebView,
    ) {
        webView.isNestedScrollingEnabled = false
    }

    // M6 step 617: no scroll-container
    // window panning on every media
    // WebView this source creates.
    private fun lockDownScrollContainer(
        webView: WebView,
    ) {
        webView.isScrollContainer = false
    }

    // M6 step 618: no hover on every
    // media WebView this source creates.
    private fun lockDownHover(
        webView: WebView,
    ) {
        webView.setOnHoverListener { _, _ -> true }
    }

    // M6 step 619: no generic motion on
    // every media WebView this source
    // creates.
    private fun lockDownGenericMotion(
        webView: WebView,
    ) {
        webView.setOnGenericMotionListener { _, _ -> true }
    }

    // M6 step 620: no captured pointer on
    // every media WebView this source
    // creates.
    private fun lockDownCapturedPointer(
        webView: WebView,
    ) {
        webView.setOnCapturedPointerListener { _, _ -> true }
    }

    // M6 step 621: no flat window insets
    // on every media WebView this source
    // creates.
    private fun lockDownWindowInsets(
        webView: WebView,
    ) {
        webView.fitsSystemWindows = false
        webView.setOnApplyWindowInsetsListener { _, insets -> insets }
    }

    // M6 step 622: no view padding on
    // every media WebView this source
    // creates.
    private fun lockDownPadding(
        webView: WebView,
    ) {
        webView.setPadding(0, 0, 0, 0)
    }

    // M6 step 623: no foreground drawable
    // on every media WebView this source
    // creates.
    private fun lockDownForeground(
        webView: WebView,
    ) {
        webView.foreground = null
    }

    // M6 step 624: fully opaque on every
    // media WebView this source creates.
    private fun lockDownAlpha(
        webView: WebView,
    ) {
        webView.alpha = 1f
    }

    // M6 step 625: no elevation or shadow
    // on every media WebView this source
    // creates.
    private fun lockDownElevation(
        webView: WebView,
    ) {
        webView.elevation = 0f
        webView.translationZ = 0f
    }

    // M6 step 626: no view transform on
    // every media WebView this source
    // creates.
    private fun lockDownTransform(
        webView: WebView,
    ) {
        webView.rotation = 0f
        webView.rotationX = 0f
        webView.rotationY = 0f
        webView.scaleX = 1f
        webView.scaleY = 1f
        webView.translationX = 0f
        webView.translationY = 0f
    }

    // M6 step 627: no background drawable
    // on every media WebView this source
    // creates.
    private fun lockDownBackground(
        webView: WebView,
    ) {
        webView.background = null
    }

    // M6 step 628: no outline clipping on
    // every media WebView this source
    // creates.
    private fun lockDownOutlineClip(
        webView: WebView,
    ) {
        webView.clipToOutline = false
    }

    // M6 step 629: no keep-screen-on on
    // every media WebView this source
    // creates.
    private fun lockDownKeepScreenOn(
        webView: WebView,
    ) {
        webView.keepScreenOn = false
    }

    // M6 step 630: no duplicate parent
    // state on every media WebView this
    // source creates.
    private fun lockDownDuplicateParentState(
        webView: WebView,
    ) {
        webView.isDuplicateParentStateEnabled = false
    }

    // M6 step 631: children clipped to the
    // face on every media WebView this
    // source creates.
    private fun lockDownClipChildren(
        webView: WebView,
    ) {
        webView.clipChildren = true
    }

    // M6 step 632: no child drawable state
    // on every media WebView this source
    // creates.
    private fun lockDownAddStatesFromChildren(
        webView: WebView,
    ) {
        webView.setAddStatesFromChildren(false)
    }

    // M6 step 633: children clipped to the
    // padded face on every media WebView
    // this source creates.
    private fun lockDownClipToPadding(
        webView: WebView,
    ) {
        webView.setClipToPadding(true)
    }

    // M6 step 634: no layout-transition
    // animation on every media WebView
    // this source creates.
    private fun lockDownLayoutTransition(
        webView: WebView,
    ) {
        webView.layoutTransition = null
    }

    // M6 step 635: no motion-event
    // splitting on every media WebView
    // this source creates.
    private fun lockDownMotionEventSplitting(
        webView: WebView,
    ) {
        webView.setMotionEventSplittingEnabled(false)
    }

    // M6 step 636: no touchscreen focus
    // blocking on every media WebView
    // this source creates.
    private fun lockDownTouchscreenBlocksFocus(
        webView: WebView,
    ) {
        webView.setTouchscreenBlocksFocus(false)
    }

    // M6 step 637: descendant focusability
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownDescendantFocusability(
        webView: WebView,
    ) {
        webView.descendantFocusability =
            ViewGroup.FOCUS_BEFORE_DESCENDANTS
    }

    // M6 step 638: enabled state pinned
    // on every media WebView this source
    // creates.
    private fun lockDownEnabled(
        webView: WebView,
    ) {
        webView.isEnabled = true
    }

    // M6 step 639: visibility pinned on
    // every media WebView this source
    // creates.
    private fun lockDownVisibility(
        webView: WebView,
    ) {
        webView.visibility = View.VISIBLE
    }

    // M6 step 640: no state-list animator
    // on every media WebView this source
    // creates.
    private fun lockDownStateListAnimator(
        webView: WebView,
    ) {
        webView.stateListAnimator = null
    }

    // M6 step 641: clickable state pinned
    // on every media WebView this source
    // creates.
    private fun lockDownClickable(
        webView: WebView,
    ) {
        webView.isClickable = true
    }

    // M6 step 642: focusable state pinned
    // on every media WebView this source
    // creates.
    private fun lockDownFocusable(
        webView: WebView,
    ) {
        webView.isFocusable = true
        webView.isFocusableInTouchMode = true
    }

    // M6 step 643: tooltip text pinned
    // off on every media WebView this
    // source creates.
    private fun lockDownTooltipText(
        webView: WebView,
    ) {
        webView.tooltipText = null
    }

    // M6 step 644: content description
    // pinned off on every media WebView
    // this source creates.
    private fun lockDownContentDescription(
        webView: WebView,
    ) {
        webView.contentDescription = null
    }

    // M6 step 645: accessibility
    // importance pinned to auto on every
    // media WebView this source creates.
    private fun lockDownImportantForAccessibility(
        webView: WebView,
    ) {
        webView.importantForAccessibility =
            View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
    }

    // M6 step 646: screen-reader
    // focusability pinned off on every
    // media WebView this source creates.
    private fun lockDownScreenReaderFocusable(
        webView: WebView,
    ) {
        webView.isScreenReaderFocusable = false
    }

    // M6 step 647: accessibility heading
    // pinned off on every media WebView
    // this source creates.
    private fun lockDownAccessibilityHeading(
        webView: WebView,
    ) {
        webView.isAccessibilityHeading = false
    }

    // M6 step 648: accessibility pane
    // title pinned off on every media
    // WebView this source creates.
    private fun lockDownAccessibilityPaneTitle(
        webView: WebView,
    ) {
        webView.accessibilityPaneTitle = null
    }

    // M6 step 649: accessibility live
    // region pinned off on every media
    // WebView this source creates.
    private fun lockDownAccessibilityLiveRegion(
        webView: WebView,
    ) {
        webView.accessibilityLiveRegion =
            View.ACCESSIBILITY_LIVE_REGION_NONE
    }

    // M6 step 650: accessibility traversal
    // before pinned to the platform
    // default on every media WebView this
    // source creates.
    private fun lockDownAccessibilityTraversalBefore(
        webView: WebView,
    ) {
        webView.accessibilityTraversalBefore =
            View.NO_ID
    }

    // M6 step 651: accessibility traversal
    // after pinned to the platform
    // default on every media WebView this
    // source creates.
    private fun lockDownAccessibilityTraversalAfter(
        webView: WebView,
    ) {
        webView.accessibilityTraversalAfter =
            View.NO_ID
    }

    // M6 step 652: label-for pinned to
    // the platform default on every
    // media WebView this source creates.
    private fun lockDownLabelFor(
        webView: WebView,
    ) {
        webView.labelFor = View.NO_ID
    }

    // M6 step 653: next-focus-forward
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownNextFocusForward(
        webView: WebView,
    ) {
        webView.nextFocusForwardId = View.NO_ID
    }

    // M6 step 654: next-focus-left
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownNextFocusLeft(
        webView: WebView,
    ) {
        webView.nextFocusLeftId = View.NO_ID
    }

    // M6 step 655: next-focus-right
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownNextFocusRight(
        webView: WebView,
    ) {
        webView.nextFocusRightId = View.NO_ID
    }

    // M6 step 656: next-focus-up
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownNextFocusUp(
        webView: WebView,
    ) {
        webView.nextFocusUpId = View.NO_ID
    }

    // M6 step 657: next-focus-down
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownNextFocusDown(
        webView: WebView,
    ) {
        webView.nextFocusDownId = View.NO_ID
    }

    // M6 step 658: keyboard-navigation
    // cluster pinned to the platform
    // default on every media WebView
    // this source creates.
    private fun lockDownKeyboardNavigationCluster(
        webView: WebView,
    ) {
        webView.isKeyboardNavigationCluster = false
    }

    // M6 step 659: focused-by-default
    // pinned to the platform default
    // on every media WebView this
    // source creates.
    private fun lockDownFocusedByDefault(
        webView: WebView,
    ) {
        webView.isFocusedByDefault = false
    }

    // M6 step 660: next-cluster-forward
    // pinned to the platform default
    // on every media WebView this
    // source creates.
    private fun lockDownNextClusterForward(
        webView: WebView,
    ) {
        webView.nextClusterForwardId = View.NO_ID
    }

    // M6 step 661: view id pinned to
    // the platform default on every
    // media WebView this source
    // creates.
    private fun lockDownViewId(
        webView: WebView,
    ) {
        webView.id = View.NO_ID
    }

    // M6 step 662: transition name
    // pinned to the platform default
    // on every media WebView this
    // source creates.
    private fun lockDownTransitionName(
        webView: WebView,
    ) {
        webView.transitionName = null
    }

    // M6 step 663: tag pinned to the
    // platform default on every media
    // WebView this source creates.
    private fun lockDownTag(
        webView: WebView,
    ) {
        webView.tag = null
    }

    // M6 step 664: layout direction
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownLayoutDirection(
        webView: WebView,
    ) {
        webView.layoutDirection =
            View.LAYOUT_DIRECTION_INHERIT
    }

    // M6 step 665: text direction
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownTextDirection(
        webView: WebView,
    ) {
        webView.textDirection =
            View.TEXT_DIRECTION_INHERIT
    }

    // M6 step 666: text alignment
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownTextAlignment(
        webView: WebView,
    ) {
        webView.textAlignment =
            View.TEXT_ALIGNMENT_INHERIT
    }

    // M6 step 667: state description
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownStateDescription(
        webView: WebView,
    ) {
        webView.stateDescription = null
    }

    // M6 step 668: layer type pinned to
    // the platform default on every
    // media WebView this source
    // creates.
    private fun lockDownLayerType(
        webView: WebView,
    ) {
        webView.setLayerType(
            View.LAYER_TYPE_NONE,
            null,
        )
    }

    // M6 step 669: scroll bar style
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownScrollBarStyle(
        webView: WebView,
    ) {
        webView.scrollBarStyle =
            View.SCROLLBARS_INSIDE_OVERLAY
    }

    // M6 step 670: scroll indicators
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownScrollIndicators(
        webView: WebView,
    ) {
        webView.scrollIndicators = 0
    }

    // M6 step 671: vertical scrollbar
    // position pinned to the platform
    // default on every media WebView
    // this source creates.
    private fun lockDownVerticalScrollbarPosition(
        webView: WebView,
    ) {
        webView.verticalScrollbarPosition =
            View.SCROLLBAR_POSITION_DEFAULT
    }

    // M6 step 672: fading edge length
    // pinned to zero on every media
    // WebView this source creates.
    private fun lockDownFadingEdgeLength(
        webView: WebView,
    ) {
        webView.setFadingEdgeLength(0)
    }

    // M6 step 673: scroll bar size
    // pinned to zero on every media
    // WebView this source creates.
    private fun lockDownScrollBarSize(
        webView: WebView,
    ) {
        webView.setScrollBarSize(0)
    }

    // M6 step 674: scrollbar fading
    // pinned off on every media
    // WebView this source creates.
    private fun lockDownScrollbarFading(
        webView: WebView,
    ) {
        webView.setScrollbarFadingEnabled(false)
    }

    // M6 step 675: scroll bar fade
    // duration pinned to zero on every
    // media WebView this source creates.
    private fun lockDownScrollBarFadeDuration(
        webView: WebView,
    ) {
        webView.setScrollBarFadeDuration(0)
    }

    // M6 step 676: scroll bar default
    // delay before fade pinned to zero
    // on every media WebView this source
    // creates.
    private fun lockDownScrollBarDefaultDelayBeforeFade(
        webView: WebView,
    ) {
        webView.setScrollBarDefaultDelayBeforeFade(0)
    }

    // M6 step 677: vertical scrollbar
    // thumb drawable pinned to null on
    // every media WebView this source
    // creates.
    private fun lockDownVerticalScrollbarThumbDrawable(
        webView: WebView,
    ) {
        webView.setVerticalScrollbarThumbDrawable(null)
    }

    // M6 step 678: horizontal scrollbar
    // thumb drawable pinned to null on
    // every media WebView this source
    // creates.
    private fun lockDownHorizontalScrollbarThumbDrawable(
        webView: WebView,
    ) {
        webView.setHorizontalScrollbarThumbDrawable(null)
    }

    // M6 step 679: vertical scrollbar
    // track drawable pinned to null on
    // every media WebView this source
    // creates.
    private fun lockDownVerticalScrollbarTrackDrawable(
        webView: WebView,
    ) {
        webView.setVerticalScrollbarTrackDrawable(null)
    }

    // M6 step 680: horizontal scrollbar
    // track drawable pinned to null on
    // every media WebView this source
    // creates.
    private fun lockDownHorizontalScrollbarTrackDrawable(
        webView: WebView,
    ) {
        webView.setHorizontalScrollbarTrackDrawable(null)
    }

    // M6 step 681: background tint list
    // pinned to null on every media
    // WebView this source creates.
    private fun lockDownBackgroundTintList(
        webView: WebView,
    ) {
        webView.backgroundTintList = null
    }

    // M6 step 682: foreground tint list
    // pinned to null on every media
    // WebView this source creates.
    private fun lockDownForegroundTintList(
        webView: WebView,
    ) {
        webView.foregroundTintList = null
    }

    // M6 step 683: background tint mode
    // pinned to null on every media
    // WebView this source creates.
    private fun lockDownBackgroundTintMode(
        webView: WebView,
    ) {
        webView.backgroundTintMode = null
    }

    // M6 step 684: foreground tint mode
    // pinned to null on every media
    // WebView this source creates.
    private fun lockDownForegroundTintMode(
        webView: WebView,
    ) {
        webView.foregroundTintMode = null
    }

    // M6 step 685: outline ambient shadow
    // color pinned to black (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownOutlineAmbientShadowColor(
        webView: WebView,
    ) {
        webView.outlineAmbientShadowColor =
            android.graphics.Color.BLACK
    }

    // M6 step 686: outline spot shadow
    // color pinned to black (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownOutlineSpotShadowColor(
        webView: WebView,
    ) {
        webView.outlineSpotShadowColor =
            android.graphics.Color.BLACK
    }

    // M6 step 687: outline provider pinned
    // to the background provider (the
    // platform default) on every media
    // WebView this source creates.
    private fun lockDownOutlineProvider(
        webView: WebView,
    ) {
        webView.outlineProvider =
            android.view.ViewOutlineProvider.BACKGROUND
    }

    // M6 step 688: pointer icon pinned
    // to null (the platform default) on
    // every media WebView this source
    // creates.
    private fun lockDownPointerIcon(
        webView: WebView,
    ) {
        webView.pointerIcon = null
    }

    // M6 step 689: minimum width pinned
    // to 0 (the platform default) on
    // every media WebView this source
    // creates.
    private fun lockDownMinimumWidth(
        webView: WebView,
    ) {
        webView.minimumWidth = 0
    }

    // M6 step 690: minimum height pinned
    // to 0 (the platform default) on
    // every media WebView this source
    // creates.
    private fun lockDownMinimumHeight(
        webView: WebView,
    ) {
        webView.minimumHeight = 0
    }

    // M6 step 691: background tint blend
    // mode pinned to SRC_ATOP (the
    // platform default) on every media
    // WebView this source creates.
    private fun lockDownBackgroundTintBlendMode(
        webView: WebView,
    ) {
        webView.backgroundTintBlendMode =
            android.graphics.BlendMode.SRC_ATOP
    }

    // M6 step 692: foreground tint blend
    // mode pinned to SRC_ATOP (the
    // platform default) on every media
    // WebView this source creates.
    private fun lockDownForegroundTintBlendMode(
        webView: WebView,
    ) {
        webView.foregroundTintBlendMode =
            android.graphics.BlendMode.SRC_ATOP
    }

    // M6 step 693: autofill hints pinned
    // empty (the platform default) on
    // every media WebView this source
    // creates.
    private fun lockDownAutofillHints(
        webView: WebView,
    ) {
        webView.setAutofillHints()
    }

    // M6 step 694: prefer-keep-clear
    // pinned off (the platform default)
    // on every media WebView this source
    // creates (API 33+; older runtimes
    // have no such switch).
    private fun lockDownPreferKeepClear(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {
            webView.setPreferKeepClear(false)
        }
    }

    // M6 step 695: horizontal scroll
    // offset pinned to 0 (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownScrollX(
        webView: WebView,
    ) {
        webView.scrollX = 0
    }

    // M6 step 696: vertical scroll
    // offset pinned to 0 (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownScrollY(
        webView: WebView,
    ) {
        webView.scrollY = 0
    }

    // M6 step 697: horizontal transform
    // pivot pinned to 0 on every media
    // WebView this source creates (the
    // container transform is identity, so
    // the pivot cannot move the face).
    private fun lockDownPivotX(
        webView: WebView,
    ) {
        webView.pivotX = 0f
    }

    // M6 step 698: vertical transform
    // pivot pinned to 0 on every media
    // WebView this source creates (the
    // container transform is identity, so
    // the pivot cannot move the face).
    private fun lockDownPivotY(
        webView: WebView,
    ) {
        webView.pivotY = 0f
    }

    // M6 step 699: reveal-on-focus hint
    // pinned to true (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownRevealOnFocusHint(
        webView: WebView,
    ) {
        webView.revealOnFocusHint = true
    }

    // M6 step 700: transition group
    // pinned to false (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownTransitionGroup(
        webView: WebView,
    ) {
        webView.isTransitionGroup = false
    }

    // M6 step 701: layout animation
    // pinned to null (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownLayoutAnimation(
        webView: WebView,
    ) {
        webView.layoutAnimation = null
    }

    // M6 step 702: layout mode pinned
    // to clip bounds (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownLayoutMode(
        webView: WebView,
    ) {
        webView.layoutMode = android.view.ViewGroup.LAYOUT_MODE_CLIP_BOUNDS
    }

    // M6 step 703: persistent drawing
    // cache pinned to scrolling cache
    // (the platform default) on every
    // media WebView this source creates.
    private fun lockDownPersistentDrawingCache(
        webView: WebView,
    ) {
        webView.persistentDrawingCache = android.view.ViewGroup.PERSISTENT_SCROLLING_CACHE
    }

    // M6 step 704: animation cache
    // pinned on (the platform default)
    // on every media WebView this
    // source creates.
    private fun lockDownAnimationCache(
        webView: WebView,
    ) {
        webView.isAnimationCacheEnabled = true
    }

    // M6 step 705: drawing cache
    // quality pinned to auto (the
    // platform default) on every media
    // WebView this source creates.
    private fun lockDownDrawingCacheQuality(
        webView: WebView,
    ) {
        webView.drawingCacheQuality = android.view.View.DRAWING_CACHE_QUALITY_AUTO
    }

    // M6 step 706: drawing cache
    // background colour pinned to
    // transparent (the platform
    // default) on every media
    // WebView this source creates.
    private fun lockDownDrawingCacheBackgroundColor(
        webView: WebView,
    ) {
        webView.drawingCacheBackgroundColor = 0
    }

    // M6 step 707: drawing cache enabled
    // pinned disabled (the platform
    // default) on every media
    // WebView this source creates.
    private fun lockDownDrawingCacheEnabled(
        webView: WebView,
    ) {
        webView.isDrawingCacheEnabled = false
    }

    // M6 step 708: always drawn with
    // cache pinned enabled (the platform
    // default) on every media
    // WebView this source creates.
    private fun lockDownAlwaysDrawnWithCache(
        webView: WebView,
    ) {
        webView.isAlwaysDrawnWithCacheEnabled = true
    }

    // M6 step 709: camera distance
    // pinned at 1280 density units
    // on every media
    // WebView this source creates.
    private fun lockDownCameraDistance(
        webView: WebView,
    ) {
        webView.cameraDistance =
            1280f * webView.resources.displayMetrics.density
    }

    // M6 step 710: foreground gravity
    // pinned to FILL (the platform
    // default) on every media
    // WebView this source creates.
    private fun lockDownForegroundGravity(
        webView: WebView,
    ) {
        webView.foregroundGravity =
            android.view.Gravity.FILL
    }

    // M6 step 711: credential-field mark
    // pinned off (the platform default)
    // on every media WebView this source
    // creates (API 34+; older runtimes
    // have no such switch).
    private fun lockDownIsCredential(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            webView.setIsCredential(false)
        }
    }

    // M6 step 712: accessibility data
    // sensitive mark pinned to AUTO
    // (the platform default) on every
    // media WebView this source creates
    // (API 34+; older runtimes have no
    // such switch).
    private fun lockDownAccessibilityDataSensitive(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            webView.setAccessibilityDataSensitive(
                View.ACCESSIBILITY_DATA_SENSITIVE_AUTO,
            )
        }
    }

    // M6 step 713: scroll capture hint
    // pinned to AUTO (the platform
    // default) on every media WebView
    // this source creates (API 31+;
    // older runtimes have no such
    // switch).
    private fun lockDownScrollCaptureHint(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.S
        ) {
            webView.setScrollCaptureHint(
                View.SCROLL_CAPTURE_HINT_AUTO,
            )
        }
    }

    // M6 step 714: click-when-disabled
    // pinned off (the platform
    // default) on every media WebView
    // this source creates (API 31+;
    // older runtimes have no such
    // switch). First candidate,
    // scrollbarAlwaysDrawHorizontalTrack,
    // has no public setter in the
    // API-34 android.jar verify
    // compiles against.
    private fun lockDownAllowClickWhenDisabled(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.S
        ) {
            webView.setAllowClickWhenDisabled(
                false,
            )
        }
    }

    // M6 step 715: overlapping
    // rendering pinned on (the
    // platform default) on every
    // media WebView this source
    // creates.
    private fun lockDownOverlappingRendering(
        webView: WebView,
    ) {
        webView.forceHasOverlappingRendering(
            true,
        )
    }

    // M6 step 716: handwriting bounds
    // offsets pinned to zero (the
    // platform default) on every media
    // WebView this source creates
    // (API 34+; older runtimes have no
    // such offsets).
    private fun lockDownHandwritingBounds(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            webView.setHandwritingBoundsOffsets(
                0f, 0f, 0f, 0f,
            )
        }
    }

    // M6 step 717: allowed handwriting
    // delegate package pinned to null
    // (the platform default) on every
    // media WebView this source creates
    // (API 34+; older runtimes have no
    // such package).
    private fun lockDownAllowedHandwritingDelegatePackage(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            webView.setAllowedHandwritingDelegatePackage(
                null,
            )
        }
    }

    // M6 step 718: handwriting-delegate
    // mark pinned off (the platform
    // default) on every media WebView
    // this source creates (API 34+;
    // older runtimes have no such mark).
    private fun lockDownIsHandwritingDelegate(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            webView.setIsHandwritingDelegate(
                false,
            )
        }
    }

    // M6 step 719: allowed handwriting
    // delegator package pinned to null
    // (the platform default) on every
    // media WebView this source creates
    // (API 34+; older runtimes have no
    // such package).
    private fun lockDownAllowedHandwritingDelegatorPackage(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            webView.setAllowedHandwritingDelegatorPackage(
                null,
            )
        }
    }

    // M6 step 720: handwriting delegator
    // callback pinned to null (the
    // platform default) on every media
    // WebView this source creates
    // (API 34+; older runtimes have no
    // such callback).
    private fun lockDownHandwritingDelegatorCallback(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            webView.setHandwritingDelegatorCallback(
                null,
            )
        }
    }

    // M6 step 721: scroll capture
    // callback pinned to null (the
    // platform default) on every media
    // WebView this source creates
    // (API 31+; older runtimes have no
    // such callback).
    private fun lockDownScrollCaptureCallback(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.S
        ) {
            webView.setScrollCaptureCallback(
                null,
            )
        }
    }

    // M6 step 722: content capture
    // session pinned to null (the
    // platform default) on every media
    // WebView this source creates
    // (API 29+; older runtimes have no
    // such session).
    private fun lockDownContentCaptureSession(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.Q
        ) {
            webView.setContentCaptureSession(
                null,
            )
        }
    }

    // M6 step 723: view translation
    // callback cleared (no callback,
    // the platform default) on every media
    // WebView this source creates
    // (API 31+; older runtimes have no
    // such callback).
    private fun lockDownViewTranslationCallback(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.S
        ) {
            webView.clearViewTranslationCallback()
        }
    }

    // M6 step 724: window insets
    // animation callback pinned to null
    // (the platform default) on every
    // media WebView this source creates
    // (API 30+; older runtimes have no
    // such callback).
    private fun lockDownWindowInsetsAnimationCallback(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.R
        ) {
            webView.setWindowInsetsAnimationCallback(
                null,
            )
        }
    }

    // M6 step 725: scroll change
    // listener pinned to null (the
    // platform default) on every media
    // WebView this source creates.
    private fun lockDownOnScrollChangeListener(
        webView: WebView,
    ) {
        webView.setOnScrollChangeListener(null)
    }

    // M6 step 726: touch listener
    // pinned to null (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownOnTouchListener(
        webView: WebView,
    ) {
        webView.setOnTouchListener(null)
    }

    // M6 step 727: click listener
    // pinned to null (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownOnClickListener(
        webView: WebView,
    ) {
        webView.setOnClickListener(null)
    }

    // M6 step 728: key listener
    // pinned to null (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownOnKeyListener(
        webView: WebView,
    ) {
        webView.setOnKeyListener(null)
    }

    // M6 step 729: focus change listener
    // pinned to null (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownOnFocusChangeListener(
        webView: WebView,
    ) {
        webView.setOnFocusChangeListener(null)
    }

    // M6 step 730: create context menu
    // listener pinned to null (the
    // platform default) on every media
    // WebView this source creates.
    private fun lockDownOnCreateContextMenuListener(
        webView: WebView,
    ) {
        webView.setOnCreateContextMenuListener(null)
    }

    // M6 step 731: touch delegate pinned
    // to null (the platform default) on
    // every media WebView this source
    // creates.
    private fun lockDownTouchDelegate(
        webView: WebView,
    ) {
        webView.touchDelegate = null
    }

    // M6 step 732: accessibility delegate
    // pinned to null (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownAccessibilityDelegate(
        webView: WebView,
    ) {
        webView.accessibilityDelegate = null
    }

    // M6 step 733: system UI visibility
    // change listener pinned to null
    // (the platform default) on every
    // media WebView this source creates.
    private fun lockDownOnSystemUiVisibilityChangeListener(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.setOnSystemUiVisibilityChangeListener(null)
    }

    // M6 step 734: find listener pinned
    // to null (the platform default) on
    // every media WebView this source
    // creates.
    private fun lockDownFindListener(
        webView: WebView,
    ) {
        webView.setFindListener(null)
    }

    // M6 step 735: picture listener
    // pinned to null (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownPictureListener(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.setPictureListener(null)
    }

    // M6 step 736: receive content
    // listener pinned to null (the
    // platform default) on every media
    // WebView this source creates
    // (API 31+; older runtimes have no
    // such listener).
    private fun lockDownOnReceiveContentListener(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.S
        ) {
            webView.setOnReceiveContentListener(
                null,
                null,
            )
        }
    }

    // M6 step 737: clip bounds pinned
    // to null (the platform default) on
    // every media WebView this source
    // creates.
    private fun lockDownClipBounds(
        webView: WebView,
    ) {
        webView.clipBounds = null
    }

    // M6 step 738: system gesture
    // exclusion rects pinned to empty
    // (the platform default) on every
    // media WebView this source creates
    // (API 29+; older runtimes have no
    // such rects).
    private fun lockDownSystemGestureExclusionRects(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.Q
        ) {
            webView.systemGestureExclusionRects =
                emptyList()
        }
    }

    // M6 step 739: will-not-draw
    // pinned to false (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownWillNotDraw(
        webView: WebView,
    ) {
        webView.setWillNotDraw(false)
    }

    // M6 step 740: will-not-cache-drawing
    // pinned to false (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownWillNotCacheDrawing(
        webView: WebView,
    ) {
        webView.setWillNotCacheDrawing(false)
    }

    // M6 step 741: selected state
    // pinned to false (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownSelected(
        webView: WebView,
    ) {
        webView.isSelected = false
    }

    // M6 step 742: pressed state
    // pinned to false (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownPressed(
        webView: WebView,
    ) {
        webView.isPressed = false
    }

    // M6 step 743: hovered state
    // pinned to false (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownHovered(
        webView: WebView,
    ) {
        webView.isHovered = false
    }

    // M6 step 744: activated state
    // pinned to false (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownActivated(
        webView: WebView,
    ) {
        webView.isActivated = false
    }

    // M6 step 745: transient state
    // pinned to false (the platform
    // default) on every media WebView
    // this source creates.
    private fun lockDownHasTransientState(
        webView: WebView,
    ) {
        webView.setHasTransientState(false)
    }

    // M6 step 746: trackball-to-arrow-key
    // mapping pinned off on every media
    // WebView this source creates.
    private fun lockDownMapTrackballToArrowKeys(
        webView: WebView,
    ) {
        webView.setMapTrackballToArrowKeys(false)
    }

    // M6 step 747: render effect pinned
    // to none on every media WebView
    // this source creates.
    private fun lockDownRenderEffect(
        webView: WebView,
    ) {
        webView.setRenderEffect(null)
    }

    // M6 step 748: transition alpha pinned
    // to opaque on every media WebView
    // this source creates.
    private fun lockDownTransitionAlpha(
        webView: WebView,
    ) {
        webView.setTransitionAlpha(1f)
    }

    // M6 step 749: hierarchy change
    // listener pinned to none on every
    // media WebView this source creates.
    private fun lockDownOnHierarchyChangeListener(
        webView: WebView,
    ) {
        webView.setOnHierarchyChangeListener(null)
    }

    // M6 step 750: animation matrix
    // pinned to none on every media
    // WebView this source creates.
    private fun lockDownAnimationMatrix(
        webView: WebView,
    ) {
        webView.setAnimationMatrix(null)
    }

    // M6 step 751: prefer-keep-clear
    // rects pinned to empty on every
    // media WebView this source creates
    // (API 34+; older runtimes have no
    // such list).
    private fun lockDownPreferKeepClearRects(
        webView: WebView,
    ) {
        if (Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            webView.setPreferKeepClearRects(emptyList())
        }
    }

    // M6 step 752: layout animation
    // listener pinned to none on every
    // media WebView this source creates.
    private fun lockDownLayoutAnimationListener(
        webView: WebView,
    ) {
        webView.setLayoutAnimationListener(null)
    }

    // M6 step 753: initial scale pinned
    // to zero on every media WebView
    // this source creates.
    private fun lockDownInitialScale(
        webView: WebView,
    ) {
        webView.setInitialScale(0)
    }

    // M6 step 754: certificate pinned
    // to none on every media WebView
    // this source creates.
    private fun lockDownCertificate(
        webView: WebView,
    ) {
        webView.setCertificate(null)
    }

    // M6 step 755: animation pinned
    // to none on every media WebView
    // this source creates.
    private fun lockDownAnimation(
        webView: WebView,
    ) {
        webView.setAnimation(null)
    }

    // M6 step 756: layer paint pinned
    // to none on every media WebView
    // this source creates.
    private fun lockDownLayerPaint(
        webView: WebView,
    ) {
        webView.setLayerPaint(null)
    }

    // M6 step 757: network availability
    // pinned to available on every media
    // WebView this source creates.
    private fun lockDownNetworkAvailable(
        webView: WebView,
    ) {
        webView.setNetworkAvailable(true)
    }

    // M6 step 758: renderer priority
    // policy pinned to important, not
    // waived when hidden, on every media
    // WebView this source creates.
    private fun lockDownRendererPriorityPolicy(
        webView: WebView,
    ) {
        webView.setRendererPriorityPolicy(
            WebView.RENDERER_PRIORITY_IMPORTANT,
            false,
        )
    }

    // M6 step 759: horizontal scrollbar
    // overlay pinned off on every media
    // WebView this source creates.
    private fun lockDownHorizontalScrollbarOverlay(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.setHorizontalScrollbarOverlay(false)
    }

    // M6 step 760: vertical scrollbar
    // overlay pinned off on every media
    // WebView this source creates.
    private fun lockDownVerticalScrollbarOverlay(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.setVerticalScrollbarOverlay(false)
    }

    // M6 step 761: transition visibility
    // pinned visible on every media
    // WebView this source creates.
    private fun lockDownTransitionVisibility(
        webView: WebView,
    ) {
        webView.setTransitionVisibility(View.VISIBLE)
    }

    // M6 step 762: system UI visibility
    // pinned to zero on every media
    // WebView this source creates.
    private fun lockDownSystemUiVisibility(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.setSystemUiVisibility(0)
    }

    // M6 step 763: fits-system-windows
    // pinned off on every media
    // WebView this source creates.
    private fun lockDownFitsSystemWindows(
        webView: WebView,
    ) {
        webView.setFitsSystemWindows(false)
    }

    // M6 step 764: autofill id pinned
    // null on every media WebView this
    // source creates.
    private fun lockDownAutofillId(
        webView: WebView,
    ) {
        webView.setAutofillId(null)
    }

    // M6 step 765: need-initial-focus
    // pinned on on every media WebView
    // this source creates.
    private fun lockDownNeedInitialFocus(
        webView: WebView,
    ) {
        webView.settings.setNeedInitialFocus(true)
    }

    // M6 step 766: loads-images-
    // automatically pinned on on every
    // media WebView this source creates.
    private fun lockDownLoadsImagesAutomatically(
        webView: WebView,
    ) {
        webView.settings.setLoadsImagesAutomatically(true)
    }

    // M6 step 767: block-network-image
    // pinned off on every media WebView
    // this source creates.
    private fun lockDownBlockNetworkImage(
        webView: WebView,
    ) {
        webView.settings.setBlockNetworkImage(false)
    }

    // M6 step 768: offscreen-pre-raster
    // pinned off on every media WebView
    // this source creates.
    private fun lockDownOffscreenPreRaster(
        webView: WebView,
    ) {
        webView.settings.setOffscreenPreRaster(false)
    }

    // M6 step 769: allow-universal-access-
    // from-file-URLs pinned off on every
    // media WebView this source creates.
    private fun lockDownAllowUniversalAccessFromFileURLs(
        webView: WebView,
    ) {
        webView.settings
            .setAllowUniversalAccessFromFileURLs(false)
    }

    // M6 step 770: user-agent string pinned
    // to the platform default on every
    // media WebView this source creates.
    private fun lockDownUserAgentString(
        webView: WebView,
    ) {
        webView.settings.setUserAgentString(null)
    }

    // M6 step 771: render priority pinned
    // to normal on every media WebView
    // this source creates.
    private fun lockDownRenderPriority(
        webView: WebView,
    ) {
        webView.settings.setRenderPriority(
            WebSettings.RenderPriority.NORMAL,
        )
    }

    // M6 step 772: smooth transition pinned
    // off on every media WebView this
    // source creates.
    private fun lockDownEnableSmoothTransition(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.settings.setEnableSmoothTransition(false)
    }

    // M6 step 773: default text encoding
    // pinned to the platform default on
    // every media WebView this source
    // creates.
    private fun lockDownDefaultTextEncodingName(
        webView: WebView,
    ) {
        webView.settings.setDefaultTextEncodingName(null)
    }

    // M6 step 774: plugin state pinned off
    // on every media WebView this source
    // creates.
    private fun lockDownPluginState(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.settings.setPluginState(
            WebSettings.PluginState.OFF,
        )
    }

    // M6 step 775: text zoom pinned to
    // the platform default on every media
    // WebView this source creates.
    private fun lockDownTextZoom(
        webView: WebView,
    ) {
        webView.settings.setTextZoom(100)
    }

    // M6 step 776: default zoom pinned to
    // the platform default on every media
    // WebView this source creates.
    private fun lockDownDefaultZoom(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.settings.setDefaultZoom(
            WebSettings.ZoomDensity.MEDIUM,
        )
    }

    // M6 step 777: layout algorithm
    // pinned to the platform default
    // on every media WebView this
    // source creates. NARROW_COLUMNS
    // is the documented platform
    // default (not TEXT_AUTOSIZING);
    // it is deprecated/obsolete since
    // API 19, so this pin refuses a
    // preset layout algorithm the
    // wearer never chose without
    // changing behaviour.
    private fun lockDownLayoutAlgorithm(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.settings.setLayoutAlgorithm(
            WebSettings.LayoutAlgorithm.NARROW_COLUMNS,
        )
    }

    // M6 step 778: text size pinned
    // to the platform default on
    // every media WebView this source
    // creates. NORMAL is the
    // documented platform default;
    // setTextSize is deprecated in
    // favour of setTextZoom (pinned
    // at 100, step 775), so this pin
    // refuses a preset text size the
    // wearer never chose without
    // changing behaviour.
    private fun lockDownTextSize(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.settings.setTextSize(
            WebSettings.TextSize.NORMAL,
        )
    }

    // M6 step 779: light touch pinned
    // to the platform default on
    // every media WebView this source
    // creates. false is the platform
    // default; setLightTouchEnabled
    // is deprecated/obsolete since
    // Jelly Bean and has no effect,
    // so this pin refuses a preset
    // light-touch behaviour the
    // wearer never chose without
    // changing behaviour.
    private fun lockDownLightTouch(
        webView: WebView,
    ) {
        @Suppress("DEPRECATION")
        webView.settings.setLightTouchEnabled(
            false,
        )
    }

    // M6 step 780: file-scheme cookies
    // pinned to the platform default
    // for every media WebView this
    // source creates. false is the
    // documented platform default;
    // setAcceptFileSchemeCookies is
    // deprecated since API 21 and file
    // access is already refused, so
    // this pin refuses a preset
    // file-scheme cookie behaviour the
    // wearer never chose without
    // changing behaviour. App-global
    // and idempotent, like the
    // service-worker lockdown.
    private fun lockDownFileSchemeCookies() {
        @Suppress("DEPRECATION")
        CookieManager.setAcceptFileSchemeCookies(
            false,
        )
    }

    // M6 step 781: first-party cookie
    // acceptance pinned to the platform
    // default for every media WebView
    // this source creates. true is the
    // documented platform default, and
    // step 592 already relies on it
    // (first-party cookies still work,
    // so a media page's own login /
    // session flow is unchanged); this
    // pin refuses a preset disabling of
    // first-party cookies the wearer
    // never chose without changing
    // behaviour. Third-party cookies
    // stay refused (592) and file-scheme
    // cookies stay refused (780).
    // App-global and idempotent, like
    // the service-worker lockdown.
    private fun lockDownAcceptCookie() {
        CookieManager.getInstance()
            .setAcceptCookie(true)
    }

    // M6 step 782: relative padding
    // pinned to the platform default
    // on every media WebView this
    // source creates. Zero on every
    // side is the platform default
    // and matches the absolute
    // padding pin, so this pin
    // refuses a preset start/end
    // relative padding the wearer
    // never chose without changing
    // behaviour in either layout
    // direction.
    private fun lockDownPaddingRelative(
        webView: WebView,
    ) {
        webView.setPaddingRelative(
            0,
            0,
            0,
            0,
        )
    }

    // M6 step 783: background colour
    // pinned to the platform default
    // on every media WebView this
    // source creates. White is the
    // platform default ("It's white
    // by default"), so this pin
    // refuses a preset background
    // colour the wearer never chose
    // without changing behaviour; the
    // background drawable pin (627)
    // and the drawing-cache
    // background colour pin did not
    // cover the WebView's own base
    // background colour.
    private fun lockDownBackgroundColor(
        webView: WebView,
    ) {
        webView.setBackgroundColor(
            android.graphics.Color.WHITE,
        )
    }

    // M6 step 784: safe browsing
    // whitelist pinned empty on every
    // media WebView this source
    // creates. No host is exempt from
    // safe browsing by default, so
    // this pin refuses a preset list
    // of exempt hosts the wearer
    // never chose without changing
    // behaviour; the safe browsing
    // enabled pin and the background
    // colour pin (783) did not cover
    // whitelist exemptions.
    // App-global, idempotent.
    private fun lockDownSafeBrowsingWhitelist() {
        WebView.setSafeBrowsingWhitelist(
            emptyList(),
        ) { }
    }

    // M6 step 785: WebView tracing
    // pinned off on every media
    // WebView this source creates.
    // Tracing is off by default, so
    // this pin refuses a preset
    // tracing session the wearer
    // never chose (a trace can
    // capture page activity) without
    // changing behaviour; the safe
    // browsing whitelist pin (784)
    // did not cover it. A stopped
    // trace is discarded unread.
    // App-global, idempotent.
    private fun lockDownTracing() {
        val controller =
            TracingController.getInstance()
        if (controller.isTracing) {
            controller.stop(
                java.io.ByteArrayOutputStream(),
            ) { task -> task.run() }
        }
    }

    // M6 step 786: stored WebView
    // database entries cleared on
    // every media WebView this source
    // creates. Form-data and password
    // saving are already pinned off
    // and HTTP auth is refused, so
    // this pin refuses preset stored
    // form data / credentials the
    // wearer never chose to keep
    // without changing behaviour; the
    // tracing pin (785) did not cover
    // it. App-global, idempotent.
    private fun lockDownWebViewDatabase() {
        val database =
            WebViewDatabase.getInstance(context)
        if (database.hasFormData()) {
            database.clearFormData()
        }
        if (database.hasUsernamePassword()) {
            database.clearUsernamePassword()
        }
        if (database.hasHttpAuthUsernamePassword()) {
            database.clearHttpAuthUsernamePassword()
        }
    }

    // M6 step 787: stored client-cert
    // preferences cleared on every
    // media WebView this source
    // creates. Client-cert requests
    // are already cancelled, so this
    // pin refuses preset stored
    // client-cert choices the wearer
    // never chose to keep without
    // changing behaviour; the stored
    // database pin (786) did not
    // cover it. App-global,
    // idempotent.
    private fun lockDownClientCertPreferences() {
        WebView.clearClientCertPreferences(null)
    }

    // M6 step 788: stored geolocation
    // permissions cleared on every
    // media WebView this source
    // creates. Geolocation is already
    // pinned off (step 594) and the
    // prompt callback refuses without
    // retaining, so this pin refuses
    // preset stored allowed origins
    // the wearer never chose to keep
    // without changing behaviour; the
    // client-cert preferences pin
    // (787) did not cover it.
    // App-global, idempotent.
    private fun lockDownGeolocationPermissions() {
        GeolocationPermissions.getInstance()
            .clearAll()
    }

    // M6 step 789: stored SSL
    // preferences cleared on every
    // media WebView this source
    // creates. SSL errors are already
    // cancelled, never proceeded
    // past (step 430), so this pin
    // refuses preset stored decisions
    // to proceed past certificate
    // errors the wearer never chose
    // to keep without changing
    // behaviour; the geolocation
    // permissions pin (788) did not
    // cover it. Idempotent.
    private fun lockDownSslPreferences(
        webView: WebView,
    ) {
        webView.clearSslPreferences()
    }

    // M6 step 790: stored WebView
    // cache cleared on every media
    // WebView this source creates.
    // Page and service-worker cache
    // modes are already pinned
    // LOAD_NO_CACHE, so this pin
    // refuses preset stored cached
    // responses the wearer never
    // chose to keep without changing
    // behaviour; the SSL preferences
    // pin (789) did not cover it.
    // Cookies and DOM storage are
    // untouched, so media sessions
    // stand. Idempotent.
    private fun lockDownStoredCache(
        webView: WebView,
    ) {
        webView.clearCache(true)
    }

    // M6 step 791: back/forward
    // history cleared on every media
    // WebView this source creates,
    // before any page loads. A fresh
    // WebView starts empty and no
    // state is ever restored here,
    // so this pin refuses any preset
    // history the wearer never chose
    // without changing behaviour;
    // history built by later
    // navigation stands, so the
    // history buttons work as
    // before. The stored cache pin
    // (790) did not cover it.
    // Idempotent.
    private fun lockDownHistory(
        webView: WebView,
    ) {
        webView.clearHistory()
    }

    // M6 step 792: current view
    // content cleared on every media
    // WebView this source creates,
    // before any page loads. A fresh
    // WebView has drawn nothing and
    // no state is ever restored
    // here, so this pin refuses any
    // preset rendered content the
    // wearer never chose without
    // changing behaviour; content
    // drawn by later page loads
    // stands. The history pin (791)
    // did not cover it. Idempotent.
    private fun lockDownClearView(
        webView: WebView,
    ) {
        webView.clearView()
    }

    // M6 step 793: focus cleared on
    // every media WebView this source
    // creates, before any page
    // loads. A fresh WebView holds
    // no focus and no state is ever
    // restored here, so this pin
    // refuses any preset focus the
    // wearer never chose without
    // changing behaviour; focus
    // requested later (keyboard
    // requestFocus) stands. The
    // clear view pin (792) did not
    // cover it. Idempotent.
    private fun lockDownClearFocus(
        webView: WebView,
    ) {
        webView.clearFocus()
    }

    // M6 step 794: find-in-page match
    // highlights cleared on every
    // media WebView this source
    // creates, before any page
    // loads. A fresh WebView has no
    // matches and no state is ever
    // restored here, so this pin
    // refuses any preset highlights
    // the wearer never chose without
    // changing behaviour; matches a
    // later find produces stand. The
    // clear focus pin (793) did not
    // cover it. Idempotent.
    private fun lockDownClearMatches(
        webView: WebView,
    ) {
        webView.clearMatches()
    }

    // M6 step 795: pending long-press
    // cancelled on every media
    // WebView this source creates,
    // before any page loads. A fresh
    // WebView has no long-press
    // pending and no state is ever
    // restored here, so this pin
    // refuses any preset pending
    // long-press the wearer never
    // chose without changing
    // behaviour; the long-press pin
    // (598) already refuses the
    // gesture itself, and the clear
    // matches pin (794) did not
    // cover a pending callback.
    // Idempotent.
    private fun lockDownCancelLongPress(
        webView: WebView,
    ) {
        webView.cancelLongPress()
    }

    // M6 step 796: pending drag-and-drop
    // cancelled on every media
    // WebView this source creates,
    // before any page loads. A fresh
    // WebView has no drag pending
    // and no state is ever restored
    // here, so this pin refuses any
    // preset pending drag the
    // wearer never chose without
    // changing behaviour; the
    // drag-drop pin (606) already
    // refuses drops, and the cancel
    // long-press pin (795) did not
    // cover a pending drag.
    // Idempotent.
    private fun lockDownCancelDragAndDrop(
        webView: WebView,
    ) {
        webView.cancelDragAndDrop()
    }

    // M6 step 797: pending input
    // events cancelled on every
    // media WebView this source
    // creates, before any page
    // loads. A fresh WebView has
    // no input events pending and
    // no state is ever restored
    // here, so this pin refuses
    // any preset pending input
    // the wearer never chose
    // without changing behaviour;
    // the cancel drag-and-drop pin
    // (796) did not cover pending
    // input events. Idempotent.
    private fun lockDownCancelPendingInputEvents(
        webView: WebView,
    ) {
        webView.cancelPendingInputEvents()
    }

    // M6 step 798: disappearing
    // children cleared on every
    // media WebView this source
    // creates, before any page
    // loads. A fresh WebView has
    // no disappearing children and
    // no state is ever restored
    // here, so this pin refuses
    // any preset disappearing
    // children the wearer never
    // chose without changing
    // behaviour; the cancel
    // pending input events pin
    // (797) did not cover them.
    // Idempotent.
    private fun lockDownClearDisappearingChildren(
        webView: WebView,
    ) {
        webView.clearDisappearingChildren()
    }

    // M6 step 799: pointer capture
    // released on every media
    // WebView this source creates,
    // before any page loads. A
    // fresh WebView holds no
    // pointer capture and no state
    // is ever restored here, so
    // this pin refuses any preset
    // pointer capture the wearer
    // never chose without changing
    // behaviour; the clear
    // disappearing children pin
    // (798) did not cover it.
    // Idempotent.
    private fun lockDownReleasePointerCapture(
        webView: WebView,
    ) {
        webView.releasePointerCapture()
    }

    // M6 step 800: drawing cache
    // destroyed on every media
    // WebView this source creates,
    // before any page loads. A
    // fresh WebView has no drawing
    // cache and no state is ever
    // restored here, so this pin
    // refuses any preset drawing
    // cache the wearer never chose
    // without changing behaviour;
    // drawing-cache-enabled is
    // already pinned off and the
    // release pointer capture pin
    // (799) did not cover it.
    // Idempotent.
    private fun lockDownDestroyDrawingCache(
        webView: WebView,
    ) {
        webView.destroyDrawingCache()
    }

    // M6 step 801: outline invalidated
    // on every media WebView this
    // source creates, before any page
    // loads. A fresh WebView has no
    // built outline and no state is
    // ever restored here, so this pin
    // refuses any preset outline the
    // wearer never chose without
    // changing behaviour; the outline
    // provider is already pinned to
    // the background provider and the
    // destroy drawing cache pin (800)
    // did not cover it. Idempotent.
    private fun lockDownInvalidateOutline(
        webView: WebView,
    ) {
        webView.invalidateOutline()
    }

    // M6 step 802: drawables jumped to
    // current state on every media
    // WebView this source creates,
    // before any page loads. A fresh
    // WebView has no animating
    // drawables and no state is ever
    // restored here, so this pin
    // refuses any preset drawable
    // animation the wearer never
    // chose without changing
    // behaviour; the invalidate
    // outline pin (801) did not cover
    // it. Idempotent.
    private fun lockDownJumpDrawables(
        webView: WebView,
    ) {
        webView.jumpDrawablesToCurrentState()
    }

    // M6 step 803: nested scroll
    // stopped on every media WebView
    // this source creates, before any
    // page loads. A fresh WebView has
    // no nested-scroll parent and no
    // state is ever restored here, so
    // this pin refuses any preset
    // nested-scroll session the wearer
    // never chose without changing
    // behaviour; nested scrolling is
    // already pinned disabled (616)
    // and the jump drawables pin (802)
    // did not cover it. Idempotent.
    private fun lockDownStopNestedScroll(
        webView: WebView,
    ) {
        webView.stopNestedScroll()
    }

    // M6 step 804: child views removed
    // on every media WebView this
    // source creates, before any page
    // loads. A fresh WebView has no
    // child views and no state is ever
    // restored here, so this pin
    // refuses any preset child view
    // the wearer never chose without
    // changing behaviour; the stop
    // nested scroll pin (803) did not
    // cover it. Idempotent.
    private fun lockDownRemoveAllViews(
        webView: WebView,
    ) {
        webView.removeAllViews()
    }

    // M6 step 805: drawable state
    // refreshed on every media WebView
    // this source creates, before any
    // page loads. A fresh WebView has
    // no stale drawable state and no
    // state is ever restored here, so
    // this pin refuses any preset
    // drawable state the wearer never
    // chose without changing
    // behaviour; the remove all views
    // pin (804) did not cover it.
    // Idempotent.
    private fun lockDownRefreshDrawableState(
        webView: WebView,
    ) {
        webView.refreshDrawableState()
    }

    // M6 step 806: layout forced on
    // every media WebView this source
    // creates, before any page loads.
    // A fresh WebView needs no forced
    // layout and no state is ever
    // restored here, so this pin
    // refuses any preset layout state
    // the wearer never chose without
    // changing behaviour; the refresh
    // drawable state pin (805) did not
    // cover it. Idempotent.
    private fun lockDownForceLayout(
        webView: WebView,
    ) {
        webView.forceLayout()
    }

    // M6 step 807: layout requested on
    // every media WebView this source
    // creates, before any page loads.
    // A fresh WebView needs no layout
    // request and no state is ever
    // restored here, so this pin
    // refuses any preset layout state
    // the wearer never chose without
    // changing behaviour; the force
    // layout pin (806) did not cover
    // it. Idempotent.
    private fun lockDownRequestLayout(
        webView: WebView,
    ) {
        webView.requestLayout()
    }

    // M6 step 808: redraw posted on
    // every media WebView this source
    // creates, before any page loads.
    // A fresh WebView needs no posted
    // redraw and no state is ever
    // restored here, so this pin
    // refuses any preset redraw state
    // the wearer never chose without
    // changing behaviour; the request
    // layout pin (807) did not cover
    // it. Idempotent.
    private fun lockDownPostInvalidate(
        webView: WebView,
    ) {
        webView.postInvalidate()
    }

    // M6 step 809: immediate redraw
    // invalidated on every media
    // WebView this source creates,
    // before any page loads. A fresh
    // WebView needs no immediate
    // redraw and no state is ever
    // restored here, so this pin
    // refuses any preset redraw state
    // the wearer never chose without
    // changing behaviour; the post
    // invalidate pin (808) only posts
    // a redraw to the message queue
    // and did not cover the immediate
    // form. Idempotent.
    private fun lockDownInvalidate(
        webView: WebView,
    ) {
        webView.invalidate()
    }

    // M6 step 810: window-insets
    // application requested on every
    // media WebView this source
    // creates, before any page loads.
    // A fresh WebView has no pending
    // insets dispatch and no state is
    // ever restored here, so this pin
    // refuses any preset insets state
    // the wearer never chose without
    // changing behaviour; the
    // invalidate pin (809) only marks
    // the view dirty for redraw and
    // did not cover insets. Idempotent.
    private fun lockDownRequestApplyInsets(
        webView: WebView,
    ) {
        webView.requestApplyInsets()
    }

    // M6 step 811: brought to front on
    // every media WebView this source
    // creates, before any page loads.
    // A fresh WebView has no parent
    // and no sibling order and no
    // state is ever restored here, so
    // this pin refuses any preset
    // z-order state the wearer never
    // chose without changing
    // behaviour; the request apply
    // insets pin (810) only requests
    // insets application and did not
    // cover z-order. Idempotent.
    private fun lockDownBringToFront(
        webView: WebView,
    ) {
        webView.bringToFront()
    }

    // M6 step 812: posted invalidate on
    // animation on every media WebView
    // this source creates, before any
    // page loads. A fresh WebView has
    // drawn nothing and no state is
    // ever restored here, so this pin
    // refuses any preset redraw state
    // the wearer never chose without
    // changing behaviour; the bring to
    // front pin (811) only covers
    // z-order and the post invalidate
    // pin (808) did not cover the
    // animation-frame form. Idempotent.
    private fun lockDownPostInvalidateOnAnimation(
        webView: WebView,
    ) {
        webView.postInvalidateOnAnimation()
    }

    // M6 step 813: empty animation-frame
    // callback posted on every media
    // WebView this source creates,
    // before any page loads. A fresh
    // WebView has no animation-frame
    // callbacks queued and no state is
    // ever restored here, so posting an
    // empty callback refuses any preset
    // callback-queue state the wearer
    // never chose without changing
    // behaviour; the post invalidate on
    // animation pin (812) only covers
    // redraw, not the callback queue.
    // Idempotent.
    private fun lockDownPostOnAnimation(
        webView: WebView,
    ) {
        webView.postOnAnimation { }
    }

    // M6 step 814: delayed redraw posted
    // with zero delay on every media
    // WebView this source creates,
    // before any page loads. A fresh
    // WebView has drawn nothing and no
    // state is ever restored here, so
    // posting it refuses any preset
    // delayed-redraw state the wearer
    // never chose without changing
    // behaviour; the post on animation
    // pin (813) only covers the
    // callback queue, not delayed
    // redraw. Idempotent.
    private fun lockDownPostInvalidateDelayed(
        webView: WebView,
    ) {
        webView.postInvalidateDelayed(0L)
    }

    // M6 step 815: scroll computed on
    // every media WebView this source
    // creates, before any page loads.
    // A fresh WebView has no scroll
    // in flight and no state is ever
    // restored here, so computing it
    // refuses any preset scroll state
    // the wearer never chose without
    // changing behaviour; the post
    // invalidate delayed pin (814)
    // only covers delayed redraw, not
    // scroll computation. Idempotent.
    private fun lockDownComputeScroll(
        webView: WebView,
    ) {
        webView.computeScroll()
    }

    // M6 step 816: display hint
    // dispatched as visible on every
    // media WebView this source
    // creates, before any page loads.
    // A fresh WebView is visible and
    // no state is ever restored here,
    // so dispatching it refuses any
    // preset hidden-hint state the
    // wearer never chose without
    // changing behaviour; the compute
    // scroll pin (815) only covers
    // scroll computation, not the
    // display hint. Idempotent.
    private fun lockDownDispatchDisplayHint(
        webView: WebView,
    ) {
        webView.dispatchDisplayHint(
            View.VISIBLE,
        )
    }

    // M6 step 817: window visibility
    // dispatched as visible on every
    // media WebView this source
    // creates, before any page loads.
    // A fresh WebView's window is
    // visible and no state is ever
    // restored here, so dispatching
    // it refuses any preset hidden
    // window state the wearer never
    // chose without changing
    // behaviour; the dispatch display
    // hint pin (816) only covers the
    // display hint, not window
    // visibility. Idempotent.
    private fun lockDownDispatchWindowVisibility(
        webView: WebView,
    ) {
        webView.dispatchWindowVisibilityChanged(
            View.VISIBLE,
        )
    }

    // M6 step 818: system UI visibility
    // dispatched as zero on every media
    // WebView this source creates,
    // before any page loads. A fresh
    // WebView's system UI visibility
    // is zero and no state is ever
    // restored here, so dispatching
    // it refuses any preset system UI
    // flags the wearer never chose
    // without changing behaviour; the
    // dispatch window visibility pin
    // (817) only covers window
    // visibility, not system UI
    // visibility. Idempotent.
    private fun lockDownDispatchSystemUiVisibility(
        webView: WebView,
    ) {
        webView.dispatchSystemUiVisibilityChanged(
            0,
        )
    }

    // M6 step 819: window system UI
    // visibility dispatched as zero
    // on every media WebView this
    // source creates, before any page
    // loads. A fresh WebView's window
    // system UI visibility is zero
    // and no state is ever restored
    // here, so dispatching it refuses
    // any preset window system UI
    // flags the wearer never chose
    // without changing behaviour; the
    // dispatch system UI visibility
    // pin (818) only covers the
    // view's own flags, not the
    // window's. Idempotent. (The
    // platform method name really is
    // spelled Visiblity.)
    private fun lockDownDispatchWindowSystemUiVisibility(
        webView: WebView,
    ) {
        webView.dispatchWindowSystemUiVisiblityChanged(
            0,
        )
    }

    // M6 step 820: fit system windows
    // requested on every media WebView
    // this source creates, before any
    // page loads. A fresh WebView has
    // no parent window to fit and
    // system-window fitting is already
    // pinned false, and no state is
    // ever restored here, so requesting
    // it refuses any preset pending
    // system-window fit the wearer
    // never chose without changing
    // behaviour; the dispatch window
    // system UI visibility pin (819)
    // only covers window flags, not a
    // pending fit. Idempotent.
    private fun lockDownRequestFitSystemWindows(
        webView: WebView,
    ) {
        webView.requestFitSystemWindows()
    }

    // M6 step 821: pointer capture
    // changed dispatched false on every
    // media WebView this source creates,
    // before any page loads. A fresh
    // WebView holds no pointer capture
    // and no state is ever restored
    // here, so dispatching false refuses
    // any preset captured-pointer state
    // the wearer never chose without
    // changing behaviour; the request
    // fit system windows pin (820) only
    // covers a pending fit, not pointer
    // capture. Idempotent.
    private fun lockDownDispatchPointerCaptureChanged(
        webView: WebView,
    ) {
        webView.dispatchPointerCaptureChanged(false)
    }

    // M6 step 822: drawable hotspot
    // dispatched at the origin on every
    // media WebView this source creates,
    // before any page loads. A fresh
    // WebView has no drawable hotspot
    // and no state is ever restored
    // here, so dispatching the origin
    // refuses any preset hotspot the
    // wearer never chose without
    // changing behaviour; the pointer
    // capture pin (821) only covers
    // captured-pointer state, not the
    // drawable hotspot. Idempotent.
    private fun lockDownDispatchDrawableHotspotChanged(
        webView: WebView,
    ) {
        webView.dispatchDrawableHotspotChanged(0f, 0f)
    }

    // M6 step 823: hover change
    // reported as not hovered on every
    // media WebView this source creates,
    // before any page loads. A fresh
    // WebView is not hovered and no
    // state is ever restored here, so
    // reporting false refuses any preset
    // hover state the wearer never chose
    // without changing behaviour; the
    // drawable hotspot pin (822) only
    // covers the drawable hotspot, not
    // hover. Idempotent.
    private fun lockDownOnHoverChanged(
        webView: WebView,
    ) {
        webView.onHoverChanged(false)
    }

    // M6 step 824: parent touch
    // interception allowed on every
    // media WebView this source creates,
    // before any page loads. A fresh
    // WebView has no parent and no
    // state is ever restored here, so
    // requesting false refuses any preset
    // disallow-intercept flag the wearer
    // never chose without changing
    // behaviour; the hover pin (823)
    // only covers hover, not touch
    // interception. Idempotent.
    private fun lockDownRequestDisallowInterceptTouchEvent(
        webView: WebView,
    ) {
        webView.requestDisallowInterceptTouchEvent(false)
    }

    // M6 step 825: aggregated
    // visibility reported as visible on
    // every media WebView this source
    // creates, before any page loads. A
    // fresh WebView is visible and no
    // state is ever restored here, so
    // reporting true refuses any preset
    // aggregated-invisible state the
    // wearer never chose without
    // changing behaviour; the
    // disallow-intercept pin (824) only
    // covers touch interception, not
    // aggregated visibility. Idempotent.
    private fun lockDownOnVisibilityAggregated(
        webView: WebView,
    ) {
        webView.onVisibilityAggregated(true)
    }

    // M6 step 826: window focus
    // reported as unfocused on every
    // media WebView this source creates,
    // before any page loads. A fresh
    // WebView is not attached to a
    // window and no state is ever
    // restored here, so reporting false
    // refuses any preset window-focused
    // state the wearer never chose
    // without changing behaviour; the
    // aggregated-visibility pin (825)
    // only covers aggregated visibility,
    // not window focus. Idempotent.
    private fun lockDownOnWindowFocusChanged(
        webView: WebView,
    ) {
        webView.onWindowFocusChanged(false)
    }

    // M6 step 827: window focus
    // dispatched as unfocused on every
    // media WebView this source creates,
    // before any page loads. A fresh
    // WebView is not attached to a
    // window and no state is ever
    // restored here, so dispatching
    // false refuses any preset
    // window-focused dispatch the wearer
    // never chose without changing
    // behaviour; the window-focus pin
    // (826) only covers the direct
    // report, not the dispatch path.
    // Idempotent.
    private fun lockDownDispatchWindowFocusChanged(
        webView: WebView,
    ) {
        webView.dispatchWindowFocusChanged(false)
    }

    // M6 step 828: pending input events
    // reported cancelled on every media
    // WebView this source creates, before
    // any page loads. A fresh WebView has
    // no input pending and no state is
    // ever restored here, so reporting
    // the cancellation refuses any preset
    // pending-input state the wearer
    // never chose without changing
    // behaviour; the earlier cancel pin
    // only covers the direct cancel, not
    // this report. Idempotent.
    private fun lockDownOnCancelPendingInputEvents(
        webView: WebView,
    ) {
        webView.onCancelPendingInputEvents()
    }

    // M6 step 829: screen state reported
    // on on every media WebView this
    // source creates, before any page
    // loads. The wearer is looking at
    // the panel, so the screen is on; a
    // fresh WebView has no state ever
    // restored here, so reporting
    // SCREEN_STATE_ON refuses any preset
    // screen-off state the wearer never
    // chose without changing behaviour;
    // the pending-input pin (828) did
    // not cover it. Idempotent.
    private fun lockDownOnScreenStateChanged(
        webView: WebView,
    ) {
        webView.onScreenStateChanged(
            View.SCREEN_STATE_ON,
        )
    }

    // M6 step 830: text-editor check run
    // on every media WebView this source
    // creates, before any page loads. A
    // fresh WebView holds no focus and
    // no page is loaded yet, so asking
    // whether it is a text editor claims
    // no input connection and changes
    // nothing; the result is discarded
    // and no editing state is enabled
    // from it. The screen-state pin
    // (829) did not cover it.
    // Idempotent.
    private fun lockDownOnCheckIsTextEditor(
        webView: WebView,
    ) {
        webView.onCheckIsTextEditor()
    }

    // M6 step 831: attachment-state check
    // run on every media WebView this
    // source creates, before any page
    // loads. A fresh offscreen WebView
    // is not attached to any window and
    // no state is ever restored here,
    // so asking whether it is attached
    // attaches nothing and changes
    // nothing; the result is discarded
    // and no attachment state is
    // claimed from it. The text-editor
    // pin (830) did not cover it.
    // Idempotent.
    private fun lockDownIsAttachedToWindow(
        webView: WebView,
    ) {
        webView.isAttachedToWindow()
    }

    // M6 step 832: laid-out-state check
    // run on every media WebView this
    // source creates, before any page
    // loads. A fresh offscreen WebView
    // has never been laid out and no
    // state is ever restored here, so
    // asking whether it is laid out
    // lays out nothing and changes
    // nothing; the result is discarded
    // and no laid-out state is claimed
    // from it. The attachment pin (831)
    // did not cover it. Idempotent.
    private fun lockDownIsLaidOut(
        webView: WebView,
    ) {
        webView.isLaidOut()
    }

    // M6 step 833: dirty-state check
    // run on every media WebView this
    // source creates, before any page
    // loads. A fresh offscreen WebView
    // has drawn nothing and no state
    // is ever restored here, so asking
    // whether it is dirty invalidates
    // nothing and changes nothing; the
    // result is discarded and no dirty
    // state is claimed from it. The
    // laid-out pin (832) did not cover
    // it. Idempotent.
    private fun lockDownIsDirty(
        webView: WebView,
    ) {
        webView.isDirty()
    }

    // M6 step 834: opaque-state check
    // run on every media WebView this
    // source creates, before any page
    // loads. A fresh offscreen WebView
    // has drawn nothing and no state
    // is ever restored here, so asking
    // whether it is opaque changes
    // nothing; the result is discarded
    // and no opaque state is claimed
    // from it. The dirty pin (833) did
    // not cover it. Idempotent.
    private fun lockDownIsOpaque(
        webView: WebView,
    ) {
        webView.isOpaque()
    }


    // M6 step 835: focus-state check
    // run on every media WebView this
    // source creates, before any page
    // loads. A fresh offscreen WebView
    // holds no focus and no state is
    // ever restored here, so asking
    // whether it or a descendant has
    // focus changes nothing; the
    // result is discarded and no focus
    // state is claimed from it. The
    // opaque pin (834) did not cover
    // it. Idempotent.
    private fun lockDownHasFocus(
        webView: WebView,
    ) {
        webView.hasFocus()
    }

    // M6 step 836: focused-state
    // check run on every media WebView
    // this source creates, before any
    // page loads. A fresh offscreen
    // WebView holds no focus and no
    // state is ever restored here, so
    // asking whether it itself is
    // focused changes nothing; the
    // result is discarded and no
    // focused state is claimed from
    // it. The focus pin (835) asked
    // about the view or a descendant
    // and did not cover the view
    // itself. Idempotent.
    private fun lockDownIsFocused(
        webView: WebView,
    ) {
        webView.isFocused()
    }

    // M6 step 837: shown-state
    // check run on every media WebView
    // this source creates, before any
    // page loads. A fresh offscreen
    // WebView is attached to no
    // ancestor chain and no state is
    // ever restored here, so asking
    // whether it is shown changes
    // nothing; the result is
    // discarded and no shown state
    // is claimed from it. The
    // focused pin (836) asked about
    // focus only and did not cover
    // shown state. Idempotent.
    private fun lockDownIsShown(
        webView: WebView,
    ) {
        webView.isShown()
    }

    private fun startWeb(
        command: MediaDecoderCommand.Start,
        generation: Int,
    ) {
        val webView = WebView(context)
        val bitmap = Bitmap.createBitmap(
            command.textureWidth,
            command.textureHeight,
            Bitmap.Config.ARGB_8888,
        )
        val decoder = WebStanding(
            key = command.key,
            url = command.url,
            generation = generation,
            textureWidth = command.textureWidth,
            textureHeight = command.textureHeight,
            paused = command.startPaused,
            webView = webView,
            bitmap = bitmap,
            pixels = IntArray(
                command.textureWidth * command.textureHeight,
            ),
        )
        // M6 step 916: ordered while the
        // activity stands backgrounded, the
        // gate claims the decoder whole —
        // it loads paused and the
        // foreground return (or a commanded
        // Resume there) is what starts it.
        decoder.gatePaused = !gateOpen()
        standing[command.key] = decoder
        // M6 step 591: no legitimate media
        // page is a local file or content
        // provider — entry URLs refuse
        // file:/content: (step 590) and
        // navigation refuses non-http(s)
        // (step 418) — so the platform's
        // file/content access defaults are
        // turned off whole. A standing
        // http(s)/data: page's subresources
        // cannot reach local files or
        // providers through this WebView;
        // http(s)/data:/blob: subresources
        // load as before.
        lockDownLocalAccess(webView)
        // M6 step 592: an https media page
        // must not pull cleartext
        // subresources (mixed content), and
        // embedded third parties must not
        // set or read cookies through the
        // wearer's viewer; first-party
        // cookies and http pages load as
        // before.
        lockDownNetworkPrivacy(webView)
        // M6 step 593: what the wearer
        // types into an object-owner
        // page's form (the VR keyboard
        // dispatches real key events
        // here) must not be saved by the
        // WebView and suggested back on a
        // later face or page; passwords
        // likewise. Typing and submitting
        // work as before — only the
        // platform's saving is off.
        lockDownFormSaving(webView)
        // M6 step 594: an object-owner
        // page must not ask for the
        // wearer's location at all (the
        // prompt callback already refuses,
        // step 427-era; this pins the
        // platform switch so no prompt
        // fires and no origin is stored),
        // and must not open a Web SQL
        // database that persists on the
        // headset across faces. DOM
        // storage and first-party cookies
        // unchanged.
        lockDownLocationDatabase(webView)
        // M6 step 595: an object-owner
        // page's resources must not
        // persist in the WebView HTTP
        // cache on the headset, where a
        // later face or page could probe
        // what was loaded before (cache
        // timing / stored responses).
        // Pages load from the network as
        // before; only reuse of stored
        // responses is off. (The old
        // app-cache switch is gone from
        // the platform stub, so cacheMode
        // is the switch that governs
        // this.)
        lockDownCache(webView)
        // M6 step 596: the Safe Browsing
        // hit handler (step 432) only
        // fires while the platform switch
        // is on, and that switch rode its
        // default — which an app-wide
        // manifest meta-data entry can
        // turn off. Pin it on here so a
        // known malware / phishing page
        // an object owner points a face
        // at is refused by the handler,
        // not loaded. Pages the platform
        // does not flag load as before.
        lockDownSafeBrowsing(webView)
        // M6 step 597: the face texture
        // is the page at 1:1 and laser
        // clicks map straight onto it;
        // supportZoom rode its default
        // (on), so a double-tap the
        // platform synthesises from
        // rapid clicks could zoom the
        // page under the wearer and
        // shift every later click off
        // its target. Pin zoom and its
        // controls off; the page lays
        // out as before at 1:1.
        lockDownZoom(webView)
        // M6 step 598: a held trigger is
        // a held touch here (drag-scroll,
        // step 414), and a held touch
        // past the platform timeout is a
        // long-press: text selection and
        // its action mode (copy / share)
        // in a flat window the wearer in
        // VR cannot see or dismiss, over
        // a face texture that keeps the
        // selection handles. Pin
        // long-click off and consume any
        // long-click the platform still
        // routes; taps, drag-scroll and
        // typing work as before.
        lockDownLongPress(webView)
        // M6 step 599: the face texture
        // is the page itself, drawn to a
        // bitmap; the platform scrollbars
        // and overscroll edge glow rode
        // their defaults (on), so a
        // drag-scroll painted a flat
        // scrollbar thumb over the page
        // edge and a scroll past the end
        // painted the edge glow into the
        // face — flat chrome with no VR
        // meaning, obscuring the page the
        // wearer (and everyone looking at
        // the face) sees. Pin both off;
        // scrolling itself is unchanged.
        lockDownScrollChrome(webView)
        // M6 step 600: step 593 turned
        // off the WebView's own form /
        // password saving, but the
        // platform Autofill framework is
        // a separate path: it can offer
        // to fill, and ask to save, what
        // the wearer types into an
        // object-owner page's fields via
        // the VR keyboard — a flat
        // prompt the wearer in VR cannot
        // see or answer, over credentials
        // meant for that page alone. Pin
        // the whole view subtree out of
        // Autofill; typing and
        // submitting work as before.
        lockDownAutofill(webView)
        // M6 step 601: step 600 kept the
        // Autofill framework out, but the
        // platform content-capture service
        // is another reader: it can receive
        // the text and structure of what
        // the wearer sees and types into
        // an object-owner page, outside
        // the page and outside VR. Pin
        // the whole view subtree out of
        // content capture (API 30+; older
        // runtimes have no such service);
        // typing, submitting and script
        // work as before.
        lockDownContentCapture(webView)
        // M6 step 602: step 598 refused
        // long-press, but text selection
        // can still be reached — a
        // double-tap word select, or
        // keyboard selection in a field
        // the wearer is typing into — and
        // its flat action mode offers
        // Share, Web Search and Process
        // Text: flat chrome the wearer in
        // VR cannot dismiss, and a path
        // for page or typed text to leave
        // to other apps. Pin every
        // action-mode menu item off;
        // selection itself, taps, drag and
        // typing work as before.
        lockDownActionModeMenu(webView)
        // M6 step 603: step 602 removed
        // the action-mode menu items, but
        // the platform text classifier is
        // a separate reader: on selection
        // it receives the selected page or
        // typed text (and surrounding
        // context) to classify entities
        // and suggest actions, outside the
        // page and outside VR. Pin the
        // NO_OP classifier; selection,
        // taps, drag and typing work as
        // before, with no smart-selection
        // suggestions.
        lockDownTextClassifier(webView)
        // M6 step 604: a laser tap is a
        // synthesised touch here, and
        // the platform view defaults
        // answer touches with a click
        // sound and haptic feedback —
        // flat-device feedback for an
        // interaction the wearer made
        // with a controller ray, on a
        // face everyone nearby sees.
        // Pin both off; taps, drag,
        // typing and the page's own
        // audio work as before.
        lockDownFeedback(webView)
        // M6 step 605: step 598 refused
        // long-press, but a context click
        // is a separate platform path —
        // a secondary-button or stylus
        // press can raise the flat
        // context menu (open link, save
        // image, copy) over the face
        // texture, chrome the wearer in
        // VR cannot dismiss and a path
        // for page content to leave to
        // other apps. Pin context
        // clicking off and consume any
        // context click that still
        // arrives; taps, drag, typing
        // and selection work as before.
        lockDownContextClick(webView)
        // M6 step 606: steps 598-605 refused
        // the flat menus and readers around
        // media-page interaction, but platform
        // drag-and-drop is a separate path: a
        // drag started in the page (selected
        // text, a link, an image) can carry
        // page content out to other apps, and
        // a drop from outside can inject
        // content into the page — neither has
        // a VR surface here. Refuse every drag
        // event (returning false on
        // ACTION_DRAG_STARTED ends the drag
        // for this view); taps, drag-scroll,
        // typing and selection work as before.
        lockDownDragDrop(webView)
        // M6 step 607: the face texture is
        // the page as its owner authored it,
        // but algorithmic darkening /
        // force-dark rode its default: on a
        // headset in dark mode the platform
        // can recolor a light page the owner
        // never asked to darken, and every
        // resident looking at the face sees
        // colors nobody chose. Pin darkening
        // off (the API 33 switch, force-dark
        // off below it); a page that themes
        // itself dark still does.
        lockDownDarkening(webView)
        // M6 step 609: steps 591-608 closed
        // the page's and the worker's
        // platform defaults, but the
        // app-global web-contents debugging
        // switch rode its default — one
        // static flip anywhere in the app
        // would expose every media page,
        // and what the wearer types into
        // it, to DevTools inspection. Pin
        // it off before script is enabled;
        // the page, its script and its
        // network loads work as before.
        lockDownWebContentsDebugging()
        // M6 step 610: step 599 pinned the
        // scrollbars and overscroll glow
        // off, but the fading edges rode
        // their defaults: a drag-scroll
        // can paint the platform's faded
        // edge (and fade the scrollbar
        // thumb) into the face texture —
        // flat chrome over the page the
        // wearer and everyone looking at
        // the face sees. Pin fading off;
        // scrolling itself is unchanged.
        lockDownFadingEdges(webView)
        // M6 step 611: the VR keyboard
        // requestFocus()s the standing
        // WebView so typed keys land in
        // the page field; the platform's
        // default focus highlight rode
        // its default, so focus can paint
        // a flat highlight rectangle over
        // the whole face texture. Pin it
        // off; focus, taps and typing are
        // unchanged, and the page's own
        // :focus styling still draws.
        lockDownFocusHighlight(webView)
        // M6 step 612: view instance-state
        // saving rode its default, so a
        // hierarchy state freeze could
        // parcel the media page's saved
        // state (its history) into the
        // activity bundle — a copy of
        // where the wearer has been on an
        // object owner's page, kept by a
        // path nothing here ever restores
        // (no saveState/restoreState call
        // exists). Pin saving off, from
        // the view and from any parent;
        // the page, its history buttons
        // and typing are unchanged.
        lockDownStateSaving(webView)
        // M6 step 613: touch filtering
        // when obscured rode its default
        // (off), so a touch the platform
        // flagged as arriving while the
        // window was obscured by another
        // window — the tapjacking shape —
        // would still reach the object
        // owner's page. The wearer's own
        // taps arrive as synthetic events
        // this source dispatches, carrying
        // no obscured flag, so filtering
        // refuses only the obscured kind;
        // taps, drag-scroll and typing are
        // unchanged.
        lockDownObscuredTouches(webView)
        // M6 step 614: step 607 pinned the
        // WebSettings darkening switches
        // (algorithmic darkening / force
        // dark) off, but the View-level
        // force-dark allowance rode its
        // default (allowed) — a separate
        // platform switch that can let the
        // system darken this view's
        // rendering on a headset in dark
        // mode, recoloring a light page
        // its owner never asked to darken
        // on a face everyone nearby sees.
        // Pin it off; a page that themes
        // itself dark still does.
        lockDownForceDark(webView)
        // M6 step 615: steps 600/603 kept
        // Autofill and the text classifier
        // out of what the wearer types,
        // but automatic stylus handwriting
        // rode its default: on API 34+ a
        // WebView text field supports
        // stylus handwriting by default,
        // so stylus motion in a field can
        // start the platform IME's
        // handwriting mode — strokes read
        // by a recogniser outside the page
        // and outside VR, in a flat mode
        // the wearer cannot see or dismiss.
        // The VR keyboard is the typing
        // path here. Pin auto handwriting
        // off (API 33+); taps, drag-scroll
        // and typing work as before.
        lockDownHandwriting(webView)
        // M6 step 616: step 599 pinned the
        // scrollbars and overscroll glow
        // off, but nested scrolling rode
        // its default: a drag-scroll that
        // reaches the page's edge can hand
        // its remaining motion to a flat
        // parent view through the nested
        // scrolling protocol — motion the
        // wearer aimed at the page moving
        // chrome outside VR instead. There
        // is no scrolling parent here; the
        // page is the whole surface. Pin
        // nested scrolling off; drag-scroll
        // inside the page works as before.
        lockDownNestedScrolling(webView)
        // M6 step 617: nested scrolling is
        // off (step 616), but the view can
        // still be marked a scroll
        // container, which lets the flat
        // window manager pan/resize the
        // window around it (the IME-pan
        // shape) — flat chrome moving a
        // page that lives on a prim face,
        // with no flat keyboard here; the
        // VR keyboard types synthetically.
        // Pin scroll-container off;
        // drag-scroll inside the page and
        // typing work as before.
        lockDownScrollContainer(webView)
        // M6 step 618: steps 598/605 refused
        // long-press and context click, but
        // hover is a separate platform path:
        // a flat mouse or stylus hovering the
        // view raises the page's :hover state
        // and its title tooltip — flat chrome
        // over a prim face, and a hover the
        // wearer never made, since the laser
        // arrives as synthetic touch, never
        // hover. Consume every hover event;
        // taps, drag-scroll and typing work
        // as before.
        lockDownHover(webView)
        // M6 step 619: step 618 refused
        // hover, but generic motion is a
        // separate platform path: a flat
        // mouse wheel or stylus motion over
        // the view scrolls the page and
        // raises wheel events — motion the
        // wearer never made, since the laser
        // arrives as synthetic touch and
        // drag-scroll is touch. Consume
        // every generic motion event; taps,
        // drag-scroll and typing work as
        // before.
        lockDownGenericMotion(webView)
        // M6 step 620: steps 618/619 refused
        // hover and generic motion, but
        // captured pointer is a separate
        // platform path: a flat mouse whose
        // pointer the window captured feeds
        // raw motion to the view — motion
        // the wearer never made, since the
        // laser arrives as synthetic touch.
        // Consume every captured-pointer
        // event; taps, drag-scroll and
        // typing work as before.
        lockDownCapturedPointer(webView)
        // M6 step 621: steps 617-620 refused
        // flat scroll-container panning and
        // flat pointer motion, but window
        // insets are a separate platform
        // path: a flat window's status-bar
        // or IME insets could pad the page
        // inside its prim face — chrome
        // geometry the wearer never asked
        // for, since no flat window frames
        // this view. Refuse system-window
        // fitting and pass insets through
        // unapplied; taps, drag-scroll and
        // typing work as before.
        lockDownWindowInsets(webView)
        // M6 step 622: step 621 refused
        // window insets, but view padding
        // is a separate geometry path: any
        // padding the theme or platform
        // style carries would inset the
        // page inside its prim face and
        // shift laser clicks off the
        // pixels they aim at, since the
        // face texture is the page at 1:1
        // (step 597). Pin padding to zero
        // on every side; the page fills
        // the face exactly, and taps,
        // drag-scroll and typing work as
        // before.
        lockDownPadding(webView)
        // M6 step 623: step 622 pinned
        // padding to zero, but a foreground
        // drawable is a separate paint path:
        // any foreground the theme or
        // platform style carries (a tint, a
        // border, a ripple) draws OVER the
        // page inside its prim face — flat
        // chrome obscuring the pixels the
        // wearer aims at, since the face
        // texture is the page at 1:1
        // (step 597). Clear the foreground;
        // the page paints the face alone,
        // and taps, drag-scroll and typing
        // work as before.
        lockDownForeground(webView)
        // M6 step 624: step 623 cleared the
        // foreground, but view alpha is a
        // separate compositing path: any
        // alpha below 1 the theme or
        // platform style carries would fade
        // the whole page inside its prim
        // face, washing out the pixels the
        // wearer aims at, since the face
        // texture is the page at 1:1
        // (step 597). Pin alpha to fully
        // opaque; the page paints the face
        // at full strength, and taps,
        // drag-scroll and typing work as
        // before.
        lockDownAlpha(webView)
        // M6 step 625: step 624 pinned alpha
        // opaque, but elevation is a separate
        // compositing path: any elevation or
        // translationZ the theme or platform
        // style carries would raise the view
        // in Z and cast a platform drop
        // shadow around the page inside its
        // prim face, flat chrome over the
        // pixels the wearer aims at, since
        // the face texture is the page at
        // 1:1 (step 597). Pin both to zero;
        // the page paints the face flat, and
        // taps, drag-scroll and typing work
        // as before.
        lockDownElevation(webView)
        // M6 step 626: step 625 pinned
        // elevation flat, but the view
        // transform is a separate geometry
        // path: any rotation, scale or
        // translation the theme or platform
        // style carries would tilt, resize
        // or offset the page inside its prim
        // face, shifting every pixel away
        // from where the laser aims, since
        // the face texture is the page at
        // 1:1 (step 597). Pin the identity
        // transform; taps, drag-scroll and
        // typing work as before.
        lockDownTransform(webView)
        // M6 step 627: step 623 cleared the
        // foreground, but the background is a
        // separate paint path: any background
        // drawable the theme or platform style
        // carries would paint behind the page
        // inside its prim face, showing through
        // wherever the page is transparent and
        // tinting the pixels the wearer aims
        // at, since the face texture is the
        // page at 1:1 (step 597). Clear it;
        // taps, drag-scroll and typing work as
        // before.
        lockDownBackground(webView)
        // M6 step 628: steps 623/627 cleared
        // the foreground and background
        // drawables, but outline clipping is
        // a separate geometry path: a theme
        // or platform style that enables it
        // would clip the page to the view
        // outline (rounded corners and all)
        // inside its prim face, cutting page
        // pixels the wearer can still aim
        // at, since the face texture is the
        // page at 1:1 (step 597). Refuse it;
        // taps, drag-scroll and typing work
        // as before.
        lockDownOutlineClip(webView)
        // M6 step 629: step 628 refused
        // outline clipping, but keep-screen-on
        // is a separate power path: a theme
        // or platform style that enables it
        // would hold the headset display
        // awake for as long as a media face
        // exists, even with the wearer idle
        // or looking away — a prim face's
        // page has no claim on the display's
        // power state; the viewer and the
        // headset own that. Refuse it; taps,
        // drag-scroll and typing work as
        // before.
        lockDownKeepScreenOn(webView)
        // M6 step 630: step 629 refused
        // keep-screen-on, but duplicate
        // parent state is a separate state
        // path: a theme or platform style
        // that enables it would let a
        // parent view's pressed, focused or
        // selected state bleed into the
        // page's own drawable state inside
        // its prim face, so the page could
        // paint as interacted-with when
        // the wearer never touched it.
        // Refuse it; taps, drag-scroll and
        // typing work as before.
        lockDownDuplicateParentState(webView)
        // M6 step 631: step 628 refused
        // outline clipping, but child
        // clipping is a separate geometry
        // path: WebView is a ViewGroup, and
        // a theme or platform style that
        // disables clipChildren would let
        // its child views paint outside
        // the WebView's own bounds, escaping
        // the prim face the page is pinned
        // to at 1:1. Pin clipping on; taps,
        // drag-scroll and typing work as
        // before.
        lockDownClipChildren(webView)
        // M6 step 632: step 630 refused the
        // parent view's state bleeding into
        // the page, but the inverse path is
        // separate: a theme or platform
        // style enabling addStatesFromChildren
        // would fold the WebView's child
        // views' pressed, focused or selected
        // state into the WebView's own
        // drawable state, so the page could
        // paint as interacted-with from a
        // child the wearer never touched.
        // Refuse it; taps, drag-scroll and
        // typing work as before.
        lockDownAddStatesFromChildren(webView)
        // M6 step 633: step 631 pinned
        // clipChildren, but clipToPadding is
        // a separate geometry path: a theme
        // or platform style that disables it
        // would let the WebView's child views
        // paint into its padding area,
        // escaping the padded bounds of the
        // prim face the page is pinned to at
        // 1:1. Pin clipping on; taps,
        // drag-scroll and typing work as
        // before.
        lockDownClipToPadding(webView)
        // M6 step 634: a theme or platform
        // style enabling animateLayoutChanges
        // would install a LayoutTransition
        // animating the WebView's child views
        // as they are added or removed,
        // moving or fading page children
        // inside the prim face away from the
        // 1:1 laser aim. Refuse it; taps,
        // drag-scroll and typing work as
        // before.
        lockDownLayoutTransition(webView)
        // M6 step 635: motion-event splitting
        // is on by default, so a second
        // pointer could be dispatched to a
        // different child view than the one
        // the laser press landed on, splitting
        // one gesture across page children
        // instead of the single-pointer drag
        // the face models. Refuse it; taps,
        // drag-scroll and typing work as
        // before.
        lockDownMotionEventSplitting(webView)
        // M6 step 636: a theme or platform
        // style setting touchscreenBlocksFocus
        // would block focus for the WebView
        // and its descendants in touchscreen
        // mode, so a laser tap on a page field
        // could never land focus there and the
        // VR keyboard would type nowhere.
        // Refuse it; taps, drag-scroll and
        // typing work as before.
        lockDownTouchscreenBlocksFocus(webView)
        // M6 step 637: a theme or platform
        // style setting descendantFocusability
        // to blocksDescendants would keep the
        // WebView's descendants from ever
        // taking focus, so a laser tap on a
        // page field could never land focus
        // there and the VR keyboard would
        // type nowhere. Pin the platform
        // default; taps, drag-scroll and
        // typing work as before.
        lockDownDescendantFocusability(webView)
        // M6 step 638: a theme or platform
        // style setting enabled=false would
        // leave the WebView ignoring every
        // laser tap, drag-scroll and key
        // event, so media would render but
        // never answer. Nothing later
        // re-enables it. Pin it enabled;
        // taps, drag-scroll and typing work
        // as before.
        lockDownEnabled(webView)
        // M6 step 639: a theme or platform
        // style setting visibility=gone or
        // invisible would leave the prim
        // face blank — the page loads and
        // answers but never paints, and
        // nothing later makes it visible.
        // Pin it visible; taps, drag-scroll
        // and typing work as before.
        lockDownVisibility(webView)
        // M6 step 640: a theme or platform
        // style setting a state-list
        // animator would animate the view
        // on pressed/focused state — the
        // usual animator raises elevation
        // and translation, so a laser tap
        // would shift and shadow the prim
        // face in its captured texture.
        // Pin it null; taps, drag-scroll
        // and typing work as before.
        lockDownStateListAnimator(webView)
        // M6 step 641: clickable was unset
        // anywhere in this source, so a
        // theme or platform style turning
        // it off would leave the view not
        // consuming the laser tap's touch
        // sequence as a click — the page
        // would see the press but the
        // click handling the tap relies on
        // could be swallowed. Pin it on;
        // taps, drag-scroll and typing work
        // as before.
        lockDownClickable(webView)
        // M6 step 642: focusable was only
        // set lazily in deliverKey, so a
        // theme or platform style turning
        // it off would leave a laser tap
        // on a page field unable to take
        // focus until the first key
        // arrived. Pin both focusable
        // flags on at creation; taps,
        // drag-scroll and typing work as
        // before.
        lockDownFocusable(webView)
        // M6 step 643: tooltip text was
        // unset anywhere in this source,
        // so a theme or platform style
        // setting android:tooltipText
        // could paint a flat tooltip
        // popup over the prim face on a
        // long laser hover or press —
        // chrome that is no part of the
        // page. Pin it off; taps,
        // drag-scroll and typing work as
        // before.
        lockDownTooltipText(webView)
        // M6 step 644: content description
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:contentDescription could
        // make an accessibility service
        // announce a stock label for the
        // prim face itself, ahead of the
        // page's own content. Pin it off;
        // the page's descendants stay
        // readable as before.
        lockDownContentDescription(webView)
        // M6 step 645: accessibility
        // importance was unset anywhere
        // in this source, so a theme or
        // platform style setting
        // android:importantForAccessibility
        // to noHideDescendants could hide
        // the whole page from accessibility
        // services, or yes could force the
        // container itself into the tree.
        // Pin the platform auto default;
        // the page's descendants stay
        // readable as before.
        lockDownImportantForAccessibility(webView)
        // M6 step 646: screen-reader
        // focusability was unset anywhere
        // in this source, so a theme or
        // platform style setting
        // android:screenReaderFocusable
        // could make the container itself
        // a screen-reader focus stop ahead
        // of the page's own content. Pin
        // the platform default off; the
        // page's descendants stay readable
        // and focusable as before.
        lockDownScreenReaderFocusable(webView)
        // M6 step 647: accessibility
        // heading was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:accessibilityHeading
        // could make the container itself
        // a heading in accessibility
        // navigation ahead of the page's
        // own headings. Pin the platform
        // default off; the page's own
        // headings stay navigable as
        // before.
        lockDownAccessibilityHeading(webView)
        // M6 step 648: accessibility pane
        // title was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:accessibilityPaneTitle
        // could make an accessibility
        // service announce a stock pane
        // title for the container itself
        // ahead of the page's own title.
        // Pin the platform default off;
        // the page's own title stays
        // readable as before.
        lockDownAccessibilityPaneTitle(webView)
        // M6 step 649: accessibility live
        // region was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:accessibilityLiveRegion
        // to polite or assertive could make
        // an accessibility service announce
        // container changes over the page's
        // own live regions. Pin the
        // platform default off; the page's
        // own live regions stay announced
        // as before.
        lockDownAccessibilityLiveRegion(webView)
        // M6 step 650: accessibility
        // traversal before was unset
        // anywhere in this source, so a
        // theme or platform style setting
        // android:accessibilityTraversalBefore
        // could reorder accessibility
        // traversal around the media
        // container ahead of the page's
        // own order. Pin the platform
        // default; the page's own
        // traversal order stays as
        // authored.
        lockDownAccessibilityTraversalBefore(webView)
        // M6 step 651: accessibility
        // traversal after was unset
        // anywhere in this source, so a
        // theme or platform style setting
        // android:accessibilityTraversalAfter
        // could reorder accessibility
        // traversal around the media
        // container behind the page's
        // own order. Pin the platform
        // default; the page's own
        // traversal order stays as
        // authored.
        lockDownAccessibilityTraversalAfter(webView)
        // M6 step 652: label-for was unset
        // anywhere in this source, so a
        // theme or platform style setting
        // android:labelFor could make the
        // media container the accessibility
        // label of another view, lending
        // the object-owner page's presence
        // to a control it does not name.
        // Pin the platform default; the
        // page labels only itself, as
        // authored.
        lockDownLabelFor(webView)
        // M6 step 653: next-focus-forward
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:nextFocusForward could
        // send keyboard/D-pad focus leaving
        // the media container to an
        // arbitrary view instead of the
        // platform's own traversal. Pin
        // the platform default; focus
        // order stays as authored.
        lockDownNextFocusForward(webView)
        // M6 step 654: next-focus-left
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:nextFocusLeft could
        // send D-pad-left focus leaving
        // the media container to an
        // arbitrary view instead of the
        // platform's own traversal. Pin
        // the platform default; focus
        // order stays as authored.
        lockDownNextFocusLeft(webView)
        // M6 step 655: next-focus-right
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:nextFocusRight could
        // send D-pad-right focus leaving
        // the media container to an
        // arbitrary view instead of the
        // platform's own traversal. Pin
        // the platform default; focus
        // order stays as authored.
        lockDownNextFocusRight(webView)
        // M6 step 656: next-focus-up
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:nextFocusUp could
        // send D-pad-up focus leaving
        // the media container to an
        // arbitrary view instead of the
        // platform's own traversal. Pin
        // the platform default; focus
        // order stays as authored.
        lockDownNextFocusUp(webView)
        // M6 step 657: next-focus-down
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:nextFocusDown could
        // send D-pad-down focus leaving
        // the media container to an
        // arbitrary view instead of the
        // platform's own traversal. Pin
        // the platform default; focus
        // order stays as authored.
        lockDownNextFocusDown(webView)
        // M6 step 658: keyboard-navigation
        // cluster was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:keyboardNavigationCluster
        // could make the media container a
        // keyboard navigation cluster and
        // change cluster traversal around
        // the page. Pin the platform
        // default; focus order stays as
        // authored.
        lockDownKeyboardNavigationCluster(webView)
        // M6 step 659: focused-by-default
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:focusedByDefault could
        // make the media container the
        // default focus target and steal
        // initial focus from the page /
        // viewer. Pin the platform
        // default; focus stays as
        // authored / requested.
        lockDownFocusedByDefault(webView)
        // M6 step 660: next-cluster-forward
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:nextClusterForward could
        // send cluster-forward traversal
        // leaving the media container to
        // an arbitrary view instead of
        // the platform's own traversal.
        // Pin the platform default; focus
        // order stays as authored.
        lockDownNextClusterForward(webView)
        // M6 step 661: the view id was
        // unset anywhere in this source,
        // so a theme or platform style
        // setting android:id could give
        // the media container an id that
        // collides with a focus-traversal
        // target elsewhere in the viewer.
        // Pin the platform default; focus
        // order stays as authored.
        lockDownViewId(webView)
        // M6 step 662: the transition name
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:transitionName could
        // name the media container for a
        // shared-element transition
        // elsewhere in the viewer. Pin
        // the platform default; no
        // transition claims the container.
        lockDownTransitionName(webView)
        // M6 step 663: the tag was unset
        // anywhere in this source, so a
        // theme or platform style setting
        // android:tag could attach an
        // arbitrary object to the media
        // container that later viewer code
        // reading view tags could mistake
        // for its own marker. Pin the
        // platform default; the container
        // carries no tag.
        lockDownTag(webView)
        // M6 step 664: the layout direction
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:layoutDirection could
        // force the media container (and
        // the page chrome it hosts) into
        // an LTR or RTL layout the wearer
        // never chose. Pin the platform
        // default; direction inherits from
        // the viewer as authored.
        lockDownLayoutDirection(webView)
        // M6 step 665: the text direction
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:textDirection could
        // force the media container's
        // text into an LTR or RTL
        // direction the wearer never
        // chose. Pin the platform
        // default; text direction
        // inherits from the viewer as
        // authored.
        lockDownTextDirection(webView)
        // M6 step 666: the text alignment
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:textAlignment could
        // force the media container's
        // text into an alignment the
        // wearer never chose. Pin the
        // platform default; alignment
        // inherits from the viewer as
        // authored.
        lockDownTextAlignment(webView)
        // M6 step 667: the state
        // description was unset anywhere
        // in this source, so a theme or
        // platform style setting
        // android:stateDescription could
        // make accessibility announce a
        // state for the media container
        // the wearer never chose. Pin the
        // platform default; no state is
        // announced for the container.
        lockDownStateDescription(webView)
        // M6 step 668: the layer type was
        // unset anywhere in this source,
        // so a theme or platform style
        // setting android:layerType could
        // force the media container into
        // a software or hardware layer
        // the wearer never chose, changing
        // how the page composites. Pin
        // the platform default; no extra
        // layer is forced on the page.
        lockDownLayerType(webView)
        // M6 step 669: the scroll bar style
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting android:scrollbars
        // could move the media container's
        // scroll bars outside the page or
        // inset them, changing the page's
        // laid-out width. Pin the platform
        // default; bars overlay inside.
        lockDownScrollBarStyle(webView)
        // M6 step 670: the scroll
        // indicators were unset anywhere
        // in this source, so a theme or
        // platform style setting
        // android:scrollIndicators could
        // draw edge indicators over the
        // media page the wearer never
        // chose. Pin the platform
        // default; no indicators show.
        lockDownScrollIndicators(webView)
        // M6 step 671: the vertical
        // scrollbar position was unset
        // anywhere in this source, so a
        // theme or platform style setting
        // android:verticalScrollbarPosition
        // could move the bar to an edge
        // the wearer never chose. Pin the
        // platform default position.
        lockDownVerticalScrollbarPosition(webView)
        // M6 step 672: the fading edge
        // length was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:fadingEdgeLength could
        // size a fade over the media page
        // edges the wearer never chose,
        // even though FadingEdges (610)
        // disabled the fades themselves.
        // Pin the length to zero.
        lockDownFadingEdgeLength(webView)
        // M6 step 673: the scroll bar
        // size was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:scrollbarSize could
        // size a bar over the media page
        // edge the wearer never chose,
        // even though ScrollChrome (599)
        // disabled the bars themselves.
        // Pin the size to zero.
        lockDownScrollBarSize(webView)
        // M6 step 674: scrollbar fading
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:fadeScrollbars could
        // make a bar fade in and out over
        // the media page edge the wearer
        // never chose, even though
        // ScrollChrome (599) disabled the
        // bars themselves. Pin fading off.
        lockDownScrollbarFading(webView)
        // M6 step 675: scroll bar fade
        // duration was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:scrollbarFadeDuration
        // could stretch a bar's fade over
        // the media page edge the wearer
        // never chose, even though
        // ScrollbarFading (674) pinned
        // fading off. Pin the duration
        // to zero.
        lockDownScrollBarFadeDuration(webView)
        // M6 step 676: scroll bar default
        // delay before fade was unset
        // anywhere in this source, so a
        // theme or platform style setting
        // android:scrollbarDefaultDelayBeforeFade
        // could hold a bar over the media
        // page edge the wearer never
        // chose, even though
        // ScrollBarFadeDuration (675)
        // pinned the fade itself to zero.
        // Pin the delay to zero.
        lockDownScrollBarDefaultDelayBeforeFade(webView)
        // M6 step 677: vertical scrollbar
        // thumb drawable was unset anywhere
        // in this source, so a theme or
        // platform style setting
        // android:scrollbarThumbVertical
        // could draw a thumb over the media
        // page edge the wearer never
        // chose, even though
        // ScrollBarDefaultDelayBeforeFade
        // (676) pinned the fade delay to
        // zero. Pin the thumb drawable to
        // null.
        lockDownVerticalScrollbarThumbDrawable(webView)
        // M6 step 678: horizontal scrollbar
        // thumb drawable was unset anywhere
        // in this source, so a theme or
        // platform style setting
        // android:scrollbarThumbHorizontal
        // could draw a thumb over the media
        // page edge the wearer never
        // chose, even though
        // VerticalScrollbarThumbDrawable
        // (677) pinned the vertical thumb
        // to null. Pin the horizontal
        // thumb drawable to null.
        lockDownHorizontalScrollbarThumbDrawable(webView)
        // M6 step 679: vertical scrollbar
        // track drawable was unset anywhere
        // in this source, so a theme or
        // platform style setting
        // android:scrollbarTrackVertical
        // could draw a track over the media
        // page edge the wearer never
        // chose, even though the thumb
        // drawables (677/678) pinned both
        // thumbs to null. Pin the vertical
        // track drawable to null.
        lockDownVerticalScrollbarTrackDrawable(webView)
        // M6 step 680: horizontal scrollbar
        // track drawable was unset anywhere
        // in this source, so a theme or
        // platform style setting
        // android:scrollbarTrackHorizontal
        // could draw a track over the media
        // page edge the wearer never
        // chose, even though the vertical
        // track drawable (679) pinned the
        // vertical track to null. Pin the
        // horizontal track drawable to null.
        lockDownHorizontalScrollbarTrackDrawable(webView)
        // M6 step 681: background tint list
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:backgroundTint could
        // tint the media container the
        // wearer never chose, even though
        // the background itself is pinned
        // to null. Pin the background tint
        // list to null.
        lockDownBackgroundTintList(webView)
        // M6 step 682: foreground tint list
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:foregroundTint could
        // tint the media container the
        // wearer never chose, even though
        // the foreground itself is pinned
        // to null. Pin the foreground tint
        // list to null.
        lockDownForegroundTintList(webView)
        // M6 step 683: background tint mode
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:backgroundTintMode could
        // choose how a tint blends over
        // the media container the wearer
        // never chose, even though the
        // background and its tint list are
        // pinned to null. Pin the
        // background tint mode to null.
        lockDownBackgroundTintMode(webView)
        // M6 step 684: foreground tint mode
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:foregroundTintMode could
        // choose how a tint blends over
        // the media container the wearer
        // never chose, even though the
        // foreground and its tint list are
        // pinned to null. Pin the
        // foreground tint mode to null.
        lockDownForegroundTintMode(webView)
        // M6 step 685: outline ambient
        // shadow color was unset anywhere
        // in this source, so a theme or
        // platform style setting
        // android:outlineAmbientShadowColor
        // could tint the container's
        // ambient shadow the wearer never
        // chose. Pin the outline ambient
        // shadow color to black, the
        // platform default.
        lockDownOutlineAmbientShadowColor(webView)
        // M6 step 686: outline spot shadow
        // color was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:outlineSpotShadowColor
        // could tint the container's spot
        // shadow the wearer never chose;
        // the ambient pin (685) did not
        // cover it. Pin the outline spot
        // shadow color to black, the
        // platform default.
        lockDownOutlineSpotShadowColor(webView)
        // M6 step 687: outline provider was
        // unset anywhere in this source, so
        // a theme or platform style could
        // supply a custom outline shaping
        // the container's shadow and clip
        // the wearer never chose; the
        // shadow-color pins (685-686) did
        // not cover it. Pin the outline
        // provider to the background
        // provider, the platform default.
        lockDownOutlineProvider(webView)
        // M6 step 688: pointer icon was
        // unset anywhere in this source, so
        // a theme or platform style setting
        // android:pointerIcon could supply
        // a custom pointer over the
        // container the wearer never chose;
        // the outline pins (685-687) did
        // not cover it. Pin the pointer
        // icon to null, the platform
        // default.
        lockDownPointerIcon(webView)
        // M6 step 689: minimum width was
        // unset anywhere in this source, so
        // a theme or platform style setting
        // android:minWidth could size the
        // container wider than the face the
        // wearer never chose; the pointer
        // icon pin (688) did not cover it.
        // Pin the minimum width to 0, the
        // platform default.
        lockDownMinimumWidth(webView)
        // M6 step 690: minimum height was
        // unset anywhere in this source, so
        // a theme or platform style setting
        // android:minHeight could size the
        // container taller than the face the
        // wearer never chose; the minimum
        // width pin (689) did not cover it.
        // Pin the minimum height to 0, the
        // platform default.
        lockDownMinimumHeight(webView)
        // M6 step 691: background tint
        // blend mode was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:backgroundTintBlendMode
        // could blend the container tint
        // in a mode the wearer never chose;
        // the tint mode pin (683) covered
        // only the PorterDuff mode. Pin the
        // blend mode to SRC_ATOP, the
        // platform default.
        lockDownBackgroundTintBlendMode(webView)
        // M6 step 692: foreground tint
        // blend mode was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:foregroundTintBlendMode
        // could blend the container tint
        // in a mode the wearer never chose;
        // the background blend pin (691)
        // did not cover it. Pin the blend
        // mode to SRC_ATOP, the platform
        // default.
        lockDownForegroundTintBlendMode(webView)
        // M6 step 693: autofill hints were
        // unset anywhere in this source, so
        // a theme or platform style setting
        // android:autofillHints could label
        // the container for an autofill
        // service the wearer never chose;
        // the autofill pin (600) excluded
        // the container but did not clear
        // the hints themselves. Pin the
        // hints empty, the platform
        // default.
        lockDownAutofillHints(webView)
        // M6 step 694: prefer-keep-clear was
        // unset anywhere in this source, so
        // a theme or platform style setting
        // android:preferKeepClearOnScreen
        // could ask the system to keep
        // floating windows clear of the
        // container in a way the wearer
        // never chose; the autofill hints
        // pin (693) did not cover it. Pin
        // it off, the platform default.
        lockDownPreferKeepClear(webView)
        // M6 step 695: horizontal scroll
        // offset was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:scrollX could shift the
        // container's content sideways in
        // a way the wearer never chose;
        // the prefer-keep-clear pin (694)
        // did not cover it. Pin it to 0,
        // the platform default.
        lockDownScrollX(webView)
        // M6 step 696: vertical scroll
        // offset was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:scrollY could shift the
        // container's content vertically
        // in a way the wearer never chose;
        // the scroll-x pin (695) did not
        // cover it. Pin it to 0, the
        // platform default.
        lockDownScrollY(webView)
        // M6 step 697: horizontal transform
        // pivot was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:transformPivotX could
        // choose a rotation/scale centre
        // the wearer never chose; the
        // scroll-y pin (696) and the
        // identity transform pin did not
        // cover it. Pin it to 0.
        lockDownPivotX(webView)
        // M6 step 698: vertical transform
        // pivot was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:transformPivotY could
        // choose a rotation/scale centre
        // the wearer never chose; the
        // pivot-x pin (697) and the
        // identity transform pin did not
        // cover it. Pin it to 0.
        lockDownPivotY(webView)
        // M6 step 699: reveal-on-focus
        // hint was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:revealOnFocusHint could
        // stop the container revealing
        // itself on focus in a way the
        // wearer never chose; the pivot-y
        // pin (698) did not cover it. Pin
        // it to true, the platform
        // default.
        lockDownRevealOnFocusHint(webView)
        // M6 step 700: transition group
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:transitionGroup could
        // make the container a transition
        // group in a way the wearer never
        // chose; the reveal-on-focus hint
        // pin (699) did not cover it. Pin
        // it to false, the platform
        // default.
        lockDownTransitionGroup(webView)
        // M6 step 701: layout animation
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:layoutAnimation could
        // animate the container's children
        // in a way the wearer never
        // chose; the transition group
        // pin (700) did not cover it. Pin
        // it to null, the platform
        // default.
        lockDownLayoutAnimation(webView)
        // M6 step 702: layout mode was
        // unset anywhere in this source,
        // so a theme or platform style
        // setting android:layoutMode
        // could switch the container to
        // optical-bounds layout the
        // wearer never chose; the layout
        // animation pin (701) did not
        // cover it. Pin it to clip
        // bounds, the platform default.
        lockDownLayoutMode(webView)
        // M6 step 703: persistent drawing
        // cache was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:persistentDrawingCache
        // could keep container drawing
        // caches the wearer never chose;
        // the layout mode pin (702) did not
        // cover it. Pin it to scrolling
        // cache, the platform default.
        lockDownPersistentDrawingCache(webView)
        // M6 step 704: animation cache was
        // unset anywhere in this source, so
        // a theme or platform style setting
        // android:animationCache could
        // change container child animation
        // caching the wearer never chose;
        // the persistent drawing cache pin
        // (703) did not cover it. Pin it
        // on, the platform default.
        lockDownAnimationCache(webView)
        // M6 step 705: drawing cache
        // quality was unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:drawingCacheQuality
        // could change container drawing
        // cache quality the wearer never
        // chose; the animation cache pin
        // (704) did not cover it. Pin it
        // to auto, the platform default.
        lockDownDrawingCacheQuality(webView)
        // M6 step 706: drawing cache
        // background colour was unset
        // anywhere in this source, so a
        // theme or platform style setting
        // android:drawingCacheBackgroundColor
        // could change container drawing
        // cache background colour the
        // wearer never chose; the drawing
        // cache quality pin (705) did not
        // cover it. Pin it to transparent,
        // the platform default.
        lockDownDrawingCacheBackgroundColor(webView)
        // M6 step 707: drawing cache enabled was
        // unset anywhere in this source,
        // so a theme or platform style
        // setting android:drawingCacheEnabled
        // could enable the container
        // drawing cache the wearer never chose;
        // the drawing cache background
        // color pin (706) did not cover
        // it. Pin it disabled, the
        // platform default.
        lockDownDrawingCacheEnabled(webView)
        // M6 step 708: always drawn with cache was
        // unset anywhere in this source,
        // so a theme or platform style
        // setting android:alwaysDrawnWithCache
        // could stop the container always
        // drawing its children with their
        // drawing cache the wearer never chose;
        // the drawing cache enabled
        // pin (707) did not cover
        // it. Pin it enabled, the
        // platform default.
        lockDownAlwaysDrawnWithCache(webView)
        // M6 step 709: camera distance was
        // unset anywhere in this source,
        // so a theme or platform style
        // setting android:cameraDistance
        // could choose the container's
        // 3D transform perspective in a
        // way the wearer never chose;
        // the always drawn with cache
        // pin (708) did not cover
        // it. Pin it at 1280 density
        // units.
        lockDownCameraDistance(webView)
        // M6 step 710: foreground gravity was
        // unset anywhere in this source,
        // so a theme or platform style
        // setting android:foregroundGravity
        // could place the container's
        // foreground drawable in a way the
        // wearer never chose; the camera
        // distance pin (709) and the
        // foreground pin did not cover
        // it. Pin it to FILL, the
        // platform default.
        lockDownForegroundGravity(webView)
        // M6 step 711: credential-field mark
        // was unset anywhere in this source,
        // so a theme or platform style
        // setting android:isCredential could
        // mark the container as a credential
        // field inviting credential-manager
        // prompts the wearer never chose;
        // the foreground gravity pin (710)
        // and the autofill pin did not cover
        // it. Pin it off, the platform
        // default.
        lockDownIsCredential(webView)
        // M6 step 712: accessibility data
        // sensitive mark was unset anywhere
        // in this source, so a theme or
        // platform style setting
        // android:accessibilityDataSensitive
        // could mark the container's data
        // sensitive (or not) for
        // accessibility services in a way
        // the wearer never chose; the
        // credential pin (711) and the
        // important-for-accessibility pin
        // did not cover it. Pin it to AUTO,
        // the platform default.
        lockDownAccessibilityDataSensitive(webView)
        // M6 step 713: scroll capture hint
        // was unset anywhere in this source,
        // so a theme or platform style
        // setting android:scrollCaptureHint
        // could include or exclude the
        // container from scroll capture in
        // a way the wearer never chose; the
        // accessibility data sensitive pin
        // (712) and the scroll pins did not
        // cover it. Pin it to AUTO, the
        // platform default.
        lockDownScrollCaptureHint(webView)
        // M6 step 714: click-when-disabled
        // was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:allowClickWhenDisabled
        // could let the container take
        // clicks while disabled in a way
        // the wearer never chose; the
        // scroll capture hint pin (713)
        // and the clickable / enabled pins
        // did not cover it. Pin it off,
        // the platform default.
        lockDownAllowClickWhenDisabled(webView)
        // M6 step 715: overlapping
        // rendering was unset anywhere
        // in this source, so a theme or
        // platform style setting
        // android:forceHasOverlappingRendering
        // could force the container to
        // composite as if nothing in it
        // overlaps, changing alpha
        // blending in a way the wearer
        // never chose; the
        // click-when-disabled pin (714)
        // and the alpha / layer-type pins
        // did not cover it. Pin it on,
        // the platform default.
        lockDownOverlappingRendering(webView)
        // M6 step 716: handwriting bounds
        // offsets were unset anywhere in
        // this source, so a theme or
        // platform style setting
        // android:handwritingBoundsOffsetLeft
        // (or its top / right / bottom
        // siblings) could expand the
        // container's stylus handwriting
        // area beyond its bounds in a way
        // the wearer never chose; the
        // overlapping-rendering pin (715)
        // and the auto-handwriting pin
        // (615) did not cover it. Pin the
        // offsets to zero, the platform
        // default.
        lockDownHandwritingBounds(webView)
        // M6 step 717: allowed handwriting
        // delegate package was unset
        // anywhere in this source, so a
        // theme or platform style setting
        // android:allowedHandwritingDelegatePackage
        // could name a package allowed to
        // act as the container's stylus
        // handwriting delegate in a way
        // the wearer never chose; the
        // handwriting-bounds pin (716)
        // and the auto-handwriting pin
        // (615) did not cover it. Pin it
        // to null, the platform default.
        lockDownAllowedHandwritingDelegatePackage(webView)
        // M6 step 718: handwriting-delegate
        // mark was unset anywhere in this
        // source, so a theme or platform
        // style setting
        // android:isHandwritingDelegate
        // could mark the container as a
        // stylus handwriting delegate in a
        // way the wearer never chose; the
        // allowed-delegate-package pin
        // (717) and the auto-handwriting
        // pin (615) did not cover it. Pin
        // it off, the platform default.
        lockDownIsHandwritingDelegate(webView)
        // M6 step 719: allowed handwriting
        // delegator package was unset
        // anywhere in this source, so a
        // theme or platform style setting
        // android:allowedHandwritingDelegatorPackage
        // could name a package allowed to
        // delegate stylus handwriting to
        // the container in a way the
        // wearer never chose; the
        // handwriting-delegate mark pin
        // (718) and the allowed-delegate-
        // package pin (717) did not cover
        // it. Pin it to null, the
        // platform default.
        lockDownAllowedHandwritingDelegatorPackage(webView)
        // M6 step 720: handwriting
        // delegator callback was unset
        // anywhere in this source, so
        // nothing refused a callback
        // that would notify a stylus
        // handwriting delegator the
        // wearer never chose; the allowed
        // handwriting delegator package
        // pin (719) and the auto-
        // handwriting pin (615) did not
        // cover it. Pin it to null, the
        // platform default.
        lockDownHandwritingDelegatorCallback(webView)
        // M6 step 721: scroll capture
        // callback was unset anywhere in
        // this source, so nothing refused
        // a callback that would hand the
        // container's scrolled content to
        // scroll capture the wearer never
        // chose; the scroll capture hint
        // pin (713) and the handwriting
        // delegator callback pin (720) did
        // not cover it. Pin it to null,
        // the platform default.
        lockDownScrollCaptureCallback(webView)
        // M6 step 722: content capture
        // session was unset anywhere in
        // this source, so nothing refused
        // a session that would hand the
        // container's content to a content
        // capture service the wearer never
        // chose; the content capture
        // importance pin (601) and the
        // scroll capture callback pin
        // (721) did not cover it. Pin it
        // to null, the platform default.
        lockDownContentCaptureSession(webView)
        // M6 step 723: view translation
        // callback was unset anywhere in
        // this source, so nothing refused
        // a callback that would hand the
        // container's content to a
        // translation service the wearer
        // never chose; the content
        // capture session pin (722) and
        // the scroll capture callback pin
        // (721) did not cover it. Clear
        // it; no callback is the default.
        lockDownViewTranslationCallback(webView)
        // M6 step 724: window insets
        // animation callback was unset
        // anywhere in this source, so
        // nothing refused a callback that
        // would animate the container with
        // window insets the wearer never
        // chose; the view translation
        // callback pin (723) and the
        // window insets pin did not cover
        // it. Pin it to null, the
        // platform default.
        lockDownWindowInsetsAnimationCallback(webView)
        // M6 step 725: scroll change
        // listener was unset anywhere in
        // this source, so nothing refused
        // a listener that would report
        // the container's scrolling to
        // code the wearer never chose;
        // the window insets animation
        // callback pin (724) and the
        // scroll capture callback pin
        // (721) did not cover it. Pin it
        // to null, the platform default.
        lockDownOnScrollChangeListener(webView)
        // M6 step 726: touch listener was
        // unset anywhere in this source,
        // so nothing refused a listener
        // that would intercept the
        // container's touches for code
        // the wearer never chose; the
        // scroll change listener pin
        // (725) and the obscured-touches
        // pin did not cover it. Pin it
        // to null, the platform default.
        lockDownOnTouchListener(webView)
        // M6 step 727: click listener was
        // unset anywhere in this source,
        // so nothing refused a listener
        // that would receive the
        // container's clicks for code
        // the wearer never chose; the
        // touch listener pin (726) and
        // the clickable pin did not
        // cover it. Pin it to null, the
        // platform default.
        lockDownOnClickListener(webView)
        // M6 step 728: key listener was
        // unset anywhere in this source,
        // so nothing refused a listener
        // that would receive the
        // container's key events for code
        // the wearer never chose; the
        // click listener pin (727) and
        // the focusable pin did not
        // cover it. Pin it to null, the
        // platform default.
        lockDownOnKeyListener(webView)
        // M6 step 729: focus change listener
        // was unset anywhere in this source,
        // so nothing refused a listener
        // that would receive the
        // container's focus changes for code
        // the wearer never chose; the
        // key listener pin (728) and
        // the focusable pin did not
        // cover it. Pin it to null, the
        // platform default.
        lockDownOnFocusChangeListener(webView)
        // M6 step 730: create context menu
        // listener was unset anywhere in
        // this source, so nothing refused
        // a listener that would build a
        // context menu for the container
        // the wearer never chose; the
        // focus change listener pin (729)
        // and the long-press / context
        // click pins did not cover it.
        // Pin it to null, the platform
        // default.
        lockDownOnCreateContextMenuListener(webView)
        // M6 step 731: touch delegate was
        // unset anywhere in this source,
        // so nothing refused a delegate
        // that would expand the container's
        // touch area beyond its bounds
        // the wearer never chose; the
        // create context menu listener pin
        // (730) and the touch listener pin
        // (726) did not cover it. Pin it
        // to null, the platform default.
        lockDownTouchDelegate(webView)
        // M6 step 732: accessibility
        // delegate was unset anywhere in
        // this source, so nothing refused
        // a delegate that would intercept
        // the container's accessibility
        // events and node info the wearer
        // never chose; the touch delegate
        // pin (731) and the important-for-
        // accessibility pin did not cover
        // it. Pin it to null, the
        // platform default.
        lockDownAccessibilityDelegate(webView)
        // M6 step 733: system UI visibility
        // change listener was unset
        // anywhere in this source, so
        // nothing refused a listener that
        // would report the container's
        // system UI visibility changes to
        // code the wearer never chose; the
        // accessibility delegate pin (732)
        // and the focus change listener
        // pin (729) did not cover it. Pin
        // it to null, the platform
        // default.
        lockDownOnSystemUiVisibilityChangeListener(webView)
        // M6 step 734: find listener was
        // unset anywhere in this source,
        // so nothing refused a listener
        // that would report find-in-page
        // results for the container to
        // code the wearer never chose; the
        // system UI visibility pin (733)
        // and the focus change pin (729)
        // did not cover it. Pin it to
        // null, the platform default.
        lockDownFindListener(webView)
        // M6 step 735: picture listener was
        // unset anywhere in this source,
        // so nothing refused a listener
        // that would report a new picture
        // for the container to code the
        // wearer never chose; the find
        // listener pin (734) and the
        // system UI visibility pin (733)
        // did not cover it. Pin it to
        // null, the platform default.
        lockDownPictureListener(webView)
        // M6 step 736: receive content
        // listener was unset anywhere in
        // this source, so nothing refused
        // a listener that would receive
        // content for the container for
        // code the wearer never chose; the
        // picture listener pin (735) and
        // the find listener pin (734) did
        // not cover it. Pin it to null,
        // the platform default.
        lockDownOnReceiveContentListener(webView)
        // M6 step 737: clip bounds were
        // unset anywhere in this source,
        // so nothing refused clip bounds
        // that would crop the container
        // in a way the wearer never chose;
        // the receive content listener pin
        // (736) and the picture listener
        // pin (735) did not cover it. Pin
        // them to null, the platform
        // default.
        lockDownClipBounds(webView)
        // M6 step 738: system gesture
        // exclusion rects were unset
        // anywhere in this source, so
        // nothing refused rects claiming
        // system gestures for the container
        // in a way the wearer never chose;
        // the clip bounds pin (737) and
        // the receive content listener pin
        // (736) did not cover it. Pin them
        // to empty, the platform default.
        lockDownSystemGestureExclusionRects(webView)
        // M6 step 739: will-not-draw was
        // unset anywhere in this source,
        // so nothing refused a flag
        // suppressing the container's
        // own drawing in a way the wearer
        // never chose; the system gesture
        // exclusion rects pin (738) and
        // the clip bounds pin (737) did
        // not cover it. Pin it to false,
        // the platform default.
        lockDownWillNotDraw(webView)
        // M6 step 740: will-not-cache-drawing
        // was unset anywhere in this source,
        // so nothing refused a flag
        // suppressing the container's
        // drawing cache in a way the wearer
        // never chose; the will-not-draw
        // pin (739) and the system gesture
        // exclusion rects pin (738) did
        // not cover it. Pin it to false,
        // the platform default.
        lockDownWillNotCacheDrawing(webView)
        // M6 step 741: selected state was
        // unset anywhere in this source,
        // so nothing refused a selected
        // container state the wearer never
        // chose; the will-not-cache-drawing
        // pin (740) and the will-not-draw
        // pin (739) did not cover it. Pin
        // it to false, the platform
        // default.
        lockDownSelected(webView)
        // M6 step 742: pressed state was
        // unset anywhere in this source,
        // so nothing refused a pressed
        // container state the wearer never
        // chose; the selected pin (741)
        // and the will-not-cache-drawing
        // pin (740) did not cover it. Pin
        // it to false, the platform
        // default.
        lockDownPressed(webView)
        // M6 step 743: hovered state was
        // unset anywhere in this source,
        // so nothing refused a hovered
        // container state the wearer never
        // chose; the pressed pin (742)
        // and the selected pin (741)
        // did not cover it. Pin
        // it to false, the platform
        // default.
        lockDownHovered(webView)
        // M6 step 744: activated state was
        // unset anywhere in this source,
        // so nothing refused an activated
        // container state the wearer never
        // chose; the hovered pin (743)
        // and the pressed pin (742)
        // did not cover it. Pin
        // it to false, the platform
        // default.
        lockDownActivated(webView)
        // M6 step 745: transient state was
        // unset anywhere in this source,
        // so nothing refused a transient
        // container state the wearer never
        // chose; the activated pin (744)
        // and the hovered pin (743)
        // did not cover it. Pin
        // it to false, the platform
        // default.
        lockDownHasTransientState(webView)
        // M6 step 746: trackball-to-arrow-key
        // mapping was unset anywhere in this
        // source, so the platform default
        // (on) rewrote trackball motion into
        // arrow keys the wearer never chose;
        // the transient-state pin (745) and
        // the activated pin (744) did not
        // cover it. Pin it off.
        lockDownMapTrackballToArrowKeys(webView)
        // M6 step 747: render effect was
        // unset anywhere in this source,
        // so nothing refused a container
        // render effect the wearer never
        // chose; the trackball pin (746)
        // and the transient-state pin
        // (745) did not cover it. Pin it
        // to none, the platform default.
        lockDownRenderEffect(webView)
        // M6 step 748: transition alpha was
        // unset anywhere in this source,
        // so nothing refused a translucent
        // container transition the wearer
        // never chose; the render-effect
        // pin (747) and the trackball pin
        // (746) did not cover it. Pin it
        // opaque, the platform default.
        lockDownTransitionAlpha(webView)
        // M6 step 749: hierarchy change
        // listener was unset anywhere in
        // this source, so nothing refused
        // a listener reporting container
        // child changes to code the wearer
        // never chose; the transition-alpha
        // pin (748) and the render-effect
        // pin (747) did not cover it. Pin
        // it to none, the platform default.
        lockDownOnHierarchyChangeListener(webView)
        // M6 step 750: animation matrix
        // was unset anywhere in this
        // source, so nothing refused a
        // matrix transforming the container
        // wearer never chose; the hierarchy
        // change listener pin (749) and
        // the transition-alpha pin (748)
        // did not cover it. Pin it to
        // none, the platform default.
        lockDownAnimationMatrix(webView)
        // M6 step 751: prefer-keep-clear
        // rects were unset anywhere in
        // this source, so nothing refused
        // keep-clear rects asking the
        // system to keep floating windows
        // clear of parts of the container
        // wearer never chose; the
        // prefer-keep-clear pin (694)
        // covered only the boolean, and
        // the animation-matrix pin (750)
        // did not cover it. Pin them to
        // empty, the platform default.
        lockDownPreferKeepClearRects(webView)
        // M6 step 752: layout animation
        // listener was unset anywhere in
        // this source, so nothing refused
        // a listener reporting container
        // layout-animation events to code
        // wearer never chose; the layout
        // animation pin covered only the
        // controller, and the
        // prefer-keep-clear rects pin
        // (751) did not cover it. Pin it
        // to none, the platform default.
        lockDownLayoutAnimationListener(webView)
        // M6 step 753: initial scale was
        // unset anywhere in this source,
        // so nothing refused a preset
        // page scale wearer never chose;
        // the zoom pin covered only the
        // zoom controls, and the layout
        // animation listener pin (752)
        // did not cover it. Pin it to
        // zero, the platform default.
        lockDownInitialScale(webView)
        // M6 step 754: certificate was
        // unset anywhere in this source,
        // so nothing refused a preset SSL
        // certificate wearer never chose;
        // the initial scale pin (753) did
        // not cover it. Pin it to none,
        // the platform default.
        lockDownCertificate(webView)
        // M6 step 755: animation was
        // unset anywhere in this source,
        // so nothing refused a preset
        // view animation wearer never
        // chose; the certificate pin
        // (754) and the animation-matrix
        // pin (750) did not cover it.
        // Pin it to none, the platform
        // default.
        lockDownAnimation(webView)
        // M6 step 756: layer paint was
        // unset anywhere in this source,
        // so nothing refused a preset
        // layer paint wearer never chose;
        // the animation pin (755) and the
        // layer-type pin did not cover it.
        // Pin it to none, the platform
        // default.
        lockDownLayerPaint(webView)
        // M6 step 757: network availability
        // was unset anywhere in this source,
        // so nothing refused a preset offline
        // hint wearer never chose; the layer
        // paint pin (756) did not cover it.
        // Pin it to available, the platform
        // default.
        lockDownNetworkAvailable(webView)
        // M6 step 758: renderer priority
        // policy was unset anywhere in
        // this source, so nothing refused
        // a preset renderer priority the
        // wearer never chose; the network
        // availability pin (757) did not
        // cover it. Pin it to important,
        // not waived when hidden, the
        // platform default.
        lockDownRendererPriorityPolicy(webView)
        // M6 step 759: horizontal scrollbar
        // overlay was unset anywhere in
        // this source, so nothing refused
        // a preset overlay scrollbar the
        // wearer never chose; the renderer
        // priority policy pin (758) did not
        // cover it. Pin it off, the
        // platform default.
        lockDownHorizontalScrollbarOverlay(webView)
        // M6 step 760: vertical scrollbar
        // overlay was unset anywhere in
        // this source, so nothing refused
        // a preset overlay scrollbar the
        // wearer never chose; the horizontal
        // scrollbar overlay pin (759) did not
        // cover it. Pin it off, the
        // platform default.
        lockDownVerticalScrollbarOverlay(webView)
        // M6 step 761: transition visibility
        // was unset anywhere in this source,
        // so nothing refused a preset
        // transition-hidden container the
        // wearer never chose; the vertical
        // scrollbar overlay pin (760) and
        // the visibility pin did not cover
        // it. Pin it visible, the platform
        // default.
        lockDownTransitionVisibility(webView)
        // M6 step 762: system UI visibility
        // was unset anywhere in this source,
        // so nothing refused preset system-UI
        // flags the wearer never chose; the
        // transition visibility pin (761) and
        // the system-UI listener pin did not
        // cover it. Pin it to zero, the
        // platform default.
        lockDownSystemUiVisibility(webView)
        // M6 step 763: fits-system-windows
        // was unset anywhere in this source,
        // so nothing refused a preset
        // system-window insets fitting the
        // wearer never chose; the system UI
        // visibility pin (762) and the
        // window-insets listener pin did not
        // cover it. Pin it off, the
        // platform default.
        lockDownFitsSystemWindows(webView)
        // M6 step 764: autofill id was unset
        // anywhere in this source, so
        // nothing refused a preset autofill
        // identity the wearer never chose;
        // the fits-system-windows pin (763)
        // and the autofill importance pin
        // did not cover it. Pin it null,
        // the platform default.
        lockDownAutofillId(webView)
        // M6 step 765: need-initial-focus
        // was unset anywhere in this source,
        // so nothing refused a preset
        // initial-focus behaviour the wearer
        // never chose; the autofill id pin
        // (764) and the focusable pins did
        // not cover it. Pin it on, the
        // platform default.
        lockDownNeedInitialFocus(webView)
        // M6 step 766: loads-images-
        // automatically was unset anywhere
        // in this source, so nothing refused
        // a preset image-loading behaviour
        // the wearer never chose; the
        // need-initial-focus pin (765) and
        // the network pins did not cover it.
        // Pin it on, the platform default.
        lockDownLoadsImagesAutomatically(webView)
        // M6 step 767: block-network-image
        // was unset anywhere in this source,
        // so nothing refused a preset
        // network-image blocking behaviour
        // the wearer never chose; the
        // loads-images-automatically pin
        // (766) and the network pins did not
        // cover it. Pin it off, the platform
        // default.
        lockDownBlockNetworkImage(webView)
        // M6 step 768: offscreen-pre-raster
        // was unset anywhere in this source,
        // so nothing refused a preset
        // offscreen pre-rastering behaviour
        // the wearer never chose; the
        // block-network-image pin (767) and
        // the rendering pins did not cover
        // it. Pin it off, the platform
        // default.
        lockDownOffscreenPreRaster(webView)
        // M6 step 769: allow-universal-access-
        // from-file-URLs was unset anywhere in
        // this source, so nothing refused a
        // preset universal file-URL access
        // behaviour the wearer never chose;
        // the offscreen-pre-raster pin (768)
        // and the file-access pins did not
        // cover it. Pin it off, the platform
        // default.
        lockDownAllowUniversalAccessFromFileURLs(webView)
        // M6 step 770: user-agent string was
        // unset anywhere in this source, so
        // nothing refused a preset user-agent
        // identity the wearer never chose;
        // the allow-universal-access-from-
        // file-URLs pin (769) and the network
        // pins did not cover it. Pin it to
        // null, the platform default.
        lockDownUserAgentString(webView)
        // M6 step 771: render priority was
        // unset anywhere in this source, so
        // nothing refused a preset rendering
        // priority the wearer never chose;
        // the user-agent string pin (770)
        // and the rendering pins did not
        // cover it. Pin it to NORMAL, the
        // platform default.
        lockDownRenderPriority(webView)
        // M6 step 772: smooth transition was
        // unset anywhere in this source, so
        // nothing refused a preset smooth-
        // transition behaviour the wearer
        // never chose; the render priority
        // pin (771) and the transition pins
        // did not cover it. Pin it off, the
        // platform default.
        lockDownEnableSmoothTransition(webView)
        // M6 step 773: default text encoding
        // was unset anywhere in this source,
        // so nothing refused a preset text
        // encoding the wearer never chose;
        // the smooth transition pin (772)
        // and the user-agent pin did not
        // cover it. Pin it to null, the
        // platform default.
        lockDownDefaultTextEncodingName(webView)
        // M6 step 774: plugin state was unset
        // anywhere in this source, so nothing
        // refused preset plugin enablement
        // the wearer never chose; the default
        // text encoding pin (773) and the
        // script pins did not cover it. Pin
        // it OFF, the platform default.
        lockDownPluginState(webView)
        // M6 step 775: text zoom was unset
        // anywhere in this source, so nothing
        // refused a preset text zoom the
        // wearer never chose; the plugin
        // state pin (774) and the script
        // pins did not cover it. Pin it to
        // 100, the platform default.
        lockDownTextZoom(webView)
        // M6 step 776: default zoom was unset
        // anywhere in this source, so nothing
        // refused a preset default zoom the
        // wearer never chose; the text zoom
        // pin (775) and the zoom pins did
        // not cover it. Pin it to MEDIUM,
        // the platform default.
        lockDownDefaultZoom(webView)
        // M6 step 777: layout algorithm
        // was unset anywhere in this
        // source, so nothing refused a
        // preset layout algorithm the
        // wearer never chose; the default
        // zoom pin (776) and the zoom
        // pins did not cover it. Pin it
        // to NARROW_COLUMNS, the true
        // documented platform default
        // (deprecated/obsolete since
        // API 19), not TEXT_AUTOSIZING.
        lockDownLayoutAlgorithm(webView)
        // M6 step 778: text size was
        // unset anywhere in this source,
        // so nothing refused a preset
        // text size the wearer never
        // chose; the layout algorithm
        // pin (777) and the text zoom
        // pin (775) did not cover it.
        // Pin it to NORMAL, the platform
        // default.
        lockDownTextSize(webView)
        // M6 step 779: light touch was
        // unset anywhere in this source,
        // so nothing refused a preset
        // light-touch behaviour the
        // wearer never chose; the text
        // size pin (778) and the touch
        // pins did not cover it. Pin it
        // to false, the platform
        // default.
        lockDownLightTouch(webView)
        // M6 step 780: file-scheme cookies
        // were unset anywhere in this
        // source, so nothing refused a
        // preset file-scheme cookie
        // behaviour the wearer never
        // chose; the light touch pin
        // (779) and the cookie pins did
        // not cover it. Pin it to false,
        // the platform default
        // (app-global, idempotent).
        lockDownFileSchemeCookies()
        // M6 step 781: first-party cookie
        // acceptance was unset anywhere in
        // this source, so nothing refused
        // a preset disabling of it the
        // wearer never chose; the file-
        // scheme cookie pin (780) and the
        // third-party cookie pin (592) did
        // not cover it. Pin it to true,
        // the platform default
        // (app-global, idempotent).
        lockDownAcceptCookie()
        // M6 step 782: relative padding
        // was unset anywhere in this
        // source, so nothing refused a
        // preset start/end relative
        // padding the wearer never
        // chose; the first-party cookie
        // pin (781) and the absolute
        // padding pin did not cover it.
        // Pin it to zero on every side,
        // the platform default.
        lockDownPaddingRelative(webView)
        // M6 step 783: background colour
        // was unset anywhere in this
        // source, so nothing refused a
        // preset background colour the
        // wearer never chose; the
        // relative padding pin (782),
        // the background drawable pin
        // (627) and the drawing-cache
        // background colour pin did not
        // cover it. Pin it to white,
        // the platform default.
        lockDownBackgroundColor(webView)
        // M6 step 784: safe browsing
        // whitelist was unset anywhere
        // in this source, so nothing
        // refused a preset list of
        // hosts exempt from safe
        // browsing the wearer never
        // chose; the background colour
        // pin (783) and the safe
        // browsing enabled pin did not
        // cover it. Pin it empty, the
        // platform default
        // (app-global, idempotent).
        lockDownSafeBrowsingWhitelist()
        // M6 step 785: WebView tracing
        // was unset anywhere in this
        // source, so nothing refused a
        // preset tracing session the
        // wearer never chose; the safe
        // browsing whitelist pin (784)
        // did not cover it. Pin it off,
        // the platform default
        // (app-global, idempotent).
        lockDownTracing()
        // M6 step 786: stored WebView
        // database entries were unset
        // anywhere in this source, so
        // nothing refused preset stored
        // form data / credentials the
        // wearer never chose to keep;
        // the tracing pin (785) did not
        // cover it. Clear them
        // (app-global, idempotent).
        lockDownWebViewDatabase()
        // M6 step 787: stored client-cert
        // preferences were unset anywhere
        // in this source, so nothing
        // refused preset stored
        // client-cert choices the wearer
        // never chose to keep; the stored
        // database pin (786) did not
        // cover it. Clear them
        // (app-global, idempotent).
        lockDownClientCertPreferences()
        // M6 step 788: stored geolocation
        // permissions were unset anywhere
        // in this source, so nothing
        // refused preset stored allowed
        // origins the wearer never chose
        // to keep; the client-cert
        // preferences pin (787) did not
        // cover it. Clear them
        // (app-global, idempotent).
        lockDownGeolocationPermissions()
        // M6 step 789: stored SSL
        // preferences were unset anywhere
        // in this source, so nothing
        // refused preset stored decisions
        // to proceed past certificate
        // errors the wearer never chose
        // to keep; the geolocation
        // permissions pin (788) did not
        // cover it. Clear them.
        lockDownSslPreferences(webView)
        // M6 step 790: stored WebView
        // cache was unset anywhere in
        // this source, so nothing
        // refused preset stored cached
        // responses the wearer never
        // chose to keep; the SSL
        // preferences pin (789) did not
        // cover it. Clear it.
        lockDownStoredCache(webView)
        // M6 step 791: back/forward
        // history was unset anywhere in
        // this source, so nothing
        // refused preset history the
        // wearer never chose; the stored
        // cache pin (790) did not cover
        // it. Clear it before any page
        // loads; later navigation
        // history stands.
        lockDownHistory(webView)
        // M6 step 792: current view
        // content was unset anywhere in
        // this source, so nothing
        // refused preset rendered
        // content the wearer never
        // chose; the history pin (791)
        // did not cover it. Clear it
        // before any page loads; later
        // page content stands.
        lockDownClearView(webView)
        // M6 step 793: focus was unset
        // anywhere in this source, so
        // nothing refused preset focus
        // the wearer never chose; the
        // clear view pin (792) did not
        // cover it. Clear it before
        // any page loads; focus
        // requested later stands.
        lockDownClearFocus(webView)
        // M6 step 794: find-in-page
        // match highlights were unset
        // anywhere in this source, so
        // nothing refused preset
        // highlights the wearer never
        // chose; the clear focus pin
        // (793) did not cover it. Clear
        // them before any page loads;
        // matches a later find
        // produces stand.
        lockDownClearMatches(webView)
        // M6 step 795: pending
        // long-press cancellation was
        // unset anywhere in this
        // source, so nothing refused a
        // preset pending long-press
        // the wearer never chose; the
        // clear matches pin (794) did
        // not cover it. Cancel it
        // before any page loads.
        lockDownCancelLongPress(webView)
        // M6 step 796: pending
        // drag-and-drop cancellation
        // was unset anywhere in this
        // source, so nothing refused a
        // preset pending drag the
        // wearer never chose; the
        // cancel long-press pin (795)
        // did not cover it. Cancel it
        // before any page loads.
        lockDownCancelDragAndDrop(webView)
        // M6 step 797: pending input
        // event cancellation was unset
        // anywhere in this source, so
        // nothing refused preset
        // pending input the wearer
        // never chose; the cancel
        // drag-and-drop pin (796) did
        // not cover it. Cancel them
        // before any page loads.
        lockDownCancelPendingInputEvents(webView)
        // M6 step 798: disappearing
        // children clearing was unset
        // anywhere in this source, so
        // nothing refused preset
        // disappearing children the
        // wearer never chose; the
        // cancel pending input pin
        // (797) did not cover it.
        // Clear them before any page
        // loads.
        lockDownClearDisappearingChildren(webView)
        // M6 step 799: pointer capture
        // release was unset anywhere
        // in this source, so nothing
        // refused preset pointer
        // capture the wearer never
        // chose; the clear disappearing
        // children pin (798) did not
        // cover it. Release it before
        // any page loads.
        lockDownReleasePointerCapture(webView)
        // M6 step 800: drawing cache
        // destruction was unset
        // anywhere in this source, so
        // nothing refused a preset
        // drawing cache the wearer
        // never chose; the release
        // pointer capture pin (799)
        // did not cover it. Destroy it
        // before any page loads.
        lockDownDestroyDrawingCache(webView)
        // M6 step 801: outline
        // invalidation was unset
        // anywhere in this source, so
        // nothing refused a preset
        // outline the wearer never
        // chose; the destroy drawing
        // cache pin (800) did not
        // cover it. Invalidate it
        // before any page loads.
        lockDownInvalidateOutline(webView)
        // M6 step 802: drawable jump was
        // unset anywhere in this source,
        // so nothing refused a preset
        // drawable animation the wearer
        // never chose; the invalidate
        // outline pin (801) did not
        // cover it. Jump before any
        // page loads.
        lockDownJumpDrawables(webView)
        // M6 step 803: nested-scroll stop
        // was unset anywhere in this
        // source, so nothing refused a
        // preset nested-scroll session
        // the wearer never chose; the
        // jump drawables pin (802) did
        // not cover it. Stop before any
        // page loads.
        lockDownStopNestedScroll(webView)
        // M6 step 804: child-view removal
        // was unset anywhere in this
        // source, so nothing refused a
        // preset child view the wearer
        // never chose; the stop nested
        // scroll pin (803) did not cover
        // it. Remove before any page
        // loads.
        lockDownRemoveAllViews(webView)
        // M6 step 805: drawable-state
        // refresh was unset anywhere in
        // this source, so nothing refused
        // a preset drawable state the
        // wearer never chose; the remove
        // all views pin (804) did not
        // cover it. Refresh before any
        // page loads.
        lockDownRefreshDrawableState(webView)
        // M6 step 806: forced layout was
        // unset anywhere in this source,
        // so nothing refused a preset
        // layout state the wearer never
        // chose; the refresh drawable
        // state pin (805) did not cover
        // it. Force before any page
        // loads.
        lockDownForceLayout(webView)
        // M6 step 807: layout request was
        // unset anywhere in this source,
        // so nothing refused a preset
        // layout state the wearer never
        // chose; the force layout pin
        // (806) did not cover it. Request
        // before any page loads.
        lockDownRequestLayout(webView)
        // M6 step 808: posted redraw was
        // unset anywhere in this source,
        // so nothing refused a preset
        // redraw state the wearer never
        // chose; the request layout pin
        // (807) did not cover it. Post
        // before any page loads.
        lockDownPostInvalidate(webView)
        // M6 step 809: immediate redraw
        // was unset anywhere in this
        // source, so nothing refused a
        // preset redraw state the wearer
        // never chose; the post
        // invalidate pin (808) did not
        // cover it. Invalidate before
        // any page loads.
        lockDownInvalidate(webView)
        // M6 step 810: insets application
        // was unset anywhere in this
        // source, so nothing refused a
        // preset insets state the wearer
        // never chose; the invalidate
        // pin (809) did not cover it.
        // Request before any page loads.
        lockDownRequestApplyInsets(webView)
        // M6 step 811: bring to front was
        // unset anywhere in this source,
        // so nothing refused a preset
        // z-order state the wearer never
        // chose; the request apply insets
        // pin (810) did not cover it.
        // Bring before any page loads.
        lockDownBringToFront(webView)
        // M6 step 812: post invalidate on
        // animation was unset anywhere in
        // this source, so nothing refused
        // a preset redraw state the wearer
        // never chose; the bring to front
        // pin (811) did not cover it.
        // Post before any page loads.
        lockDownPostInvalidateOnAnimation(webView)
        // M6 step 813: post on animation
        // was unset anywhere in this
        // source, so nothing refused a
        // preset callback-queue state the
        // wearer never chose; the post
        // invalidate on animation pin
        // (812) did not cover it.
        // Post before any page loads.
        lockDownPostOnAnimation(webView)
        // M6 step 814: post invalidate
        // delayed was unset anywhere in
        // this source, so nothing refused
        // a preset delayed-redraw state
        // the wearer never chose; the
        // post on animation pin (813)
        // did not cover it.
        // Post before any page loads.
        lockDownPostInvalidateDelayed(webView)
        // M6 step 815: compute scroll
        // was unset anywhere in this
        // source, so nothing refused a
        // preset scroll state the wearer
        // never chose; the post
        // invalidate delayed pin (814)
        // did not cover it.
        // Compute before any page loads.
        lockDownComputeScroll(webView)
        // M6 step 816: dispatch display
        // hint was unset anywhere in
        // this source, so nothing refused
        // a preset hidden-hint state the
        // wearer never chose; the compute
        // scroll pin (815) did not cover
        // it.
        // Dispatch before any page loads.
        lockDownDispatchDisplayHint(webView)
        // M6 step 817: dispatch window
        // visibility was unset anywhere
        // in this source, so nothing
        // refused a preset hidden window
        // state the wearer never chose;
        // the dispatch display hint pin
        // (816) did not cover it.
        // Dispatch before any page loads.
        lockDownDispatchWindowVisibility(webView)
        // M6 step 818: dispatch system UI
        // visibility was unset anywhere
        // in this source, so nothing
        // refused preset system UI flags
        // the wearer never chose; the
        // dispatch window visibility pin
        // (817) did not cover it.
        // Dispatch before any page loads.
        lockDownDispatchSystemUiVisibility(webView)
        // M6 step 819: dispatch window
        // system UI visibility was unset
        // anywhere in this source, so
        // nothing refused preset window
        // system UI flags the wearer
        // never chose; the dispatch
        // system UI visibility pin (818)
        // did not cover it.
        // Dispatch before any page loads.
        lockDownDispatchWindowSystemUiVisibility(webView)
        // M6 step 820: request fit system
        // windows was unset anywhere in
        // this source, so nothing refused
        // a preset pending system-window
        // fit the wearer never chose; the
        // dispatch window system UI
        // visibility pin (819) did not
        // cover it.
        // Request before any page loads.
        lockDownRequestFitSystemWindows(webView)
        // M6 step 821: dispatch pointer
        // capture changed was unset
        // anywhere in this source, so
        // nothing refused a preset
        // captured-pointer state the
        // wearer never chose; the request
        // fit system windows pin (820)
        // did not cover it.
        // Dispatch before any page loads.
        lockDownDispatchPointerCaptureChanged(webView)
        // M6 step 822: dispatch drawable
        // hotspot changed was unset
        // anywhere in this source, so
        // nothing refused a preset
        // drawable hotspot the wearer
        // never chose; the pointer capture
        // pin (821) did not cover it.
        // Dispatch before any page loads.
        lockDownDispatchDrawableHotspotChanged(webView)
        // M6 step 823: hover change was
        // unset anywhere in this source,
        // so nothing refused a preset
        // hover state the wearer never
        // chose; the drawable hotspot pin
        // (822) did not cover it.
        // Report before any page loads.
        lockDownOnHoverChanged(webView)
        // M6 step 824: disallow-intercept
        // was unset anywhere in this
        // source, so nothing refused a
        // preset flag the wearer never
        // chose; the hover pin (823) did
        // not cover it. Request before
        // any page loads.
        lockDownRequestDisallowInterceptTouchEvent(webView)
        // M6 step 825: aggregated
        // visibility was unset anywhere
        // in this source, so nothing
        // refused a preset aggregated-
        // invisible state the wearer
        // never chose; the disallow-
        // intercept pin (824) did not
        // cover it. Report before any
        // page loads.
        lockDownOnVisibilityAggregated(webView)
        // M6 step 826: window focus was
        // unset anywhere in this source,
        // so nothing refused a preset
        // window-focused state the wearer
        // never chose; the aggregated-
        // visibility pin (825) did not
        // cover it. Report before any
        // page loads.
        lockDownOnWindowFocusChanged(webView)
        // M6 step 827: window-focus
        // dispatch was unset anywhere in
        // this source, so nothing refused
        // a preset window-focused dispatch
        // the wearer never chose; the
        // window-focus pin (826) did not
        // cover it. Dispatch before any
        // page loads.
        lockDownDispatchWindowFocusChanged(webView)
        // M6 step 828: pending-input
        // cancellation report was unset
        // anywhere in this source, so
        // nothing refused a preset
        // pending-input state the wearer
        // never chose; the dispatch pin
        // (827) did not cover it. Report
        // before any page loads.
        lockDownOnCancelPendingInputEvents(webView)
        // M6 step 829: screen-state report
        // was unset anywhere in this
        // source, so nothing refused a
        // preset screen-off state the
        // wearer never chose; the
        // pending-input pin (828) did not
        // cover it. Report before any
        // page loads.
        lockDownOnScreenStateChanged(webView)
        // M6 step 830: text-editor check
        // was unset anywhere in this
        // source, so nothing asked the
        // fresh view before a page could
        // claim editing state; the
        // screen-state pin (829) did not
        // cover it. Check before any
        // page loads.
        lockDownOnCheckIsTextEditor(webView)
        // M6 step 831: attachment-state
        // check was unset anywhere in
        // this source, so nothing asked
        // the fresh offscreen view
        // before a page could claim
        // attachment state; the
        // text-editor pin (830) did not
        // cover it. Check before any
        // page loads.
        lockDownIsAttachedToWindow(webView)
        // M6 step 832: laid-out-state
        // check was unset anywhere in
        // this source, so nothing asked
        // the fresh offscreen view
        // before a page could claim
        // laid-out state; the
        // attachment pin (831) did not
        // cover it. Check before any
        // page loads.
        lockDownIsLaidOut(webView)
        // M6 step 833: dirty-state
        // check was unset anywhere in
        // this source, so nothing asked
        // the fresh offscreen view
        // before a page could claim
        // dirty state; the
        // laid-out pin (832) did not
        // cover it. Check before any
        // page loads.
        lockDownIsDirty(webView)
        // M6 step 834: opaque-state
        // check was unset anywhere in
        // this source, so nothing asked
        // the fresh offscreen view
        // before a page could claim
        // opaque state; the dirty pin
        // (833) did not cover it. Check
        // before any page loads.
        lockDownIsOpaque(webView)
        // M6 step 835: focus-state
        // check was unset anywhere in
        // this source, so nothing asked
        // the fresh offscreen view
        // before a page could claim
        // focus state; the opaque pin
        // (834) did not cover it. Check
        // before any page loads.
        lockDownHasFocus(webView)
        // M6 step 836: focused-state
        // check was unset anywhere in
        // this source, so nothing asked
        // the fresh offscreen view
        // itself before a page could
        // claim focused state; the
        // focus pin (835) did not cover
        // it. Check before any page
        // loads.
        lockDownIsFocused(webView)
        // M6 step 837: shown-state
        // check was unset anywhere in
        // this source, so nothing asked
        // the fresh offscreen view
        // before a page could claim
        // shown state; the focused pin
        // (836) did not cover it. Check
        // before any page loads.
        lockDownIsShown(webView)
        // M6 step 608: steps 591/595 pinned
        // file/content access and the HTTP
        // cache off on the page, but a
        // service worker a media page
        // registers runs under its own
        // platform settings object, which
        // rode its defaults — local access
        // and cached responses through the
        // worker context the page pins
        // never reached. Pin the worker
        // settings to match; the page, its
        // script and its network loads work
        // as before.
        lockDownServiceWorker()
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.settings.loadWithOverviewMode = true
        webView.settings.useWideViewPort = true
        // M6 step 421: `_blank` links and
        // gesture `window.open(url)` ask
        // for a new window; there is one
        // surface per face, so the chrome
        // client below captures the
        // candidate and routes it in place
        // through step 418's gate. Script
        // popups without a gesture stay
        // off at the platform switch too.
        webView.settings.setSupportMultipleWindows(true)
        webView.settings.javaScriptCanOpenWindowsAutomatically =
            false
        webView.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?,
            ): Boolean {
                if (!current(decoder)) return false
                if (!isUserGesture || resultMsg == null) {
                    onNewWindow(
                        decoder.key,
                        decoder.key != PARCEL_MEDIA_KEY,
                        MediaNewWindow.REFUSED,
                    )
                    return false
                }
                // The platform does not hand
                // over the target URL: a
                // throwaway transport WebView
                // receives the load, its
                // client captures the first
                // candidate and stops it, and
                // the transport is destroyed.
                // It never draws, never runs
                // the page's script (left
                // disabled), and is not a
                // second surface. A window
                // that offers no candidate
                // (the blank shell) is
                // refused when the capture
                // window closes, not leaked.
                val transport = WebView(context)
                // M6 step 591: the throwaway
                // transport gets the same
                // local-access lockdown; it
                // only captures a candidate.
                lockDownLocalAccess(transport)
                // M6 step 592: same network
                // privacy lockdown.
                lockDownNetworkPrivacy(transport)
                // M6 step 593: same form-saving
                // lockdown.
                lockDownFormSaving(transport)
                // M6 step 594: same location /
                // database lockdown.
                lockDownLocationDatabase(transport)
                // M6 step 595: same cache
                // lockdown.
                lockDownCache(transport)
                // M6 step 596: same Safe
                // Browsing pin.
                lockDownSafeBrowsing(transport)
                // M6 step 597: same zoom
                // lockdown.
                lockDownZoom(transport)
                // M6 step 598: same
                // long-press lockdown.
                lockDownLongPress(transport)
                // M6 step 599: same scroll
                // chrome lockdown.
                lockDownScrollChrome(transport)
                // M6 step 600: same Autofill
                // lockdown.
                lockDownAutofill(transport)
                // M6 step 601: same content
                // capture lockdown.
                lockDownContentCapture(transport)
                // M6 step 602: same action-mode
                // menu lockdown.
                lockDownActionModeMenu(transport)
                // M6 step 603: same text
                // classifier lockdown.
                lockDownTextClassifier(transport)
                // M6 step 604: same feedback
                // lockdown.
                lockDownFeedback(transport)
                // M6 step 605: same context
                // click lockdown.
                lockDownContextClick(transport)
                // M6 step 606: same drag-and-drop
                // lockdown.
                lockDownDragDrop(transport)
                // M6 step 607: same darkening
                // lockdown.
                lockDownDarkening(transport)
                // M6 step 609: same web-contents
                // debugging lockdown (app-global,
                // idempotent).
                lockDownWebContentsDebugging()
                // M6 step 610: same fading-edge
                // lockdown.
                lockDownFadingEdges(transport)
                // M6 step 611: same focus
                // highlight lockdown.
                lockDownFocusHighlight(transport)
                // M6 step 612: same state
                // saving lockdown.
                lockDownStateSaving(transport)
                // M6 step 613: same obscured
                // touch lockdown.
                lockDownObscuredTouches(transport)
                // M6 step 614: same force-dark
                // lockdown.
                lockDownForceDark(transport)
                // M6 step 615: same handwriting
                // lockdown.
                lockDownHandwriting(transport)
                // M6 step 616: same nested
                // scrolling lockdown.
                lockDownNestedScrolling(transport)
                // M6 step 617: same scroll
                // container lockdown.
                lockDownScrollContainer(transport)
                // M6 step 618: same hover
                // lockdown.
                lockDownHover(transport)
                // M6 step 619: same generic
                // motion lockdown.
                lockDownGenericMotion(transport)
                // M6 step 620: same captured
                // pointer lockdown.
                lockDownCapturedPointer(transport)
                // M6 step 621: same window
                // insets lockdown.
                lockDownWindowInsets(transport)
                // M6 step 622: same padding
                // lockdown.
                lockDownPadding(transport)
                // M6 step 623: same foreground
                // lockdown.
                lockDownForeground(transport)
                // M6 step 624: same alpha
                // lockdown.
                lockDownAlpha(transport)
                // M6 step 625: same elevation
                // lockdown.
                lockDownElevation(transport)
                // M6 step 626: same transform
                // lockdown.
                lockDownTransform(transport)
                // M6 step 627: same background
                // lockdown.
                lockDownBackground(transport)
                // M6 step 628: same outline-clip
                // lockdown.
                lockDownOutlineClip(transport)
                // M6 step 629: same keep-screen-on
                // lockdown.
                lockDownKeepScreenOn(transport)
                // M6 step 630: same duplicate
                // parent state lockdown.
                lockDownDuplicateParentState(transport)
                // M6 step 631: same clip-children
                // lockdown.
                lockDownClipChildren(transport)
                // M6 step 632: same add-states-
                // from-children lockdown.
                lockDownAddStatesFromChildren(transport)
                // M6 step 633: same clip-to-
                // padding lockdown.
                lockDownClipToPadding(transport)
                // M6 step 634: same layout-
                // transition lockdown.
                lockDownLayoutTransition(transport)
                // M6 step 635: same motion-event
                // splitting lockdown.
                lockDownMotionEventSplitting(transport)
                // M6 step 636: same touchscreen
                // focus-blocking lockdown.
                lockDownTouchscreenBlocksFocus(transport)
                // M6 step 637: same descendant
                // focusability lockdown.
                lockDownDescendantFocusability(transport)
                // M6 step 638: same enabled-state
                // lockdown.
                lockDownEnabled(transport)
                // M6 step 639: same visibility
                // lockdown.
                lockDownVisibility(transport)
                // M6 step 640: same state-list
                // animator lockdown.
                lockDownStateListAnimator(transport)
                // M6 step 641: same clickable
                // lockdown.
                lockDownClickable(transport)
                // M6 step 642: same focusable
                // lockdown.
                lockDownFocusable(transport)
                // M6 step 643: same tooltip
                // text lockdown.
                lockDownTooltipText(transport)
                // M6 step 644: same content
                // description lockdown.
                lockDownContentDescription(transport)
                // M6 step 645: same
                // accessibility importance
                // lockdown.
                lockDownImportantForAccessibility(transport)
                // M6 step 646: same
                // screen-reader focusability
                // lockdown.
                lockDownScreenReaderFocusable(transport)
                // M6 step 647: same
                // accessibility heading
                // lockdown.
                lockDownAccessibilityHeading(transport)
                // M6 step 648: same
                // accessibility pane title
                // lockdown.
                lockDownAccessibilityPaneTitle(transport)
                // M6 step 649: same
                // accessibility live region
                // lockdown.
                lockDownAccessibilityLiveRegion(transport)
                // M6 step 650: same
                // accessibility traversal
                // before lockdown.
                lockDownAccessibilityTraversalBefore(transport)
                // M6 step 651: same
                // accessibility traversal
                // after lockdown.
                lockDownAccessibilityTraversalAfter(transport)
                // M6 step 652: same
                // label-for lockdown.
                lockDownLabelFor(transport)
                // M6 step 653: same
                // next-focus-forward lockdown.
                lockDownNextFocusForward(transport)
                // M6 step 654: same
                // next-focus-left lockdown.
                lockDownNextFocusLeft(transport)
                // M6 step 655: same
                // next-focus-right lockdown.
                lockDownNextFocusRight(transport)
                // M6 step 656: same
                // next-focus-up lockdown.
                lockDownNextFocusUp(transport)
                // M6 step 657: same
                // next-focus-down lockdown.
                lockDownNextFocusDown(transport)
                // M6 step 658: same
                // keyboard-navigation-cluster
                // lockdown.
                lockDownKeyboardNavigationCluster(transport)
                // M6 step 659: same
                // focused-by-default
                // lockdown.
                lockDownFocusedByDefault(transport)
                // M6 step 660: same
                // next-cluster-forward
                // lockdown.
                lockDownNextClusterForward(transport)
                // M6 step 661: same view-id
                // lockdown.
                lockDownViewId(transport)
                // M6 step 662: same
                // transition-name lockdown.
                lockDownTransitionName(transport)
                // M6 step 663: same tag
                // lockdown.
                lockDownTag(transport)
                // M6 step 664: same
                // layout-direction lockdown.
                lockDownLayoutDirection(transport)
                // M6 step 665: same
                // text-direction lockdown.
                lockDownTextDirection(transport)
                // M6 step 666: same
                // text-alignment lockdown.
                lockDownTextAlignment(transport)
                // M6 step 667: same
                // state-description lockdown.
                lockDownStateDescription(transport)
                // M6 step 668: same
                // layer-type lockdown.
                lockDownLayerType(transport)
                // M6 step 669: same scroll
                // bar style lockdown.
                lockDownScrollBarStyle(transport)
                // M6 step 670: same scroll
                // indicators lockdown.
                lockDownScrollIndicators(transport)
                // M6 step 671: same vertical
                // scrollbar position lockdown.
                lockDownVerticalScrollbarPosition(transport)
                // M6 step 672: same fading
                // edge length lockdown.
                lockDownFadingEdgeLength(transport)
                // M6 step 673: same scroll
                // bar size lockdown.
                lockDownScrollBarSize(transport)
                // M6 step 674: same scrollbar
                // fading lockdown.
                lockDownScrollbarFading(transport)
                // M6 step 675: same scroll bar
                // fade duration lockdown.
                lockDownScrollBarFadeDuration(transport)
                // M6 step 676: same scroll bar
                // default delay before fade
                // lockdown.
                lockDownScrollBarDefaultDelayBeforeFade(transport)
                // M6 step 677: same vertical
                // scrollbar thumb drawable
                // lockdown.
                lockDownVerticalScrollbarThumbDrawable(transport)
                // M6 step 678: same horizontal
                // scrollbar thumb drawable
                // lockdown.
                lockDownHorizontalScrollbarThumbDrawable(transport)
                // M6 step 679: same vertical
                // scrollbar track drawable
                // lockdown.
                lockDownVerticalScrollbarTrackDrawable(transport)
                // M6 step 680: same horizontal
                // scrollbar track drawable
                // lockdown.
                lockDownHorizontalScrollbarTrackDrawable(transport)
                // M6 step 681: same background
                // tint list lockdown.
                lockDownBackgroundTintList(transport)
                // M6 step 682: same foreground
                // tint list lockdown.
                lockDownForegroundTintList(transport)
                // M6 step 683: same background
                // tint mode lockdown.
                lockDownBackgroundTintMode(transport)
                // M6 step 684: same foreground
                // tint mode lockdown.
                lockDownForegroundTintMode(transport)
                // M6 step 685: same outline
                // ambient shadow color
                // lockdown.
                lockDownOutlineAmbientShadowColor(transport)
                // M6 step 686: same outline
                // spot shadow color lockdown.
                lockDownOutlineSpotShadowColor(transport)
                // M6 step 687: same outline
                // provider lockdown.
                lockDownOutlineProvider(transport)
                // M6 step 688: same pointer
                // icon lockdown.
                lockDownPointerIcon(transport)
                // M6 step 689: same minimum
                // width lockdown.
                lockDownMinimumWidth(transport)
                // M6 step 690: same minimum
                // height lockdown.
                lockDownMinimumHeight(transport)
                // M6 step 691: same background
                // tint blend mode lockdown.
                lockDownBackgroundTintBlendMode(transport)
                // M6 step 692: same foreground
                // tint blend mode lockdown.
                lockDownForegroundTintBlendMode(transport)
                // M6 step 693: same autofill
                // hints lockdown.
                lockDownAutofillHints(transport)
                // M6 step 694: same
                // prefer-keep-clear lockdown.
                lockDownPreferKeepClear(transport)
                // M6 step 695: same
                // horizontal scroll offset
                // lockdown.
                lockDownScrollX(transport)
                // M6 step 696: same vertical
                // scroll offset lockdown.
                lockDownScrollY(transport)
                // M6 step 697: same horizontal
                // transform pivot lockdown.
                lockDownPivotX(transport)
                // M6 step 698: same vertical
                // transform pivot lockdown.
                lockDownPivotY(transport)
                // M6 step 699: same
                // reveal-on-focus hint
                // lockdown.
                lockDownRevealOnFocusHint(transport)
                // M6 step 700: same
                // transition group
                // lockdown.
                lockDownTransitionGroup(transport)
                // M6 step 701: same
                // layout animation
                // lockdown.
                lockDownLayoutAnimation(transport)
                // M6 step 702: same layout
                // mode lockdown.
                lockDownLayoutMode(transport)
                // M6 step 703: same persistent
                // drawing cache lockdown.
                lockDownPersistentDrawingCache(transport)
                // M6 step 704: same animation
                // cache lockdown.
                lockDownAnimationCache(transport)
                // M6 step 705: same drawing
                // cache quality lockdown.
                lockDownDrawingCacheQuality(transport)
                // M6 step 706: same drawing
                // cache background colour
                // lockdown.
                lockDownDrawingCacheBackgroundColor(transport)
                // M6 step 707: same drawing cache
                // enabled lockdown.
                lockDownDrawingCacheEnabled(transport)
                // M6 step 708: same always drawn
                // with cache lockdown.
                lockDownAlwaysDrawnWithCache(transport)
                // M6 step 709: same camera distance
                // lockdown.
                lockDownCameraDistance(transport)
                // M6 step 710: same foreground
                // gravity lockdown.
                lockDownForegroundGravity(transport)
                // M6 step 711: same credential
                // field lockdown.
                lockDownIsCredential(transport)
                // M6 step 712: same accessibility
                // data sensitive lockdown.
                lockDownAccessibilityDataSensitive(transport)
                // M6 step 713: same scroll
                // capture hint lockdown.
                lockDownScrollCaptureHint(transport)
                // M6 step 714: same
                // click-when-disabled lockdown.
                lockDownAllowClickWhenDisabled(transport)
                // M6 step 715: same
                // overlapping-rendering lockdown.
                lockDownOverlappingRendering(transport)
                // M6 step 716: same
                // handwriting-bounds lockdown.
                lockDownHandwritingBounds(transport)
                // M6 step 717: same allowed
                // handwriting delegate package
                // lockdown.
                lockDownAllowedHandwritingDelegatePackage(transport)
                // M6 step 718: same
                // handwriting-delegate mark
                // lockdown.
                lockDownIsHandwritingDelegate(transport)
                // M6 step 719: same allowed
                // handwriting delegator package
                // lockdown.
                lockDownAllowedHandwritingDelegatorPackage(transport)
                // M6 step 720: same handwriting
                // delegator callback lockdown.
                lockDownHandwritingDelegatorCallback(transport)
                // M6 step 721: same scroll
                // capture callback lockdown.
                lockDownScrollCaptureCallback(transport)
                // M6 step 722: same content
                // capture session lockdown.
                lockDownContentCaptureSession(transport)
                // M6 step 723: same view
                // translation callback
                // lockdown.
                lockDownViewTranslationCallback(transport)
                // M6 step 724: same window
                // insets animation callback
                // lockdown.
                lockDownWindowInsetsAnimationCallback(transport)
                // M6 step 725: same scroll
                // change listener lockdown.
                lockDownOnScrollChangeListener(transport)
                // M6 step 726: same touch
                // listener lockdown.
                lockDownOnTouchListener(transport)
                // M6 step 727: same click
                // listener lockdown.
                lockDownOnClickListener(transport)
                // M6 step 728: same key
                // listener lockdown.
                lockDownOnKeyListener(transport)
                // M6 step 729: same focus
                // change listener lockdown.
                lockDownOnFocusChangeListener(transport)
                // M6 step 730: same create
                // context menu listener
                // lockdown.
                lockDownOnCreateContextMenuListener(transport)
                // M6 step 731: same touch
                // delegate lockdown.
                lockDownTouchDelegate(transport)
                // M6 step 732: same
                // accessibility delegate
                // lockdown.
                lockDownAccessibilityDelegate(transport)
                // M6 step 733: same system UI
                // visibility change listener
                // lockdown.
                lockDownOnSystemUiVisibilityChangeListener(transport)
                // M6 step 734: same find
                // listener lockdown.
                lockDownFindListener(transport)
                // M6 step 735: same picture
                // listener lockdown.
                lockDownPictureListener(transport)
                // M6 step 736: same receive
                // content listener lockdown.
                lockDownOnReceiveContentListener(transport)
                // M6 step 737: same clip
                // bounds lockdown.
                lockDownClipBounds(transport)
                // M6 step 738: same system
                // gesture exclusion rects
                // lockdown.
                lockDownSystemGestureExclusionRects(transport)
                // M6 step 739: same
                // will-not-draw lockdown.
                lockDownWillNotDraw(transport)
                // M6 step 740: same
                // will-not-cache-drawing lockdown.
                lockDownWillNotCacheDrawing(transport)
                // M6 step 741: same selected
                // state lockdown.
                lockDownSelected(transport)
                // M6 step 742: same pressed
                // state lockdown.
                lockDownPressed(transport)
                // M6 step 743: same hovered
                // state lockdown.
                lockDownHovered(transport)
                // M6 step 744: same activated
                // state lockdown.
                lockDownActivated(transport)
                // M6 step 745: same transient
                // state lockdown.
                lockDownHasTransientState(transport)
                // M6 step 746: same trackball-to-
                // arrow-key lockdown.
                lockDownMapTrackballToArrowKeys(transport)
                // M6 step 747: same render
                // effect lockdown.
                lockDownRenderEffect(transport)
                // M6 step 748: same transition
                // alpha lockdown.
                lockDownTransitionAlpha(transport)
                // M6 step 749: same hierarchy
                // change listener lockdown.
                lockDownOnHierarchyChangeListener(transport)
                // M6 step 750: same animation
                // matrix lockdown.
                lockDownAnimationMatrix(transport)
                // M6 step 751: same
                // prefer-keep-clear rects
                // lockdown.
                lockDownPreferKeepClearRects(transport)
                // M6 step 752: same layout
                // animation listener lockdown.
                lockDownLayoutAnimationListener(transport)
                // M6 step 753: same initial
                // scale lockdown.
                lockDownInitialScale(transport)
                // M6 step 754: same
                // certificate lockdown.
                lockDownCertificate(transport)
                // M6 step 755: same
                // animation lockdown.
                lockDownAnimation(transport)
                // M6 step 756: same layer
                // paint lockdown.
                lockDownLayerPaint(transport)
                // M6 step 757: same network
                // availability lockdown.
                lockDownNetworkAvailable(transport)
                // M6 step 758: same renderer
                // priority policy lockdown.
                lockDownRendererPriorityPolicy(transport)
                // M6 step 759: same horizontal
                // scrollbar overlay lockdown.
                lockDownHorizontalScrollbarOverlay(transport)
                // M6 step 760: same vertical
                // scrollbar overlay lockdown.
                lockDownVerticalScrollbarOverlay(transport)
                // M6 step 761: same transition
                // visibility lockdown.
                lockDownTransitionVisibility(transport)
                // M6 step 762: same system UI
                // visibility lockdown.
                lockDownSystemUiVisibility(transport)
                // M6 step 763: same
                // fits-system-windows lockdown.
                lockDownFitsSystemWindows(transport)
                // M6 step 764: same autofill id
                // lockdown.
                lockDownAutofillId(transport)
                // M6 step 765: same
                // need-initial-focus lockdown.
                lockDownNeedInitialFocus(transport)
                // M6 step 766: same loads-images-
                // automatically lockdown.
                lockDownLoadsImagesAutomatically(transport)
                // M6 step 767: same
                // block-network-image lockdown.
                lockDownBlockNetworkImage(transport)
                // M6 step 768: same
                // offscreen-pre-raster lockdown.
                lockDownOffscreenPreRaster(transport)
                // M6 step 769: same allow-
                // universal-access-from-file-URLs
                // lockdown.
                lockDownAllowUniversalAccessFromFileURLs(transport)
                // M6 step 770: same user-agent
                // string lockdown.
                lockDownUserAgentString(transport)
                // M6 step 771: same render
                // priority lockdown.
                lockDownRenderPriority(transport)
                // M6 step 772: same smooth
                // transition lockdown.
                lockDownEnableSmoothTransition(transport)
                // M6 step 773: same default
                // text encoding lockdown.
                lockDownDefaultTextEncodingName(transport)
                // M6 step 774: same plugin
                // state lockdown.
                lockDownPluginState(transport)
                // M6 step 775: same text
                // zoom lockdown.
                lockDownTextZoom(transport)
                // M6 step 776: same default
                // zoom lockdown.
                lockDownDefaultZoom(transport)
                // M6 step 777: same layout
                // algorithm lockdown.
                lockDownLayoutAlgorithm(transport)
                // M6 step 778: same text
                // size lockdown.
                lockDownTextSize(transport)
                // M6 step 779: same light
                // touch lockdown.
                lockDownLightTouch(transport)
                // M6 step 780: same file-
                // scheme cookie lockdown
                // (app-global, idempotent).
                lockDownFileSchemeCookies()
                // M6 step 781: same first-
                // party cookie acceptance
                // lockdown (app-global,
                // idempotent).
                lockDownAcceptCookie()
                // M6 step 782: same relative
                // padding lockdown.
                lockDownPaddingRelative(transport)
                // M6 step 783: same background
                // colour lockdown.
                lockDownBackgroundColor(transport)
                // M6 step 784: same safe
                // browsing whitelist
                // lockdown (app-global,
                // idempotent).
                lockDownSafeBrowsingWhitelist()
                // M6 step 785: same tracing
                // lockdown (app-global,
                // idempotent).
                lockDownTracing()
                // M6 step 786: same stored
                // database lockdown
                // (app-global, idempotent).
                lockDownWebViewDatabase()
                // M6 step 787: same stored
                // client-cert preferences
                // lockdown (app-global,
                // idempotent).
                lockDownClientCertPreferences()
                // M6 step 788: same stored
                // geolocation permissions
                // lockdown (app-global,
                // idempotent).
                lockDownGeolocationPermissions()
                // M6 step 789: same stored
                // SSL preferences lockdown.
                lockDownSslPreferences(transport)
                // M6 step 790: same stored
                // cache lockdown.
                lockDownStoredCache(transport)
                // M6 step 791: same history
                // lockdown.
                lockDownHistory(transport)
                // M6 step 792: same clear
                // view lockdown.
                lockDownClearView(transport)
                // M6 step 793: same clear
                // focus lockdown.
                lockDownClearFocus(transport)
                // M6 step 794: same clear
                // matches lockdown.
                lockDownClearMatches(transport)
                // M6 step 795: same cancel
                // long-press lockdown.
                lockDownCancelLongPress(transport)
                // M6 step 796: same cancel
                // drag-and-drop lockdown.
                lockDownCancelDragAndDrop(transport)
                // M6 step 797: same cancel
                // pending input events
                // lockdown.
                lockDownCancelPendingInputEvents(transport)
                // M6 step 798: same clear
                // disappearing children
                // lockdown.
                lockDownClearDisappearingChildren(transport)
                // M6 step 799: same release
                // pointer capture lockdown.
                lockDownReleasePointerCapture(transport)
                // M6 step 800: same destroy
                // drawing cache lockdown.
                lockDownDestroyDrawingCache(transport)
                // M6 step 801: same invalidate
                // outline lockdown.
                lockDownInvalidateOutline(transport)
                // M6 step 802: same jump
                // drawables lockdown.
                lockDownJumpDrawables(transport)
                // M6 step 803: same stop
                // nested scroll lockdown.
                lockDownStopNestedScroll(transport)
                // M6 step 804: same remove
                // all views lockdown.
                lockDownRemoveAllViews(transport)
                // M6 step 805: same refresh
                // drawable state lockdown.
                lockDownRefreshDrawableState(transport)
                // M6 step 806: same force
                // layout lockdown.
                lockDownForceLayout(transport)
                // M6 step 807: same request
                // layout lockdown.
                lockDownRequestLayout(transport)
                // M6 step 808: same post
                // invalidate lockdown.
                lockDownPostInvalidate(transport)
                // M6 step 809: same
                // invalidate lockdown.
                lockDownInvalidate(transport)
                // M6 step 810: same request
                // apply insets lockdown.
                lockDownRequestApplyInsets(transport)
                // M6 step 811: same bring to
                // front lockdown.
                lockDownBringToFront(transport)
                // M6 step 812: same post
                // invalidate on animation
                // lockdown.
                lockDownPostInvalidateOnAnimation(transport)
                // M6 step 813: same post on
                // animation lockdown.
                lockDownPostOnAnimation(transport)
                // M6 step 814: same post
                // invalidate delayed lockdown.
                lockDownPostInvalidateDelayed(transport)
                // M6 step 815: same compute
                // scroll lockdown.
                lockDownComputeScroll(transport)
                // M6 step 816: same dispatch
                // display hint lockdown.
                lockDownDispatchDisplayHint(transport)
                // M6 step 817: same dispatch
                // window visibility lockdown.
                lockDownDispatchWindowVisibility(transport)
                // M6 step 818: same dispatch
                // system UI visibility lockdown.
                lockDownDispatchSystemUiVisibility(transport)
                // M6 step 819: same dispatch
                // window system UI visibility
                // lockdown.
                lockDownDispatchWindowSystemUiVisibility(transport)
                // M6 step 820: same request fit
                // system windows lockdown.
                lockDownRequestFitSystemWindows(transport)
                // M6 step 821: same dispatch
                // pointer capture changed
                // lockdown.
                lockDownDispatchPointerCaptureChanged(transport)
                // M6 step 822: same dispatch
                // drawable hotspot changed
                // lockdown.
                lockDownDispatchDrawableHotspotChanged(transport)
                // M6 step 823: same hover
                // change lockdown.
                lockDownOnHoverChanged(transport)
                // M6 step 824: same
                // disallow-intercept lockdown.
                lockDownRequestDisallowInterceptTouchEvent(transport)
                // M6 step 825: same aggregated
                // visibility lockdown.
                lockDownOnVisibilityAggregated(transport)
                // M6 step 826: same window
                // focus lockdown.
                lockDownOnWindowFocusChanged(transport)
                // M6 step 827: same window
                // focus dispatch lockdown.
                lockDownDispatchWindowFocusChanged(transport)
                // M6 step 828: same pending
                // input cancellation lockdown.
                lockDownOnCancelPendingInputEvents(transport)
                // M6 step 829: same screen
                // state lockdown.
                lockDownOnScreenStateChanged(transport)
                // M6 step 830: same text
                // editor check lockdown.
                lockDownOnCheckIsTextEditor(transport)
                // M6 step 831: same
                // attachment state check
                // lockdown.
                lockDownIsAttachedToWindow(transport)
                // M6 step 832: same
                // laid-out state check
                // lockdown.
                lockDownIsLaidOut(transport)
                // M6 step 833: same
                // dirty state check
                // lockdown.
                lockDownIsDirty(transport)
                // M6 step 834: same opaque
                // state check lockdown.
                lockDownIsOpaque(transport)
                // M6 step 835: same focus
                // state check lockdown.
                lockDownHasFocus(transport)
                // M6 step 836: same focused
                // state check lockdown.
                lockDownIsFocused(transport)
                // M6 step 837: same shown
                // state check lockdown.
                lockDownIsShown(transport)
                // M6 step 608: same service
                // worker lockdown (app-global,
                // idempotent).
                lockDownServiceWorker()
                var captured = false
                fun capture(candidate: String?) {
                    if (captured) return
                    captured = true
                    transport.stopLoading()
                    transport.destroy()
                    if (!current(decoder)) return
                    routeNewWindow(decoder, candidate)
                }
                // M6 step 433: the transport
                // asked for HTML5 fullscreen
                // — refused
                // (onCustomViewHidden, the
                // custom view never retained
                // or shown), and the capture
                // closes as a refusal. A
                // hide ask is a no-op:
                // nothing was ever shown.
                transport.webChromeClient =
                    object : WebChromeClient() {
                        override fun onShowCustomView(
                            view: View?,
                            callback:
                                CustomViewCallback?,
                        ) {
                            callback?.onCustomViewHidden()
                            capture(null)
                        }

                        override fun onShowCustomView(
                            view: View?,
                            requestedOrientation: Int,
                            callback:
                                CustomViewCallback?,
                        ) {
                            onShowCustomView(view, callback)
                        }

                        override fun onHideCustomView() {
                        }

                        // M6 step 436: the
                        // transport's page
                        // logged to the
                        // console. Handled
                        // here (true) at every
                        // level, so page
                        // content is never
                        // left to the
                        // platform's default
                        // logging. An ERROR
                        // closes the capture
                        // as a refusal — the
                        // same call step 435
                        // made for a
                        // main-frame HTTP
                        // error, the page
                        // itself failing —
                        // while chatter below
                        // ERROR is ignored
                        // and the capture
                        // stands. Only the
                        // level name is read;
                        // the message text,
                        // source id and line
                        // number are not.
                        // (Script is left
                        // disabled on the
                        // transport, so this
                        // is expected to be
                        // rare; if it fires,
                        // it fires handled.)
                        override fun onConsoleMessage(
                            consoleMessage: ConsoleMessage?,
                        ): Boolean {
                            if (mediaConsole(
                                    levelName =
                                        consoleMessage
                                            ?.messageLevel()
                                            ?.name,
                                    objectMedia =
                                        decoder.key !=
                                            PARCEL_MEDIA_KEY,
                                    paused = decoder.paused,
                                ) == MediaConsole.REPORTED
                            ) {
                                capture(null)
                            }
                            return true
                        }

                        // M6 step 438: the
                        // transport's page
                        // announced a title.
                        // Ignored whole: a
                        // title is not a
                        // refusal, so the
                        // capture stands (no
                        // capture(null), unlike
                        // steps 435-437), and
                        // it is not reported
                        // either — the
                        // transport is a
                        // throwaway candidate
                        // capture, not the
                        // standing page, so
                        // its title would
                        // misname the face.
                        // The title text is
                        // not read.
                        override fun onReceivedTitle(
                            view: WebView?,
                            title: String?,
                        ) {
                        }

                        // M6 step 439: the
                        // transport's page
                        // reported loading
                        // progress. Ignored
                        // whole: progress is
                        // not a refusal, so
                        // the capture stands,
                        // and it is not
                        // reported either —
                        // the transport is a
                        // throwaway candidate,
                        // not the standing
                        // page, so its
                        // progress would
                        // misstate the face.
                        override fun onProgressChanged(
                            view: WebView?,
                            newProgress: Int,
                        ) {
                        }

                        // M6 step 440: the
                        // transport's page
                        // announced an icon.
                        // Ignored whole: an
                        // icon is not a
                        // refusal, so the
                        // candidate stands,
                        // and it is not
                        // reported either —
                        // the transport is a
                        // throwaway candidate,
                        // not the standing
                        // page, so its icon
                        // would misname the
                        // face. The bitmap is
                        // not read.
                        override fun onReceivedIcon(
                            view: WebView?,
                            icon: Bitmap?,
                        ) {
                        }

                        // M6 step 441: the
                        // transport's page
                        // announced a touch-icon
                        // URL. Ignored whole: a
                        // touch icon is not a
                        // refusal, so the
                        // candidate stands, and
                        // it is not reported
                        // either — the transport
                        // is a throwaway
                        // candidate, not the
                        // standing page, so its
                        // announcement would
                        // misname the face. The
                        // URL is not read.
                        override fun onReceivedTouchIconUrl(
                            view: WebView?,
                            url: String?,
                            precomposed: Boolean,
                        ) {
                        }

                        // M6 step 442: the
                        // transport's page asked
                        // for focus. Ignored
                        // whole: asking is not a
                        // refusal, so the
                        // candidate stands, and
                        // it is not reported
                        // either — the transport
                        // is a throwaway
                        // candidate, not the
                        // standing page, so its
                        // request would misname
                        // the face. Focus is not
                        // granted.
                        override fun onRequestFocus(
                            view: WebView?,
                        ) {
                        }

                        // M6 step 447: the
                        // transport's page had
                        // a permission request
                        // canceled. Ignored
                        // whole: a canceled
                        // request is not a
                        // refusal, so the
                        // candidate stands,
                        // and it is not
                        // reported either —
                        // the transport is a
                        // throwaway candidate,
                        // not the standing
                        // page, so its request
                        // would misstate the
                        // face. The request is
                        // not read at all.
                        override fun onPermissionRequestCanceled(
                            canceled: PermissionRequest?,
                        ) {
                        }

                        // M6 step 449: the
                        // transport's page
                        // exceeded its storage
                        // quota. Ignored
                        // whole, and nothing
                        // is granted: an
                        // exceeded quota is
                        // not a refusal, so
                        // the candidate
                        // stands, and it is
                        // not reported
                        // either — the
                        // transport is a
                        // throwaway
                        // candidate, not the
                        // standing page, so
                        // its quota would
                        // misstate the face.
                        // Nothing offered
                        // here is read.
                        override fun onExceededDatabaseQuota(
                            site: String?,
                            database: String?,
                            standing: Long,
                            wanted: Long,
                            used: Long,
                            updater:
                                WebStorage.QuotaUpdater?,
                        ) {
                        }

                        // M6 step 450: the
                        // transport's page
                        // asked for a
                        // default video
                        // poster. Answered
                        // with none, and
                        // not reported
                        // either: a missing
                        // poster is not a
                        // refusal, so the
                        // candidate stands,
                        // and the transport
                        // is a throwaway
                        // candidate, not
                        // the standing
                        // page, so its ask
                        // would misstate
                        // the face.
                        override fun getDefaultVideoPoster(
                        ): Bitmap? {
                            return null
                        }

                        // M6 step 451: the
                        // transport's page
                        // asked for a video
                        // loading progress
                        // view. Answered
                        // with none, and
                        // not reported
                        // either: no view
                        // is not a refusal,
                        // so the candidate
                        // stands, and the
                        // transport is a
                        // throwaway
                        // candidate, not
                        // the standing
                        // page, so its ask
                        // would misstate
                        // the face.
                        override fun getVideoLoadingProgressView(
                        ): View? {
                            return null
                        }
                        // M6 step 452: the
                        // transport's page
                        // asked for the
                        // visited history.
                        // Left unanswered,
                        // and not reported
                        // either: no history
                        // is not a refusal,
                        // so the candidate
                        // stands, and the
                        // transport is a
                        // throwaway
                        // candidate, not
                        // the standing
                        // page, so its ask
                        // would misstate
                        // the face. The
                        // callback is not
                        // invoked and
                        // nothing is read.
                        override fun getVisitedHistory(
                            callback:
                                ValueCallback<Array<String>>?,
                        ) {
                        }
                        // M6 step 453: the
                        // transport's page
                        // script timed out.
                        // Answered false,
                        // and not reported
                        // either: false is
                        // the platform
                        // default, so the
                        // candidate stands
                        // as before, and
                        // the transport is
                        // a throwaway
                        // candidate, not
                        // the standing
                        // page, so its
                        // timeout would
                        // misstate the
                        // face. Nothing is
                        // read at all.
                        override fun onJsTimeout(): Boolean {
                            return false
                        }
                    }
                transport.webViewClient =
                    object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            capture(request?.url?.toString())
                            return true
                        }

                        @Deprecated("Deprecated in Java")
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            url: String?,
                        ): Boolean {
                            capture(url)
                            return true
                        }

                        override fun onPageStarted(
                            view: WebView?,
                            url: String?,
                            favicon: Bitmap?,
                        ) {
                            capture(url)
                        }

                        // M6 step 429: the
                        // transport's renderer
                        // died too — handled
                        // here (true) so the
                        // app is not killed
                        // with it; the capture
                        // closes as a refusal.
                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?,
                        ): Boolean {
                            capture(null)
                            return true
                        }

                        // M6 step 430: the
                        // transport's load hit
                        // a bad certificate or
                        // an auth challenge —
                        // cancelled, never
                        // proceeded past, and
                        // the capture closes
                        // as a refusal.
                        override fun onReceivedSslError(
                            view: WebView?,
                            handler: SslErrorHandler?,
                            error: SslError?,
                        ) {
                            handler?.cancel()
                            capture(null)
                        }

                        override fun onReceivedHttpAuthRequest(
                            view: WebView?,
                            handler: HttpAuthHandler?,
                            host: String?,
                            realm: String?,
                        ) {
                            handler?.cancel()
                            capture(null)
                        }

                        // M6 step 431: the
                        // transport's server
                        // asked for a client
                        // certificate —
                        // cancelled, never
                        // answered with one,
                        // and the capture
                        // closes as a refusal.
                        override fun onReceivedClientCertRequest(
                            view: WebView?,
                            request: ClientCertRequest?,
                        ) {
                            request?.cancel()
                            capture(null)
                        }

                        // M6 step 432: the
                        // transport hit a form
                        // resubmission or a Safe
                        // Browsing flag —
                        // refused (dontResend /
                        // backToSafety, never
                        // resend or proceed),
                        // and the capture
                        // closes as a refusal.
                        override fun onFormResubmission(
                            view: WebView?,
                            dontResend: Message?,
                            resend: Message?,
                        ) {
                            dontResend?.sendToTarget()
                            capture(null)
                        }

                        override fun onSafeBrowsingHit(
                            view: WebView?,
                            request: WebResourceRequest?,
                            threatType: Int,
                            callback: SafeBrowsingResponse?,
                        ) {
                            callback?.backToSafety(true)
                            capture(null)
                        }

                        // M6 step 434: the
                        // transport looped
                        // through redirects —
                        // cancelled, never
                        // continued, and the
                        // capture closes as a
                        // refusal.
                        override fun onTooManyRedirects(
                            view: WebView?,
                            cancelMsg: Message?,
                            continueMsg: Message?,
                        ) {
                            cancelMsg?.sendToTarget()
                            capture(null)
                        }

                        // M6 step 435: the
                        // transport's page
                        // answered an HTTP
                        // error status. A
                        // main-frame error
                        // closes the capture
                        // as a refusal, as the
                        // refusal family does;
                        // a subresource miss
                        // is the page's
                        // business and is
                        // ignored.
                        override fun onReceivedHttpError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            errorResponse:
                                WebResourceResponse?,
                        ) {
                            if (request?.isForMainFrame ==
                                true
                            ) {
                                capture(null)
                            }
                        }

                        // M6 step 437: the
                        // transport's page
                        // asked for an
                        // automatic login.
                        // Refused — no
                        // auto-login is
                        // attempted and no
                        // credential is
                        // supplied — and the
                        // capture closes as a
                        // refusal, the same
                        // call step 435 made
                        // for a main-frame
                        // HTTP error. The
                        // realm, account and
                        // args are not read.
                        override fun onReceivedLoginRequest(
                            view: WebView?,
                            realm: String?,
                            account: String?,
                            args: String?,
                        ) {
                            capture(null)
                        }

                        // M6 step 443: the
                        // transport's content
                        // first became visible.
                        // Ignored whole:
                        // becoming visible is
                        // not a refusal, so the
                        // candidate stands, and
                        // it is not reported
                        // either — the transport
                        // is a throwaway
                        // candidate, not the
                        // standing page, so its
                        // commit would misname
                        // the face. The address
                        // argument is not read.
                        override fun onPageCommitVisible(
                            view: WebView?,
                            url: String?,
                        ) {
                        }

                        // M6 step 444: the
                        // transport's page
                        // scale moved. Ignored
                        // whole: a scale change
                        // is not a refusal, so
                        // the candidate stands,
                        // and it is not reported
                        // either — the transport
                        // is a throwaway
                        // candidate, not the
                        // standing page, so its
                        // scale would misstate
                        // the face.
                        override fun onScaleChanged(
                            view: WebView?,
                            oldScale: Float,
                            newScale: Float,
                        ) {
                        }

                        // M6 step 445: the
                        // transport's page
                        // announced a resource
                        // load. Ignored whole:
                        // loading a resource is
                        // not a refusal, so the
                        // candidate stands, and
                        // it is not reported
                        // either — the transport
                        // is a throwaway
                        // candidate, not the
                        // standing page, so its
                        // resources would
                        // misstate the face.
                        // The address is not
                        // read at all.
                        override fun onLoadResource(
                            view: WebView?,
                            resource: String?,
                        ) {
                        }

                        // M6 step 446: the
                        // transport's page left
                        // a key unhandled.
                        // Ignored whole: an
                        // unhandled key is not
                        // a refusal, so the
                        // candidate stands, and
                        // it is not reported
                        // either — the
                        // transport is a
                        // throwaway candidate,
                        // not the standing
                        // page, so its keys
                        // would misstate the
                        // face. The event is
                        // not read at all.
                        override fun onUnhandledKeyEvent(
                            view: WebView?,
                            pressed: KeyEvent?,
                        ) {
                        }

                        // M6 step 448: the
                        // transport's page was
                        // offered a key first.
                        // Ignored whole, with
                        // the default false
                        // answer so its page
                        // still gets the key:
                        // an offered key is
                        // not a refusal, so
                        // the candidate stands,
                        // and it is not
                        // reported either —
                        // the transport is a
                        // throwaway candidate,
                        // not the standing
                        // page, so its keys
                        // would misstate the
                        // face. The event is
                        // not read at all.
                        override fun shouldOverrideKeyEvent(
                            view: WebView?,
                            offered: KeyEvent?,
                        ): Boolean {
                            return false
                        }

                        // M6 step 454: the
                        // transport's page
                        // load came up for
                        // interception.
                        // Answered null, and
                        // not reported
                        // either: null is
                        // the platform
                        // default, so the
                        // candidate stands
                        // as before, and
                        // the transport is
                        // a throwaway
                        // candidate, not
                        // the standing
                        // page, so its loads
                        // would misstate the
                        // face. The request
                        // is not read at
                        // all.
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): WebResourceResponse? {
                            return null
                        }
                    }
                // M6 step 455: the
                // transport's renderer
                // went unresponsive, or
                // came back. Neither is
                // reported: it is a
                // throwaway candidate,
                // not the standing page,
                // so its word would
                // misstate the face. The
                // renderer is not read.
                transport.setWebViewRenderProcessClient(
                    object :
                        WebViewRenderProcessClient() {
                        override fun
                            onRenderProcessUnresponsive(
                            view: WebView,
                            renderer:
                                WebViewRenderProcess?,
                        ) {
                        }

                        override fun
                            onRenderProcessResponsive(
                            view: WebView,
                            renderer:
                                WebViewRenderProcess?,
                        ) {
                        }
                    },
                )
                handler.postDelayed(
                    { capture(null) },
                    NEW_WINDOW_CAPTURE_MS,
                )
                val transportObj =
                    resultMsg.obj as WebView.WebViewTransport
                transportObj.webView = transport
                resultMsg.sendToTarget()
                return true
            }

            // M6 step 424: the standing
            // page asked to close itself.
            // It is the wearer's media
            // surface, not the page's to
            // close, so the refusal is
            // reported and nothing moves:
            // no destroy, no stop, no
            // navigation, sim never told.
            // A stale decoder's page
            // reports nothing.
            override fun onCloseWindow(
                window: WebView?,
            ) {
                if (!current(decoder)) return
                onWindowClose(
                    decoder.key,
                    decoder.key != PARCEL_MEDIA_KEY,
                    mediaWindowClose(
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    ),
                )
            }

            // M6 step 425: the standing
            // page asked for a JavaScript
            // dialog. There is no dialog
            // surface on the face, so each
            // is refused and reported and
            // the script resumes at once —
            // never the platform dialog on
            // an offscreen WebView wedging
            // the page. The message / URL /
            // default value are page
            // content and are not read. A
            // stale decoder's dialog is
            // still resolved (its script
            // must not stay suspended) but
            // reports nothing.
            override fun onJsAlert(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?,
            ): Boolean {
                result?.confirm()
                reportJsDialog(
                    decoder, MediaJsDialogKind.ALERT,
                )
                return true
            }

            override fun onJsConfirm(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?,
            ): Boolean {
                result?.cancel()
                reportJsDialog(
                    decoder, MediaJsDialogKind.CONFIRM,
                )
                return true
            }

            override fun onJsPrompt(
                view: WebView?,
                url: String?,
                message: String?,
                defaultValue: String?,
                result: JsPromptResult?,
            ): Boolean {
                result?.cancel()
                reportJsDialog(
                    decoder, MediaJsDialogKind.PROMPT,
                )
                return true
            }

            // M6 step 426: the standing
            // page asked for a permission
            // (camera / microphone /
            // protected media / MIDI) or
            // the wearer's location. The
            // wearer's sensors are never
            // handed to a media-prim page
            // and no grant path exists, so
            // each ask is refused at once
            // and reported by coarse kind
            // only — the origin is never
            // read for display or logging
            // (the geolocation callback
            // gets it back only because
            // the platform API requires
            // the same string). A stale
            // decoder's ask is still
            // refused but reports nothing.
            override fun onPermissionRequest(
                request: PermissionRequest?,
            ) {
                val kind = mediaPermissionKind(
                    request?.resources?.toList()
                        ?: emptyList(),
                )
                request?.deny()
                reportPermission(decoder, kind)
            }

            // M6 step 447: this page's
            // permission request was
            // canceled. Only the first
            // present request from a
            // current decoder reports —
            // the platform may fire per
            // canceled request, so
            // repeats, an absent request,
            // and a stale decoder's
            // request report nothing. The
            // decoder is not stopped
            // either way: a canceled
            // request is information, not
            // a refusal, step 426's
            // refusal of each ask stands
            // unchanged, and transport
            // death stays with
            // onReceivedError. Only the
            // request's presence is read;
            // its origin and resources
            // are never retained or
            // shown, and nothing is
            // answered on it — the
            // platform has already
            // canceled it.
            override fun onPermissionRequestCanceled(
                canceled: PermissionRequest?,
            ) {
                if (!current(decoder)) return
                val decision =
                    mediaPermissionCanceled(
                        requestPresent =
                            canceled != null,
                        alreadyReported =
                            decoder.permissionCanceledReported,
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    )
                if (decision ==
                    MediaPermissionCanceled.REPORTED
                ) {
                    decoder.permissionCanceledReported =
                        true
                    onPermissionCanceled(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?,
            ) {
                callback?.invoke(origin, false, false)
                reportPermission(
                    decoder,
                    MediaPermissionKind.GEOLOCATION,
                )
            }

            // M6 step 427: the standing
            // page asked for a file
            // chooser (`<input type=file>`).
            // There is no picker on the
            // face and the wearer's files
            // are never handed to a
            // media-prim page, so the ask
            // is refused (false — the
            // platform cancels the ask,
            // no file is delivered) and
            // reported. The callback and
            // the chooser params (accepted
            // types, capture hint) are
            // page content and are not
            // read. A stale decoder's ask
            // is still refused but reports
            // nothing.
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback:
                    ValueCallback<Array<Uri>>?,
                fileChooserParams:
                    WebChromeClient.FileChooserParams?,
            ): Boolean {
                reportFileChooser(decoder)
                return false
            }

            // M6 step 428: the standing
            // page's beforeunload guard
            // fired on a navigation or
            // unload attempt. The media is
            // the wearer's to navigate, not
            // the page's to hold, so the
            // guard is refused: the result
            // is confirmed (the unload /
            // navigation proceeds), true
            // is returned (handled here,
            // never the platform dialog),
            // and the attempt is reported.
            // The URL and message are page
            // content and are not read. A
            // stale decoder's guard is
            // still confirmed — its script
            // must not stay suspended —
            // but reports nothing.
            override fun onJsBeforeUnload(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?,
            ): Boolean {
                result?.confirm()
                reportBeforeUnload(decoder)
                return true
            }

            // M6 step 433: the standing
            // page asked for HTML5
            // fullscreen
            // (requestFullscreen / video
            // fullscreen). The prim face
            // IS the surface — there is
            // no window to hand a custom
            // view to — so the ask is
            // refused, always:
            // onCustomViewHidden is
            // invoked first and the
            // custom view is never
            // retained or shown. A
            // current decoder reports; a
            // stale decoder's ask is
            // still refused but reports
            // nothing. The URL is not
            // read. The orientation
            // overload delegates so the
            // refusal and report happen
            // exactly once either way
            // the platform calls in.
            override fun onShowCustomView(
                view: View?,
                callback: CustomViewCallback?,
            ) {
                callback?.onCustomViewHidden()
                if (!current(decoder)) return
                onFullscreen(
                    decoder.key,
                    decoder.key != PARCEL_MEDIA_KEY,
                    mediaFullscreen(
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    ),
                )
            }

            override fun onShowCustomView(
                view: View?,
                requestedOrientation: Int,
                callback: CustomViewCallback?,
            ) {
                onShowCustomView(view, callback)
            }

            // M6 step 433: a hide ask
            // after a refused show.
            // Nothing was ever shown or
            // retained, so there is
            // nothing to remove and no
            // second report — a no-op,
            // consistent with the
            // refusal.
            override fun onHideCustomView() {
            }

            // M6 step 436: the standing
            // page logged to the console.
            // Handled here (true) at
            // every level, so page
            // content is never left to
            // the platform's default
            // logging. Only the ERROR
            // level on a current decoder
            // reports; chatter below
            // ERROR, and a stale
            // decoder's error, report
            // nothing. The decoder is
            // not stopped either way — a
            // script error does not end
            // the page, and transport
            // death stays with
            // onReceivedError. Only the
            // level name is read; the
            // message text, source id
            // and line number are not.
            override fun onConsoleMessage(
                consoleMessage: ConsoleMessage?,
            ): Boolean {
                if (current(decoder)) {
                    val decision = mediaConsole(
                        levelName = consoleMessage
                            ?.messageLevel()?.name,
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    )
                    if (decision ==
                        MediaConsole.REPORTED
                    ) {
                        onConsoleError(
                            decoder.key,
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                            decision,
                        )
                    }
                }
                return true
            }

            // M6 step 438: the standing
            // page announced its title.
            // A non-blank title on a
            // current decoder reports,
            // sanitised for the status
            // line; a blank or absent
            // title, and a stale
            // decoder's title, report
            // nothing. The decoder is
            // not stopped either way — a
            // title is information, not
            // a refusal, and transport
            // death stays with
            // onReceivedError. The title
            // is page content for the
            // wearer's own status line
            // only: never logged, never
            // sent to the grid.
            override fun onReceivedTitle(
                view: WebView?,
                title: String?,
            ) {
                if (!current(decoder)) return
                val decision = mediaTitle(
                    rawTitle = title,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaTitle.REPORTED
                ) {
                    onTitle(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        mediaTitleText(title),
                        decision,
                    )
                }
            }

            // M6 step 439: the standing
            // page's loading progress
            // moved. Only a bucket
            // different from the one last
            // reported for this decoder
            // reports — repeats inside a
            // bucket, an invalid value,
            // and a stale decoder's
            // progress report nothing,
            // while a drop back to a
            // lower bucket on a fresh
            // load reports again. The
            // decoder is not stopped
            // either way: progress is
            // information, not a
            // refusal, and transport
            // death stays with
            // onReceivedError. Only the
            // numeric progress is read.
            override fun onProgressChanged(
                view: WebView?,
                newProgress: Int,
            ) {
                if (!current(decoder)) return
                val bucket =
                    mediaProgressBucket(newProgress)
                val decision = mediaProgress(
                    progress = newProgress,
                    lastReportedBucket =
                        decoder.lastProgressBucket,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaProgress.REPORTED &&
                    bucket != null
                ) {
                    decoder.lastProgressBucket =
                        bucket
                    onProgress(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        bucket,
                        decision,
                    )
                }
            }

            // M6 step 440: the standing
            // page announced its icon.
            // Only the first usable icon
            // on a current decoder
            // reports, and only its
            // dimensions — the bitmap is
            // page content with no VR
            // surface to show on, so it
            // is never retained, shown
            // or logged. Repeats, a
            // degenerate icon, and a
            // stale decoder's icon report
            // nothing. The decoder is
            // not stopped either way: an
            // icon is information, not a
            // refusal, and transport
            // death stays with
            // onReceivedError.
            override fun onReceivedIcon(
                view: WebView?,
                icon: Bitmap?,
            ) {
                if (!current(decoder)) return
                val width = icon?.width ?: 0
                val height = icon?.height ?: 0
                val decision = mediaIcon(
                    width = width,
                    height = height,
                    alreadyReported =
                        decoder.iconReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaIcon.REPORTED
                ) {
                    decoder.iconReported = true
                    onIcon(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        width,
                        height,
                        decision,
                    )
                }
            }

            // M6 step 441: the standing
            // page announced a touch-icon
            // URL. Only the first non-blank
            // announcement on a current
            // decoder reports, and only
            // that it happened plus the
            // precomposed flag — the URL is
            // page content with no VR
            // surface to show on, so it is
            // never retained, shown, logged
            // or fetched; only its
            // non-blankness is read.
            // Repeats, a blank URL, and a
            // stale decoder's announcement
            // report nothing. The decoder
            // is not stopped either way: a
            // touch icon is information,
            // not a refusal, and transport
            // death stays with
            // onReceivedError.
            override fun onReceivedTouchIconUrl(
                view: WebView?,
                url: String?,
                precomposed: Boolean,
            ) {
                if (!current(decoder)) return
                val decision = mediaTouchIconUrl(
                    hasUrl = !url.isNullOrBlank(),
                    alreadyReported =
                        decoder.touchIconReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaTouchIconUrl.REPORTED
                ) {
                    decoder.touchIconReported = true
                    onTouchIconUrl(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        precomposed,
                        decision,
                    )
                }
            }
            // M6 step 442: the standing
            // page asked for focus
            // (autofocus or a script call).
            // Only the first request on a
            // current decoder reports, and
            // only that it happened: focus
            // is NOT granted — the VR face
            // has no focus surface to hand
            // over, and granting it is a
            // deliberate future decision,
            // not a default — so no
            // requestFocus call stands
            // here. Repeats and a stale
            // decoder's request report
            // nothing. The decoder is not
            // stopped either way: asking
            // is information, not a
            // refusal, and transport death
            // stays with onReceivedError.
            override fun onRequestFocus(
                view: WebView?,
            ) {
                if (!current(decoder)) return
                val decision = mediaFocusRequest(
                    alreadyReported =
                        decoder.focusReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaFocusRequest.REPORTED
                ) {
                    decoder.focusReported = true
                    onFocusRequest(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }

            // M6 step 449: this page's
            // storage quota was
            // exceeded. Only the first
            // present updater from a
            // current decoder reports —
            // the platform may fire per
            // exceeded request, so
            // repeats, an absent
            // updater, and a stale
            // decoder's event report
            // nothing. Nothing is
            // granted either way: the
            // updater is never called,
            // exactly the platform
            // default, so storage does
            // not change. The decoder
            // is not stopped either:
            // an exceeded quota is
            // information, not a
            // refusal, and transport
            // death stays with
            // onReceivedError. Only
            // the updater's presence
            // is read; the site,
            // database and sizes are
            // never retained or shown.
            override fun onExceededDatabaseQuota(
                site: String?,
                database: String?,
                standing: Long,
                wanted: Long,
                used: Long,
                updater: WebStorage.QuotaUpdater?,
            ) {
                if (!current(decoder)) return
                val decision = mediaQuotaExceeded(
                    updaterPresent = updater != null,
                    alreadyReported =
                        decoder.quotaExceededReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaQuotaExceeded.REPORTED
                ) {
                    decoder.quotaExceededReported =
                        true
                    onQuotaExceeded(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }

            // M6 step 450: this page
            // asked for a default
            // video poster. Only the
            // first ask from a
            // current decoder
            // reports — the platform
            // may ask per video
            // element, so repeats
            // and a stale decoder's
            // ask report nothing.
            // None is supplied
            // either way: null,
            // exactly the platform
            // default, so what the
            // page shows does not
            // change. The decoder is
            // not stopped either: a
            // missing poster is
            // information, not a
            // refusal, and transport
            // death stays with
            // onReceivedError. The
            // getter takes no
            // argument, so nothing
            // about the video is
            // ever retained or
            // shown.
            override fun getDefaultVideoPoster(
            ): Bitmap? {
                if (current(decoder)) {
                    val decision =
                        mediaVideoPoster(
                            alreadyReported =
                                decoder
                                    .videoPosterReported,
                            objectMedia =
                                decoder.key !=
                                    PARCEL_MEDIA_KEY,
                            paused =
                                decoder.paused,
                        )
                    if (decision ==
                        MediaVideoPoster.REPORTED
                    ) {
                        decoder
                            .videoPosterReported =
                            true
                        onVideoPoster(
                            decoder.key,
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                            decision,
                        )
                    }
                }
                return null
            }

            // M6 step 451: this page
            // asked for a video
            // loading progress view.
            // Only the first ask from
            // a current decoder
            // reports — the platform
            // may ask per video
            // element, so repeats and
            // a stale decoder's ask
            // report nothing. None is
            // supplied either way:
            // null, exactly the
            // platform default, so
            // what the page shows
            // does not change. The
            // decoder is not stopped
            // either: no progress
            // view is information,
            // not a refusal, and
            // transport death stays
            // with onReceivedError.
            // The getter takes no
            // argument, so nothing
            // about the video is ever
            // retained or shown.
            override fun getVideoLoadingProgressView(
            ): View? {
                if (current(decoder)) {
                    val decision =
                        mediaVideoProgress(
                            alreadyReported =
                                decoder
                                    .videoProgressReported,
                            objectMedia =
                                decoder.key !=
                                    PARCEL_MEDIA_KEY,
                            paused =
                                decoder.paused,
                        )
                    if (decision ==
                        MediaVideoProgress.REPORTED
                    ) {
                        decoder
                            .videoProgressReported =
                            true
                        onVideoProgress(
                            decoder.key,
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                            decision,
                        )
                    }
                }
                return null
            }

            // M6 step 452: this page
            // asked for the visited
            // history. Only the first
            // ask from a current
            // decoder reports, and
            // only when a callback
            // stands to answer;
            // repeats, an absent
            // callback and a stale
            // decoder's ask report
            // nothing, and an absent
            // callback does not spend
            // the first report. The
            // callback is not invoked
            // either way: exactly the
            // platform default, no
            // history supplied, so
            // what the page shows
            // does not change. The
            // decoder is not stopped
            // either: an unanswered
            // ask is information, not
            // a refusal, and
            // transport death stays
            // with onReceivedError.
            // Only the callback's
            // presence is read; no
            // URL is ever retained
            // or shown.
            override fun getVisitedHistory(
                callback:
                    ValueCallback<Array<String>>?,
            ) {
                if (current(decoder)) {
                    val decision =
                        mediaVisitedHistory(
                            callbackPresent =
                                callback != null,
                            alreadyReported =
                                decoder
                                    .visitedHistoryReported,
                            objectMedia =
                                decoder.key !=
                                    PARCEL_MEDIA_KEY,
                            paused =
                                decoder.paused,
                        )
                    if (decision ==
                        MediaVisitedHistory.REPORTED
                    ) {
                        decoder
                            .visitedHistoryReported =
                            true
                        onVisitedHistory(
                            decoder.key,
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                            decision,
                        )
                    }
                }
            }

            // M6 step 453: this page's
            // script timed out. Only
            // the first timeout from a
            // current decoder reports;
            // repeats and a stale
            // decoder's timeout report
            // nothing. The answer is
            // false either way:
            // exactly the platform
            // default, the script is
            // interrupted as before,
            // so what the page does
            // does not change. The
            // decoder is not stopped
            // either: a timeout is
            // information, not a
            // refusal, and transport
            // death stays with
            // onReceivedError. The
            // callback takes no
            // argument; nothing is
            // ever retained or shown.
            override fun onJsTimeout(): Boolean {
                if (current(decoder)) {
                    val decision =
                        mediaJsTimeout(
                            alreadyReported =
                                decoder
                                    .jsTimeoutReported,
                            objectMedia =
                                decoder.key !=
                                    PARCEL_MEDIA_KEY,
                            paused =
                                decoder.paused,
                        )
                    if (decision ==
                        MediaJsTimeout.REPORTED
                    ) {
                        decoder
                            .jsTimeoutReported =
                            true
                        onJsTimeout(
                            decoder.key,
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                            decision,
                        )
                    }
                }
                return false
            }
        }
        // M6 step 420: a download the page
        // offers (attachment disposition,
        // unrenderable type, blob/data)
        // is refused and reported, never
        // silently dropped and never
        // written to the headset. A stale
        // decoder reports nothing. The
        // user agent / disposition / MIME
        // type / length the platform
        // offers are user content and are
        // not read, shown or logged.
        webView.setDownloadListener { url, _, _, _, _ ->
            if (!current(decoder)) return@setDownloadListener
            // Classify here so a candidate
            // this shell would block whole
            // is still only a report: the
            // listener itself downloads
            // nothing either way.
            mediaDownloadRefusal(url)
            onDownload(
                decoder.key,
                decoder.key != PARCEL_MEDIA_KEY,
                url,
            )
        }
        webView.webViewClient = object : WebViewClient() {
            // M6 step 418: a main-frame
            // navigation to a different
            // document never loads here
            // ungated — it reports to the
            // session (whitelist / perms /
            // bounce / POST, step 406) and
            // the reconcile replaces this
            // decoder if the impl moved.
            // Subframes, the parcel page, an
            // exact reload and fragment-only
            // moves load as before; other
            // schemes and a paused page's
            // move are blocked whole. A
            // stale decoder's page loads
            // nothing.
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                if (!current(decoder)) return true
                return pageNavigationIntercept(
                    decoder,
                    request?.url?.toString(),
                    request?.isForMainFrame == true,
                )
            }

            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                url: String?,
            ): Boolean {
                if (!current(decoder)) return true
                return pageNavigationIntercept(
                    decoder, url, isMainFrame = true,
                )
            }

            override fun onPageStarted(
                view: WebView?,
                url: String?,
                favicon: Bitmap?,
            ) {
                if (!current(decoder)) return
                // A new load is not the page
                // that finished: capture stops
                // until this one finishes, so
                // no frame of a page the impl
                // is not on submits under the
                // standing URL.
                decoder.pageFinished = false
                // A navigation the intercept
                // cannot see (a POST form —
                // the platform does not offer
                // it to shouldOverrideUrlLoading
                // — or a redirect it let
                // through) still reports here
                // and stops, the same gate.
                when (mediaPageNavigation(
                    decoder.url, url,
                    isMainFrame = true,
                    objectMedia =
                        decoder.key != PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )) {
                    MediaPageNavigation.REPORT_TO_SESSION -> {
                        view?.stopLoading()
                        onPageNavigation(
                            decoder.key, decoder.url, url!!,
                        )
                    }
                    MediaPageNavigation.BLOCK -> {
                        // Only an http/https move
                        // is stopped here (the
                        // paused page's escape): a
                        // blank/about: start is the
                        // WebView's own initial
                        // page, and stopping it
                        // could cancel the load
                        // this decoder was ordered
                        // to make. Its finish never
                        // arms capture (below).
                        val scheme = url
                            ?.substringBefore(':')
                            ?.lowercase()
                        if (scheme == "http" ||
                            scheme == "https"
                        ) {
                            view?.stopLoading()
                        }
                    }
                    MediaPageNavigation.LET_PAGE_LOAD -> Unit
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (!current(decoder)) return
                // Only the standing document's
                // finish arms capture: a page
                // that escaped to a different
                // document and finished anyway
                // must not submit its frames
                // under the standing URL.
                if (mediaPageNavigation(
                        decoder.url, url,
                        isMainFrame = true,
                        objectMedia =
                            decoder.key != PARCEL_MEDIA_KEY,
                        paused = false,
                    ) != MediaPageNavigation.LET_PAGE_LOAD
                ) {
                    return
                }
                decoder.pageFinished = true
                postCapture(decoder)
                // The finished page's history
                // stands now (M6 step 422).
                reportHistory(decoder)
            }

            override fun doUpdateVisitedHistory(
                view: WebView?,
                url: String?,
                isReload: Boolean,
            ) {
                if (!current(decoder)) return
                // Fragment moves and in-place
                // loads move the list without
                // a page finish (M6 step 422).
                if (decoder.pageFinished) {
                    reportHistory(decoder)
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                // Only the main frame's failure is
                // the decoder's death; a subresource
                // miss is the page's business.
                if (request?.isForMainFrame != true) return
                fail(decoder)
            }

            // M6 step 430: the page's TLS
            // certificate failed validation.
            // The load is cancelled, always —
            // proceed is never called — and
            // a current decoder reports the
            // coarse kind; a stale decoder's
            // load is still cancelled but
            // reports nothing. The URL, host
            // and certificate are not read.
            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?,
            ) {
                handler?.cancel()
                if (!current(decoder)) return
                val kind = mediaSslErrorKind(
                    error?.primaryError ?: -1,
                )
                onSslError(
                    decoder.key,
                    decoder.key != PARCEL_MEDIA_KEY,
                    kind,
                    mediaSslError(
                        kind = kind,
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    ),
                )
            }

            // M6 step 430: the page answered
            // an HTTP authentication
            // challenge. The challenge is
            // cancelled, always — no
            // credential is ever supplied —
            // and a current decoder reports;
            // a stale decoder's challenge is
            // still cancelled but reports
            // nothing. The host and realm
            // are not read.
            override fun onReceivedHttpAuthRequest(
                view: WebView?,
                handler: HttpAuthHandler?,
                host: String?,
                realm: String?,
            ) {
                handler?.cancel()
                if (!current(decoder)) return
                onHttpAuth(
                    decoder.key,
                    decoder.key != PARCEL_MEDIA_KEY,
                    mediaHttpAuth(
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    ),
                )
            }

            // M6 step 431: the page's server
            // asked for a client certificate
            // (mutual TLS). The request is
            // cancelled, always — no
            // certificate is ever presented —
            // and a current decoder reports;
            // a stale decoder's request is
            // still cancelled but reports
            // nothing. The host, port, key
            // types and issuers are not read.
            override fun onReceivedClientCertRequest(
                view: WebView?,
                request: ClientCertRequest?,
            ) {
                request?.cancel()
                if (!current(decoder)) return
                onClientCert(
                    decoder.key,
                    decoder.key != PARCEL_MEDIA_KEY,
                    mediaClientCert(
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    ),
                )
            }

            // M6 step 432: a history move
            // landed on a POST result. The
            // form data is never resent —
            // dontResend, always — and a
            // current decoder reports; a
            // stale decoder's ask is still
            // refused but reports nothing.
            // The URL and form data are
            // not read.
            override fun onFormResubmission(
                view: WebView?,
                dontResend: Message?,
                resend: Message?,
            ) {
                dontResend?.sendToTarget()
                if (!current(decoder)) return
                onFormResubmission(
                    decoder.key,
                    decoder.key != PARCEL_MEDIA_KEY,
                    mediaFormResubmission(
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    ),
                )
            }

            // M6 step 432: Safe Browsing
            // flagged the page. Refused,
            // always — backToSafety, never
            // proceed and never the
            // platform interstitial — and
            // a current decoder reports
            // the coarse kind; a stale
            // decoder's hit is still
            // refused but reports nothing.
            // The URL is not read.
            override fun onSafeBrowsingHit(
                view: WebView?,
                request: WebResourceRequest?,
                threatType: Int,
                callback: SafeBrowsingResponse?,
            ) {
                callback?.backToSafety(true)
                if (!current(decoder)) return
                val kind =
                    mediaSafeBrowsingKind(threatType)
                onSafeBrowsing(
                    decoder.key,
                    decoder.key != PARCEL_MEDIA_KEY,
                    kind,
                    mediaSafeBrowsing(
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                        kind = kind,
                    ),
                )
            }

            // M6 step 434: the page looped
            // through redirects past the
            // platform limit. The loop is
            // refused, always — the cancel
            // message is sent and the
            // continue message never is —
            // and a current decoder
            // reports; a stale decoder's
            // loop is still cancelled but
            // reports nothing. The URL is
            // not read.
            override fun onTooManyRedirects(
                view: WebView?,
                cancelMsg: Message?,
                continueMsg: Message?,
            ) {
                cancelMsg?.sendToTarget()
                if (!current(decoder)) return
                onRedirectLoop(
                    decoder.key,
                    decoder.key != PARCEL_MEDIA_KEY,
                    mediaRedirectLoop(
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    ),
                )
            }

            // M6 step 435: the page answered
            // with an HTTP error status. A
            // main-frame 4xx/5xx on a
            // current decoder reports; a
            // subresource miss, a non-error
            // code, or a stale decoder
            // reports nothing. The decoder
            // is not stopped either way —
            // the error body renders as
            // the platform gives it, and
            // transport death stays with
            // onReceivedError. Only the
            // main-frame word and the
            // numeric status code are
            // read; the URL, reason
            // phrase, headers and body
            // are not.
            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?,
            ) {
                if (!current(decoder)) return
                val statusCode =
                    errorResponse?.statusCode ?: 0
                val decision = mediaHttpError(
                    statusCode = statusCode,
                    isMainFrame =
                        request?.isForMainFrame == true,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision !=
                    MediaHttpError.REPORTED
                ) {
                    return
                }
                onHttpError(
                    decoder.key,
                    decoder.key != PARCEL_MEDIA_KEY,
                    statusCode,
                    decision,
                )
            }

            // M6 step 437: the page asked
            // the platform to log it in
            // automatically. Refused,
            // always — no auto-login is
            // attempted and no credential
            // is supplied, where the
            // platform default could try
            // the device account store —
            // and a current decoder
            // reports; a stale decoder's
            // request reports nothing.
            // The decoder is not stopped
            // either way: the page
            // continues unauthenticated,
            // and transport death stays
            // with onReceivedError. The
            // realm, account and args are
            // not read.
            override fun onReceivedLoginRequest(
                view: WebView?,
                realm: String?,
                account: String?,
                args: String?,
            ) {
                if (!current(decoder)) return
                onLoginRequest(
                    decoder.key,
                    decoder.key != PARCEL_MEDIA_KEY,
                    mediaLoginRequest(
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    ),
                )
            }

            // M6 step 448: the platform
            // offered this page's key to
            // the host first. Only the
            // first present event from a
            // current decoder reports —
            // the platform may fire per
            // key press, so repeats, an
            // absent event, and a stale
            // decoder's event report
            // nothing. The answer is
            // always the default false,
            // stale or not, so the page
            // still gets the key exactly
            // as before this step; the
            // host handles nothing here.
            // The decoder is not stopped
            // either way: an offered key
            // is information, not a
            // refusal, and transport
            // death stays with
            // onReceivedError. Only the
            // event's presence is read;
            // which key it was is never
            // retained or shown.
            override fun shouldOverrideKeyEvent(
                view: WebView?,
                offered: KeyEvent?,
            ): Boolean {
                if (current(decoder)) {
                    val decision = mediaKeyOverride(
                        eventPresent = offered != null,
                        alreadyReported =
                            decoder.keyOverrideReported,
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    )
                    if (decision ==
                        MediaKeyOverride.REPORTED
                    ) {
                        decoder.keyOverrideReported =
                            true
                        onKeyOverride(
                            decoder.key,
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                            decision,
                        )
                    }
                }
                return false
            }

            // M6 step 429: the page's
            // renderer process crashed or
            // was killed by the system.
            // Returning true handles it
            // here — the platform default
            // (false) kills the whole app
            // process. A current decoder
            // reports, then retires
            // through fail() (teardown
            // destroys the dead WebView,
            // onFailure's bounded retry
            // decides what stands next);
            // a stale decoder's WebView is
            // destroyed and reports
            // nothing. The dead WebView is
            // never used again either way.
            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
            ): Boolean {
                if (current(decoder)) {
                    onRendererGone(
                        decoder.key,
                        decoder.key != PARCEL_MEDIA_KEY,
                        mediaRendererGone(
                            detail?.didCrash() == true,
                        ),
                    )
                    fail(decoder)
                } else {
                    runCatching { view?.destroy() }
                }
                return true
            }

            // M6 step 443: this navigation's
            // content first became visible
            // on the face. Only the first
            // commit on a current decoder
            // reports, and only that it
            // happened: the address argument
            // is never read, retained or
            // logged, so the line can name
            // the face and nothing about
            // where the page came from.
            // Repeats and a stale decoder's
            // commit report nothing. The
            // decoder is not stopped either
            // way: becoming visible is
            // information, not a refusal,
            // and transport death stays
            // with onReceivedError.
            override fun onPageCommitVisible(
                view: WebView?,
                url: String?,
            ) {
                if (!current(decoder)) return
                val decision =
                    mediaPageCommitVisible(
                        alreadyReported =
                            decoder.pageVisibleReported,
                        objectMedia =
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                        paused = decoder.paused,
                    )
                if (decision ==
                    MediaPageCommitVisible.REPORTED
                ) {
                    decoder.pageVisibleReported = true
                    onPageVisible(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }

            // M6 step 444: this page's
            // scale moved. Only a rounded
            // percent different from the
            // one last reported for a
            // current decoder reports —
            // repeats, sub-percent jitter,
            // an invalid value, and a stale
            // decoder's change report
            // nothing. The decoder is not
            // stopped either way: a scale
            // change is information, not a
            // refusal, and transport death
            // stays with onReceivedError.
            // Only the numeric new scale
            // is read; the old scale is
            // not, because the percent
            // last reported is the honest
            // comparison.
            override fun onScaleChanged(
                view: WebView?,
                oldScale: Float,
                newScale: Float,
            ) {
                if (!current(decoder)) return
                val percent =
                    mediaScalePercent(newScale)
                val decision = mediaScaleChange(
                    newScale = newScale,
                    lastReportedPercent =
                        decoder.lastScalePercent,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaScaleChange.REPORTED &&
                    percent != null
                ) {
                    decoder.lastScalePercent =
                        percent
                    onScaleChange(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        newScale,
                        decision,
                    )
                }
            }

            // M6 step 445: this page
            // announced a resource load.
            // Only the first non-blank
            // announcement from a current
            // decoder reports — the
            // platform fires per
            // subresource, so repeats, a
            // blank announcement, and a
            // stale decoder's announcement
            // report nothing. The decoder
            // is not stopped either way:
            // loading a resource is
            // information, not a refusal,
            // and transport death stays
            // with onReceivedError. Only
            // the announcement's
            // non-blankness is read; the
            // address text is never
            // retained, shown, logged or
            // fetched.
            override fun onLoadResource(
                view: WebView?,
                resource: String?,
            ) {
                if (!current(decoder)) return
                val decision = mediaResourceLoad(
                    resourcePresent =
                        resource?.isNotBlank() == true,
                    alreadyReported =
                        decoder.resourceLoadReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaResourceLoad.REPORTED
                ) {
                    decoder.resourceLoadReported =
                        true
                    onResourceLoad(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }

            // M6 step 446: this page
            // left a key unhandled. Only
            // the first present event
            // from a current decoder
            // reports — the platform may
            // fire per key press, so
            // repeats, an absent event,
            // and a stale decoder's event
            // report nothing. The decoder
            // is not stopped either way:
            // an unhandled key is
            // information, not a refusal,
            // and transport death stays
            // with onReceivedError. Only
            // the event's presence is
            // read; which key it was is
            // never retained or shown.
            override fun onUnhandledKeyEvent(
                view: WebView?,
                pressed: KeyEvent?,
            ) {
                if (!current(decoder)) return
                val decision = mediaUnhandledKey(
                    eventPresent = pressed != null,
                    alreadyReported =
                        decoder.unhandledKeyReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaUnhandledKey.REPORTED
                ) {
                    decoder.unhandledKeyReported =
                        true
                    onUnhandledKey(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }

            // M6 step 454: this page's
            // load was offered for
            // interception. Only the
            // first present request
            // from this decoder reports
            // — the platform asks for
            // every load, so repeats
            // and an absent request
            // report nothing. The
            // answer is null either
            // way: exactly the platform
            // default, the load
            // proceeds as before, so
            // what the page gets does
            // not change. The decoder
            // is not stopped either:
            // an offered load is
            // information, not a
            // refusal, and transport
            // death stays with
            // onReceivedError. Only the
            // request's presence is
            // read; its address, method
            // and headers are never
            // retained or shown. The
            // platform asks off the
            // main thread, possibly for
            // many loads at once, so
            // the first report is
            // claimed under the
            // decoder's lock and the
            // report itself is posted
            // back to the main thread,
            // where a decoder replaced
            // meanwhile reports
            // nothing.
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
            ): WebResourceResponse? {
                val decision =
                    synchronized(decoder) {
                        val claimed =
                            mediaInterceptRequest(
                                requestPresent =
                                    request != null,
                                alreadyReported =
                                    decoder
                                        .interceptRequestReported,
                                objectMedia =
                                    decoder.key !=
                                        PARCEL_MEDIA_KEY,
                                paused =
                                    decoder.paused,
                            )
                        if (claimed ==
                            MediaInterceptRequest
                                .REPORTED
                        ) {
                            decoder
                                .interceptRequestReported =
                                true
                        }
                        claimed
                    }
                if (decision ==
                    MediaInterceptRequest.REPORTED
                ) {
                    handler.post {
                        if (current(decoder)) {
                            onInterceptRequest(
                                decoder.key,
                                decoder.key !=
                                    PARCEL_MEDIA_KEY,
                                decision,
                            )
                        }
                    }
                }
                return null
            }

        }
        // M6 step 455: this page's
        // renderer went unresponsive.
        // Only the first call from
        // this decoder reports — the
        // platform repeats the call
        // while the renderer stays
        // unresponsive, so repeats
        // report nothing. Nothing is
        // decided here: the renderer
        // is not ended and not read,
        // and the decoder stands as
        // before, free to become
        // responsive again; that
        // coming-back call is not
        // reported either. A stale
        // decoder reports nothing.
        webView.setWebViewRenderProcessClient(
            object : WebViewRenderProcessClient() {
                override fun
                    onRenderProcessUnresponsive(
                    view: WebView,
                    renderer: WebViewRenderProcess?,
                ) {
                    if (!current(decoder)) return
                    val decision =
                        mediaRenderUnresponsive(
                            alreadyReported =
                                decoder
                                    .renderUnresponsiveReported,
                            objectMedia =
                                decoder.key !=
                                    PARCEL_MEDIA_KEY,
                            paused = decoder.paused,
                        )
                    if (decision ==
                        MediaRenderUnresponsive.REPORTED
                    ) {
                        decoder
                            .renderUnresponsiveReported =
                            true
                        onRenderUnresponsive(
                            decoder.key,
                            decoder.key !=
                                PARCEL_MEDIA_KEY,
                            decision,
                        )
                    }
                }

                override fun
                    onRenderProcessResponsive(
                    view: WebView,
                    renderer: WebViewRenderProcess?,
                ) {
                }
            },
        )
        // Offscreen: measured/laid out at the
        // texture size, never attached. Draw
        // captures what layout produced.
        webView.measure(
            View.MeasureSpec.makeMeasureSpec(
                command.textureWidth, View.MeasureSpec.EXACTLY,
            ),
            View.MeasureSpec.makeMeasureSpec(
                command.textureHeight, View.MeasureSpec.EXACTLY,
            ),
        )
        webView.layout(
            0, 0, command.textureWidth, command.textureHeight,
        )
        if (mediaDecoderEffectivelyPaused(
                decoder.paused, decoder.gatePaused,
            )
        ) {
            webView.onPause()
        }
        webView.loadUrl(command.url)
    }

    /**
     * Report one refused JavaScript
     * dialog (M6 step 425), current
     * decoders only. The refusal answer
     * itself is given by the chrome
     * client's overrides before this
     * runs, so the script resumes even
     * for a stale decoder.
     */
    private fun reportJsDialog(
        decoder: WebStanding,
        kind: MediaJsDialogKind,
    ) {
        if (!current(decoder)) return
        onJsDialog(
            decoder.key,
            decoder.key != PARCEL_MEDIA_KEY,
            kind,
            mediaJsDialog(
                kind = kind,
                objectMedia =
                    decoder.key != PARCEL_MEDIA_KEY,
                paused = decoder.paused,
            ),
        )
    }

    /**
     * Report one refused permission
     * request (M6 step 426), current
     * decoders only. The refusal itself
     * is given by the chrome client's
     * overrides before this runs, so
     * nothing is granted even for a
     * stale decoder.
     */
    private fun reportPermission(
        decoder: WebStanding,
        kind: MediaPermissionKind,
    ) {
        if (!current(decoder)) return
        onPermissionRequest(
            decoder.key,
            decoder.key != PARCEL_MEDIA_KEY,
            kind,
            mediaPermission(
                kind = kind,
                objectMedia =
                    decoder.key != PARCEL_MEDIA_KEY,
                paused = decoder.paused,
            ),
        )
    }

    /**
     * Report one refused file chooser
     * (M6 step 427), current decoders
     * only. The refusal itself is the
     * chrome client's false return, so
     * no file is delivered even for a
     * stale decoder.
     */
    private fun reportFileChooser(
        decoder: WebStanding,
    ) {
        if (!current(decoder)) return
        onFileChooser(
            decoder.key,
            decoder.key != PARCEL_MEDIA_KEY,
            mediaFileChooser(
                objectMedia =
                    decoder.key != PARCEL_MEDIA_KEY,
                paused = decoder.paused,
            ),
        )
    }

    /**
     * Report one refused beforeunload
     * guard (M6 step 428), current
     * decoders only. The refusal itself
     * is the chrome client's confirm,
     * so the unload proceeds even for
     * a stale decoder.
     */
    private fun reportBeforeUnload(
        decoder: WebStanding,
    ) {
        if (!current(decoder)) return
        onBeforeUnload(
            decoder.key,
            decoder.key != PARCEL_MEDIA_KEY,
            mediaBeforeUnload(
                objectMedia =
                    decoder.key != PARCEL_MEDIA_KEY,
                paused = decoder.paused,
            ),
        )
    }

    /**
     * Route one captured new-window
     * candidate (M6 step 421): object
     * media reports to the session gate
     * exactly as a plain link, parcel /
     * same-document loads in the
     * standing WebView (its own
     * intercept then lets it load and
     * its finish re-arms capture), and
     * a refusal/block only reports —
     * the standing page and impl do
     * not move and the sim is not told
     * about a window it refused.
     * Main thread (the chrome client's
     * own, via the transport capture).
     */
    private fun routeNewWindow(
        decoder: WebStanding,
        candidateUrl: String?,
    ) {
        val objectMedia = decoder.key != PARCEL_MEDIA_KEY
        when (val decision = mediaNewWindow(
            decoder.url, candidateUrl,
            objectMedia = objectMedia,
            paused = decoder.paused,
            userGesture = true,
        )) {
            MediaNewWindow.REPORT_TO_SESSION ->
                probeThenReport(
                    decoder, candidateUrl!!.trim(),
                )
            MediaNewWindow.LOAD_IN_PLACE ->
                decoder.webView.loadUrl(candidateUrl!!.trim())
            MediaNewWindow.REFUSED,
            MediaNewWindow.BLOCKED ->
                onNewWindow(decoder.key, objectMedia, decision)
        }
    }

    /**
     * One intercepted navigation (M6 step
     * 418): true when the WebView must
     * not load it — reported to the
     * session or blocked — false when
     * the page loads it itself. Main
     * thread (the WebViewClient's own).
     */
    private fun pageNavigationIntercept(
        decoder: WebStanding,
        candidateUrl: String?,
        isMainFrame: Boolean,
    ): Boolean =
        when (mediaPageNavigation(
            decoder.url, candidateUrl,
            isMainFrame = isMainFrame,
            objectMedia = decoder.key != PARCEL_MEDIA_KEY,
            paused = decoder.paused,
        )) {
            MediaPageNavigation.LET_PAGE_LOAD -> false
            MediaPageNavigation.BLOCK -> true
            MediaPageNavigation.REPORT_TO_SESSION -> {
                probeThenReport(
                    decoder, candidateUrl!!.trim(),
                )
                true
            }
        }

    /**
     * One object-media link candidate
     * on its way to the session gate
     * (M6 step 423 — docs/M6-MEDIA-
     * LINK-PROBE.md): the load is
     * already stopped; before the
     * candidate reports, its target is
     * HEAD-probed off the main thread
     * (bounded, no body). An
     * attachment refuses through
     * [onDownload] — step 420's
     * refusal and status line, the
     * standing page and impl unmoved,
     * the sim never told. Inline,
     * absent, or a failed probe
     * reports through [onPageNavigation]
     * exactly as before this step: a
     * probe failure must not break
     * normal links. A candidate no
     * probe is owed (parcel media
     * never reaches here; the pure
     * rule is pinned anyway) reports
     * unprobed. The answer lands only
     * while this decoder still stands,
     * this candidate is still the
     * latest click, and — for a
     * navigation — the page still
     * classifies REPORT (a pause
     * during the probe blocks the
     * move, step 418's rule; the
     * refusal still reports). The
     * candidate URL is never logged.
     * Main thread entry; the answer
     * marshals back to it.
     */
    private fun probeThenReport(
        decoder: WebStanding,
        candidateUrl: String,
    ) {
        if (!mediaLinkProbeOwed(
                objectMedia = true, candidateUrl,
            )
        ) {
            onPageNavigation(
                decoder.key, decoder.url, candidateUrl,
            )
            return
        }
        decoder.linkProbeCandidate = candidateUrl
        Thread {
            val disposition = runCatching {
                dispositionProber.headDisposition(candidateUrl)
            }.getOrDefault(
                MediaHeadDisposition.PROBE_FAILED,
            )
            handler.post {
                if (!current(decoder)) return@post
                if (decoder.linkProbeCandidate !=
                    candidateUrl
                ) {
                    return@post
                }
                decoder.linkProbeCandidate = null
                when (mediaProbedNavigation(disposition)) {
                    MediaProbedNavigation
                        .REFUSE_AS_DOWNLOAD ->
                        onDownload(
                            decoder.key, true, candidateUrl,
                        )
                    MediaProbedNavigation
                        .REPORT_TO_SESSION -> {
                        if (mediaPageNavigation(
                                decoder.url, candidateUrl,
                                isMainFrame = true,
                                objectMedia = true,
                                paused = decoder.paused,
                            ) ==
                            MediaPageNavigation
                                .REPORT_TO_SESSION
                        ) {
                            onPageNavigation(
                                decoder.key, decoder.url,
                                candidateUrl,
                            )
                        }
                    }
                }
            }
        }.apply { isDaemon = true }.start()
    }

    private fun postCapture(decoder: WebStanding) {
        if (decoder.capturePosted) return
        decoder.capturePosted = true
        handler.postDelayed(
            {
                decoder.capturePosted = false
                captureWeb(decoder)
            },
            WEB_CAPTURE_INTERVAL_MS,
        )
    }

    private fun captureWeb(decoder: WebStanding) {
        if (!current(decoder)) return
        // M6 step 916: gate-paused captures
        // nothing — the page stands frozen
        // behind the gate like a commanded
        // pause, and the gate's resume
        // re-posts the capture.
        if (mediaDecoderEffectivelyPaused(
                decoder.paused, decoder.gatePaused,
            ) || !decoder.pageFinished
        ) {
            return
        }
        val now = System.currentTimeMillis()
        if (mediaFrameDue(
                decoder.lastFrameMs, now, WEB_CAPTURE_INTERVAL_MS,
            )
        ) {
            decoder.bitmap.eraseColor(0)
            decoder.webView.draw(Canvas(decoder.bitmap))
            decoder.bitmap.getPixels(
                decoder.pixels, 0, decoder.textureWidth,
                0, 0, decoder.textureWidth, decoder.textureHeight,
            )
            val frame = packArgbMediaFrame(
                decoder.pixels,
                decoder.textureWidth, decoder.textureHeight,
                decoder.textureWidth, decoder.textureHeight,
            )
            if (frame != null) {
                decoder.lastFrameMs = now
                onFrame(decoder.key, decoder.url, frame)
            }
        }
        postCapture(decoder)
    }

    private fun startVideo(
        command: MediaDecoderCommand.Start,
        generation: Int,
    ) {
        val reader = ImageReader.newInstance(
            command.textureWidth,
            command.textureHeight,
            ImageFormat.YUV_420_888,
            2,
        )
        val player = MediaPlayer()
        val decoder = VideoStanding(
            key = command.key,
            url = command.url,
            generation = generation,
            textureWidth = command.textureWidth,
            textureHeight = command.textureHeight,
            paused = command.startPaused,
            player = player,
            reader = reader,
        )
        // M6 step 916: ordered while
        // backgrounded, the gate claims it
        // (startWeb's rule) — the prepared
        // listener does not start it.
        decoder.gatePaused = !gateOpen()
        standing[command.key] = decoder
        reader.setOnImageAvailableListener(
            { available -> onVideoImage(decoder, available) },
            handler,
        )
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                .build(),
        )
        player.setSurface(reader.surface)
        player.isLooping = command.autoLoop
        mediaDecoderVolume(command.volume)?.let {
            decoder.commandedVolume = it
            val scaled = audioFocusVolume(it, focusDucked)
            player.setVolume(scaled, scaled)
        }
        decoder.pendingSeekMs = mediaSeekMs(command.seekSeconds)
            ?.takeIf { it > 0 }
        player.setOnPreparedListener {
            if (!current(decoder)) return@setOnPreparedListener
            decoder.prepared = true
            decoder.pendingSeekMs?.let { seekMs ->
                runCatching { player.seekTo(seekMs) }
            }
            decoder.pendingSeekMs = null
            // Start even when start-paused: the
            // first frame pauses it again, so
            // the face switches while playback
            // waits (step 407's rule). Gate-
            // paused (step 916) it does not
            // start at all — no frame and no
            // sound to an empty headset; the
            // gate's resume starts the
            // prepared player, and a commanded
            // pause standing under the gate
            // keeps its first-frame pause owed
            // through pauseAfterFirstFrame
            // until resume() clears it.
            decoder.pauseAfterFirstFrame = decoder.paused
            if (!decoder.gatePaused) {
                runCatching { player.start() }
                    .onFailure { fail(decoder) }
            }
        }
        player.setOnErrorListener { _, _, _ ->
            fail(decoder)
            true
        }
        // M6 step 456: this player's
        // info or warning. Only the
        // first call from this decoder
        // reports — repeats report
        // nothing. Nothing is decided
        // here: the codes are not
        // read, the answer stays
        // false so the info is
        // discarded exactly as having
        // no listener discarded it,
        // and the decoder stands as
        // before. A stale decoder
        // reports nothing.
        player.setOnInfoListener { _, _, _ ->
            if (current(decoder)) {
                val decision = mediaPlayerInfo(
                    alreadyReported =
                        decoder.playerInfoReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaPlayerInfo.REPORTED
                ) {
                    decoder.playerInfoReported =
                        true
                    onPlayerInfo(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }
            false
        }
        player.setOnSeekCompleteListener {
            if (current(decoder)) {
                // M6 step 486: a seek that
                // began from the ended
                // state resumes here —
                // seekTo alone left the
                // completed player frozen
                // at the commanded position
                // under a standing PLAYING.
                // Paused, the owed resume
                // is dropped: the PLAY that
                // follows starts it through
                // resume (docs/M6-PARCEL-
                // VIDEO-SEEK-FROM-ENDED.md).
                if (mediaDecoderSeekFromEndedResumes(
                        decoder.seekFromEnded,
                        decoder.paused,
                    ) && gateOpen()
                ) {
                    decoder.seekFromEnded = false
                    runCatching { player.start() }
                        .onFailure { fail(decoder) }
                } else if (mediaDecoderSeekFromEndedResumes(
                        decoder.seekFromEnded,
                        decoder.paused,
                    )
                ) {
                    // M6 step 916: the owed resume
                    // lands while backgrounded —
                    // the gate claims the decoder
                    // and keeps the debt; the
                    // foreground return starts it
                    // instead of sounding to an
                    // empty headset.
                    decoder.gatePaused = true
                } else if (decoder.paused) {
                    decoder.seekFromEnded = false
                }
                if (current(decoder)) {
                    reportPosition(decoder)
                }
            }
        }
        // M6 step 457: this player is
        // buffering. Only the first
        // call from this decoder
        // reports — repeats report
        // nothing. Nothing is decided
        // here: the value the call
        // carries is not read, and
        // the decoder stands as
        // before. A stale decoder
        // reports nothing.
        player.setOnBufferingUpdateListener { _, _ ->
            if (current(decoder)) {
                val decision = mediaBuffering(
                    alreadyReported =
                        decoder.bufferingReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaBuffering.REPORTED
                ) {
                    decoder.bufferingReported =
                        true
                    onBuffering(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }
        }
        // M6 step 458: this player
        // reported a video size. Only
        // the first call from this
        // decoder reports — repeats
        // report nothing. Nothing is
        // decided here: the dimensions
        // the call carries are not
        // read, and the decoder stands
        // as before. A stale decoder
        // reports nothing.
        player.setOnVideoSizeChangedListener { _, _, _ ->
            if (current(decoder)) {
                val decision = mediaVideoSize(
                    alreadyReported =
                        decoder.videoSizeReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaVideoSize.REPORTED
                ) {
                    decoder.videoSizeReported =
                        true
                    onVideoSize(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }
        }

        // M6 step 459: this player
        // reported timed text. Only
        // the first call from this
        // decoder reports — repeats
        // report nothing. Nothing is
        // decided here: the text the
        // call carries is not read,
        // and the decoder stands as
        // before. A stale decoder
        // reports nothing.
        player.setOnTimedTextListener { _, _ ->
            if (current(decoder)) {
                val decision = mediaTimedText(
                    alreadyReported =
                        decoder.timedTextReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaTimedText.REPORTED
                ) {
                    decoder.timedTextReported =
                        true
                    onTimedText(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }
        }
        // M6 step 462: this player
        // reported a media-time
        // discontinuity. Only the
        // first call from this
        // decoder reports — repeats
        // report nothing. Nothing
        // is decided here: the
        // timestamp the call carries
        // is not read, and the
        // decoder stands as before.
        // A stale decoder reports
        // nothing.
        player.setOnMediaTimeDiscontinuityListener { _, _ ->
            if (current(decoder)) {
                val decision = mediaTimeDiscontinuity(
                    alreadyReported =
                        decoder.timeDiscontinuityReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaTimeDiscontinuity.REPORTED
                ) {
                    decoder.timeDiscontinuityReported =
                        true
                    onTimeDiscontinuity(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }
        }
        // M6 step 464: this player
        // reported DRM info. Only
        // the first call from this
        // decoder reports — repeats
        // report nothing. Nothing
        // is decided here: the info
        // the call carries is not
        // read, no DRM preparation
        // is started, and the
        // decoder stands as before.
        // A stale decoder reports
        // nothing.
        player.setOnDrmInfoListener { _, _ ->
            if (current(decoder)) {
                val decision = mediaDrmInfo(
                    alreadyReported =
                        decoder.drmInfoReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaDrmInfo.REPORTED
                ) {
                    decoder.drmInfoReported =
                        true
                    onDrmInfo(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }
        }
        // M6 step 463: this player
        // reported a routing change.
        // Only the first call from
        // this decoder reports —
        // repeats report nothing.
        // Nothing is decided here:
        // the router the call carries
        // is not read, and the
        // decoder stands as before.
        // A stale decoder reports
        // nothing. A null handler
        // posts on the main thread,
        // like the other listeners.
        player.addOnRoutingChangedListener({ _ ->
            if (current(decoder)) {
                val decision = mediaRoutingChange(
                    alreadyReported =
                        decoder.routingChangeReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaRoutingChange.REPORTED
                ) {
                    decoder.routingChangeReported =
                        true
                    onRoutingChange(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }
        }, null)
        // M6 step 461: this player
        // reported subtitle data.
        // Only the first call from
        // this decoder reports —
        // repeats report nothing.
        // Nothing is decided here:
        // the data the call
        // carries is not read, and
        // the decoder stands as
        // before. A stale decoder
        // reports nothing.
        player.setOnSubtitleDataListener { _, _ ->
            if (current(decoder)) {
                val decision = mediaSubtitleData(
                    alreadyReported =
                        decoder.subtitleDataReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaSubtitleData.REPORTED
                ) {
                    decoder.subtitleDataReported =
                        true
                    onSubtitleData(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }
        }
        // M6 step 460: this player
        // reported timed metadata.
        // Only the first call from
        // this decoder reports —
        // repeats report nothing.
        // Nothing is decided here:
        // the metadata the call
        // carries is not read, and
        // the decoder stands as
        // before. A stale decoder
        // reports nothing.
        player.setOnTimedMetaDataAvailableListener { _, _ ->
            if (current(decoder)) {
                val decision = mediaTimedMetadata(
                    alreadyReported =
                        decoder.timedMetadataReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaTimedMetadata.REPORTED
                ) {
                    decoder.timedMetadataReported =
                        true
                    onTimedMetadata(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }
        }
        // M6 step 465: this player
        // reached the end of its
        // stream. Completion without
        // loop keeps the last frame
        // standing, and now says so:
        // only the first call from
        // this decoder reports —
        // repeats report nothing.
        // Nothing is decided here:
        // the call carries nothing to
        // read, playback is not
        // restarted, and the decoder
        // stands as before. A stale
        // decoder reports nothing.
        player.setOnCompletionListener { _ ->
            if (current(decoder)) {
                // M6 step 486: the player
                // stands completed whatever
                // the report-once flag says,
                // so a later seek knows it
                // began from ended.
                decoder.ended = true
                decoder.seekFromEnded = false
                // Step 920: an ended decoder
                // no longer wants focus held.
                onSoundingChanged()
                val decision = mediaEnded(
                    alreadyReported =
                        decoder.endedReported,
                    objectMedia =
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                    paused = decoder.paused,
                )
                if (decision ==
                    MediaEnded.REPORTED
                ) {
                    decoder.endedReported =
                        true
                    onEnded(
                        decoder.key,
                        decoder.key !=
                            PARCEL_MEDIA_KEY,
                        decision,
                    )
                }
            }
        }
        player.setDataSource(command.url)
        player.prepareAsync()
    }

    private fun onVideoImage(
        decoder: VideoStanding,
        reader: ImageReader,
    ) {
        val image = runCatching { reader.acquireLatestImage() }
            .getOrNull() ?: return
        try {
            if (!current(decoder)) return
            val now = System.currentTimeMillis()
            if (!mediaFrameDue(
                    decoder.lastFrameMs, now,
                    VIDEO_FRAME_INTERVAL_MS,
                )
            ) {
                return
            }
            val planes = image.planes
            if (planes.size < 3) return
            fun plane(index: Int): MediaYuvPlane {
                val buffer = planes[index].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                return MediaYuvPlane(
                    bytes,
                    planes[index].rowStride,
                    planes[index].pixelStride,
                )
            }
            val frame = packYuv420MediaFrame(
                plane(0), plane(1), plane(2),
                image.width, image.height,
                decoder.textureWidth, decoder.textureHeight,
            ) ?: return
            decoder.lastFrameMs = now
            onFrame(decoder.key, decoder.url, frame)
            reportPosition(decoder)
            if (decoder.pauseAfterFirstFrame) {
                decoder.pauseAfterFirstFrame = false
                runCatching { decoder.player.pause() }
            }
        } finally {
            image.close()
        }
    }

    private fun pause(decoder: Standing) {
        decoder.paused = true
        when (decoder) {
            is WebStanding -> decoder.webView.onPause()
            is VideoStanding -> {
                decoder.pauseAfterFirstFrame = false
                // M6 step 486: pausing drops
                // any owed seek-from-ended
                // resume; resume() starts
                // the player when PLAY
                // follows.
                decoder.seekFromEnded = false
                if (decoder.prepared) {
                    runCatching { decoder.player.pause() }
                    // The settled position stands
                    // for the seek buttons while
                    // no frames move it.
                    reportPosition(decoder)
                }
            }
        }
    }

    private fun resume(decoder: Standing) {
        decoder.paused = false
        // M6 step 916: a commanded Resume
        // while backgrounded clears the
        // commanded word but not the gate —
        // the platform decoder stays paused
        // and the foreground return starts
        // it. In the foreground a standing
        // gate claim (a commanded Pause
        // landed under it, so the return
        // held) is dropped here, where the
        // start it was holding back runs.
        if (!gateOpen()) {
            decoder.gatePaused = true
            return
        }
        decoder.gatePaused = false
        when (decoder) {
            is WebStanding -> {
                decoder.webView.onResume()
                postCapture(decoder)
            }
            is VideoStanding -> {
                decoder.pauseAfterFirstFrame = false
                // M6 step 486: starting
                // leaves the completed
                // state behind.
                decoder.ended = false
                decoder.seekFromEnded = false
                if (decoder.prepared) {
                    runCatching { decoder.player.start() }
                        .onFailure { fail(decoder) }
                }
            }
        }
    }

    private fun seek(decoder: Standing, seconds: Float) {
        // WEB has no seek verb; dropped, not faked.
        if (decoder !is VideoStanding) return
        val seekMs = mediaSeekMs(seconds) ?: return
        if (decoder.prepared) {
            // M6 step 486: remember a seek
            // that began from the ended
            // state — seek-complete owes
            // it a resume (seekTo does
            // not start a completed
            // player).
            if (decoder.ended) {
                decoder.seekFromEnded = true
                decoder.ended = false
            }
            runCatching { decoder.player.seekTo(seekMs) }
        } else {
            decoder.pendingSeekMs = seekMs
        }
    }

    private fun setVolume(decoder: Standing, volume: Float) {
        // WEB has no volume verb; dropped, not faked.
        if (decoder !is VideoStanding) return
        val clamped = mediaDecoderVolume(volume) ?: return
        decoder.commandedVolume = clamped
        val scaled = audioFocusVolume(clamped, focusDucked)
        runCatching { decoder.player.setVolume(scaled, scaled) }
    }

    /**
     * Report a VIDEO decoder's position
     * (M6 step 419). A player in a state
     * that refuses the read reports
     * nothing — never a guessed zero.
     */
    private fun reportPosition(decoder: VideoStanding) {
        if (!decoder.prepared || !current(decoder)) return
        val positionMs = runCatching {
            decoder.player.currentPosition
        }.getOrNull() ?: return
        val durationMs = runCatching {
            decoder.player.duration
        }.getOrNull() ?: -1
        onPosition(decoder.key, decoder.url, positionMs, durationMs)
    }

    private fun current(decoder: Standing): Boolean =
        !released && mediaCallbackCurrent(
            standing[decoder.key]?.generation,
            decoder.generation,
        )

    /** The decoder died: retire it, then report exactly once. */
    private fun fail(decoder: Standing) {
        if (!current(decoder)) return
        standing.remove(decoder.key)
        teardown(decoder)
        onSoundingChanged()
        onFailure(decoder.key, decoder.url)
    }

    private fun teardown(decoder: Standing) {
        when (decoder) {
            is WebStanding -> {
                runCatching { decoder.webView.stopLoading() }
                runCatching { decoder.webView.onPause() }
                runCatching { decoder.webView.destroy() }
                runCatching { decoder.bitmap.recycle() }
            }
            is VideoStanding -> {
                runCatching {
                    decoder.reader.setOnImageAvailableListener(
                        null, null,
                    )
                }
                runCatching { decoder.player.reset() }
                runCatching { decoder.player.release() }
                runCatching { decoder.reader.close() }
            }
        }
    }
}

/**
 * How long a new-window transport may
 * wait for its candidate before the
 * blank shell is refused and the
 * transport destroyed (M6 step 421).
 * A `_blank` / `window.open(url)`
 * candidate arrives with the load
 * itself; this only bounds the shell
 * that never offers one.
 */
private const val NEW_WINDOW_CAPTURE_MS = 10_000L

/**
 * Connect/read bound for one link
 * disposition probe (M6 step 423).
 * Shorter than step 405's background
 * plugin probe: a wearer clicked and
 * the standing page waits, so the
 * candidate reports (or refuses)
 * within this bound or the probe
 * counts failed and the link reports
 * unprobed.
 */
private const val LINK_PROBE_TIMEOUT_MS = 5_000
