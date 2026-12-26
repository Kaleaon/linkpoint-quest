package app.linkpoint.quest.xr

/**
 * M6 parity, step 164 — the login form remembers the last
 * grid + avatar name (docs/M6-LOGIN-PREFILL.md).
 *
 * Pure Kotlin, no Android imports: every launch the form
 * started blank — the grid field hard-set to "agni", the
 * avatar-name field empty — so a returning wearer retyped
 * their avatar name on the VR keyboard at every login, and
 * a wearer on any grid but agni retyped that too. The flat
 * viewer (2.0.4) keeps saved accounts; this shell keeps
 * one remembered pair, the last successful login's grid +
 * avatar name, and the form opens on it. That is the whole
 * of this step: the last login overwrites the pair, so a
 * second account is a later chunk (a multi-account picker),
 * and the pair is the only thing remembered.
 *
 * What is remembered, and what is never remembered: the
 * grid key and the avatar name only. The password is never
 * stored — the login attempt already clears it (and the
 * single-use MFA code) from the fields in its `finally`
 * block, and this step does not take that decision: saving
 * a password, even encrypted, is Joe's call (the flat
 * viewer's own rule is opt-in, AES-256-GCM behind the
 * Keystore). The start location is not remembered either
 * — it already defaults to "last" — and the two checkboxes
 * are per-login attestations (the Terms, the grid's
 * critical message), never prefilled.
 *
 * The grid rule: a stored grid restores only when the
 * shell knows the key — the trunk's `Grid.PRESET_KEYS`
 * (agni, aditi, osgrid, kitely, mock), pinned by the
 * harness — and anything else reads as "agni", the
 * shell's existing default and `Grid.byKey`'s own
 * fallback. The match is exact: "AGNI" is not a key, so
 * it restores as "agni" — the same grid, normalized.
 * The save applies the same rule, so the store never
 * holds a key the restore would refuse: a login on an
 * unknown grid stores "agni" beside the name that logged
 * in on it.
 *
 * The username rule: verbatim, exactly as the successful
 * login typed it. The login request sends the name
 * verbatim (no trim), so the stored name is the name that
 * worked — trimming it on restore would change what the
 * grid accepted. A blank or missing stored name restores
 * as no name, never a guess.
 *
 * The store is the activity's SharedPreferences file
 * (two plain strings, the keys below); the model owns
 * only the rules, so the harness pins them without
 * Android. A hand-edited store can hold anything — the
 * rules above are the whole defence, and they make every
 * stored value restorable.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The grid the form shows when nothing is remembered — the shell's existing default. */
const val LOGIN_PREFILL_DEFAULT_GRID: String = "agni"

/**
 * The grid keys the shell knows — the trunk's
 * `Grid.PRESET_KEYS`, pinned by the harness (a key added
 * to the trunk without a line here fails loudly, never
 * silently unremembered).
 */
val LOGIN_PREFILL_KNOWN_GRIDS: Set<String> = setOf("agni", "aditi", "osgrid", "kitely", "mock")

/** SharedPreferences key for the remembered grid (the file name lives in the activity). */
const val LOGIN_PREFILL_GRID_KEY: String = "grid"

/** SharedPreferences key for the remembered avatar name (the file name lives in the activity). */
const val LOGIN_PREFILL_USERNAME_KEY: String = "username"

/**
 * One remembered login pair: the grid key + the avatar
 * name, exactly as the last successful login typed them.
 * The grid is always a known key (see [prefillGridFor]);
 * the username is verbatim, blank when nothing is
 * remembered.
 */
data class LoginPrefill(
    val grid: String,
    val username: String,
) {
    // The saved username never rides a
    // toString (M6 step 511); no password
    // is stored in this type at all.
    override fun toString(): String =
        "LoginPrefill(grid=$grid, username=<redacted>)"

    companion object {
        val EMPTY = LoginPrefill(LOGIN_PREFILL_DEFAULT_GRID, "")
    }
}

/**
 * The grid key to show for a stored grid — the stored key
 * when the shell knows it, the default otherwise. Null,
 * blank, and unknown all read as the default: the form
 * never opens on a grid the login cannot resolve.
 */
fun prefillGridFor(storedGrid: String?): String =
    if (storedGrid != null && storedGrid in LOGIN_PREFILL_KNOWN_GRIDS) storedGrid
    else LOGIN_PREFILL_DEFAULT_GRID

