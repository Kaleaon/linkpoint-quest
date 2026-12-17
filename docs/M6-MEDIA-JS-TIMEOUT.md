# M6 step 453 — media page script timeout, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–452 closed the standing
WebView/WebChromeClient defaults one by
one; the remaining open defaults decide
things. Grep confirmed this one still
stood open: no `onJsTimeout` anywhere in
app/src or tools. When a page's script
ran past the platform's limit, the
platform took its default answer
silently: false, the script is
interrupted, and the wearer had no word
back. Earlier steps set this callback
aside as one that decides whether script
continues; this step takes it without
deciding anything new — the override
reports and returns false, exactly the
platform default, so what the page does
does not change. Letting a timed-out
script continue (returning true) would
be a separate deliberate decision, none
of which this step takes. The remaining
open default still decides things
(`shouldInterceptRequest` decides what
the page gets), and
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442). HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 452's:
  `MediaJsTimeout` (REPORTED only for
  the first timeout a decoder reports;
  repeats IGNORED; paused/objectMedia
  stated, changing nothing). The
  callback takes no argument, so there
  is no absent case and no script
  content ever enters the model.
  Status lines:
  `FACE n SCRIPT TIMED OUT` /
  `PARCEL SCRIPT TIMED OUT`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is the
  steps 440–443 and 445–452 reasoning
  at this callback's cadence: the
  platform may ask more than once, and
  the line carries no per-script
  content, so reporting every one would
  restate the identical content-free
  line over whatever stands there. A
  replaced decoder is a new page and
  reports afresh.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `onJsTimeout` (signature verified
  against the SDK android.jar:
  `boolean onJsTimeout()`; the Kotlin
  override returns `Boolean`, placed
  after step 452's `getVisitedHistory`
  at the end of the standing chrome
  client, so earlier harness source
  spans that now include this override
  still hold). It returns false — the
  platform default — so the script is
  interrupted exactly as before. It
  does NOT stop the decoder either: a
  script timeout is information, not a
  refusal, and `onReceivedError`
  remains transport death. The reported
  flag lives on the per-decoder
  `WebStanding`, so a replaced decoder
  (an accepted navigation, step 418)
  starts fresh and its first timeout
  reports, while repeats on the same
  decoder stay silent. Only a current
  decoder's REPORTED timeout records
  the flag and reports through the new
  `onJsTimeout` callback; stale/repeat
  silent (a stale decoder still gets
  the same false answer). The step-418
  transport's chrome client gains the
  same override and answers false
  without reporting: the capture stands
  (false is the default, not a refusal,
  unlike steps 435–437), it is not
  reported either (it would misstate
  the face), and nothing is read at
  all.
- `QuestVrActivity` wires `onJsTimeout`
  panel-else-touch exactly like
  `onVisitedHistory`: the controls
  panel when it shows this object (not
  error-styled), else the touch status
  line. Moves nothing, sim never told.
- Harness section 507
  (`tools/ProbeHarnessMediaJsTimeout.kt`),
  12 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView asks about script timeouts for
media pages, and at what cadence, is a
device-run fact. Nothing here lets a
timed-out script continue or otherwise
acts on the timeout — it is reported,
and the default answer stands; letting
script continue would be a separate
deliberate decision. HOME/reload, Asset
Blacklist and downloads remain Joe's
calls.

## Landing

Step landed Dec 17, 2026: remote
c7d2af2c45d822bac6a1124a9328603218695e06,
tree 98d4b71fb48eea2356503fc46bfc82bc84005f1b
verified local = remote, sync gate OK,
patch_ref 200, head re-read separately.
Verify: a first run of the fixed
verify.sh failed two checks — this
section's standing-span extraction
(the Boolean return type meant the
usual span marker matched a later
brace; fixed in the harness) and a
connect check that passed on the
re-run; a second identical run passed
the harness all PASS (6024 total,
section 507's 12 checks included) and
the Android compile stage, then the
native stage stopped exit 127 — the
NDK r27c tree is gone from this VM
(disk cleanup; no download taken,
source-only). This step touches no
native code, so the stages covering
it passed; the native check is owed
once an NDK stands again. Landing
needed retries: the large activity
blob POST disconnected repeatedly
under base64 encoding, so the quest
push copy now prefers UTF-8 blob
encoding (base64 fallback for binary),
after which blobs and tree landed;
the ref-create POST disconnected
instead of the standing 422, and
patch_ref moved main. UNVERIFIED-ON-DEVICE.
