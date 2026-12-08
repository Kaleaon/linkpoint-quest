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
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The status line while a first request for a record is in flight. */
const val RECORD_STATUS_LOADING: String = "LOADING..."

/** The status line while a re-ask for a record already on show is in flight. */
const val RECORD_STATUS_REFRESHING: String = "REFRESHING..."

/**
 * The status line after the requested record lands: the text and the
 * error flag to show. When the reply is for the view's open subject
 * ([forOpenSubject]) and the line still reads a loading narration
 * ([RECORD_STATUS_LOADING] / [RECORD_STATUS_REFRESHING]), the
 * narration clears — the record is on show now — and the error flag
 * clears with it (a loading narration never carries an error).
 * Anything else stands: another status is a confirmation, an
 * instruction or an error the landing must not wipe, and a reply for
 * another subject is not this view's record landing.
 */
fun recordStatusAfterLanding(
    currentText: String,
    currentError: Boolean,
    forOpenSubject: Boolean,
): Pair<String, Boolean> =
    if (forOpenSubject &&
        (currentText == RECORD_STATUS_LOADING || currentText == RECORD_STATUS_REFRESHING)
    ) {
        "" to false
    } else {
        currentText to currentError
    }
