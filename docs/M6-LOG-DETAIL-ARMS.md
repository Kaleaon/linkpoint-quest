# M6 step 879 — log-detail arms mirror their BACKs

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 878's candidate: the same transient family in
remaining log-detail switches beyond these — offer /
group-invite / chat-invite detail-gone fallbacks and arms
across row switch in place — for state judging neither
identity nor generation.

What already stood, now pinned:

- **Offer / group-invite** fresh open, row open, detail
  BACK and list BACK mirror their clear sets (id, status,
  list filter, detail/message filter); answers judge entry
  identity and answered state (group-invite offline also
  the answering set); the list filter standing across a
  detail visit is intentional, so a filtered queue is
  worked entry by entry; the offer status standing across
  panel close is step 115's rule (it names a send that
  already landed), and fresh open clears it.
- **Chat-invite** row switch disarms a standing arm;
  ACCEPT armed for a different invitation re-arms to the
  selection, never confirms the other; the arm standing
  across BACK is intentional (ACCEPT? on the group list,
  reopening selects the armed invitation on its page);
  dismiss, quick-dismiss of the latest, panel close and
  fresh login clear arm/selection by identity; an accept
  in flight cannot be dismissed under itself.
- **Export** landings for both logs judge generation.

The real set:

- **Offer and group-invite detail-gone render fallbacks
  left the detail id and status standing.** The render
  fell back to the list and cleared the detail/message
  filter, but taps still dispatched on the standing id to
  the detail layout over the list — rows unclickable,
  FILTER opening a keyboard for a gone entry, the step-878
  friend/lure/request bug in the two logs that step did
  not cover. Offer is reachable when a mute (seed or
  profile) drops the sender's offers under the open
  detail; group-invite entries only leave on fresh login
  (view closed), so its fallback is the same shape held
  to the same rule. Answers were inert on a missing
  entry, so no wrong send; recovery was a BACK the list
  does not show.
- **The detail-filter keyboard DONE applied to a gone
  entry.** Mute the sender while the offer detail FILTER
  (or group-invite message FILTER) keyboard is up, tap
  DONE: the query applied, the status counted 0 OF 0, and
  the detail id stood — the render fallback then cleared
  the query it had just applied, leaving the id/status
  dispatch above.
- **The chat-invite arm stood across a page change.**
  Row switch disarms, but PREV/NEXT did not: arm an
  invitation, page away, tap ACCEPT — the confirm landed
  on an invitation no longer on the page drawn, its
  TAP AGAIN status still standing. The parcel page rule
  (step 878) was not applied here.
- **Dismiss / accept moved the selection without the
  page.** Both resolve the selection to the latest
  remaining, but the page stood: dismiss on a later page
  and the latest (first page) is selected unseen, so the
  next ACCEPT arms an invitation not on the page drawn.
  Opening the list already pages to the selection; these
  switches did not.
- **Landings wrote over a switch made during the POST.**
  Chat-invite accept: row-switch during the POST (which
  disarms) and the landing still reset the selection to
  the latest and overwrote the new row's status with
  SENT / NOT SENT. Group-invite offline answer: open
  another invitation (or close the panel) during the POST
  and ACCEPTED / NOT SENT landed under that invitation /
  while the panel was down. The marks themselves were
  identity-judged; the selection/status writes were not.
- **A chat arm naming a gone entry stood in render.**
  Every removal path clears the arm by identity today, so
  this is the detail-gone rule held defensively: ACCEPT?
  never stands for an entry that left the log.

## Fix

- Detail-gone render fallback clears the detail id and
  status with the filter (offer, group-invite), so list
  taps route to the list layout.
- Detail/message filter DONE judges the open entry: gone
  takes the detail (id, filter, status) with it and no
  query applies; standing applies as before.
- A chat-invite page change that actually moves disarms
  the arm and clears its TAP AGAIN status; a no-op page
  tap keeps the arm.
- Dismiss and the accept landing page to the new
  selection, the open-list rule.
- The chat accept landing writes selection/page/list
  status only while the accepted invitation is still
  selected (the group-list SENT line still lands); the
  group-invite offline landing writes its status only on
  that invitation's detail or its list, never under
  another invitation or while the panel is down.
- Chat-invite render clears an arm whose entry left the
  log.

## Verify

Harness section 933 (10 checks, 9845 total): the doc is
referenced; offer/group-invite detail-gone fallbacks
clear id+status at their sites; both filter DONEs judge
the gone entry; chat page change disarms and a dead arm
dies in render; dismiss pages to the selection; both
landings judge the view/selection they find, with the
row-switch disarm and re-arm pins standing.
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (mute an offer's sender under its
open detail — list rows tap through; arm a chat invite,
page away, tap ACCEPT — it re-arms, nothing accepts;
dismiss on page two — selection and page land together;
answer a group invite offline, open another — no
ACCEPTED under it).
Candidate: same transient family in remaining
conversation switches beyond these (IM/group session
detail-gone fallbacks and composer arms across row
switch in place), for state judging neither identity
nor generation. Layer 2 still base-blocked.

## Landing

Remote 9d44d32bafc99632e67e191c91e61c3d35e7b2c3,
tree 8b7eeb05b6c51a6850858ca5a6600940f7f8fad0
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 933, 10 checks, 9845 total; whole
verify.sh section 933 all 10 PASS, harness +
Android compile passed (set -e reached native),
native 127 expected (NDK gone). First verify run
failed only the known unrelated kick-mid-handshake
timing flake (section 933 all 10 PASS); retry clean,
no FAIL.
Local bbc09892. UNVERIFIED-ON-DEVICE.
