# M6 step 831 — media WebViews check attached to window

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `28aada6fc13378b296b5af16a0842305f1e9ac83`
(local `fa461172d9639d419884a0a186bb10d0942e848c`,
tree `a8ffa4a5198dc49f7d089b3ed626da59f4b1f125`
verified local = remote).

## The gap

The attachment-state check was unset
anywhere in the media source (0 hits
in app/src, tools, docs), so nothing
asked the fresh view whether it is
attached to a window before a page
could claim attachment state. A fresh
offscreen WebView is not attached to
any window, and no state is ever
restored here (no `restoreState`
call), so running the check before
any page loads and discarding the
result attaches nothing and cannot
change behaviour; the text-editor pin
(step 830) covers editing only.
`View.isAttachedToWindow` confirmed
in the android-34 android.jar via
javap (public instance method
returning boolean on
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

`lockDownIsAttachedToWindow(webView)`
in `AndroidMediaDecoderSource.kt`
calls
`webView.isAttachedToWindow()`.
It runs on the standing WebView path
(before JavaScript is enabled, after
`lockDownOnCheckIsTextEditor`)
and the throwaway new-window
transport path, like the steps
591-830 lockdowns (idempotent).

Shell-owned only; no trunk change, so
no SEAM entry is owed.

## Verification

Harness section 885, 8 checks, 9378
total; `verify.sh` list updated (the
harness file joins the compile line).
Section 884 adjacency moved to the
step-831 call that now follows the
text-editor pin. Whole `verify.sh`
run: section 885 PASS (all 8); first
run one unrelated connect-timing
failure (TeleportFinish re-enter),
rerun harness PASS (no FAIL),
Android compile passed, native 127
(NDK gone, as expected on this VM
until the toolchain is
restored here).
