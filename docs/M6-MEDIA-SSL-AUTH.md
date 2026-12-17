# M6 step 430 — media SSL / HTTP auth refused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 429 named these the next members
of the silent-drop family, and grep
confirmed it: no `onReceivedSslError`
and no `onReceivedHttpAuthRequest`
anywhere in code, so a media page with
a bad TLS certificate, or one behind
HTTP basic/digest auth, took the
platform default — cancelled, but
silently. The wearer saw a dead face
and never learned why. HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls,
unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 429's:
  `MediaSslErrorKind` (NOT_YET_VALID /
  EXPIRED / HOST_MISMATCH / UNTRUSTED /
  INVALID) classified from the
  platform's primary-error code (date
  invalid, invalid and anything unknown
  read INVALID), `MediaSslError`
  (REFUSED, always — no input lets a
  page past TLS), `MediaHttpAuth`
  (REFUSED, always — no credential is
  ever supplied), and the status lines
  (`FACE n SSL EXPIRED REFUSED` /
  `FACE n HTTP AUTH REFUSED` /
  `PARCEL ...`; the URL, host, realm
  and certificate never ride them).
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `onReceivedSslError` and
  `onReceivedHttpAuthRequest`. Both
  cancel their handler first — proceed
  is never called anywhere in the file
  — then a current decoder reports
  through the new `onSslError` /
  `onHttpAuth` callbacks; a stale
  decoder's load/challenge is still
  cancelled but reports nothing. The
  step-421 new-window transport client
  gains the same overrides: cancel,
  and the capture closes as a refusal.
- `QuestVrActivity` wires both
  callbacks to `onMediaSslError` /
  `onMediaHttpAuth`, reporting on the
  media controls panel when it shows
  that object, else on the touch status
  line (parcel media's only line) —
  steps 420-429's reporting shape
  unchanged. The handlers move nothing
  and tell the sim nothing.

## Recorded choices and gaps

- **No proceed surface, ever, by
  default:** a certificate error is a
  hard refusal. Letting the wearer
  override TLS for a media prim — and
  any credential entry for HTTP auth —
  is Joe's call, unbuilt; the pure
  classifiers state the rule over
  exactly the inputs such a surface
  would have to re-decide.
- A main-frame SSL failure may also
  arrive through `onReceivedError`,
  whose existing path retires the
  decoder through the bounded retry;
  this step does not retire anything
  itself, so a subresource certificate
  failure reports without killing a
  page that otherwise stands.
- Whether Horizon OS's WebView delivers
  these callbacks for the offscreen
  page exactly as stock Android
  documents is a device check for the
  first Quest run.
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 484
(`tools/ProbeHarnessMediaSslAuth.kt`),
10 checks: kind classification (all
six platform codes + unknown), both
refusals over every input, status
lines (face kinds / parcel / auth, no
URL), platform pins (standing client
cancels and reports, proceed nowhere
in the file, stale still cancelled;
transport cancels and closes as a
refusal), activity pins (wiring,
panel-else-touch report, handlers
never navigate or control the sim).
No check claims a WebView ran.

## Next

First Quest run (media draw/touch/drag/
type/ENTER + controls panel + link click
+ seek + download click + `_blank` link
+ BACK/FWD + a plain link to a download
+ a page that calls `window.close()` +
a page that calls `alert()`/`confirm()` +
a page that asks for camera/microphone/
geolocation + a page with a file input +
a page with a beforeunload handler
navigated away from + a page heavy
enough to crash or lose its renderer +
a page with a bad TLS certificate + a
page behind HTTP auth on a real media
prim) or the next M6 parity piece;
HOME/reload and Asset Blacklist only
if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
f10478efcca5500fe6d5a5c5e2967d36a2f35440,
tree fdd9f7407dca4546b0f4ffc7410f8fb294a8c686
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: first
run section 484 all PASS with one
unrelated timing failure (connect
failed re-enter, 200 ms handshake
budget on a loaded VM); second run
harness all PASS (5736 total) and the
Android compile stage passed, then the
native stage stopped exit 127 -- the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering it
passed; the native check is owed once
an NDK stands again.
UNVERIFIED-ON-DEVICE.
