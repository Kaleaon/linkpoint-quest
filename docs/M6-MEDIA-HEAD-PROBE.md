# M6 step 405 — media HEAD probe (plugin resolution)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 404 landed object-media resolution and
recorded the decoder chunk as next: frame
source, HEAD probe, controls, navigation, with
parcel video sharing it. Of those, the HEAD
probe is the piece genuinely workable blind in
one source-only step — it is pure network
metadata, no rendering, no hardware behaviour
to fake — and it is the decoder's prerequisite:
step 404 left every http/https impl's plugin
UNKNOWN by design, because the vendored
`ObjectMediaPlayback.resolvePlugin` refuses to
guess a plugin from the URL. The viewer's
`navigateInternal` HEAD-probes first and maps
the Content-Type. Until that probe exists, a
frame source would not know whether to start a
WebView or a MediaPlayer for the common MoaP
shape (an https URL).

One survey finding shaped the design: the
trunk `Http` surface cannot carry the probe.
`HttpResponse` is status + body only, no
headers, so a HEAD through it cannot read
Content-Type; extending the vendored trunk
interface for this shell would diverge it.
The probe is therefore quest-side over
`HttpURLConnection` (the same java.net stack
`UrlConnectionHttp` uses) and no trunk file
changed.

## What landed

- `quest/session/MediaHeadProbe.kt`:
  `MediaHeadProbeTracker` (due = LOADING impls
  still UNKNOWN on http/https — IDLE impls
  nobody asked to play owe no network, and
  data:/file:/libvlc: already resolved from
  the scheme; in-flight, 30 s failure retry,
  8/snapshot; a Content-Type with no plugin —
  image, octet-stream — is remembered against
  that exact URL so it is not re-probed every
  frame, and a URL change re-arms it),
  the `MediaHeadProber` seam (HEAD → Content-
  Type or null, never throwing except on
  cancellation), and
  `UrlConnectionMediaHeadProber` (HEAD, 10 s
  timeouts, same-protocol redirects followed
  by the platform, only a 2xx Content-Type
  counts, body never read). Media URLs are
  user content: never logged (step 404's
  `redactedMediaUrl` stands for diagnostics).
- `ViewerSession`: `mediaHeadProbe` hook asked
  with the impl registry every snapshot after
  the plan steps; `applyMediaPlugin` lands an
  answer only while the impl still stands on
  the probed URL (stale answers dropped, never
  applied over newer media), UNKNOWN applies
  nothing, and a plugin change sets
  `needsNewTexture` (the trunk's navigateTo
  rule). The plan step already preserved a
  standing plugin the scheme alone cannot
  resolve, so a probed plugin survives later
  snapshots — harness-pinned this step.
- `RegionConnect`: tracker, prober, started/
  landed/failed counters,
  `requestMediaHeadProbes` on the connect
  scope (gated CONNECTED + an HTTP client
  present, so the harness default starts
  nothing), hook wired when the caps land and
  cleared with the circuit, tracker too.

The Content-Type mapping is the vendored
resolver whole: text/html → WEB, video/audio
→ VIDEO, anything else UNKNOWN — never
guessed from the URL or the extension.

## What is NOT here (recorded, not faked)

- **The decoder.** A resolved plugin only
  names which frame source to start; no
  WebView/MediaPlayer exists yet, no impl
  reaches PLAYING, no face switches. Frame
  source + controls/volume + navigation
  (`ObjectMediaNavigate` already wanted) +
  first-click remain the decoder chunk;
  parcel video still shares it.
- **HEAD-refusing servers.** Some servers
  answer HEAD 405/501 or with a Content-Type
  unlike GET's; a refusal is a probe failure
  here (retry, plugin stays UNKNOWN) rather
  than a guessed GET whose body would be
  downloaded only to be dropped.
  `HttpURLConnection` also does not follow
  cross-protocol redirects (http → https), so
  such a URL probes as its redirect response
  and stays UNKNOWN, remembered. Both are
  device-run revisit points.
- **Alt-image / controls rendering** from the
  entry: still carried, not drawn (step 404).

Harness section 459
(`tools/ProbeHarnessMediaHeadProbe.kt`),
10 checks. The network is faked through the
prober seam; no check claims a real HEAD ran.

## Landing

Step landed Dec 16, 2026: remote
ef6217ea00994bdeea36229402b39645cb442e6f, tree
ce54ecd5f01afbe02f0bfdf15ebf5edc2747a9a5 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 section 459 all PASS with one
unrelated texture-fetcher connect flake, run 2
the same flake plus a kick-timing flake, run 3
exit 0, "M2 verify OK", 5462 total.
UNVERIFIED-ON-DEVICE.
