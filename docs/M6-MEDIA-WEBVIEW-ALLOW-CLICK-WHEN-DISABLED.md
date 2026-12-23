# M6 step 714 — media WebViews pin click-when-disabled off

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `08f274341ca84f7ea74b70aec7b6d2332154344d`
(local `6898a73d7f64bedfd12f88d4cf92ad4cade82dff`,
tree `8709f4aa129001b168fac62f470d961d779d6c68`
verified local = remote).

## The gap

Click-when-disabled was unset
anywhere in the media source, so a
theme or platform style setting
`android:allowClickWhenDisabled`
could let the container take clicks
while disabled in a way the wearer
never chose. The scroll capture
hint pin (step 713) and the
clickable / enabled pins did not
cover it. (First candidate,
scrollbarAlwaysDrawHorizontalTrack,
has no public setter in the API-34
android.jar verify compiles
against.)

## The fix

`lockDownAllowClickWhenDisabled`
in `AndroidMediaDecoderSource.kt`
pins it at creation to off, the
platform default, guarded to
API 31+ (`S`; older runtimes have
no such switch). It runs on the
standing page (before JavaScript
is enabled, after
`lockDownScrollCaptureHint`) and
the throwaway new-window
transport, like the steps 591-713
lockdowns.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Clicks while enabled: the media
  page's own interaction, left
  standing deliberately (this pin
  only refuses a theme-supplied
  click-when-disabled on the
  container).
- First-party cookie / DOM-storage
  persistence across faces: a later
  survey's call (clearing would break
  media-page sessions).
- Service-worker registration itself /
  worker network loads
  (`blockNetworkLoads`): refusing them
  could break pages whose loads are
  mediated by their worker; a later
  survey's / Joe's call.
- Text autosizing / layout algorithm:
  could change how authored pages lay
  out; a later survey's / Joe's call,
  not a chrome pin.

## Verification

Harness section 768, 8 checks, 8442
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 767 adjacency moved to the
step-714 call that now follows the
scroll capture hint pin, and its
API-31 guard count rose to two.
Whole `verify.sh` — section 768 all
8 PASS, no FAIL, harness PASS,
Android compile passed; native 127,
NDK gone.
