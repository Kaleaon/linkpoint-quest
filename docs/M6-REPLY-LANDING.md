# M6 step 860 — a reply callback belongs to its login

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire: nothing extra is sent — a
stale callback simply drops instead of landing, and the
name asks it would have made on the new connect never
happen.

## Survey

Step 859's candidate was in part false and in part
understated. The five directory search replies
(`onPeopleSearchResults`, `onGroupSearchResults`,
`onEventSearchResults`, `onPlaceSearchResults`,
`onClassifiedSearchResults`) are already judged: each
matches its random query id against a pending search, and
a fresh login clears every one of those pendings (people /
friend-add / group-invite / parcel-access-add included), so
an old login's reply matches nothing the new login starts.
They stand untouched.

The real unjudged set was seven callbacks. The info
replies — `onClassifiedInfo`, `onParcelInfo`,
`onEventInfo` — matched only an in-flight id (classified /
parcel / event): a fresh login clears those fetches, but if
it asks for the same id inside the window, the old reply
consumes its ask and stashes for its tick (the classified
reply also cleared the profile panel's fetch and rewrote
its status). `onTeleportLure` and `onTeleportRequest`
judged nothing: they appended to logs a fresh login
empties, mute-checked against the *new* login's mutes and
session. And the covenant / parcel-access replies were
more than the status clears the candidate named:
`onEstateCovenant` replaced the emptied covenant record
whole, cleared the ask clock, and asked for the owner's
name through `regionConnect` — after a re-login, the *new*
connect; `onParcelAccessList` landed its lists on a
same-local-id parcel (local ids are small, so a coincidence
needs no same parcel), cleared the ask clock once loading
read false, and asked for entry names on the new connect
even when `withReply` ignored the lists. Both also cleared
the open view's status line, judging only that the surface
was open.

That is reachable across a re-login: a fresh login empties
the lure and request logs, the covenant, and the access
lists, and clears the info fetches, but only launches the
old connect's `logout()`, which sends LogoutRequest and
waits up to 5 s for the LogoutReply with the old circuit
still collecting (disconnect happens after the wait).
Inside that window the old login's replies still
dispatched — its lure and request stood in the new login's
logs to be answered there, its covenant record read as the
new region's, and its name asks sent on the new session.

## Fix

- The same `connectCallbackLandingStands` judge as steps
  856–859 (captured login generation still current AND the
  session still the captured agent; the predicate's KDoc
  now names the reply callbacks too).
- Each of the seven callbacks judges at entry, before any
  side effect (in-flight match, stash, append, mute check,
  record/list replace, clock clear, name ask, status
  post), and drops whole via a named lambda label when
  stale.
- No UI-thread re-judge: the classified-info, covenant and
  parcel-access posts re-read current state for their
  status clear, and the entry judge already keeps a stale
  callback from posting at all — the writes themselves are
  entry-judged, like steps 857–859. The parcel/event info
  replies and the lure/request appends post only a
  `renderStatus()` re-read or nothing.

## Verify

Harness section 914 (`tools/ProbeHarnessReplyLanding.kt`),
10 checks: all seven callbacks present and judged at entry
with generation + agent inputs, the entry judge precedes
each primary effect, the in-flight matches and profile
fetch clear, the name asks on the current connect, the
clock and status clears, and the mute checks and UI
posts; stale entries drop via their labels; the five
search replies stand queryId-judged with no entry judge;
exactly one entry judge per callback; the predicate is
defined, imported, and its KDoc names this step. Whole
`verify.sh` results and remote shas in the session note.
UNVERIFIED-ON-DEVICE.

## Next

First Quest run: re-login (ideally as a different account,
then again as the same account), then have the old session
receive a teleport lure / request and covenant /
parcel-access / info replies before its logout reply
lands — the new login's logs, covenant, lists, fetches and
connect stay its own, and no name ask sends on it.
Candidate: the connect's remaining callbacks in the same
logout window (script dialog / question, profile / notes /
picks / classifieds / pick info, pay price) —
survey-verify which judge only an id or nothing.
Layer 2 still base-blocked.

## Landing

Step landed Dec 26, 2026: remote
bbb26e8d9fa4861c7738ec85e4b76dee7824518b, tree
1a216292849bc6d6b50dfd56bf6ba8485fb7514e verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: whole `verify.sh` run — harness section 914
all 10 PASS (9655 total), Android compile passed,
native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
