# M6 step 421 — media new windows
routed in place, refused honestly

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 418/420 recorded `_blank` /
new-window handling unbuilt. Grep
confirmed the gap still real at step
421: no `onCreateWindow`, no
`WebChromeClient`, no
`setSupportMultipleWindows` and no
history verbs (`canGoBack`/`goBack`)
anywhere in the shell. The WebView
therefore ran platform defaults:
`window.open` had no window to open
and vanished, and a `_blank` link's
behaviour was whatever the default
did, with no new-window rule of this
shell's own. Back/forward history is
the other recorded piece; this step
takes the new window, the smaller
honest half. HOME/reload and Asset
Blacklist remain Joe's calls, unbuilt.

## What landed

- `session/MediaNavigate.kt` gains the
  pure model: `mediaNewWindow`
  classifies one candidate —
  object media to a different
  http/https document REPORTs to the
  session (step 418's classification
  reused unchanged, so whitelist and
  `perms_interact` gate a `_blank`
  target exactly as a plain link);
  parcel http/https and the standing
  document itself (exact/fragment)
  LOAD IN PLACE; a blank/about:blank
  shell or a gestureless script popup
  is REFUSED; another scheme
  (mailto:/intent:/javascript:/…) or
  any move while paused is BLOCKED.
  `mediaNewWindowStatusLine` reports
  `FACE n NEW WINDOW REFUSED/BLOCKED`
  or `PARCEL NEW WINDOW …`; the
  candidate URL never rides the line.
- `AndroidMediaDecoderSource` turns on
  multiple-window support with
  `javaScriptCanOpenWindowsAutomatically`
  explicitly false, and installs a
  chrome client: `onCreateWindow`
  refuses a gestureless popup (or a
  missing result message) with a
  report, and otherwise hands the
  platform a throwaway transport
  WebView whose client captures the
  first candidate URL, stops the load
  and destroys the transport. The
  transport never draws and its script
  stays disabled; it is a capture
  device, not a second surface. A
  window that offers no candidate
  within the capture bound is refused
  as the blank shell it is, not leaked.
- Routing: object candidates report
  through the existing
  `onPageNavigation` (the activity's
  step 418 handler, NAVIGATING / NAV
  BLOCKED / NAV FAILED / MEDIA GONE);
  parcel and same-document candidates
  load in the standing WebView, whose
  own intercept lets them load and
  whose finish re-arms capture;
  refused/blocked candidates report
  on the media controls panel when it
  shows that object, else the touch
  status line (parcel media's only
  line), moving nothing and telling
  the sim nothing.

## Recorded choices and gaps

- One surface per face is the rule:
  there is no second window, tab or
  popup surface in this shell, and
  whether one should exist is Joe's
  call. Until then a new window is a
  navigation in place or an explicit
  refusal — never a faked window.
- `window.open()` with no URL (the
  shell a page writes into with
  `document.write`) is refused:
  supporting it would need a real
  second document surface.
- `window.close()` on the standing
  page does nothing (no chrome-client
  close handling): the face's page is
  the wearer's media, not the page's
  to close. Recorded, not faked.
- Whether the platform marks a
  `_blank` link click as a user
  gesture on Horizon OS, and whether
  the transport capture sees the
  candidate before any load, are
  device checks for the first Quest
  run; a gestureless marking would
  refuse-and-report, never load
  ungated.
- Back/forward history remains
  unbuilt (step 418); a plain object
  link to a download still gates as
  navigation first (step 420's HEAD
  Content-Disposition chunk);
  HOME/reload and Asset Blacklist
  remain Joe's calls.

Harness section 475
(`tools/ProbeHarnessMediaNewWindow.kt`),
11 checks: classification (object
report, same-document/fragment and
parcel in place, blank shell refused,
other schemes and paused blocked,
gestureless popup refused), status
lines (object/parcel, refused/blocked),
platform pins (multiple windows on,
automatic popups off, transport
capture and destroy, route arms),
activity pins (wiring, refusal handler
never navigates the sim). No check
claims a WebView ran.

## Next

First Quest run (media draw/touch/drag/
type/ENTER + controls panel + link
click + seek + a download click + a
`_blank` link on a real media prim /
parcel page) or the next M6 parity
piece (back/forward history);
HOME/reload and Asset Blacklist only
if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
1ed31cc3ef6b246586fbb17108820178d6b19dac,
tree 44b1846e77766a10985df496e7aa22491781661d
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: run 1
section 475 all PASS + the known
region-crossing re-enter flake, run 2
exit 0, "M2 verify OK", section 475
all PASS, 5648 total.
UNVERIFIED-ON-DEVICE.
