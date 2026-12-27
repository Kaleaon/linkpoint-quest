# M6 step 887 — profile confirms mirror their status line

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 886's candidate: the same transient family in
remaining root-view switches beyond these — profile view
status/arms across panel switches and landings writing
profile status over a switch — for state judging neither
identity nor generation. Step 875 already did the peer
switch (opening any profile, partner jump included,
disarms every profile arm); this step is the status line
inside one open profile.

What already stood, now pinned:

- **Every switch closes the profile whole.** BACK, the
  panel close (Y and X ride it, Exit VR with them), a
  fresh login and `openProfile` each clear the view,
  peer, status, tabs, filter, all seven arms with their
  drafts, both picture pickers and the pick/classified
  details; the login clears the caches too. A region
  change leaves the profile standing — it is the
  account's, not the region's, and the peer is the same
  resident on the other side.
- **Paging and excursions keep the naming line.** Prev /
  Next write no status. The picture pickers and the
  snapshot pictures carry their own status; BACK
  re-shows the profile with its arm and naming line as
  left. A cached list/notes/detail re-ask that narrates
  nothing writes nothing.
- **The landings judge.** The payment notice writes only
  when the profile is open on the peer it names; the
  record landings and timeout ticks rewrite only their
  own loading narration, never a confirm's naming line.
  The own-about / own-URL / own-first-life trio was
  already a three-way radio (step 98).

The real set:

- **The seven confirms were not a radio.** PAY, OFFER
  TELEPORT, ADD FRIEND and EDIT NOTES on a peer's
  profile, EDIT ABOUT / EDIT URL / EDIT 1ST LIFE on our
  own — each confirms on a second tap of its own button,
  each named only by the one profile status line
  (PAY L$ N..., OFFER: ..., APPLY NOTES TO..., ...).
  Only the own trio cross-disarmed. Latching any one
  overwrote the line while the rest stood lit, so a
  second tap on any of them fired — paid, offered,
  friended, saved — with its naming line gone.
- **FILTER and the tab flips overwrote the same line**
  (TYPE TEXT, the clear, the DONE match count; the
  NOTES-close and list-cycle blanks; the notes/list
  asks narrating LOADING / NOT CONNECTED on the way in)
  while every confirm stood.
- **REFRESH / RETRY overwrote it** (REFRESHING... /
  LOADING... / NOT CONNECTED), as did MUTE, the publish
  toggles, and a picture picker's NO INVENTORY /
  PICTURE SAVED / PICTURE CLEARED on return.
- **The pick/classified detail excursions overwrote
  it**: the detail ask narrating, BACK blanking, the
  snapshot and teleport refusals, and every teleport
  write routed to the detail through `setTeleportStatus`.
- **The payment-notice landing overwrote it** — judged
  by peer, never by a standing confirm. A draft whose
  keyboard was up was the one safe case: its DONE
  re-names it. The keyboard DONEs overwrote it the same
  way, naming only their own draft.

## Fix

- New `disarmProfileArms(keep)` drops the seven arms and
  their drafts whole, sparing the one named. Each
  confirm's entry runs it keeping its own — the seven
  are a radio now, and a refusal that keeps its own arm
  lit (NOT CONNECTED, ALREADY FRIENDS, PAYMENT IN
  FLIGHT) still disarms the rest. A radar-latched lure
  stands: its naming line is the radar's (step 882),
  and opening a profile already disarmed it (step 875).
- It runs whole where the naming line leaves without a
  latch: the FILTER tap and its DONE, the tab blanks,
  every refresh/ask path that actually writes the line
  (a silent cached re-ask writes nothing and disarms
  nothing), MUTE, the publish toggles, the picture
  writes, the detail BACKs and refusals — and at the
  two landings (payment notice, teleport sink) sparing
  a draft whose keyboard is up, whose DONE re-names it.
  Each confirm's keyboard DONE runs it keeping its own
  draft.

## Verify

Harness section 941 (10 checks, 9923 total): the doc is
referenced; the helper drops all seven with keep sparing
one and the radar lure standing; the seven entries are a
radio; FILTER, the tab blanks, the refresh/ask writers,
the detail excursions, MUTE / publish / picture, the two
landings and the keyboard DONEs disarm; and the stood
pins above (switch closes, paging, record narration,
picker excursion, region standing) hold. Whole
verify.sh: harness + Android compile pass, native 127
expected (NDK gone).

Next: first Quest run (arm PAY, tap OFFER, DONE, tap
PAY — keyboard fresh, nothing pays; arm ADD FRIEND, tap
FILTER, DONE, tap ADD FRIEND — first tap again; arm
EDIT NOTES, tap REFRESH — notes unlit; arm OFFER, let a
payment land — OFFER unlit; type an about, DONE, tap
PUBLISH — about unlit).
Candidate: same transient family in remaining root-view
switches beyond these (membership/group detail status
and arms across panel switches and landings writing
membership status over a switch), for state judging
neither identity nor generation. Layer 2 still
base-blocked.

## Landing

Remote 8788c1de5af62c698278f1465a10620d7faf6e18,
tree 03976f3ad631c239d269ba06b3c0b067212f739a
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 941, 10 checks, 9923 total; whole
verify.sh section 941 all 10 PASS, no FAIL, harness +
Android compile passed (set -e reached native),
native 127 expected (NDK gone).
Local dc6e51a0. UNVERIFIED-ON-DEVICE.