/**
 * The avatar name to show for a stored name — verbatim,
 * exactly as the successful login typed it. Null reads as
 * no name; a blank stored name stays blank, never a guess.
 */
fun prefillUsernameFor(storedUsername: String?): String = storedUsername ?: ""

/**
 * The remembered pair for a stored grid + name — the two
 * rules above, composed. This is what the form opens on.
 */
fun loginPrefillFor(storedGrid: String?, storedUsername: String?): LoginPrefill =
    LoginPrefill(
        grid = prefillGridFor(storedGrid),
        username = prefillUsernameFor(storedUsername),
    )

/**
 * The pair a successful login stores — the same rules as
 * the restore, applied at the save, so the store never
 * holds a grid the restore would refuse. The caller passes
 * the login request's grid key (already trimmed, "agni"
 * when blank) and username verbatim; a blank username
 * stores as no name, though the login's own validation
 * refuses a blank name before a save can ever happen.
 */
fun loginPrefillToSave(gridKey: String, username: String): LoginPrefill =
    loginPrefillFor(gridKey, username)

/**
 * Whether a login's region-connect result may still
 * land on the login form (M6 step 850 —
 * docs/M6-LOGIN-CONNECT-RESULT.md): the connect runs
 * on the region scope while the handshake waits, and
 * its Connected / Failed landing wrote the status
 * line (and, on failure, the form error flag) with
 * no name for which login it belonged to. A fresh
 * login replaces the region connect wholesale and
 * launches the old one's logout — which, mid-
 * handshake, makes the old connect return Failed —
 * so the old login's landing overwrote the new
 * login's "connecting" status and stood its error
 * flag over a healthy login. The result stands only
 * while its captured login generation is still the
 * current one AND its region connect is still the
 * activity's current one; judged on the UI thread,
 * where a fresh login bumps the generation, so the
 * judgement and the replacement cannot interleave.
 */
fun loginConnectResultStands(
    capturedGeneration: Int,
    currentGeneration: Int,
    connectIsCurrent: Boolean,
): Boolean =
    capturedGeneration == currentGeneration &&
        connectIsCurrent

/**
 * Whether a region connect's callback may
 * still land on the activity (M6 step 856 —
 * docs/M6-CALLBACK-LANDING.md; the message
 * feeds joined in step 857 —
 * docs/M6-FEED-LANDING.md; the social
 * callbacks in step 858 —
 * docs/M6-SOCIAL-LANDING.md; the group
 * callbacks in step 859 —
 * docs/M6-GROUP-LANDING.md; the reply
 * callbacks in step 860 —
 * docs/M6-REPLY-LANDING.md; the script-
 * prompt / profile / pay-price callbacks
 * in step 861 —
 * docs/M6-PROMPT-LANDING.md; the
 * wearables / animation / sit / object-
 * properties / group-record callbacks
 * in step 862 —
 * docs/M6-RECORD-LANDING.md; the money /
 * teleport / mute-seed / task-inventory /
 * script-running / sound / media-playback
 * callbacks in step 863 —
 * docs/M6-WORLD-LANDING.md): the connect's
 * region-change / kick / teleport-arrived /
 * teleport-retry callbacks wrote the login status
 * line (and, before posting, cancelled the follow,
 * stopped the sounds, recorded teleport history)
 * naming no login. A fresh login replaces the
 * region connect wholesale but only launches the
 * old one's logout — which waits up to 5 s for the
 * LogoutReply with the old circuit still
 * collecting — so the old login's kick, crossing,
 * or teleport arrival could land inside that
 * window and overwrite the new login's status,
 * cancel its follow, and save the old arrival
 * under the new agent. The callback stands only
 * while its captured login generation is still
 * the current one AND the activity's session is
 * still the captured agent; judged at callback
 * entry (before any side effect) and again inside
 * the UI-thread landing, where a fresh login
 * bumps the generation, so the judgement and the
 * replacement cannot interleave there.
 */
fun connectCallbackLandingStands(
    capturedGeneration: Int,
    currentGeneration: Int,
    sessionIsCapturedAgent: Boolean,
): Boolean =
    capturedGeneration == currentGeneration &&
        sessionIsCapturedAgent
