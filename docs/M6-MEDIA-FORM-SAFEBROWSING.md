# M6 step 432 — media form resubmit + Safe Browsing refused

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 431 named these two defaults next;
grep confirmed both still stood open: no
`onFormResubmission` and no
`onSafeBrowsingHit` anywhere in code. A
history move landing on a POST result
took the platform default — dontResend,
silently — so the wearer saw a page that
did not reload and never learned form
resubmission was the reason. A Safe
Browsing hit took the platform default
interstitial: a full-page browser surface
on an offscreen media face, carrying a
proceed path the wearer cannot
meaningfully judge in-world. HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls,
unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 431's:
  `MediaFormResubmission` (REFUSED,
  always — form data is never replayed)
  and `MediaSafeBrowsing` (REFUSED,
  always) with `MediaSafeBrowsingKind`
  mapped from the platform threat code
  (verified against the SDK android.jar:
  UNKNOWN 0, MALWARE 1, PHISHING 2,
  UNWANTED_SOFTWARE 3, BILLING 4; any
  other code reads UNKNOWN). Status
  lines: `FACE n FORM RESUBMIT REFUSED`
  / `PARCEL FORM RESUBMIT REFUSED` and
  `FACE n SAFE BROWSING <kind> REFUSED`
  / `PARCEL SAFE BROWSING <kind>
  REFUSED`; the URL and form data never
  ride them.
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `onFormResubmission` (dontResend sent
  first; resend never sent anywhere in
  the file) and `onSafeBrowsingHit`
  (`backToSafety(true)` first; proceed
  and showInterstitial never called
  anywhere in the file). A current
  decoder reports through the new
  `onFormResubmission` / `onSafeBrowsing`
  callbacks; a stale decoder's ask/hit
  is still refused but reports nothing.
  The step-421 new-window transport
  client gains both overrides: refuse,
  and the capture closes as a refusal.
- `QuestVrActivity` wires both
  callbacks, reporting on the media
  controls panel when it shows that
  object, else on the touch status line
  (parcel media's only line) — steps
  420-431's reporting shape unchanged.
  The handlers move nothing and tell
  the sim nothing.

## Recorded choices and gaps

- **No resend, no proceed, by default:**
  both are hard refusals. A
  resend-confirmation surface or a Safe
  Browsing proceed surface for a media
  prim is Joe's call, unbuilt; the pure
  classifiers state the rule over
  exactly the inputs such surfaces
  would have to re-decide.
- The URL, the form data and the flagged
  request are never read, shown or
  logged — page content. The coarse
  threat kind is platform classification
  and is all the wearer needs to know
  why the page did not load.
- Whether Horizon OS's WebView delivers
  these callbacks for the offscreen page
  exactly as stock Android documents
  (including whether Safe Browsing is
  enabled at all there) is a device
  check for the first Quest run.
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 486
(`tools/ProbeHarnessMediaFormSafeBrowsing.kt`),
12 checks: refusal over every input
(both), threat-code mapping incl.
unknown codes, status lines (face /
parcel, kinds, no URL), platform pins
(standing client refuses and reports,
resend/proceed/showInterstitial nowhere
in the file, stale still refused before
the report gates; transport refuses and
closes as a refusal), activity pins
(wiring, panel-else-touch report,
handlers never navigate or control the
sim). No check claims a WebView ran.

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
server asks for a client certificate + a
POST form navigated back to + a Safe
Browsing-flagged page on a real media
prim) or the next M6 parity piece;
HOME/reload and Asset Blacklist only if
Joe wants.

## Landing

Step landed Dec 16, 2026: remote
2add92e5bc003f32f9bdde70d324998b7bc7030d,
tree 4d2d8854e2ccf556096ed69d31970161e4d3cba8
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one
run, harness all PASS (5756 total,
section 486 included) and the Android
compile stage passed, then the native
stage stopped exit 127 -- the NDK r27c
tree is gone from this VM (disk
cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering it
passed; the native check is owed once
an NDK stands again.
UNVERIFIED-ON-DEVICE.
