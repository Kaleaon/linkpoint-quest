package app.linkpoint.quest.login

/**
 * The shell-side login contract for linkpoint-quest (M1).
 *
 * The concrete implementation binds to the shared core login flow
 * (`LoginClient.login` in the Linkpoint-Android trunk:
 * `LoginRequest(grid, username, password, start, mfaToken, mfaHash,
 * deviceId)`); that binding is the next M1 step. Until it lands, the
 * shell ships [NotLinkedCoreLogin], which answers every attempt with
 * [CoreLoginResult.NotLinked] — the login form reports "not linked
 * yet" and nothing is sent anywhere.
 *
 * Two rules the binding must keep:
 * - The password is never logged, never put in a diagnostic report,
 *   never embedded in any result string. The activity clears the
 *   password field after every attempt.
 * - `agreeToTos` / `readCritical` come from the user's own checkboxes
 *   in the form. They are never hardcoded true: the trunk's
 *   `LoginClient.buildParams` hardcodes both to true, and this shell
 *   does not copy that — the binding maps the real choices (TPV rule:
 *   ToS / critical-read are only ever set from real in-app action).
 */
data class QuestLoginRequest(
    /** Grid key as the trunk's `Grid.byKey` reads it ("agni", "osgrid", …). */
    val gridKey: String,
    /** "First Last", "first.last" or a single name — parsed by the core. */
    val username: String,
    val password: String,
    val start: String = "last",
    /** Set from the form's Terms of Service checkbox — never hardcoded. */
    val agreeToTos: Boolean,
    /** Set from the form's critical-message checkbox — never hardcoded. */
    val readCritical: Boolean,
    val mfaToken: String = "",
)

/** What a login attempt came back with. Carries no credential. */
sealed interface CoreLoginResult {
    data class LoggedIn(val avatarName: String, val agentId: String) : CoreLoginResult
    data class Refused(val code: String, val message: String, val mfaRequired: Boolean) : CoreLoginResult
    data object NotLinked : CoreLoginResult
    data class Failed(val message: String) : CoreLoginResult
}

/** Synchronous contract — the activity calls it on a worker thread. */
fun interface CoreLogin {
    fun login(request: QuestLoginRequest): CoreLoginResult
}

/** M1 stand-in: the core is not linked yet, so every attempt reports that. */
object NotLinkedCoreLogin : CoreLogin {
    override fun login(request: QuestLoginRequest): CoreLoginResult = CoreLoginResult.NotLinked
}

/**
 * Shell-side validation. Returns the user-facing problem, or null
 * when the request may be sent. ToS / critical-read are required
 * here, in the open, so the form never sends a login the user did
 * not actually agree to.
 */
fun validateLoginRequest(request: QuestLoginRequest): String? {
    if (request.username.isBlank()) return "Enter your avatar name"
    if (request.password.isEmpty()) return "Enter your password"
    if (!request.agreeToTos) return "Accept the Terms of Service to log in"
    if (!request.readCritical) return "Read the grid's critical message before logging in"
    return null
}
