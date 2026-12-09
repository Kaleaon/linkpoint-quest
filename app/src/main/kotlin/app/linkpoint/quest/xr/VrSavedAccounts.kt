package app.linkpoint.quest.xr

import java.util.Base64

/**
 * M6 parity, step 165 — the saved accounts (docs/M6-SAVED-ACCOUNTS.md):
 * the logins this shell has made, newest first, so a wearer with
 * more than one avatar — or one avatar on more than one grid —
 * picks it from a list instead of retyping it on the VR keyboard
 * at every login.
 *
 * Pure Kotlin, no Android imports: step 164 remembered one pair —
 * the last successful login's grid + avatar name — and the form
 * opened on it, which is right for one account and wrong for two:
 * the second login overwrote the first, so the first was a
 * retyped name again. The flat viewer (2.0.4) keeps saved
 * accounts; this shell keeps the same list at its own scale —
 * five pairs, most-recent first — and the picker is the way back
 * to any of them. The form still opens on the last pair (step
 * 164's rule, untouched): the picker's first row is always that
 * pair, so the prefill and the picker agree, and a wearer with
 * one account never needs the picker at all.
 *
 * What is remembered, and what is never remembered: the grid key
 * and the avatar name only, the step-164 rule — the password is
 * never stored (the login attempt already clears it from the
 * fields in its `finally` block, and saving a password, even
 * encrypted, is Joe's call). A login joins the list only when
 * it succeeds: a failed attempt remembers nothing, so a typo'd
 * name can never lodge itself in the list.
 *
 * The list rule: a successful login moves its pair to the front
 * — a re-login of a saved account moves it to the top instead
 * of duplicating it (the grid matches exactly, the name
 * case-insensitively — "Pyn Resident" and "pyn resident" are
 * the same avatar, the grid's own rule — so a name typed in a
 * different case does not fork the list), and the cap drops the
 * oldest. A blank username joins nothing: the login's own
 * validation refuses a blank name before a save can ever
 * happen, and the model refuses it too, so a hand-edited store
 * with a blank row loads without one. The grid rides the
 * step-164 save rule (`loginPrefillToSave`), so the store never
 * holds a grid the restore would refuse.
 *
 * The wire format is the log's own, not a grid format — the
 * chat store's `|`-separated shape, one line per account,
 * arrival order (oldest first — the order IS the list, so
 * nothing is re-sorted on load):
 *   grid | username (base64)
 * — the grid rides bare (a known key never carries the
 * separator); the username is base64'd because a name can
 * carry the separator, and a stored line must never contain
 * a newline. The model stores newest first, so the serialize
 * reverses to arrival order and the restore folds
 * [savedAccountsWithLogin] over the arrival-order rows,
 * which re-applies the model's own dedup and cap on the way
 * back in — a hand-edited store with a duplicate row still
 * loads as the model would have recorded it.
 *
 * A torn or hand-edited store never poisons the list: the
 * parser drops a malformed line (wrong field count, a base64
 * that does not parse, a blank username) and keeps the good
 * ones, an empty or blank store parses to no accounts, and
 * the parse caps at the list's cap. Forgetting one account
 * is M6 step 166 (docs/M6-SAVED-ACCOUNTS-FORGET.md) —
 * [savedAccountsWithout] drops it by the list's own
 * identity rule.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many saved accounts the list keeps — five pairs fit the picker's nine rows with room. */
const val SAVED_ACCOUNTS_CAP: Int = 5

/** SharedPreferences key for the saved-accounts list (the file name lives in the activity). */
const val SAVED_ACCOUNTS_KEY: String = "accounts"

/** The stored line's field separator — a known grid key never carries it, a base64 name never carries it. */
private const val SAVED_ACCOUNT_FIELD_SEPARATOR: String = "|"

/** How many fields a stored saved-account line carries. */
private const val SAVED_ACCOUNT_ENTRY_FIELD_COUNT: Int = 2

private fun base64(text: String): String =
    Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))

private fun unbase64(text: String): String =
    String(Base64.getDecoder().decode(text), Charsets.UTF_8)

/**
 * The row's text: the avatar name, then the grid — "Pyn Resident
 * @ agni". The panel's font has no lowercase, so it draws
 * uppercased like every other panel row.
 */
