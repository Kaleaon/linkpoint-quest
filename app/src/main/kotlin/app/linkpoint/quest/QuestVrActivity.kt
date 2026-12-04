package app.linkpoint.quest

import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import app.linkpoint.core.net.UrlConnectionHttp
import app.linkpoint.core.xr.NoRuntimeXrProbe
import app.linkpoint.core.xr.XrProbeResult
import app.linkpoint.core.xr.XrRuntimeProbe
import app.linkpoint.core.xr.XrSessionState
import app.linkpoint.quest.login.CoreLogin
import app.linkpoint.quest.login.CoreLoginResult
import app.linkpoint.quest.login.NotLinkedCoreLogin
import app.linkpoint.quest.login.QuestLoginRequest
import app.linkpoint.quest.login.TrunkCoreLogin
import app.linkpoint.quest.login.loadQuestMfaHash
import app.linkpoint.quest.login.questDeviceId
import app.linkpoint.quest.login.saveQuestMfaHash
import app.linkpoint.quest.login.validateLoginRequest
import app.linkpoint.quest.xr.AndroidQuestProbe
import app.linkpoint.quest.xr.EYE_TRACKING_PERMISSION
import app.linkpoint.quest.xr.JniXrLoaderBridge
import app.linkpoint.quest.xr.NativeXrProbe
import app.linkpoint.quest.xr.QuestProbe
import app.linkpoint.quest.xr.QuestVrSession

/**
 * M1 VR activity skeleton for linkpoint-quest.
 *
 * What it does today: probes the headset (model + eye-tracking
 * capability as present / absent / permission-denied) and the OpenXR
 * runtime, shows the honest result in a flat panel, and offers the
 * login form, which calls the shared core login flow through
 * [CoreLogin]. With no runtime the panel says so and the flat login
 * stays usable — never a crash, never a fake session (the trunk
 * oracle's probe contract).
 *
 * What it does NOT do yet: stereo rendering and the OpenXR session
 * attach are M2. The native OpenXR loader probe landed with M1
 * ([NativeXrProbe] over the JNI bridge): the runtime probe now
 * enumerates instance extensions and creates an instance for the
 * runtime name, and the eye-tracking facts come from that one
 * probe call plus the Horizon OS permission check — until a real
 * Quest runs it, everything is still UNVERIFIED-ON-DEVICE.
 *
 * The login form calls the real grid login through [TrunkCoreLogin]
 * (vendored trunk `LoginClient.login` over `UrlConnectionHttp`) on a
 * worker thread, with the per-install device id and the shell's own
 * version — see `login/TrunkCoreLogin.kt`.
 *
 * No Compose here on purpose: the skeleton uses only platform views
 * so it verifies with `kotlinc` against `android.jar` on the dev VM
 * (Gradle does not run there).
 */
class QuestVrActivity : Activity() {

    /** The real binding (M1 login step); [NotLinkedCoreLogin] is the stand-in if it is ever unwired. */
    var coreLogin: CoreLogin = NotLinkedCoreLogin

    /**
     * The native OpenXR runtime probe (M1 loader step): one JNI
     * call enumerates extensions + creates an instance for the
     * runtime name. If `libquest_xr.so` is absent the bridge
     * degrades to loader-missing and the session reports
     * NO_RUNTIME honestly — never a crash on load.
     */
    var nativeProbe: NativeXrProbe = NativeXrProbe(
        JniXrLoaderBridge.tryCreate(),
    ) { eyeTrackingPermissionGranted(this) }

    /** The eye-tracking facts come from the one native probe call above. */
    var questProbe: QuestProbe = AndroidQuestProbe(
        extensionPresent = { nativeProbe.eyeTrackingExtensionPresent() },
        permissionGranted = { nativeProbe.eyeTrackingPermissionGranted() },
    )

    /** The native probe is the runtime probe; [NoRuntimeXrProbe] is the fallback if it is ever unwired. */
    var runtimeProbe: XrRuntimeProbe = nativeProbe

    private lateinit var session: QuestVrSession
    private lateinit var statusView: TextView
    private lateinit var userField: EditText
    private lateinit var passwordField: EditText
    private lateinit var gridField: EditText
    private lateinit var startField: EditText
    private lateinit var mfaField: EditText
    private lateinit var tosBox: CheckBox
    private lateinit var criticalBox: CheckBox
    private lateinit var loginButton: Button
    private lateinit var loginStatusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The real M1 login binding: trunk LoginClient over plain
        // java.net HTTP, per-install device id, this shell's version.
        coreLogin = TrunkCoreLogin(
            http = UrlConnectionHttp(),
            deviceId = questDeviceId(this),
            viewerVersion = QuestBuildInfo.VERSION_NAME,
            loadMfaHash = { loadQuestMfaHash(this) },
            saveMfaHash = { saveQuestMfaHash(this, it) },
        )

        session = QuestVrSession(runtimeProbe, questProbe)
        session.probeRuntime()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        statusView = TextView(this).apply { textSize = 18f }
        root.addView(statusView, fullWidth())
        root.addView(TextView(this).apply {
            text = "Log in"
            textSize = 22f
            setPadding(0, 32, 0, 8)
        }, fullWidth())

