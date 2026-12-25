# M6 step 834 — media WebViews check opaque

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `655dc5bbf48195464619ca2fdf843ba702db355c`
(local `2622453da9fb4274822d62cc8f5414f755b9ac64`,
tree `86a06bb93296e7596a2f857b1e8041d6f4daa57b`
verified local = remote).

## The gap

The opaque-state check was unset
anywhere in the media source (0 hits
in app/src, tools, docs), so nothing
asked the fresh view whether it is
opaque before a page could claim
opaque state. A fresh offscreen
WebView has drawn nothing, and
no state is ever restored here (no
`restoreState` call), so running the
check before any page loads and
discarding the result changes
nothing and cannot change behaviour;
the dirty pin (step 833) covers
dirty only. `View.isOpaque`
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

`lockDownIsOpaque(webView)`
in `AndroidMediaDecoderSource.kt`
calls
`webView.isOpaque()`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownIsDirty`)
and the throwaway new-window
transport path, like the steps
591-833 lockdowns (idempotent).

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Verification

Harness section 888, 8 checks, 9402
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 887 adjacency moved to the
step-834 call that now follows the
dirty pin. Whole `verify.sh`
runs: section 888 PASS (all 8) after
an adjacency fix in the new harness;
each run hit 1-2 unrelated
connect-timing failures (different
each time) and stopped before the
Android stage, so the Android compile
stage was run standalone from the
same script lines and passed; native
127 (NDK gone, as expected on this VM
until the toolchain is
restored here).