fun savedAccountLabel(account: LoginPrefill): String =
    "${account.username} @ ${account.grid}"

/**
 * The saved accounts with one more successful login recorded —
 * or unchanged when there is nothing to record: a blank
 * username records nothing, never a guessed account. The
 * newest login goes first; a login of a pair already on the
 * list moves it to the top instead of duplicating it (the
 * grid matches exactly, the name case-insensitively); the
 * cap drops the oldest. The pair rides the step-164 save
 * rule, so an unknown grid stores as "agni" beside the name
 * that logged in on it.
 */
fun savedAccountsWithLogin(
    accounts: List<LoginPrefill>,
    grid: String,
    username: String,
): List<LoginPrefill> {
    if (username.isBlank()) return accounts
    val entry = loginPrefillToSave(grid, username)
    val kept = accounts.filterNot {
        it.grid == entry.grid && it.username.equals(entry.username, ignoreCase = true)
    }
    return (listOf(entry) + kept).take(SAVED_ACCOUNTS_CAP)
}

/** One saved account as one stored line — the two fields in the file's order. */
fun serializeSavedAccount(account: LoginPrefill): String = listOf(
    account.grid,
    base64(account.username),
).joinToString(SAVED_ACCOUNT_FIELD_SEPARATOR)

/**
 * The saved accounts without one pair — the forget (M6
 * step 166, docs/M6-SAVED-ACCOUNTS-FORGET.md): the pair
 * whose grid matches exactly and whose name matches
 * case-insensitively drops, the rest keep their order.
 * A pair that is not on the list is a no-op, never a
 * crash. The identity is the step-165 list rule, so a
 * forget can never take a same-name account on a
 * different grid with it.
 */
fun savedAccountsWithout(
    accounts: List<LoginPrefill>,
    grid: String,
    username: String,
): List<LoginPrefill> = accounts.filterNot {
    it.grid == grid && it.username.equals(username, ignoreCase = true)
}

/**
 * The saved accounts' stored form — one line per account,
 * arrival order (oldest first), capped at
 * [SAVED_ACCOUNTS_CAP]. An empty list stores as an empty
 * string, never a blank line.
 */
fun serializeSavedAccounts(accounts: List<LoginPrefill>): String =
    accounts.take(SAVED_ACCOUNTS_CAP).reversed()
        .joinToString("\n") { serializeSavedAccount(it) }

/**
 * Read stored saved accounts back — every line a
 * [LoginPrefill], arrival order kept, capped at
 * [SAVED_ACCOUNTS_CAP]. A malformed line is dropped,
 * never fatal: a torn write or a hand edit costs that
 * account, not the list. Blank text reads as no accounts.
 */
fun parseSavedAccountEntries(text: String): List<LoginPrefill> {
    if (text.isBlank()) return emptyList()
    return text.lines().mapNotNull { parseSavedAccountEntry(it) }.takeLast(SAVED_ACCOUNTS_CAP)
}

/** One stored saved-account line back into a [LoginPrefill], or null when the line is malformed. */
private fun parseSavedAccountEntry(line: String): LoginPrefill? {
    val fields = line.split(SAVED_ACCOUNT_FIELD_SEPARATOR)
    if (fields.size != SAVED_ACCOUNT_ENTRY_FIELD_COUNT) return null
    return try {
        val entry = loginPrefillToSave(fields[0], unbase64(fields[1]))
        if (entry.username.isBlank()) null else entry
    } catch (e: IllegalArgumentException) {
        // Base64 that does not parse — the line is dropped,
        // never fatal.
        null
    }
}

/**
 * Stored saved accounts back into a live list — the
 * arrival-order rows folded through
 * [savedAccountsWithLogin], so the restored list is newest
 * first, deduped the model's own way (a re-login moves to
 * the top), and capped at [SAVED_ACCOUNTS_CAP]. The first
 * row is always the last login, so the restored list and
 * the step-164 prefill agree.
 */
fun restoredSavedAccounts(entries: List<LoginPrefill>): List<LoginPrefill> =
    entries.takeLast(SAVED_ACCOUNTS_CAP).fold(emptyList<LoginPrefill>()) { accounts, entry ->
        savedAccountsWithLogin(accounts, entry.grid, entry.username)
    }
