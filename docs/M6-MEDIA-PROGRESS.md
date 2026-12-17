# M6 step 439 — media loading progress reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 420-438 closed the standing
WebView/WebChromeClient defaults one by
one; grep confirmed this one still stood
open: no `onProgressChanged` (nor
`onReceivedIcon`) anywhere in code. A
media page's loading progress took the
platform default: silently dropped, so
the wearer watching a slow face had no
word on whether it was loading at all.
HOME/reload, Asset Blacklist and
downloads staying unsupported remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model beside step 438's:
  `MediaProgress` (REPORTED only when
  the progress stands in a bucket
  different from the one last reported
  for the decoder; repeats inside a
  bucket and invalid values IGNORED;
  paused/objectMedia stated, changing
  nothing). Buckets are the thresholds
  0/25/50/75/100: the bucket is the
  highest threshold at or below the
  progress, with 100 reached only at
  100 itself, and a value outside
  0..100 has no bucket. A fresh
  navigation dropping back to a lower
  bucket reports again, because that
  drop is itself the news. Status
  lines: `FACE n LOADING <bucket>%` /
  `PARCEL LOADING <bucket>%` — the
  bucket floor, never a percent the
  load has not reached; IGNORED (and
  an invalid progress) formats as the
  empty string and is never shown.
  Only the numeric progress is read —
  no URL, title or page content.
- `AndroidMediaDecoderSource`: the
  standing `WebChromeClient` gains
  `onProgressChanged` (signature
  verified against the SDK android.jar:
  `onProgressChanged(WebView, int)`).
  It does NOT stop the decoder —
  progress is information, not a
  refusal, and `onReceivedError`
  remains transport death. The
  last-reported bucket lives on the
  per-decoder `WebStanding`, so a
  replaced decoder (an accepted
  navigation, step 418) starts fresh
  and its first bucket reports, while
  an in-place load on the same decoder
  (parcel, reload, history) reports on
  the drop back to a lower bucket. A
  current decoder with a REPORTED
  bucket records it and reports it
  through the new `onProgress`
  callback; a stale decoder, a repeat
  inside a bucket, and an invalid
  value report nothing. The step-421
  new-window transport gains the same
  override and ignores it whole:
  progress is not a refusal, so like
  step 438's title the capture stands,
  and it is not reported either — the
  transport is a throwaway candidate
  capture, not the standing page, so
  its progress would misstate the
  face.
- `QuestVrActivity` wires the callback,
  reporting on the media controls panel
  when it shows that object, else on
  the touch status line (parcel media's
  only line) — steps 420-438's
  reporting shape unchanged, and like
  step 438 the panel line is not
  error-styled: progress is
  information. The handler moves
  nothing and tells the sim nothing.

## Recorded choices and gaps

- **Bucketed, not per-percent:** the
  platform may fire for every percent,
  and a status line repainted a
  hundred times per load would spam
  out every refusal the wearer still
  needs. Five buckets name a load's
  shape without flooding the line. The
  line names the bucket floor, so it
  never claims a percent the load has
  not reached; 100 stands only at 100.
- **A drop reports again:** a fresh
  navigation on the same decoder
  (parcel in place, reload, history)
  falls back toward 0, and that fall
  is the wearer's first word that a
  new load began — so a lower bucket
  reports exactly like a higher one.
  The one silent case is a new load
  whose first bucket equals the last
  reported (a reload starting in the
  0 bucket after a load that never
  left it); the next crossing reports.
- **No completion line stands:** 100
  reports as LOADING 100% and then the
  page's own title/frame speaks for
  itself; nothing clears the line on
  finish. Whether a finished load
  should say so is a device-run call,
  the same recorded-gap family as step
  438's retitle throttle; nothing here
  invents the wording.
- Whether Horizon OS's WebView delivers
  this callback for the offscreen page
  exactly as stock Android documents
  (including its cadence and whether
  100 always fires) is a device check
  for the first Quest run.
- HOME/reload, Asset Blacklist and
  downloads staying unsupported remain
  Joe's calls, unbuilt.

Harness section 493
(`tools/ProbeHarnessMediaProgress.kt`),
15 checks: classifier (first bucket
REPORTED both kinds; threshold
flooring incl. 100 only at 100;
invalid values no bucket, IGNORED;
repeats within a bucket silent;
crossing up and dropping back
REPORTED; paused/kind change
nothing), status lines (face / parcel,
IGNORED and invalid empty, bucket
floor only), platform pins (standing
reports current + REPORTED only and
records the bucket, never stops or
captures the decoder; transport
ignores progress and its capture
stands; exactly two progress
overrides), activity pins (wiring,
panel-else-touch report, not
error-styled, handler never navigates
or controls the sim). No check claims
a WebView ran.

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
Browsing-flagged page + a page that
calls `requestFullscreen` + a page that
redirect-loops on a real media prim + a
media page returning 404/500 + a media
page whose script logs a console error +
a media page that asks for an automatic
login + a media page with a title, and
one that retitles itself + a slow media
page watched through its loading
buckets) or the next M6 parity piece;
HOME/reload and Asset Blacklist only if
Joe wants.

## Landing

Step landed Dec 17, 2026: remote
cc3042dd817db1067959372b1ee6c53dea41e694,
tree 2610d55c38ec5fea40b0e46ce0cdc50cd521023d
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one
run passed harness all PASS (5839
total, section 493 included) and the
Android compile stage, then the native
stage stopped exit 127 -- the NDK r27c
tree is gone from this VM (disk cleanup;
no download taken, source-only). This
step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
