package app.linkpoint.quest.login

import app.linkpoint.core.login.Buddy
import app.linkpoint.core.model.InventoryFolder

/**
 * The shell-side login contract for linkpoint-quest (M1).
 *
 * The concrete implementation is [TrunkCoreLogin], which binds to
 * the shared core login flow (`LoginClient.login` in the
 * Linkpoint-Android trunk, vendored byte-identical in
 * `app/linkpoint/core/login/Login.kt`, trunk head 11b5e5d2):
 * `LoginRequest(grid, username, password, start, mfaToken, mfaHash,
 * deviceId, viewerVersion, tosAccepted, criticalRead)`. Until the
 * binding landed, the shell shipped [NotLinkedCoreLogin], which
 * answers every attempt with [CoreLoginResult.NotLinked] — kept
 * as the honest stand-in if the binding is ever unwired.
 *
 * Two rules the binding keeps:
 * - The password is never logged, never put in a diagnostic report,
 *   never embedded in any result string. The activity clears the
 *   password field after every attempt.
 * - `agreeToTos` / `readCritical` come from the user's own checkboxes
 *   in the form. They are never hardcoded true: the trunk's current
 *   `LoginRequest` carries them as `tosAccepted` / `criticalRead`
 *   (the old hardcoded-true `buildParams` default was fixed in the
 *   trunk at the pinned head) and the binding maps the real choices
 *   (TPV rule: ToS / critical-read are only ever set from real
 *   in-app action).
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
) {
    /**
     * M6 step 490 — the generated data-class
     * toString printed the password and MFA
     * token verbatim, so any log, status word
     * or bug report interpolating the request
     * leaked both, against the rule above
     * (docs/M6-LOGIN-SECRET-TOSTRING.md).
     * The secrets stand redacted; the rest
     * stays for diagnosis.
     */
    override fun toString(): String =
        "QuestLoginRequest(gridKey=$gridKey, username=$username, " +
            "password=<redacted>, start=$start, agreeToTos=$agreeToTos, " +
            "readCritical=$readCritical, mfaToken=<redacted>)"
}

/** What a login attempt came back with. Carries no credential. */
sealed interface CoreLoginResult {
    data class LoggedIn(
        val avatarName: String,
        val agentId: String,
        /**
         * The region facts from the login reply (sim host/port,
         * circuit code, seed capability, session id) — the
         * region connect's input. Null when the reply carried
         * none (never on a real grid login); the activity then
         * reports "no region" instead of connecting blind.
         */
        val region: LoginRegionFacts? = null,
        /**
         * The inventory root folder id as the login reply
         * sent it (a string — the activity parses it into
         * the inventory skeleton model). Null when the reply
         * carried none; the skeleton below may still hold
         * folders, and the model falls back to the zero UUID
         * when neither is there.
         */
        val inventoryRootId: String? = null,
        /**
         * The inventory skeleton from the login reply — the
         * system folders with their typeDefault values. Empty
         * when the reply carried none; the model reads the
         * calling-card folder from it (M6 step 12,
         * docs/M6-INVENTORY.md).
         */
        val inventorySkeleton: List<InventoryFolder> = emptyList(),
        /**
         * The buddy list from the login reply — ids + rights,
         * no names (M6 step 39, docs/M6-FRIENDS-LIST.md).
         * Empty when the reply carried none; the activity
         * builds the friends list from it, and the names
         * come from the region's GetDisplayNames lookup.
         */
        val buddies: List<Buddy> = emptyList(),
    ) : CoreLoginResult {
        // M6 step 490: the generated toString
        // nested the region facts, seed
        // capability and session id included
        // (docs/M6-LOGIN-SECRET-TOSTRING.md).
        override fun toString(): String =
            "LoggedIn(avatarName=$avatarName, agentId=$agentId, " +
                "region=$region, inventoryRootId=$inventoryRootId, " +
                "inventorySkeleton=${inventorySkeleton.size} folders, " +
                "buddies=${buddies.size})"
    }
    // M6 step 520: the generated toStrings
    // printed the grid's free-text message
    // whole; it stands as redacted
    // presence, the code and flag stay
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    data class Refused(
        val code: String,
        val message: String,
        val mfaRequired: Boolean,
    ) : CoreLoginResult {
        override fun toString(): String =
            "Refused(code=$code, " +
                "message=<redacted:${message.isNotBlank()}>, " +
                "mfaRequired=$mfaRequired)"
    }
    data object NotLinked : CoreLoginResult
    data class Failed(val message: String) : CoreLoginResult {
        override fun toString(): String =
            "Failed(message=<redacted:${message.isNotBlank()}>)"
    }
}

/**
 * The region half of a login reply: where the simulator listens
 * and the token that proves we belong there. Strings only — the
 * connect step parses the UUIDs ([RegionFacts.fromLogin]).
 * The circuit code and session id are session tokens, not
 * credentials: never logged, never in a status string.
 */
data class LoginRegionFacts(
    val simIp: String,
    val simPort: Int,
    val circuitCode: Int,
    val seedCapability: String,
    val sessionId: String,
) {
    // M6 step 490: the generated toString
    // printed the seed capability (a bearer
    // address), the session id and the
    // circuit code, against the rule above
    // (docs/M6-LOGIN-SECRET-TOSTRING.md).
    override fun toString(): String =
        "LoginRegionFacts(simIp=$simIp, simPort=$simPort, " +
            "circuitCode=<redacted>, seedCapability=<redacted>, " +
            "sessionId=<redacted>)"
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
