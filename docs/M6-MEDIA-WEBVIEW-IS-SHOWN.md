# M6 step 837 — media WebViews check isShown

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `f9491edc4decb487482747150056d52f985b5e65`
(local `820c3d70322bc22070c09017c7bc04b8f2405a5a`,
tree `4e7549e77d9dbe73564b917c0e684d387f00c817`
verified local = remote).

## The gap

The shown-state check was unset
anywhere in the media source (0 hits
for `isShown` in app/src, tools and
docs), so nothing asked the fresh
view whether it is shown before a
page could claim shown state. A
fresh offscreen WebView is attached
to no ancestor chain, and no state
is ever restored here (no
`restoreState` call), so running the
check before any page loads and
discarding the result changes
nothing and cannot change behaviour;
the focused pin (step 836) asked
about focus only. `View.isShown`
confirmed in the android-34
android.jar via javap (public
instance method returning boolean on
`android.view.View`).

Surveyed and rejected this step:
`isEnabled`, `isClickable`,
`isLongClickable`, `isPressed`,
`isSelected`, `isActivated`,
`isHovered`, `isContextClickable`
and `isScrollContainer` already
appear in tools/docs from their
setter pins; `cancelLongPress`,
`cancelDragAndDrop`,
`releasePointerCapture` and
`clearFocus` are already pinned by
earlier lockdowns; `clearAnimation`
duplicates the `setAnimation(null)`
pin already set; `CookieManager`
cookie removal and
`WebStorage.deleteAllData` would
break first-party media-page
sessions; `WebView.pauseTimers` is
app-global and would stall every
WebView, not just this one; font
families/sizes and
`blockNetworkLoads` stay a later
survey's / Joe's call.

## The fix

`lockDownIsShown(webView)`
in `AndroidMediaDecoderSource.kt`
calls
`webView.isShown()`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownIsFocused`)
and the throwaway new-window
transport path, like the steps
591-836 lockdowns (idempotent).

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Verification

Harness section 891, 8 checks, 9426
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 890 adjacency moved to the
step-837 call that now follows the
focused pin. Whole `verify.sh` run:
section 891 PASS (all 8), harness
PASS, Android compile passed; native
127 expected (NDK gone on this VM
until the toolchain is restored).
