# M6 step 888 — membership confirms mirror their status line

UNVERIFIED-ON-DEVICE. Shell-owned; no trunk change, so no
SEAM entry is owed. No new wire.

## Survey

Step 887's candidate: the same transient family in
remaining root-view switches beyond these — membership /
group detail status and arms across panel switches and
landings writing membership status over a switch — for
state judging neither identity nor generation. Steps
874/876 already did the detail switch (a group gone under
the detail, a row opening another detail, each clear the
pay arm and the leave pending mark); this step is the
status line inside the one open membership view — the
list and one group's detail share it.

What already stood, now pinned:

- **Every switch clears the confirms.** Detail BACK, list
  BACK, a row opening a detail, the group-gone fallback,
  the panel close (leave outright, search whole; the pay
  draft stands across a panel close by the step-108 rule,
  but the reopened list blanks the line and the row open
  clears the draft before any detail can send it), Exit
  VR and a fresh login each leave no confirm able to fire
  unnamed.
- **Paging and excursions keep the naming line.** List
  Prev / Next write no status. The NOTICES / MEMBERS /
  ROLES / TITLE sub-views carry their own status; BACK
  re-shows the detail with its arm and naming line as
  left.
- **The landings judge identity.** The payment notice
  writes only when the detail is open on the group it
  names; the chat-session start / rejoin / force-close
  and leave-reply lines write only on their own detail
  or the list, never another group's detail.

The real set:

- **The three confirms were not a radio.** LEAVE and PAY
  on the detail, SEARCH on the list — each confirms on a
  second tap of its own button, each named only by the
  one membership status line (TAP LEAVE AGAIN TO LEAVE
  ..., the pay-apply line, SEARCH <name>). Latching any
  one overwrote the line while the rest stood lit, so a
  second tap on any of them fired — left, paid, searched
  — with its naming line gone. The pay refusals
  (PAYMENT IN FLIGHT, a refused draft, NOT CONNECTED)
  and its PAYING line, and LEAVE's confirm copy of the
  group line, overwrote it the same way.
- **FILTER overwrote the same line** (TYPE A NAME OR
  MARK, the clear, the DONE match count) while a
  standing SEARCH draft waited for its second tap.
- **ACTIVATE, TOGGLE NOTICES, OPEN CHAT and LEAVE CHAT
  overwrote it** — each writes the membership line on
  every tap, refusal or sent — while LEAVE and PAY stood.
- **The landings overwrote it** — judged by group, never
  by a standing confirm, and behind a sub-view excursion
  unseen till BACK. A draft whose keyboard was up was
  the one safe case: its DONE re-names it. The keyboard
  DONEs overwrote it the same way, naming only their own
  draft.

## Fix

- New `disarmMembershipArms(keep)` drops the three
  confirms whole (leave pending mark, pay arm and
  drafts, search arm and draft), sparing the one named.
  Each confirm's entry runs it keeping its own — the
  three are a radio now, and a refusal that keeps its
  own arm lit (PAYMENT IN FLIGHT, a refused amount, a
  blank search name) still disarms the rest.
- It runs whole where the naming line leaves without a
  latch: the FILTER tap and its DONE, ACTIVATE, TOGGLE
  NOTICES, OPEN CHAT, LEAVE CHAT — and at the six
  landings (payment notice, chat-session start, rejoin,
  force-close, leave reply success and failure) sparing
  a draft whose keyboard is up, whose DONE re-names it.
  Each confirm's keyboard DONE runs it keeping its own
  draft.

## Verify

Harness section 942 (10 checks, 9933 total): the doc is
referenced; the helper drops all three with keep sparing
one; the three entries are a radio; FILTER and its DONE,
ACTIVATE / TOGGLE NOTICES / OPEN CHAT / LEAVE CHAT, the
six landings and the four keyboard DONEs disarm; and the
stood pins above (switch clears, paging, sub-view
excursion, landing identity) hold. Whole verify.sh:
harness + Android compile pass, native 127 expected
(NDK gone).

Next: first Quest run (arm LEAVE, tap PAY, DONE twice,
tap LEAVE — it re-latches, nothing leaves; type a pay
amount, DONE twice, tap LEAVE, tap PAY — keyboard fresh,
nothing pays; type a search name, DONE, tap FILTER,
DONE, tap SEARCH — keyboard fresh, nothing searches;
arm LEAVE, tap ACTIVATE — LEAVE unlit; arm PAY, let a
payment land — PAY unlit).
Candidate: same transient family in remaining root-view
switches beyond these (group session/list status and
arms across panel switches and landings writing group
status over a switch), for state judging neither
identity nor generation. Layer 2 still base-blocked.

## Landing

Remote f3e99ffbaeec4adf87ac3e137dbc567a01881605,
tree 963966db46a4250fa2106af4915e10653eb4fd86
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after the patch.
Harness section 942, 10 checks, 9933 total; whole
verify.sh run 1 section 942 8/10 (two harness marker
spans too short, fixed); run 2 section 942 all 10
PASS, no FAIL, harness + Android compile passed
(set -e reached native), native 127 expected
(NDK gone).
Local ee7406f4. UNVERIFIED-ON-DEVICE.