        userField = EditText(this).apply { hint = "Avatar name (First Last)" }
        root.addView(userField, fullWidth())
        passwordField = EditText(this).apply {
            hint = "Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        root.addView(passwordField, fullWidth())
        gridField = EditText(this).apply {
            hint = "Grid (agni, aditi, osgrid, kitely)"
            setText("agni")
        }
        root.addView(gridField, fullWidth())
        startField = EditText(this).apply {
            hint = "Start (last, home, or uri:Region&x&y&z)"
            setText("last")
        }
        root.addView(startField, fullWidth())
        mfaField = EditText(this).apply {
            hint = "MFA code (only if the grid asks for one)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        root.addView(mfaField, fullWidth())
        tosBox = CheckBox(this).apply { text = "I accept the Terms of Service" }
        root.addView(tosBox, fullWidth())
        criticalBox = CheckBox(this).apply { text = "I have read the grid's critical message" }
        root.addView(criticalBox, fullWidth())

        loginButton = Button(this).apply {
            text = "Log in"
            setOnClickListener { onLoginClicked() }
        }
        root.addView(loginButton, fullWidth())
        loginStatusView = TextView(this).apply { setPadding(0, 16, 0, 0) }
        root.addView(loginStatusView, fullWidth())

        setContentView(root)
        renderStatus()
    }

    private fun fullWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    )

    /**
     * The Horizon OS eye-tracking permission, read at probe time.
     * `checkSelfPermission` returns DENIED for an undeclared or
     * unknown permission, which is the honest "not granted" answer
     * on a headset without the permission — and on Quest 2/3/3S the
     * hardware check in `resolveEyeTracking` fires first anyway, so
     * a denied permission there never misreports as
     * PERMISSION_DENIED. The OS prompt itself is an M3 item (the
     * user grants it in Settings / on first eye-tracking use).
     */
    private fun eyeTrackingPermissionGranted(activity: Activity): Boolean =
        activity.checkSelfPermission(EYE_TRACKING_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED

    /** The probe result, as plain lines. Unknown values show "—", never invented. */
    private fun renderStatus() {
        val report = session.report
        val lines = StringBuilder()
        lines.append("Headset: ")
        if (report == null) {
            lines.append("—\n")
        } else {
            lines.append("${report.headsetModel} (${report.manufacturer})\n")
        }
        lines.append("XR session: ${session.state}")
        when (val runtime = report?.runtime) {
            is XrProbeResult.Present -> lines.append(" — ${runtime.runtimeName}\n")
            is XrProbeResult.Absent -> lines.append(" — ${runtime.reason}\n")
            is XrProbeResult.LoaderMissing -> lines.append(" — ${runtime.reason}\n")
            null -> {
                if (session.state == XrSessionState.ERROR) {
                    lines.append(" — probe failed: ${session.lastError?.message ?: "—"}\n")
                } else {
                    lines.append("\n")
                }
            }
        }
        if (report == null) {
            lines.append("Eye tracking: —\n")
        } else {
            lines.append("Eye tracking: ${report.eyeTracking}\n${report.eyeTrackingDetail}\n")
        }
        if (session.state == XrSessionState.NO_RUNTIME) {
            lines.append("\nNo XR runtime found on this device — flat login below. " +
                "Stereo in-world (M2) needs a runtime.")
        }
        statusView.text = lines.toString().trimEnd()
        statusView.gravity = Gravity.START
    }

    private fun onLoginClicked() {
        val request = QuestLoginRequest(
            gridKey = gridField.text.toString().trim().ifEmpty { "agni" },
            username = userField.text.toString(),
            password = passwordField.text.toString(),
            start = startField.text.toString().trim().ifEmpty { "last" },
            agreeToTos = tosBox.isChecked,
            readCritical = criticalBox.isChecked,
            mfaToken = mfaField.text.toString().trim(),
        )
        val problem = validateLoginRequest(request)
        if (problem != null) {
            loginStatusView.text = problem
            return
        }
        loginButton.isEnabled = false
        loginStatusView.text = "Logging in…"
        Thread {
            val result = try {
                coreLogin.login(request)
            } catch (t: Throwable) {
                CoreLoginResult.Failed(t.message ?: "Login failed")
            } finally {
                // The password and the single-use MFA code never linger
                // in the fields after an attempt.
                runOnUiThread {
                    passwordField.setText("")
                    mfaField.setText("")
                }
            }
            runOnUiThread {
                loginButton.isEnabled = true
                loginStatusView.text = when (result) {
                    is CoreLoginResult.LoggedIn ->
                        "Logged in as ${result.avatarName}"
                    is CoreLoginResult.Refused ->
                        result.message + if (result.mfaRequired) {
                            " Enter the code from your authenticator app."
                        } else {
                            ""
                        }
                    CoreLoginResult.NotLinked ->
                        "Core login is not linked yet — the linkpoint-base Android " +
                        "binding lands in the next M1 step. Nothing was sent."
                    is CoreLoginResult.Failed -> result.message
                }
            }
        }.start()
    }
}
