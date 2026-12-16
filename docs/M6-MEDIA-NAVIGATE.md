# M6 step 406 — outbound media navigation (ObjectMediaNavigate)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 404/405 landed object-media resolution
and the HEAD probe, recording the decoder
chunk as next: frame source, controls/volume,
navigation, first-click, with parcel video
sharing it. Of those, outbound navigation is
the piece genuinely workable blind in one
source-only step — it is pure decision +
capability POST, no rendering, no hardware
behaviour to fake — and the decoder will need
it the moment a wearer can click a link.

What already stood: the vendored trunk model
pins the whole contract
(`ObjectMediaPlayback`, viewer cf58687) —
navigation POSTs exactly
`{object_id, current_url, texture_index}` to
the `ObjectMediaNavigate` capability (already
in `Caps.WANTED`, so the seed fetch asks for
it), blocked when the URL fails the whitelist
or the actor lacks `perms_interact`, and a
blocked navigation bounces back to the
current URL, else the home URL, else fails +
unloads. Every helper stood vendored
(`navigatePayload`, `passesWhitelist`,
`permitsInteract`, `isNavigationAllowed`,
`navigateTo`, `bounceBack`) with no caller:
nothing POSTed the capability and the session
had no user-navigation entry point.

One survey finding shaped the design: the
plan step (`planMediaImpls`) syncs the
standing entry into the impl every snapshot,
and a loaded impl whose entry URL differs
from its current URL navigates to the entry.
A user navigation would therefore revert on
the very next snapshot, before the sim's echo
(new media version → step 404 re-fetch → entry
with the new `current_url`) could land. The
trunk already names this case —
`shouldNavigateOnEntry`'s `updateFromSelf` —
the plan just always passed false. This step
feeds it honestly.

## What landed

- `quest/session/MediaNavigate.kt`: the pure
  `decideMediaNavigate` (allowed = whitelist
  AND perms-interact, through the vendored
  helpers; allowed loads via `navigateTo` and
  owes the POST; blocked bounces via
  `bounceBack`, failing + unloading when
  there is nothing to bounce to; a changed
  http/https URL resets the plugin to UNKNOWN
  so step 405's HEAD probe re-arms instead of
  a stale decoder choice standing over
  different media, while a same-URL reload
  keeps its known plugin),
  `MediaNavigateTracker` (one POST in flight
  per face+URL, duplicates suppressed, failed
  POST retries after 30 s on the next
  navigation to that URL, a different URL
  supersedes and the stale completion clears
  nothing — navigation is user-driven, not
  snapshot-driven, so no per-snapshot bound
  applies), and `MediaNavigatePost` (LLSD POST
  of the vendored payload, the step-404 idiom;
  reply body unread). Media URLs are user
  content: never logged (step 404's
  `redactedMediaUrl` stands).
- `ViewerSession.navigateMedia(objectId,
  faceIndex, candidateUrl, isGroupMember)`:
  validates against the standing entry + impl
  (null when disconnected or neither stands),
  ownership read off the object's `ownerId`
  vs the agent id, applies the decision, and
  queues the POST through the
  `mediaNavigatePost` hook on ACCEPTED only —
  a bounce POSTs nothing. The accepted/bounced
  URL is remembered as a self-navigation
  (`MediaSelfNavigation`: our URL + the
  entry's URL at the time); the plan treats
  the still-unmoved entry as `updateFromSelf`
  and does not revert the impl, and the
  session prunes the record once the entry
  moves — to our URL (the echo) or anywhere
  else (someone else navigated). Cleared on
  clearWorld/disconnect.
- `RegionConnect`: `objectMediaNavigateCapability`,
  the tracker, started/landed/failed/suppressed
  counters, `requestMediaNavigate` on the
  connect scope (gated CONNECTED + HTTP client
  + capability, so the harness default starts
  nothing), hook wired when the caps land and
  cleared with the circuit, tracker too; a
  circuit epoch makes a POST completing after
  disconnect/re-enter stale — dropped whole,
  no counter, no retry mark against the new
  region.

No trunk file changed and nothing new
vendored: the model was already here, this
step is its caller, like 404.

## What is NOT here (recorded, not faked)

- **The decoder.** Nothing calls
  `navigateMedia` in production yet: no
  WebView/MediaPlayer frame source exists to
  report a clicked link, no impl reaches
  PLAYING, no face switches. Frame source +
  controls/volume + first-click rendering
  remain the decoder chunk; parcel video
  still shares it. Navigation only moves an
  impl to LOADING, exactly as the trunk's
  `navigateTo` does.
- **Group membership.** No object group id is
  decoded into `SimObject` and the session
  holds no group list, so `isGroupMember`
  stands false unless a caller knows better.
  That can only refuse a group-only
  navigation, never allow one the perms
  forbid. Wiring it needs the object group id
  decoded (or the wearer's groups joined
  against it) — a later chunk.
- **Unpinned viewer rules**, recorded rather
  than invented: the whitelist match rule is
  the trunk's prefix treatment (flagged in the
  vendored helper); a blank candidate URL is
  treated as blocked (bounce-back), not an
  unload; the capability reply body is ignored
  (only HTTP status counts — the sim's real
  answer is the new media version step 404
  already fetches); a navigation accepted
  while the capability/hook is absent stands
  locally with the sim never told, so other
  residents keep seeing the old URL until a
  later navigation POSTs.
- **Alt-image / controls rendering** from the
  entry: still carried, not drawn (step 404).

Harness section 460
(`tools/ProbeHarnessMediaNavigate.kt`),
12 checks. No check claims a real POST ran.

## Landing

Step landed Dec 16, 2026: remote
201c963d002db876ee20c6bcb949a1df6abf1134, tree
7cc7d1e75deb326e4a86613ecf4de8d63b849e11 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 exit 0, "M2 verify OK", 5474 total
(section 460 all PASS, no flakes).
UNVERIFIED-ON-DEVICE.
