# M6 step 449 — media page exceeded quota reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–448 closed the standing
WebView/WebChromeClient defaults one by
one; a full SDK method survey this run
left only deciding/supplying defaults
open. Grep confirmed this one still
stood open: no `onExceededDatabaseQuota`
anywhere in app/src. The platform's
word that a page's database quota was
exceeded took the default silently:
nothing answered, no new quota granted,
and the wearer had no word back.
Earlier steps set this callback aside
as one that decides storage; this step
takes it without deciding anything
new — the override reports and never
calls the quota updater, exactly the
platform default, so storage does not
change. Granting more storage would be
a separate deliberate step. The
remaining open defaults still decide
or supply things (`shouldInterceptRequest`
decides what the page gets,
`onJsTimeout` decides whether script
continues, the `getDefaultVideoPoster` /
`getVideoLoadingProgressView` /
`getVisitedHistory` getters supply a
view or the visited history), and
`onGeolocationPermissionsHidePrompt`
stays not taken (step 442). HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 448's:
  `MediaQuotaExceeded` (REPORTED only
  for the first present updater a
  decoder makes; repeats and an absent
  updater IGNORED; paused/objectMedia
  stated, changing nothing). Status
  lines: `FACE n QUOTA EXCEEDED` /
  `PARCEL QUOTA EXCEEDED`; IGNORED
  formats as the empty string and is
  never shown. First-per-decoder is the
  steps 440–443 and 445–448 reasoning
  at this callback's cadence: the
  platform may fire once per exceeded
  request, and the line carries no
  per-request content, so reporting
  every one would restate the identical
  content-free line over whatever
  stands there. Only the updater's
  presence enters the model — the site,
  database and sizes are never read,
  retained, shown or logged. An absent
  updater does not spend the first
  report. A replaced decoder is a new
  page and reports afresh.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `onExceededDatabaseQuota` (signature
  verified against the SDK android.jar:
  `onExceededDatabaseQuota(String,
  String, long, long, long,
  WebStorage.QuotaUpdater)`; parameters
  named `site`, `database`, `standing`,
  `wanted`, `used`, `updater`, so
  earlier harness source spans that now
  include this override still hold, and
  no parameter shadows the `current`
  decoder check). It never calls the
  updater — the platform default — so
  no new quota is granted. It does NOT
  stop the decoder either: an exceeded
  quota is information, not a refusal,
  and `onReceivedError` remains
  transport death. The reported flag
  lives on the per-decoder
  `WebStanding`, so a replaced decoder
  (an accepted navigation, step 418)
  starts fresh and its first present
  updater reports, while repeats on the
  same decoder stay silent. Only a
  current decoder's REPORTED event
  records the flag and reports through
  the new `onQuotaExceeded` callback;
  stale/repeat/absent silent. The
  step-418 transport's chrome client
  gains the same override and ignores
  it whole, granting nothing likewise:
  the capture stands (an exceeded
  quota is not a refusal, unlike steps
  435–437), it is not reported either
  (it would misstate the face), and
  nothing offered is read at all.
- `QuestVrActivity` wires
  `onQuotaExceeded` panel-else-touch
  exactly like `onKeyOverride`: the
  controls panel when it shows this
  object (not error-styled), else the
  touch status line. Moves nothing, sim
  never told.
- Harness section 503
  (`tools/ProbeHarnessMediaQuotaExceeded.kt`),
  14 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView delivers exceeded-quota events
for media pages, and at what cadence,
is a device-run fact. Nothing here
grants, clears or otherwise acts on
storage — it is reported, and the
default answer stands; naming the
site or sizes would be a separate
deliberate step, and the payload stays
unread beyond the updater's presence.
HOME/reload, Asset Blacklist and
downloads remain Joe's calls.
