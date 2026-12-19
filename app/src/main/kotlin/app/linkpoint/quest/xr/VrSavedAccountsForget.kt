package app.linkpoint.quest.xr

/**
 * M6 parity, step 166 — forget one saved account from VR
 * (docs/M6-SAVED-ACCOUNTS-FORGET.md).
 *
 * Pure Kotlin, no Android imports: the forget arm for the
 * saved-accounts picker. Forgetting is destructive — the
 * pair leaves the stored list at once, and the next login
 * on it starts the list again from nothing — so the picker
 * never forgets on a single tap. FORGET arms the view; a
 * tap on an account row then marks it pending ("TAP AGAIN
 * TO FORGET <name>" on the status line, " (FORGET?)" on
 * the row itself); a second tap on the same account
 * confirms, and the activity drops it from the list and
 * saves. A tap on a different row re-targets the pending
 * mark instead of forgetting the first one — a slip of
 * the hand can never forget the wrong account — and BACK
 * clears the pending mark, so leaving the picker never
 * carries a live confirm into the next open. FORGET again
 * disarms (pending goes with it), and closing the picker
 * or a fresh login disarms outright.
 *
 * The model only arms and confirms. The removal lives in
 * the shell's own list (`savedAccountsWithout` in
 * VrSavedAccounts.kt) and the save is the activity's
 * `saveSavedAccounts` — no grid send, no trunk change, no
 * wire: the list is the shell's own record, so forgetting
 * is a local drop plus a store write, and the step-164
 * prefill follows the list (a forgotten pair is no longer
 * the last login, so the form opens on the next login's
 * pair — or blank, when the list is empty).
 *
 * Honesty rules, all harness-checked — the step-38 delete
 * arm's shape, carried over:
 * - A tap while disarmed is not a forget tap at all — the
 *   activity fills the form instead, so the FORGET button
 *   is the only way into the arm.
 * - The confirm is by account identity, never by row
 *   index: the grid matches exactly, the name
 *   case-insensitively — the step-165 list rule — so two
 *   accounts sharing a name on different grids are
 *   distinct forgets, and a re-login between the two taps
 *   (which reorders the list) never forgets the wrong one.
 * - Arming, pending and confirming are one immutable
 *   value: the loop thread holds it in one var, so one
 *   write swaps the whole arm — no torn reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** What a tap on an account row means while the forget arm is considered. */
sealed interface SavedAccountsForgetTap {
    /** The arm is off — the tap is not a forget tap; the activity fills the form instead. */
    object NotArmed : SavedAccountsForgetTap
    /** First tap on this account — it is now pending; a second tap on it confirms. */
    data class FirstTap(val account: LoginPrefill) : SavedAccountsForgetTap {
        // The saved account never rides a
        // toString (M6 step 511).
        override fun toString(): String =
            "FirstTap(account=<redacted>)"
    }
    /** Second tap on the pending account — the activity forgets it. */
    data class Confirm(val account: LoginPrefill) : SavedAccountsForgetTap {
        // The saved account never rides a
        // toString (M6 step 511).
        override fun toString(): String =
            "Confirm(account=<redacted>)"
    }
}

/**
 * The forget arm: whether FORGET is latched, and which
 * account — if any — is waiting for its confirming second
 * tap. An immutable value; [EMPTY] is disarmed with
 * nothing pending, the fresh-login state.
 */
data class SavedAccountsForget(
    val armed: Boolean = false,
    val pending: LoginPrefill? = null,
) {
    // The pending saved account never
    // rides a toString (M6 step 511).
    override fun toString(): String =
        "SavedAccountsForget(armed=$armed, " +
            "pending=${if (pending == null) null else "<redacted>"})"

    companion object {
        val EMPTY: SavedAccountsForget = SavedAccountsForget()
    }

    /**
     * The FORGET button: latch the arm, or drop it — and
     * the pending mark goes with the arm either way, so a
     * re-arm never carries a stale confirm.
     */
    fun toggleArmed(): SavedAccountsForget =
        SavedAccountsForget(armed = !armed, pending = null)

    /** Drop the arm outright — closing the picker, a fresh login. */
    fun disarm(): SavedAccountsForget = EMPTY

    /** Clear only the pending mark — BACK, or a tap that re-targets. */
    fun clearPending(): SavedAccountsForget = copy(pending = null)

    /**
     * One tap on an account row: disarmed is not a forget
     * tap; the pending account confirms on its second tap;
     * any other account becomes the pending one. The
     * pending match is by account identity — the grid
     * exactly, the name case-insensitively — never by row
     * index, so a reorder between the two taps cannot
     * forget the wrong account.
     */
    fun tap(account: LoginPrefill): Pair<SavedAccountsForget, SavedAccountsForgetTap> =
        when {
            !armed -> this to SavedAccountsForgetTap.NotArmed
            pending != null && pending.grid == account.grid &&
                pending.username.equals(account.username, ignoreCase = true) ->
                this to SavedAccountsForgetTap.Confirm(account)
            else -> copy(pending = account) to SavedAccountsForgetTap.FirstTap(account)
        }
}
