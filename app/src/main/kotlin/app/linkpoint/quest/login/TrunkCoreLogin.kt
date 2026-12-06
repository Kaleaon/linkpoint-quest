package app.linkpoint.quest.login

import app.linkpoint.core.login.Grid
import app.linkpoint.core.login.LoginClient
import app.linkpoint.core.login.LoginFailure
import app.linkpoint.core.login.LoginRequest
import app.linkpoint.core.net.Http
import kotlinx.coroutines.runBlocking

/**
 * The real M1 core-login binding: [CoreLogin] over the trunk's
 * [LoginClient.login] (vendored byte-identical in
 * `app/linkpoint/core/login/Login.kt`, trunk head 11b5e5d2).
 *
 * The trunk's current `LoginRequest` carries the user's real
 * choices — `tosAccepted` / `criticalRead` are asserted from the
 * form's checkboxes, never hardcoded (the trunk fixed its old
 * hardcoded-true default at the pinned head; see docs/SEAM.md) —
 * and the shell's own stamped build version, not the trunk
 * fallback. The password is sent only as the grid's `$1$`-md5
 * hash inside `buildParams`; it is never logged, never put in a
 * result, and the activity clears the field after every attempt.
 *
 * [login] is synchronous and blocks: call it only on a worker
 * thread (the activity already does). [Http] is
 * [UrlConnectionHttp][app.linkpoint.core.net.UrlConnectionHttp] in
 * the activity — plain `java.net`, no extra dependency.
 *
 * MFA: a returned `mfa_hash` is handed to [saveMfaHash] so the
 * next login is not challenged again; [loadMfaHash] supplies the
 * stored hash on the next attempt. Both default to no-ops, so the
 * harness can drive the binding without Android.
 */
class TrunkCoreLogin(
    private val http: Http,
    private val deviceId: String,
    private val viewerVersion: String,
    private val loadMfaHash: () -> String = { "" },
    private val saveMfaHash: (String) -> Unit = {},
) : CoreLogin {

    override fun login(request: QuestLoginRequest): CoreLoginResult {
        val req = LoginRequest(
            grid = Grid.byKey(request.gridKey),
            username = request.username,
            password = request.password,
            start = request.start,
            mfaToken = request.mfaToken,
            mfaHash = loadMfaHash(),
            deviceId = deviceId,
            platformVersion = "Android",
            viewerVersion = viewerVersion,
            tosAccepted = request.agreeToTos,
            criticalRead = request.readCritical,
        )
        return try {
            val result = runBlocking { LoginClient.login(http, req) }
            result.mfaHash?.takeIf { it.isNotBlank() }?.let(saveMfaHash)
            CoreLoginResult.LoggedIn(
                result.fullName,
                result.agentId,
                // The region connect's input, straight from the
                // login reply — never invented, never defaulted.
                LoginRegionFacts(
                    simIp = result.simIp,
                    simPort = result.simPort,
                    circuitCode = result.circuitCode,
                    seedCapability = result.seedCapability,
                    sessionId = result.sessionId,
                ),
                // The inventory skeleton, straight from the login
                // reply too (M6 step 12, docs/M6-INVENTORY.md) —
                // the activity builds the skeleton model from it,
                // so the friendship answer files the calling card
                // in the real folder instead of the zero UUID.
                inventoryRootId = result.inventoryRootId,
                inventorySkeleton = result.inventorySkeleton,
                // The buddy list, straight from the login
                // reply too (M6 step 39,
                // docs/M6-FRIENDS-LIST.md) — the activity
                // builds the friends list from it, and the
                // names come from the GetDisplayNames lookup.
                buddies = result.buddies,
            )
        } catch (e: LoginFailure) {
            CoreLoginResult.Refused(e.code, e.message, e.mfaRequired)
        } catch (e: Exception) {
            CoreLoginResult.Failed(e.message ?: "Login failed")
        }
    }
}
