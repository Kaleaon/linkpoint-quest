# M6 step 431 — media client cert refused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 430 closed the bad-certificate and
HTTP-auth members of the silent-drop
family; grep confirmed the next one
still stood open: no
`onReceivedClientCertRequest` anywhere
in code, so a media page whose server
asked for a client certificate (mutual
TLS) took the platform default —
cancelled, but silently. The wearer saw
a dead face and never learned a
certificate was the reason. HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls,
unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 430's:
  `MediaClientCert` (REFUSED, always —
  no input presents a certificate) and
  the status line (`FACE n CLIENT CERT
  REFUSED` / `PARCEL CLIENT CERT
  REFUSED`; the host, port, key types
  and issuers never ride it).
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `onReceivedClientCertRequest`. It
  cancels the request first — proceed
  and ignore are never called anywhere
  in the file — then a current decoder
  reports through the new `onClientCert`
  callback; a stale decoder's request is
  still cancelled but reports nothing.
  The step-421 new-window transport
  client gains the same override:
  cancel, and the capture closes as a
  refusal.
- `QuestVrActivity` wires the callback
  to `onMediaClientCert`, reporting on
  the media controls panel when it shows
  that object, else on the touch status
  line (parcel media's only line) —
  steps 420-430's reporting shape
  unchanged. The handler moves nothing
  and tells the sim nothing.

## Recorded choices and gaps

- **No certificate surface, ever, by
  default:** a client-certificate
  request is a hard refusal — neither
  proceed-with-a-certificate nor ignore
  (continue without one) is offered.
  Letting the wearer pick a certificate
  for a media prim is Joe's call,
  unbuilt; the pure classifier states
  the rule over exactly the inputs such
  a surface would have to re-decide.
- The request's host, port, key types
  and issuers are never read, shown or
  logged — they are page content, and
  the coarse refusal is all the wearer
  needs to know the page wanted a
  certificate the viewer will not give.
- Whether Horizon OS's WebView delivers
  this callback for the offscreen page
  exactly as stock Android documents is
  a device check for the first Quest
  run.
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 485
(`tools/ProbeHarnessMediaClientCert.kt`),
8 checks: refusal over every input,
status lines (face / parcel, no host),
platform pins (standing client cancels
and reports, proceed and ignore nowhere
in the file, stale still cancelled
before the report gate; transport
cancels and closes as a refusal),
activity pins (wiring, panel-else-touch
report, handler never navigates or
controls the sim). No check claims a
WebView ran.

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
page behind HTTP auth + a page whose
server asks for a client certificate on
a real media prim) or the next M6 parity
piece; HOME/reload and Asset Blacklist
only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
bd2390add29e4530b1540033d254ca4ca875fa2b,
tree 71987b18457bde0ca65019432c76ced9e0be3b84
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one
run, harness all PASS (5744 total,
section 485 included) and the Android
compile stage passed, then the native
stage stopped exit 127 -- the NDK r27c
tree is gone from this VM (disk
cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering it
passed; the native check is owed once
an NDK stands again.
UNVERIFIED-ON-DEVICE.
