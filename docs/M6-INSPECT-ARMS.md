# M6 step 886 — inspect arms mirror their switches

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 885's candidate: the same transient family in
remaining root-view switches beyond these — inspect view
status/arms across contents/panel switches and landings
writing inspect status over a switch — for state judging
neither identity nor generation.

What already stood, now pinned:

- **Every switch closes the inspector whole.** BACK, the
  panel close (Y and X ride it, Exit VR with them),
  opening another object's inspector, a region change
  (step 871) and a fresh login each clear the view,
  object, status, description filter and page, all seven
  arms, both drafts, and the pay / media / contents
  sub-views; the login clears the cache too, the region
  change forgets the selection instead of deselecting it.
  REFRESH disarms all nine confirms with the tap.
- **Paging and excursions keep the naming line.** Prev /
  Next write no status, so a standing confirm stays named
  while paging the description. The contents, pay and
  media sub-views carry their own status; BACK re-shows
  the inspector with its arm and naming line as left (the
  contents sets inspectOpen false, so a notice landing
  during it drops from the inspect line and the flat line
  carries it).
- **The landings judge.** The five notice landings (buy /
  take / delete / return / object pay) write only when
  the inspector is open on the object they name; the
  record landing and the timeout tick rewrite only their
  own loading narration, never a confirm's naming line,
  and the record feed judges login generation (step 862).
  The inspect cache is full-id keyed and stands across a
  region change while the view closes.

The real set:

- **The nine confirms were not a radio.** BUY / TAKE /
  TAKE COPY / DELETE / RETURN / DUPLICATE / DELINK each
  confirm on a second tap of their own button, and the
  RENAME / EDIT drafts apply on theirs — each named only
  by the one inspector status line (BUY L$ N — TAP AGAIN,
  DELETE — TAP AGAIN, APPLY RENAME TO, ...). Only
  DUPLICATE/DELINK cross-disarmed (and only one way).
  Latching any one overwrote the line while the rest
  stood lit, so a second tap on any of them fired —
  bought, deleted, returned, renamed — with its naming
  line gone.
- **FILTER and HIDE overwrote the same line** (TYPE TEXT,
  the clear, the DONE match count; HIDE/SHOW with the
  object name) while every confirm stood.
- **The pay send overwrote it too.** The pay excursion
  preserves the naming line, then SEND replaced it with
  PAYING L$ N... on return to the inspector, confirms
  still standing underneath.
- **The five notice landings overwrote it** — judged by
  object, never by a standing confirm — including behind
  the pay / media sub-view, where inspectOpen stands and
  the write is unseen until BACK. A draft whose keyboard
  was up was the one safe case: its DONE re-names it.
- **The keyboard DONEs overwrote it** the same way (the
  filter count; the rename / description apply lines
  naming only their own draft).

## Fix

- New `disarmInspectArms(keep)` drops the seven arms and
  both drafts whole, sparing the one named. Each confirm
  tap runs it keeping its own — the nine are a radio now,
  and a refusal that keeps its own arm lit (re-tap after
  the balance lands) still disarms the rest.
- It runs whole where the naming line leaves without a
  latch: the FILTER tap, the HIDE/SHOW tap, the pay send,
  the filter keyboard's DONE, and the five notice
  landings after their identity guard — sparing a draft
  whose keyboard is up, whose DONE re-names it. The
  rename / description DONEs run it keeping their own
  draft.

## Verify

Harness section 940 (10 checks, 9913 total): the doc is
referenced; the helper drops all nine with keep sparing
one; the nine latches are a radio; FILTER, HIDE, the pay
send, the five landings and the three keyboard DONEs
disarm; and the stood pins above (switch closes, REFRESH,
paging, record narration, contents BACK) hold. Whole
verify.sh: harness + Android compile pass, native 127
expected (NDK gone).

Next: first Quest run (arm DELETE, tap DUPLICATE, tap
DELETE — it re-latches, nothing deletes; arm BUY, tap
FILTER, DONE, tap BUY — first tap again; arm RETURN,
open PAY, send — PAYING, RETURN unlit; arm TAKE, let a
buy land — TAKE unlit; type a rename, DONE, arm DELETE,
tap RENAME — keyboard, nothing renames).
Candidate: same transient family in remaining root-view
switches beyond these (profile view status/arms across
panel switches and landings writing profile status over
a switch), for state judging neither identity nor
generation. Layer 2 still base-blocked.

## Landing

Remote 8249fa4668fae34bb4e3b1c9dc52f14b3cad80aa,
tree 6b28f95ff6e12cee2058a2bc0bcbc5a955cb32db
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 940, 10 checks, 9913 total; whole
verify.sh section 940 all 10 PASS, no FAIL, harness +
Android compile passed (set -e reached native),
native 127 expected (NDK gone).
Local c6a42df9. UNVERIFIED-ON-DEVICE.
