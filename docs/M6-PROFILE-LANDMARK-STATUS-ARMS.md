# M6 step 899 — profile / landmark confirms mirror their status lines

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 898's candidate: the same transient-status-arm
family in the remaining surfaces — the profile lure /
friend-offer and landmark-create refused confirms, and
any confirm named by a line another surface's landing
can write, for state judging neither identity nor
generation.

What already stood, now pinned:

- **The profile seven are a radio and switches disarm.**
  PAY / OFFER TELEPORT / ADD FRIEND / EDIT NOTES /
  EDIT ABOUT / EDIT URL / EDIT 1ST LIFE latch one at a
  time; FILTER, tab flips, refresh/ask writers, MUTE,
  publish toggles, picture writes, detail excursions
  and the payment/teleport landings drop them whole,
  sparing a standing keyboard draft whose DONE re-names
  it (step 887). The pay refusal already dropped its
  arm (step 897). A radar-latched lure stands through
  profile disarms — its naming line is the radar's.
- **The landmark create disarms on every switch.**
  FILTER, a row tap, BACK, panel close, Exit VR, fresh
  login and a region change drop arm and draft whole;
  the teleport sink into the picker drops it too,
  sparing a standing keyboard draft (steps 883 / 893).
- **Radar send refusals already drop their arms**
  (step 898); switches disarm both (step 882).

The real set:

- **Every refused profile confirm but pay kept its
  arm.** The lure send refusal (NOT CONNECTED / CANNOT
  OFFER YOURSELF), the friend offer's ALREADY FRIENDS
  and send refusals, the notes refusals (NO NOTES
  LOADED, validation, NOT CONNECTED) and the own
  about / URL / first-life refusals (NO PROFILE
  LOADED, validation, NOT CONNECTED) all replaced the
  naming line (OFFER: …, the friend message, APPLY
  NOTES / ABOUT / URL / 1ST LIFE TO …) while arm and
  draft stayed lit. The keyboard-DONE refusals did
  the same (NO PROFILE OPEN; PROFILE / NOTES NO
  LONGER HERE and the validation refusals). Once the
  connection, the friends list or the cached record
  moved, the next tap fired — offered, friended,
  saved — under a line naming neither target nor
  draft: the refused-confirm shape steps 895–898
  dropped on the parcel, inspect, contents, pay,
  inventory and radar surfaces.
- **The landmark-create refusals kept arm and draft.**
  Validation, NO LANDMARKS FOLDER and NOT CONNECTED
  on the send, and the DONE validation refusal,
  replaced CREATE LANDMARK <name> while the create
  stayed lit, so the next NEW LANDMARK tap created
  unnamed once a folder or the connection arrived.
- **The radar DONE no-target refusals kept their
  arms** — the one radar refusal step 898's send-side
  fix did not reach.

Deliberately left, keep-on-refusal by design: the
friend-add-by-name, people/group search and
group-invite arms, whose own refusals keep them lit
under their SEARCH / ADD / INVITE naming discipline
(steps 888–892, pinned there), and the inventory
picker picks (step 896's contents rule). Those are
the next survey's candidates, not silently changed
here.

## Fix

- `refuseProfileConfirm(text)` — drops the profile
  arms whole (`disarmProfileArms`; entry already
  radio-disarmed the rest, so only the refused arm
  falls, and a radar lure stands) before writing the
  refusal. All twenty-one refusal sites route through
  it: lure and friend send, notes and own-trio send,
  and the six keyboard-DONE refusals.
- `refuseLandmarkCreate(text)` — drops arm, draft and
  cursor whole before writing; the three send
  refusals and the DONE refusal route through it.
- The radar DONE refusals route through step 898's
  `refuseRadarOffer` / `refuseRadarRequest`.
- The helpers also shrink the DONE handlers inside
  the click handler, which sits at the JVM method
  limit (step 894).

## Verify

Harness section 953 (10 checks, 10043 total): the doc
is referenced; the helpers disarm before writing; the
lure/friend, notes, own-trio and landmark send
refusals and the DONE refusals route through them;
the radar DONE refusals route through step 898's
helpers; and the stood / left-by-design pins above
hold.
Whole verify.sh: harness + Android compile pass, native
127 expected (NDK gone).

Next: first Quest run (arm OFFER TELEPORT, DONE, go
offline, tap OFFER — NOT CONNECTED, OFFER unlit,
reconnect, tap OFFER — keyboard fresh, nothing sends;
arm ADD FRIEND, let the peer accept another offer so
they are already a friend, tap ADD FRIEND — ALREADY
FRIENDS, unlit; type a landmark name, DONE, go
offline, tap NEW LANDMARK — NOT CONNECTED, create
unlit, reconnect, tap NEW LANDMARK — keyboard fresh,
nothing creates).
Candidate: same transient family in the remaining
keep-on-refusal surfaces (the friend-add / search /
group-invite arms pinned in steps 888–892, and any
confirm named by a line another surface's landing
can write), for state judging neither identity nor
generation. Note onPanelClick is at the JVM method
limit — new inline click logic needs helper
extraction (prefer shrinking it). Layer 2 still
base-blocked.

## Landing

Landed Dec 27, 2026 as remote a510c6964f664b0df0550abfcda1a6cceb13dbc3 (tree 83c2631efac6b817de6c8b35494d35364d43442f, verified local=remote). Whole verify.sh: run 1 section 953 all 10 PASS with only the standing connect timing flake (kick mid-handshake); run 2 section 953 all 10 PASS, kick check PASS, no FAIL, harness + Android compile passed, native 127 expected (NDK gone). UNVERIFIED-ON-DEVICE.
