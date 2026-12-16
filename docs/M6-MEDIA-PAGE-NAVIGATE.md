# M6 step 418 — media page navigation caller

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 417 named the next piece: a caller
for `navigateMedia`. The survey found
worse than callerless — the WebView had
no navigation intercept at all, so a
clicked link (or a script/meta move)
navigated the page while the impl stayed
pinned to the old URL: frames of the new
page submitted under the old URL, the
whitelist and `perms_interact` never
consulted, the sim never told, and
`pageFinished` never reset, so capture
never even paused. Steps 411–416 made
the page clickable, draggable and
typeable; this step makes where it goes
honest.

Where the caller lives: the page
itself. A panel URL field / HOME /
reload button was considered and not
built — the desktop viewer's navigation
is the page's own links gated by
`mediaNavigated` (the vendored trunk
contract, step 406), and inventing
address-bar UX on top would still have
left link clicks ungated. No back /
forward buttons either: no history
surface stands in the shell, and the
platform history of a decoder that is
replaced on every accepted navigation
is not a history this shell can claim.

## What landed

- `session/MediaNavigate.kt` gains the
  pure classification
  `mediaPageNavigation` +
  `MediaPageNavigation` and the panel
  status line. A different http/https
  document reports to the session; a
  subframe, the parcel page (no entry,
  no whitelist/perms, no
  ObjectMediaNavigate — its navigation
  stays local, steps 413/414 unchanged),
  an exact reload and a fragment-only
  move load unreported (the sim already
  holds that URL; letting the WebView
  reload is the only honest reload,
  since reporting it would park the
  impl LOADING over a decoder the
  reconcile sees no reason to restart);
  a blank candidate, a non-http/https
  scheme to a different document
  (mailto:/intent:/javascript:/data: —
  no external app opened, no such URL
  POSTed as the media's current URL;
  the standing data:/about: document
  itself still loads), and any move
  while the face stands paused block
  whole.
- `AndroidMediaDecoderSource`: the
  WebViewClient intercepts main-frame
  navigation (`shouldOverrideUrlLoading`,
  both overloads) and stops a reported
  or blocked load before it happens.
  `onPageStarted` resets `pageFinished`
  (capture pauses until the new page
  finishes — no frame of a page the
  impl is not on submits under the
  standing URL) and reports/stops a
  navigation the intercept cannot see,
  a POST form above all (the platform
  does not offer POST to the intercept).
  `onPageFinished` arms capture only
  for the standing document. A stale
  decoder's page loads nothing.
- Activity: `onPageNavigation` forwards
  to `ViewerSession.navigateMedia` —
  its first production caller. Step
  406's decision is the whole gate:
  whitelist AND `perms_interact`;
  accepted loads LOADING on the
  candidate (plugin reset, HEAD probe
  re-arms, snapshot reconcile stops the
  old decoder and starts the new one
  once the plugin resolves) and POSTs
  ObjectMediaNavigate; blocked bounces
  to the current/home URL with the page
  that never left still standing;
  failed unloads and the decoder stops.
  The controls panel, when showing that
  object, reports NAVIGATING / NAV
  BLOCKED / NAV FAILED / MEDIA GONE —
  never a navigation claimed done
  before a frame of the new page lands.

## Recorded choices and gaps

- Redirects report like link clicks:
  the whitelist must gate where the
  page actually lands. That includes
  the initial load's redirect, before
  any click could focus the face — so
  no focus gate is added (a wearer link
  click already implies the focused
  live page steps 411/414 delivered
  the touch to; a script navigation is
  the page's own, gated by perms and
  whitelist exactly as step 406
  designed). Whether the desktop
  viewer POSTs a bare redirect as a
  navigation is unpinned at cf58687;
  this shell does, recorded.
- A blocked initial redirect can leave
  the face LOADING on a page that never
  finished (bounce target is the URL
  that redirected): the whitelist
  doing its job, but no retry/reload
  loop is invented to escape it.
- POST forms report at page-start, not
  before: the request itself has
  already gone out when the gate
  answers, and an accepted POST
  navigation reloads the candidate as
  a GET through the probe/decoder path
  — the POST body does not ride. A
  form-heavy MoaP app will feel this;
  it is recorded, not faked.
- Downloads, new-window (`_blank`)
  handling and a back/forward history
  stand unbuilt: a download URL reports
  like any document and likely probes
  UNKNOWN (impl LOADING, decoder
  stopped); multiple windows stay off,
  so `_blank` is the platform's
  same-frame treatment, a device check.
- Parcel page navigation remains
  local and unreported, and its impl
  URL stays the parcel URL after a
  click-through — there is no parcel
  entry to gate or POST against.
- Scheme/authority case folds for the
  reload test, the path does not; a
  candidate differing only in host case
  from a differently-cased entry URL
  reports and POSTs the normalized URL.

Harness section 472
(`tools/ProbeHarnessMediaPageNavigate.kt`),
10 checks: classification (report /
reload+fragment / subframe+parcel /
schemes+blank / paused), status lines,
session end-to-end accepted (POST owed,
LOADING + plugin UNKNOWN, reconcile
stops the old decoder, plan does not
revert) and refused (bounce, no POST,
decoder stands), platform/activity
pins. No check claims a WebView ran.

## Next

First Quest run (media draw/touch/drag/
type/ENTER + controls panel + a link
click through the gate on a real media
prim) or the next M6 parity piece (seek
once a decoder reports position, or a
HOME/reload affordance if Joe wants
one); Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
edf3908ab212deb00dac481f68fb19ab9a89d661,
tree f65b49b09394bcbae252a78ff692ab8ab71f91d0
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: run 1
section 472 all PASS with the known
kick mid-handshake timing flake (step
348's), run 2 exit 0, "M2 verify OK",
5617 total. UNVERIFIED-ON-DEVICE.
