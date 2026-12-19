package app.linkpoint.quest.session

import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.xr.VrKeyboardEdit

/**
 * M6 step 415 — keyboard into a focused
 * media page (docs/M6-MEDIA-KEYBOARD.md).
 *
 * Steps 411/413/414 delivered taps and
 * drag-scroll into a live page, but a page
 * field the wearer tapped could never be
 * typed into: the VR keyboard typed only
 * panel drafts. This file is the pure
 * half of closing that gap the way a
 * desktop viewer does — the page itself
 * says whether a text field holds DOM
 * focus, and only then does the keyboard
 * open:
 *
 * - [MEDIA_FIELD_PROBE_JS] asks the page
 *   for its active element's kind after a
 *   delivered tap lifts. It reads the tag,
 *   the input type, contentEditable,
 *   readOnly and disabled — never the
 *   field's value, which is the wearer's
 *   text and none of this shell's
 *   business.
 * - [mediaFieldKind] parses the probe's
 *   answer: text-like inputs, textarea
 *   and contentEditable open the
 *   keyboard; password opens it masked;
 *   buttons, checkboxes, selects, hidden
 *   and every unknown answer open
 *   nothing — a keyboard over a page
 *   with no field would type into the
 *   void and claim otherwise.
 * - [mediaKeyActionFor] turns one VR
 *   keyboard edit into the key action
 *   owed to the page. DONE owes nothing:
 *   it closes the keyboard, it does not
 *   submit the form. ENTER (M6 step 416,
 *   docs/M6-ENTER-KEY.md) is its own key:
 *   the real ENTER a hardware keyboard
 *   sends, so a form that submits on
 *   Enter submits because the wearer
 *   pressed Enter, never because they
 *   left.
 *
 * The session forwards actions only to
 * the focused live page, URL pinned like
 * every touch phase; the Android source
 * re-checks its guards at dispatch and
 * turns actions into real KeyEvents.
 * Typed text is never logged.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** What kind of page field holds DOM focus. */
enum class MediaFieldKind {
    /** A text-like input (text/search/email/url/tel/number). */
    TEXT,

    /** A password input — the keyboard mirror draws masked. */
    PASSWORD,

    /** A textarea. */
    TEXTAREA,

    /** A contentEditable element. */
    CONTENT_EDITABLE,
    ;

    /** True when the keyboard's mirror must mask what was typed. */
    val masked: Boolean get() = this == PASSWORD
}

/**
 * The probe script the platform source
 * evaluates in the page after a delivered
 * tap lifts (UP, never CANCEL — a taken
 * hold focuses nothing the wearer chose).
 * Answers one short kind string, or the
 * empty string when no text field holds
 * focus. It never reads a value.
 */
const val MEDIA_FIELD_PROBE_JS: String =
    "(function(){var e=document.activeElement;" +
        "if(!e)return '';" +
        "if(e.disabled||e.readOnly)return '';" +
        "var t=(e.tagName||'').toLowerCase();" +
        "if(t==='textarea')return 'textarea';" +
        "if(t==='input'){var k=(e.type||'text').toLowerCase();" +
        "if(k==='password')return 'password';" +
        "if(['text','search','email','url','tel','number']" +
        ".indexOf(k)>=0)return 'text';" +
        "return '';}" +
        "if(e.isContentEditable)return 'contenteditable';" +
        "return '';})()"

/**
 * The field kind a probe answer names,
 * or null when no keyboard is owed.
 * evaluateJavascript answers JSON: a
 * string arrives quoted, a JS null or
 * undefined arrives as the bare word.
 * Anything unrecognised — a button, a
 * select, a malformed answer — is null,
 * never a guessed field.
 */
fun mediaFieldKind(probe: String?): MediaFieldKind? {
    val raw = probe?.trim() ?: return null
    val unquoted = if (
        raw.length >= 2 && raw.first() == '"' && raw.last() == '"'
    ) {
        raw.substring(1, raw.length - 1)
    } else {
        raw
    }
    return when (unquoted.lowercase()) {
        "text" -> MediaFieldKind.TEXT
        "password" -> MediaFieldKind.PASSWORD
        "textarea" -> MediaFieldKind.TEXTAREA
        "contenteditable" -> MediaFieldKind.CONTENT_EDITABLE
        else -> null
    }
}

/** One key action owed to a focused page field. */
sealed interface MediaKeyAction {
    /** Type this character into the field. */
    data class Char(val ch: kotlin.Char) : MediaKeyAction {
        // The typed character never rides a toString
        // (M6 step 514).
        override fun toString(): String =
            "Char(ch=<redacted>)"
    }

    /** Delete the character before the field's caret. */
    data object Backspace : MediaKeyAction

    /** Move the field's caret one character left. */
    data object CursorLeft : MediaKeyAction

    /** Move the field's caret one character right. */
    data object CursorRight : MediaKeyAction

    /** The real ENTER key (M6 step 416). */
    data object Enter : MediaKeyAction
}

/**
 * The key action one VR keyboard edit
 * owes the page, or null when it owes
 * none: DONE closes the keyboard and
 * sends nothing — submitting a form the
 * wearer only meant to leave would be a
 * faked ENTER.
 */
fun mediaKeyActionFor(edit: VrKeyboardEdit): MediaKeyAction? =
    when (edit) {
        is VrKeyboardEdit.Char -> MediaKeyAction.Char(edit.ch)
        VrKeyboardEdit.Backspace -> MediaKeyAction.Backspace
        VrKeyboardEdit.CursorLeft -> MediaKeyAction.CursorLeft
        VrKeyboardEdit.CursorRight -> MediaKeyAction.CursorRight
        VrKeyboardEdit.Enter -> MediaKeyAction.Enter
        VrKeyboardEdit.Done -> null
    }

/**
 * One owed key delivery for the platform
 * source: the face, the URL it stood on
 * (never logged), and the action. A
 * source with no live WEB decoder for
 * the face on that URL drops it whole,
 * the touch phases' rule.
 */
data class MediaKeyDelivery(
    val key: MediaFaceKey,
    val url: String,
    val action: MediaKeyAction,
) {
    // The page address and typed key never ride a
    // toString (M6 step 514).
    override fun toString(): String =
        "MediaKeyDelivery(key=$key, " +
            "url=<redacted>, action=<redacted>)"
}

/** The focused live page a key would land on: its key + pinned URL. */
data class MediaKeyTarget(
    val key: MediaFaceKey,
    val url: String,
) {
    // The page address never rides a toString
    // (M6 step 514).
    override fun toString(): String =
        "MediaKeyTarget(key=$key, " +
            "url=<redacted>)"
}

/**
 * Whether a field-focus probe may open
 * the media keyboard: a real text field
 * kind, on the very page that stands
 * focused and live, and no other
 * keyboard already up. A probe for a
 * page that lost focus, moved URL, or
 * died under the tap opens nothing; a
 * panel view already showing is never
 * hijacked ([panelBusy] — the caller
 * reads its own view state).
 */
fun mediaKeyboardShouldOpen(
    kind: MediaFieldKind?,
    probeKey: MediaFaceKey,
    probeUrl: String,
    focused: MediaKeyTarget?,
    panelBusy: Boolean,
): Boolean =
    kind != null &&
        !panelBusy &&
        focused != null &&
        focused.key == probeKey &&
        focused.url == probeUrl
