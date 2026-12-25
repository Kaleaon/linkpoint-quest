# M6 step 833 — media WebViews check dirty

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `3c08d14d40757370e873b4095b9bbbf8c43a382d`
(local `41208fe5a258f1dafb4faa303d9d1755a83e1099`,
tree `883d0d80f2dd900c81513120afa011ec5e98c64e`
verified local = remote).

## The gap

The dirty-state check was unset
anywhere in the media source (0 hits
in app/src, tools, docs), so nothing
asked the fresh view whether it is
dirty before a page could claim
dirty state. A fresh offscreen
WebView has drawn nothing, and
no state is ever restored here (no
`restoreState` call), so running the
check before any page loads and
discarding the result invalidates
nothing and cannot change behaviour;
the laid-out pin (step 832) covers
laid-out only. `View.isDirty`
confirmed in the android-34
android.jar via javap (public
instance method returning boolean on
`android.view.View`).

Surveyed and rejected this step:
`cancelLongPress`, `cancelDragAndDrop`,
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

`lockDownIsDirty(webView)`
in `AndroidMediaDecoderSource.kt`
calls
`webView.isDirty()`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownIsLaidOut`)
and the throwaway new-window
transport path, like the steps
591-832 lockdowns (idempotent).

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Verification

Harness section 887, 8 checks, 9394
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 886 adjacency moved to the
step-833 call that now follows the
laid-out pin. Whole `verify.sh`
run: section 887 PASS (all 8),
harness PASS (no FAIL), Android
compile passed, native
127 (NDK gone, as expected on this VM
until the toolchain is
restored here).
