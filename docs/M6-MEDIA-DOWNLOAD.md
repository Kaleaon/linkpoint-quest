# M6 step 420 — media downloads refused, reported

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 418 recorded downloads unbuilt:
"a download URL reports like any
document and likely probes UNKNOWN
(impl LOADING, decoder stopped)".
Grep confirmed the gap still real at
step 420: no `DownloadListener` /
`setDownloadListener` anywhere in the
shell. The silent path was parcel
media — step 418 lets the parcel page
load locally, so a parcel download
click reached a WebView with no
listener and vanished without a word.
Object media reaches the listener via
paths the navigation intercept cannot
see (POST form to an attachment,
script/blob/data downloads); a plain
link to a download still reports as a
navigation first (step 418), recorded
below. HOME/reload and Asset
Blacklist remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure refusal model:
  `mediaDownloadRefusal` (http/https/
  blob/data candidates are UNSUPPORTED;
  blank or any other scheme — file:/
  intent:/javascript:/… — is INVALID,
  blocked whole like step 418's
  navigation block) and
  `mediaDownloadStatusLine`
  (`FACE n DOWNLOAD REFUSED/BLOCKED`,
  `PARCEL DOWNLOAD …`). The candidate
  URL, file name and MIME type are
  user content and never ride the line.
- `AndroidMediaDecoderSource` installs
  a WebView download listener: a
  standing decoder reports the offer
  through `onDownload`; a stale
  decoder reports nothing. Nothing is
  downloaded — no file written to the
  headset, no DownloadManager, no
  external app opened. The user agent /
  content disposition / MIME type /
  length the platform offers are not
  read, shown or logged.
- The activity reports the refusal on
  the media controls panel when it
  shows that object, else on the touch
  status line (parcel media's only
  line). The standing page and impl do
  not move and the sim is never told:
  a download is not a navigation, so
  no ObjectMediaNavigate POST rides it
  and the media's current URL stands.

## Recorded choices and gaps

- Downloads are unsupported, not
  queued: whether the wearer should
  ever save a media download on the
  headset (and where) is Joe's call;
  until then refusal is explicit, not
  silent and not faked as saved.
- A plain object-media link whose
  target turns out to be a download
  still goes through step 418's
  navigation gate first (the shell
  cannot know it is a download before
  headers); it may probe UNKNOWN and
  sit LOADING. Detecting that ahead
  of the gate would need the HEAD
  probe to read Content-Disposition —
  a later chunk, recorded.
- `_blank` / new-window handling and
  back/forward history remain unbuilt
  (step 418); HOME/reload and Asset
  Blacklist remain Joe's calls.

Harness section 474
(`tools/ProbeHarnessMediaDownload.kt`),
10 checks: classification (http/https,
blob/data, blank/other schemes),
status lines (object/parcel, refused/
blocked), platform pins (listener
installed, no DownloadManager/external
open, stale decoder silent), activity
pins (wiring, refusal handler never
navigates the sim). No check claims a
WebView ran.

## Next

First Quest run (media draw/touch/drag/
type/ENTER + controls panel + link
click + seek + a download click on a
real media prim / parcel page) or the
next M6 parity piece; HOME/reload and
Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
3b11ba62e35f2736e46c3875b0c5198a1323fd55,
tree b906c5ea43575fe7be7e21927e6d2663c6705b9f
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one
run, exit 0, "M2 verify OK", section
474 all PASS, 5637 total.
UNVERIFIED-ON-DEVICE.
