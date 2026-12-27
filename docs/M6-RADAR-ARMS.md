# M6 step 882 — radar arms mirror their switches

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 881's candidate: the same transient family in
remaining root-view switches beyond these — radar view
status/filter arms across chat/radar switches and landings
writing radar status over a switch — for state judging
neither identity nor generation.

What already stood, now pinned:

- **Status, page and filter** clear on every radar close
  (BACK, panel close incl. Exit VR, the Y switch to chat),
  on the fresh X open and on fresh login; the filter
  stands across a RANGE flip and the OBJECTS / SOUND
  sub-views by rule (step 233), the page clamps as
  residents come and go, and the range resets only on
  fresh login / Exit VR.
- **The arms judge identity**: a second OFFER / REQUEST
  tap sends only for the very resident the arm latched
  from this view (`radarOfferAction` / `radarRequestAction`);
  another row, or the profile, re-latches with a fresh
  draft, so a message typed for one resident never rides
  to another. The keyboard DONE lines judge a gone target
  (`NO RESIDENT`). Page PREV / NEXT and the OBJECTS /
  SOUND trips keep the status naming the standing arm, so
  the confirmation the send relies on is the one on screen
  when the row returns.
- **No async landing writes the radar status**: every
  status write is a loop-thread tap or keyboard DONE. The
  one async feed, the coarse nearby list, judges the login
  generation before it stands (step 858) and expires after
  15 s without an update (step 842).

The real set:

- **The Y switch to chat left the radar's other sub-views
  standing.** `onChatToggle` hand-mirrors the radar close
  (arms, status, page, filter, and since step 873 the sound
  view) but never closed the objects list or its Area
  Search. Their pixels and clicks outrank the chat view's,
  so Y from either claimed to open chat while the objects
  list / search — drafts, query and results with it — stood
  over it, and BACK from there landed on a radar that was
  already closed.
- **The two arms co-stood, and status-overwrite switches
  left an arm lit.** Latching REQUEST never disarmed a
  standing OFFER (or the reverse): the status names only
  the latest confirmation, so tapping the first arm's row
  sent its message with no naming line on screen. The
  RANGE flip and the FILTER tap (TYPE NAME, or the clear)
  likewise overwrote/cleared the status while the arm and
  its draft stood, and the next row tap sent unseen.
- **The row tap to an IM thread was the one radar close
  that left the status standing** — masked only because the
  fresh open clears it.
- **A region change left the radar's old-region state
  standing** (crossing, teleport arrival/retry, kick, failed
  re-enter — `clearRegionTransientState`, which already
  closes the inspector, covenant and parcel views for the
  same reason): the coarse feed plotted the old region's
  residents and our old slot as this region's REGION radar
  and fed the follow tick until its 15 s expiry; the status,
  page and filter belonged to the old list; the arms named a
  resident from it; the objects list and Area Search stood
  over the new region with the old query, drafts and results;
  and a keyboard standing on a radar field could DONE a query
  or an offer confirmation over the new list.

## Fix

- `onChatToggle` closes the objects list (page and filter
  with it, status standing — the panel close's set) and
  clears the Area Search, beside the sound mirror.
- New `disarmRadarArms()` (the radar-latched offer arm and
  the request arm whole; a profile-latched lure is never the
  radar's to drop) runs where the confirmation line leaves:
  latching either arm, the RANGE flip, and the FILTER tap.
- The row tap clears the radar status with the view.
- `clearRegionTransientState` clears the coarse feed, radar
  status/page/filter, both arms, the objects list (BACK set)
  and the Area Search, and drops a keyboard standing on a
  radar field. The radar view itself and its range stand —
  the list re-reads the new region live.

## Verify

Harness section 936 (10 checks, 9873 total): the doc is
referenced; the Y switch closes objects/area; range/filter
and both latches disarm; the row close clears the status;
the region set clears whole; and the stood pins above
(close/fresh-open sets, identity judging, filter/range
stands, coarse landing judging) hold. Whole verify.sh:
harness + Android compile pass, native 127 expected
(NDK gone).

Next: first Quest run (open OBJECTS, Y — chat shows, not
the list; arm OFFER, tap REQUEST, DONE, tap OFFER — it
re-latches, nothing sends; arm OFFER, flip RANGE — nothing
lit; cross a region in REGION mode — no old residents plot,
filter and arms gone).
Candidate: same transient family in remaining root-view
switches beyond these (teleport view status/form arms
across chat/radar switches and landings writing teleport
status over a switch), for state judging neither identity
nor generation. Layer 2 still base-blocked.

## Landing

Remote 680a34ebd745e6e87c66cd2bb12429a2ce10b37f,
tree 7aa71087f9581aad45dc858216b7421e47bd9dda
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 936, 10 checks, 9873 total; whole
verify.sh section 936 all 10 PASS, harness +
Android compile passed (set -e reached native),
native 127 expected (NDK gone). Earlier run:
section 936 9/10, the close-set check's source
window too short to reach the request arm (fixed);
final run clean, no FAIL.
Local af6d8109. UNVERIFIED-ON-DEVICE.
