# M6 step 415 — keyboard into a focused media page

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 411/413/414 delivered taps and
drag-scroll into a live page, and step
414 recorded the gap plainly: "No
keyboard into a focused field." The VR
keyboard existed (M4 step 5) but typed
only panel drafts, and no controller
button is free to summon it — Y is chat,
X is radar, A jumps, B toggles flying,
menu is the OS's. The summon that needs
no invented gesture is the desktop
viewer's: the page itself reports a text
field in DOM focus after the wearer's
tap, and the keyboard answers. JavaScript
is already enabled on the step-410
WebView, so the report is one
`evaluateJavascript` probe reading the
active element's kind — tag, input type,
contentEditable, readOnly, disabled —
never its value.

## What landed

- `quest/session/MediaKeyboard.kt`
  (pure): `MEDIA_FIELD_PROBE_JS` (kind
  only, never a value), `mediaFieldKind`
  (text/search/email/url/tel/number →
  TEXT, password → PASSWORD masked,
  textarea, contentEditable; buttons,
  checkboxes, selects, hidden, readOnly
  and every unknown answer open
  nothing), `mediaKeyActionFor` (char /
  backspace / caret moves; DONE owes
  nothing), and `mediaKeyboardShouldOpen`
  (real field kind, on the very page
  standing focused and live, panel not
  busy).
- `ViewerSession`: `focusedMediaPage`
  (the one focused impl while it is a
  live WEB page), `typeMediaKey`
  (forwards through the new
  `mediaKeyDelivery` hook with the URL
  pinned, counted; false — forwarding
  nothing — when disconnected, hookless,
  or no focused live page stands, so no
  caller mirrors a keystroke no page
  received), hook cleared on disconnect.
  Object and parcel pages type alike,
  the parcel under `PARCEL_MEDIA_KEY`.
- `MediaDecoderSource.deliverKey` (default
  drops everything) and the Android
  source: after a delivered tap lifts
  (UP only — a CANCEL is a hold taken
  away, not a field the wearer chose)
  the probe evaluates and the answer
  reports through `onFieldFocus`, dropped
  whole if the decoder was replaced
  meanwhile. Keys dispatch on the main
  thread under the touch DOWN guards
  (standing WEB decoder, URL pinned,
  page finished, not paused):
  characters ride `KeyCharacterMap`'s
  own event sequence — real keycodes +
  meta, down and up, the keys a hardware
  keyboard sends — backspace and caret
  moves are `KEYCODE_DEL` /
  `KEYCODE_DPAD_LEFT` / `RIGHT` down+up.
  A character the map cannot produce
  drops, never a guessed keycode. The
  WebView takes focus first; the capture
  refreshes at once so the face shows
  the keystroke. URLs and typed text are
  never logged.
- Activity: `onMediaFieldFocus` opens
  the VR keyboard on the new
  `LoginFormField.MEDIA_PAGE` field
  (label "MEDIA PAGE", no form rect,
  never a form tap) only when the panel
  is not already showing a view — a chat
  or radar view is never hijacked by a
  page behind it — raising the panel
  itself and remembering it did, so DONE
  hides it again (the script dialog's
  rule). Edits go to the page first; only
  a forwarded key lands in the mirror
  draft the value box shows, masked for
  a password field (`VrKeyboardState.masked`).
  A page that died, paused, or lost focus
  under typing closes the keyboard whole
  ("MEDIA PAGE GONE"). DONE sends
  nothing and clears the mirror; the
  chat/radar toggles clear it too.
  Status reads MEDIA KEYBOARD on open.

## Recorded choices and gaps

- The mirror is what was typed since
  this opening, not the field's text:
  the field's own value is never read,
  so a pre-filled field shows an empty
  mirror while the page holds its text,
  and backspacing past the mirror's
  start still deletes in the page (the
  key forwards; the mirror just stops
  shrinking). Honest, and recorded.
- No ENTER: the keyboard has no ENTER
  key and DONE does not submit — a form
  that needs Enter to submit cannot be
  submitted from VR yet. Adding an ENTER
  key is a layout change for every field
  and its own step.
- The keyboard opens only from a tap
  that focuses a field while the panel
  is down. A field focused while a panel
  view stands gets no keyboard until the
  wearer closes the view and taps again;
  there is no TYPE button anywhere.
- Whether an offscreen, unattached
  WebView routes dispatched KeyEvents to
  the DOM field, and whether the probe's
  activeElement reflects the dispatched
  touch, are device checks — compile-
  verified only here, like the touch
  dispatch itself.
- Number/date-like inputs get the same
  keyboard; no per-type layout. Select
  and file inputs open nothing.

Harness section 469
(`tools/ProbeHarnessMediaKeyboard.kt`),
12 checks: probe parse (kinds, masked,
no-field answers), probe script never
reading a value, edit mapping with DONE
sending nothing, the open decision,
session typing to the focused live page
with refusals (unfocused, non-live,
hookless, disconnected) and the parcel
page under its synthetic key, the
masked mirror render + field label/rect,
activity and platform pins. No check
claims a page field received a key.

## Next

First Quest run (WebView draw + touch
incl. drag-scroll, field probe + key
dispatch into a real page field,
ImageReader format, V orientation,
parcel video + page click/drag/type on
a screen prim) or the next M6 parity
piece. Asset Blacklist only if Joe
wants.

## Landing

Step landed Dec 16, 2026: remote
f9caedb090db681162a3d8f940054c3d8196d7fd,
tree e1c162e15a4d258aa29b20299afe2c5c919d623d
verified local = remote, sync gate OK, 422
ref-create standing, patch_ref 200, head
re-read separately. Verify: run 1 section
469 all PASS, Android compile failed on
one exhaustive when missing the MEDIA_PAGE
branch (fixed); run 2 exit 0, "M2 verify
OK", section 469 all PASS, 5586 total.
UNVERIFIED-ON-DEVICE.
