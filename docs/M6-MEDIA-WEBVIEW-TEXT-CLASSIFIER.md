# M6 step 603 — media WebViews refuse the platform text classifier

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `be6b8a321cdc0a147971894aca951db2920c8b4f`
(local `ee08bfb65161c1e4d01be2b5fcee8d09885aebdc`,
tree `49b9db51c06136371a057297428622f7e738ea2d`
verified local = remote).

## The gap

Step 602 removed the text-selection
action-mode menu items (Share / Web
Search / Process Text) from the media
WebViews. The platform text classifier
is a separate reader on the same
selection path: when text is selected
— a double-tap word select, or
keyboard selection in a field the
wearer is typing into via the VR
keyboard — the classifier receives the
selected page text, or text the wearer
typed into an object-owner page, with
surrounding context, to classify
entities (addresses, phone numbers,
one-time codes) and suggest actions.
That read happens outside the page and
outside VR, and its suggestions are
flat chrome the wearer cannot use. The
classifier rode its platform default.

## The fix

`lockDownTextClassifier` in
`AndroidMediaDecoderSource.kt` pins
`TextClassifier.NO_OP` via
`WebView.setTextClassifier` on every
media WebView this source creates: the
standing page (before JavaScript is
enabled) and the throwaway new-window
transport. `setTextClassifier` and
`TextClassifier.NO_OP` are API 26+,
under minSdk 29, so no guard is needed
(checked against the SDK android.jar).
Selection itself, taps, drag-scroll,
typing and script work as before; only
the classifier read and its
smart-selection suggestions are gone.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk `Caps.fetch` reply parse:
  vendored, a SEAM divergence if taken;
  the step-588 shell filter is the check.
- First-party cookie / DOM-storage
  persistence across faces: a later
  survey's call (clearing would break
  media-page sessions).

## Verification

Harness section 657, 8 checks, 7554
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS
(7554 checks), Android compile passed,
native 127 (NDK gone).
