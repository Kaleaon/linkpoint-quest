package app.linkpoint.quest.xr

/**
 * M6 parity, step 90 — the status line after a requested record lands
 * (docs/M6-STATUS-CLEAR-ON-LANDING.md).
 *
 * Pure Kotlin, no Android imports: the rule both record views share —
 * the resident profile (M6 step 46, refreshed on reopen in step 85)
 * and the object inspector (M6 step 81, refreshed on reopen in step
 * 84, refreshed by its own button in step 89). A request narrates
 * itself on its view's status line — "LOADING..." on a first request,
 * "REFRESHING..." on a re-ask while a record is already on show —
 * and the narration stood after the reply landed, until the view
 * closed or reopened: the record was on show and the line still
 * claimed it was coming. The landing clears the narration, so a
 * blank status line beside a record on show is the idle signal, the
 * way the inspector's REFRESH button going teal again already is. A
 * failed request draws no reply, so its "NOT CONNECTED" — or any
 * other status the request did not set — stands untouched.
 *
 * The rule clears exactly the loading narration, nothing else: a
 * confirmation ("ABOUT SAVED" after an about edit — the edit's
 * re-ask never narrates, so the save stands until the wearer does
 * something else), an instruction ("TYPE THE NEW ABOUT" while the
 * keyboard is open), or an error ("NOT CONNECTED") is not the
 * request's narration, and a reply for another subject clears
 * nothing — the wearer may have a refresh out for one resident
 * while reading another's cached profile.
 *
 * A request whose reply never comes is the same narration aged
 * out (M6 step 91, docs/M6-RECORD-TIMEOUT.md): the frame loop
 * ticks [recordStatusAfterTimeout] once per iteration, and past
 * [RECORD_REQUEST_TIMEOUT_MS] the line reads "NO ANSWER" — an
 * error, the reply-failure name beside "NOT CONNECTED"'s
 * send-failure name — and the entry is marked failed, so the
 * panel's body reads COULD NOT LOAD beside it. A reply that
 * lands late still clears the line: the aged-out narration is
 * the same request's narration, and the record is on show now.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The status line while a first request for a record is in flight. */
const val RECORD_STATUS_LOADING: String = "LOADING..."

/** The status line while a re-ask for a record already on show is in flight. */
const val RECORD_STATUS_REFRESHING: String = "REFRESHING..."

/**
 * How long a record request may narrate itself before the line
 * names the miss (M6 step 91): 30 s — the region connect's
 * handshake wait is the family's slow-grid bound, and a
 * dataserver round trip for one profile or one object's
 * properties answers well inside it when the grid is answering
 * at all.
 */
const val RECORD_REQUEST_TIMEOUT_MS: Long = 30_000L

/** The status line when a record request's reply never came — an error, the reply-failure name beside "NOT CONNECTED"'s send-failure name. */
const val RECORD_STATUS_NO_ANSWER: String = "NO ANSWER"

/**
 * The status line after the requested record lands: the text and the
 * error flag to show. When the reply is for the view's open subject
 * ([forOpenSubject]) and the line still reads a loading narration
 * ([RECORD_STATUS_LOADING] / [RECORD_STATUS_REFRESHING] — or the
 * aged-out [RECORD_STATUS_NO_ANSWER], the same request's narration
 * when the reply lands late), the narration clears — the record is
 * on show now — and the error flag clears with it (a loading
 * narration never carries an error, and a late landing answers the
 * timeout's claim). Anything else stands: another status is a
 * confirmation, an instruction or an error the landing must not
 * wipe, and a reply for another subject is not this view's record
 * landing.
 */
fun recordStatusAfterLanding(
    currentText: String,
    currentError: Boolean,
    forOpenSubject: Boolean,
): Pair<String, Boolean> =
    if (forOpenSubject &&
        (currentText == RECORD_STATUS_LOADING ||
            currentText == RECORD_STATUS_REFRESHING ||
            currentText == RECORD_STATUS_NO_ANSWER)
    ) {
        "" to false
    } else {
        currentText to currentError
    }

/**
 * Whether a record request's clock has run out (M6 step 845,
 * docs/M6-RECORD-TIMEOUT-NARRATION.md): the request went out
 * ([requestedAtMs], 0 meaning none outstanding) at least
 * [RECORD_REQUEST_TIMEOUT_MS] ago — or the stamp sits in the
 * future, a wall clock that ran backwards, whose age can
 * never be known (the steps 838-844 expiry family rule).
 * Judged on the clock alone, never on the status line: a
 * refresh of a standing record narrates nothing, and several
 * asks share one status line, so gating expiry on the line
 * still reading a loading narration left those asks loading
 * forever, their REFRESH guards wedged shut.
 */
fun recordRequestExpired(requestedAtMs: Long, nowMs: Long): Boolean {
    if (requestedAtMs <= 0L) return false
    val ageMs = nowMs - requestedAtMs
    return ageMs < 0L || ageMs >= RECORD_REQUEST_TIMEOUT_MS
}

/**
 * The status line when a record request has been out too long:
 * the text and the error flag to show. When the line still reads
 * a loading narration ([RECORD_STATUS_LOADING] /
 * [RECORD_STATUS_REFRESHING]) and the request went out
 * ([requestedAtMs], 0 meaning no request outstanding) at least
 * [RECORD_REQUEST_TIMEOUT_MS] ago ([nowMs]), the line names the
 * miss — [RECORD_STATUS_NO_ANSWER], an error — so the wearer
 * stops waiting on a reply that is not coming. Anything else
 * stands: another status is a confirmation, an instruction or
 * an error the timeout must not wipe, and a request still inside
 * its window keeps narrating.
 */
fun recordStatusAfterTimeout(
    currentText: String,
    currentError: Boolean,
    requestedAtMs: Long,
    nowMs: Long,
): Pair<String, Boolean> =
    if (recordRequestExpired(requestedAtMs, nowMs) &&
        (currentText == RECORD_STATUS_LOADING || currentText == RECORD_STATUS_REFRESHING)
    ) {
        RECORD_STATUS_NO_ANSWER to true
    } else {
        currentText to currentError
    }
