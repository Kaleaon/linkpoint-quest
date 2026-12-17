# M6 step 423 — media link HEAD probe

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 420 refused downloads the WebView
itself offered and recorded the hole:
"a plain object-media link whose
target turns out to be a download
still goes through step 418's
navigation gate first … it may probe
UNKNOWN and sit LOADING. Detecting
that ahead of the gate would need the
HEAD probe to read
Content-Disposition — a later chunk."
Steps 421/422 landed new-window and
history; this is that chunk. Grep
confirmed the gap still real: nothing
in the shell read Content-Disposition.
HOME/reload and Asset Blacklist remain
Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure decision model:
  `MediaHeadDisposition` (ATTACHMENT /
  INLINE_OR_ABSENT / PROBE_FAILED),
  `mediaDispositionIsAttachment` (only
  the token before the first `;`,
  case-folded — a file name parameter
  is user content and never decides,
  is never read beyond the token,
  shown or logged),
  `mediaProbedNavigation` (attachment
  refuses as a download; inline/absent
  and a failed probe report to the
  session gate exactly as before), and
  `mediaLinkProbeOwed` (object media
  to http/https only).
- `session/MediaHeadProbe.kt`: step
  405's prober extended, not
  duplicated. `MediaDispositionProber`
  is the seam; `UrlConnectionMediaHead-
  Prober` answers both probes from one
  HEAD path — same-protocol redirects
  followed by the platform, bounded
  connect/read timeouts, body never
  read, only a 2xx answer's headers
  count. A HEAD refusal (405/501), a
  cross-protocol redirect the platform
  will not follow, a network failure
  or a timeout is PROBE_FAILED.
- `AndroidMediaDecoderSource`: an
  object-media candidate step 418
  reports (a plain link, and step
  421's `_blank` routed the same way)
  is HEAD-probed off the main thread
  (5 s bound — a wearer clicked and
  the standing page waits; shorter
  than step 405's background probe)
  before it reports. An attachment
  refuses through step 420's
  `onDownload` refusal and status line
  (`FACE n DOWNLOAD REFUSED`; URL,
  file name and MIME type never ride
  it): the load never proceeds, the
  standing page and impl do not move,
  and the sim is never told it
  navigated. Anything else reports
  through `onPageNavigation` and the
  step-406 gate unchanged. The answer
  lands only while the decoder still
  stands and the candidate is still
  the latest click (a newer click
  supersedes a probe still out); a
  pause during the probe blocks the
  navigation move (step 418's rule),
  while the refusal still reports.
  The activity needed no change: both
  outcomes ride its standing wiring.

## Recorded choices and gaps

- **Probe failure lets the link
  report.** A server that refuses
  HEAD must not break normal links,
  so PROBE_FAILED takes the existing
  navigation path whole; the
  whitelist/perms gate, step 405's
  plugin probe (UNKNOWN sits LOADING)
  and step 420's listener remain the
  backstops. The cost is the old
  behaviour for exactly the servers
  that will not answer HEAD.
- **Parcel media is not probed.** Its
  navigation loads locally and
  unreported (step 418), so an
  attachment target reaches the
  WebView and step 420's download
  listener refuses it there.
  Probing would delay every parcel
  click to reach the same refusal.
- **The page-start escape is not
  probed.** A POST form or a redirect
  the intercept could not see still
  reports at `onPageStarted` (step
  418): the request has already gone
  out, and a HEAD would not describe
  a POST's answer. History moves
  (step 422) likewise report from the
  session unprobed — their target is
  a document that already loaded
  once. Both keep the listener and
  plugin-probe backstops.
- An attachment behind a
  cross-protocol redirect probes as
  the redirect response and counts
  PROBE_FAILED (step 405's recorded
  platform limit); the redirect
  itself still reports through step
  418's gate when the page loads.
- Downloads stay unsupported (step
  420): whether the wearer should
  ever save one is Joe's call.

Harness section 477
(`tools/ProbeHarnessMediaLinkProbe.kt`),
14 checks: disposition parsing
(attachment variants, inline/absent/
garbage, file name never decides),
probed decision (refuse vs report,
failed probe reports), probe-owed
rule (object http/https; parcel and
other schemes owe none), step-420
status-line reuse, prober seam and
HEAD pins, platform pins (probe
before report, refusal path, stale/
superseded/paused answers move
nothing, page-start escape unprobed),
activity wiring. The network is
faked through the seam; no check
claims a real HEAD or a WebView ran.

## Next

First Quest run (media draw/touch/
drag/type/ENTER + controls panel +
link click + seek + download click +
`_blank` link + BACK/FWD + a plain
link to a download on a real media
prim) or the next M6 parity piece;
HOME/reload and Asset Blacklist only
if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
d6f50b0506c3ef0fad6b3944b7061a74725a55aa,
tree 54c697fc66a289e821326efa8fecd41b0389705b
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one run;
harness section 477 all PASS (5676 total)
and the Android compile stage passed, then
the native stage stopped exit 127 -- the
NDK r27c tree is gone from this VM (disk
cleanup; no download taken, source-only).
This step touches no native code, so the
stages covering it passed; the native
check is owed once an NDK stands again.
UNVERIFIED-ON-DEVICE.
