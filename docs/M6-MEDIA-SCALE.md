# M6 step 444 — media page scale change reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420–443 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onScaleChanged` anywhere in
app/src. The platform's word that a
media page's scale moved — pinch zoom,
a viewport change, the page rescaling
itself — took the default: silently
dropped, so the wearer had no word on
the scale the face actually stood at.
`onLoadResource` also stands open and
was deliberately not taken this run —
one default per step. HOME/reload,
Asset Blacklist and downloads staying
unsupported remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 443's:
  `MediaScaleChange` (REPORTED only
  when the new scale's rounded percent
  differs from the percent last
  reported for the decoder; repeats,
  sub-percent jitter and invalid values
  IGNORED; paused/objectMedia stated,
  changing nothing). Status lines:
  `FACE n SCALE <pct>%` /
  `PARCEL SCALE <pct>%`; IGNORED (and
  an invalid scale) formats as the
  empty string and is never shown.
  Rounded percent is the meaningful-
  change rule, the step-439 bucket
  reasoning at the granularity a scale
  actually moves in: the platform may
  fire for every fractional step of a
  pinch, and a status line repainted
  per fraction would spam out every
  refusal the wearer still needs, while
  a whole-percent move is a change the
  wearer can read. Only the numeric
  new scale is read — no address or
  page content, and the old scale is
  not read either: the percent last
  reported is the honest comparison,
  not a value the platform hands back.
  A scale that is not a positive finite
  number, rounds under one percent, or
  stands past a hundredfold has no
  percent and is never named. A
  replaced decoder is a new page and
  its first valid scale reports afresh.
- `AndroidMediaDecoderSource`: the
  standing `WebViewClient` gains
  `onScaleChanged` (signature verified
  against the SDK android.jar:
  `onScaleChanged(WebView, float,
  float)`). It does NOT stop the
  decoder — a scale change is
  information, not a refusal, and
  `onReceivedError` remains transport
  death. The last-reported percent
  lives on the per-decoder
  `WebStanding`, so a replaced decoder
  (an accepted navigation, step 418)
  starts fresh and its first valid
  scale reports, while repeats and
  jitter on the same decoder stay
  silent. Only a current decoder's
  REPORTED change records the percent
  and reports through the new
  `onScaleChange` callback;
  stale/repeat/invalid silent. The
  step-421 transport gains the same
  override and ignores it whole: the
  capture stands (a scale change is
  not a refusal, unlike steps
  435–437), and it is not reported
  either (it would misstate the face).
- `QuestVrActivity` wires
  `onScaleChange` panel-else-touch
  exactly like `onPageVisible`: the
  controls panel when it shows this
  object (not error-styled), else the
  touch status line. Moves nothing,
  sim never told.
- Harness section 498
  (`tools/ProbeHarnessMediaScale.kt`),
  16 checks; the fixed verify.sh list
  gained the file (contents edited
  only).

## Not claimed

No WebView ran; whether Horizon OS's
WebView delivers scale changes for
media pages, and at what cadence during
a pinch or a page-driven rescale, is a
device-run fact. Nothing here zooms,
rescales or otherwise acts on the
change — the scale is reported, not
driven; a wearer zoom control would be
a separate deliberate step.
`onLoadResource` remains an open
default for a later step. HOME/reload,
Asset Blacklist and downloads remain
Joe's calls.
