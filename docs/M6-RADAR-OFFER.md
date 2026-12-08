# M6, step 112 — offer a teleport from a radar row (Dec 8, 2026)

Landed Dec 8, 2026 (remote `bc86fff833d1bbbf88cd5c4090f2bfc0c9a6d01f`). Still UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

Step 47 gave the wearer one way to invite a resident — the
profile view's OFFER TELEPORT button — and named the gap
itself: "A radar-row offer: the flat viewer's
RadarTeleportDialog offers from the radar; this step offers
from the profile (one button, one resident, no ambiguity).
Offering from a radar row is a later chunk." The radar is
where the wearer meets residents they have not talked to
yet — a row tap opened their IM thread, but inviting them
meant opening the thread, then the profile, then OFFER
TELEPORT. This step closes the gap: every radar list row
carries an OFFER button on its right end, and the button
latches the profile's lure arm for that resident — the
first tap opens the VR keyboard for the message, the second
tap sends the StartLure. The row's name part still opens
the IM thread; the button never does by mistake.

## What landed

- The hit (`VrRadar.kt`): `RadarPanelHit` gains `Offer(val
  index: Int)`, beside `Row`. `RadarPanelLayout` gains the
  button's geometry — `offerButtonWidth` (0.1406, 144 px at
  1024 wide) and `offerButton(index)`, the row's right end
  at the row's height, so the button is a thumb target and
  the row's label never paints under it. `itemAt` checks
  the offer buttons before the rows (the button sits inside
  its row's rect), so a tap on the button offers a teleport
  and a tap on the name part opens the thread; a tap past
  the last listed resident is still no hit. `rect` maps the
  new hit to its button, the layout's single-source-of-truth
  discipline.
- The decision (`VrRadar.kt`): the pure-Kotlin
  `radarOfferAction(armed, fromRadar, target, rowId)` —
  LATCH when no arm stands, when the standing arm belongs
  to the profile, or when it belongs to another resident;
  SEND only when the arm stands for this very resident
  from this view. The profile arm reads the same rule the
  other way (its latch condition is now `!lureArmed ||
  lureFromRadar`), so a message typed for one resident
  never rides to another on a first tap.
- The shared arm (`QuestVrActivity.kt`): the lure arm is
  generalized with a target — `lureTarget: UUID?`,
  `lureTargetName: String` (the name the radar's status
  line reads back; the profile view already names its peer,
  so it never reads the name), and `lureFromRadar: Boolean`
  (which view's status line the DONE and the send narrate
  on). The arm latches from one view at a time, and opening
  the other view disarms it first, so the two can never
  share a draft. The keyboard's LURE_MESSAGE field, the
  draft, the cursor and the 254-char cap are the same for
  both — the step-79 shape, untouched.
- The radar send (`offerTeleportFromRadar`): the profile
  arm's shape on a radar row — a re-target re-latches with
  the draft re-prefilled to "Join me" (a message typed for
  one resident never rides to another), a second tap on the
  same row sends the offer through the region connect's
  `offerTeleport` (StartLure, Low 70) with the draft, a
  blank draft sending "Join me". A send with nowhere to go
  stays armed ("NOT CONNECTED"); a sent offer disarms,
  clears the draft and reads "OFFER SENT TO <name>". A
  resident can never be ourselves — the radar never lists
  us — but the connect refuses it all the same and it reads
  "CANNOT OFFER YOURSELF", the profile arm's refusal.
- The DONE return: the keyboard's LURE_MESSAGE DONE branch
  now asks which view opened it — from the radar the status
  reads "OFFER <name>: <message>" (the radar shows nine
  residents, so the status names the one the offer goes
  to), from the profile it reads "OFFER: <message>" exactly
  as before. The radar's pixels provider lights the armed
  row's OFFER button (`offerArmedFor`, the profile arm's
  lit idiom — BUTTON_FILL_HOVER while armed), so the wearer
  sees whom the standing message goes to; a profile-latched
  arm never lights a radar row.
- The render (`renderRadarPanelPixels`): each row draws its
  OFFER button after its name — teal, lit while armed, the
  hover outline following the part the hand is actually over
  (the button, or the name part of the row, never both). The
  name text is capped to the name area (the list width minus
  the button and an 8 px gap), so a long name truncates
  before the button instead of painting under it.
- The disarm sites: the arm now disarms wherever the view
  it belongs to closes — the radar's BACK and X toggle
  (`closeRadarPanel`, which also dismisses the keyboard when
  it was opened from a radar row), a row tap opening an IM
  thread, the chat toggle opening the chat view, and the
  Exit-VR teardown — beside the three sites the profile arm
  already had (profile close, chat-panel close, fresh login)
  and the send-success clear. The Exit-VR addition also
  closes the pre-existing hole where a profile-latched arm
  survived Exit VR (the teardown reset the views and the
  drafts but never the arms). The pay and friend-request
  arms rode out the teardown un-cleared until M6 step 113
  (docs/M6-PROFILE-EXIT-VR.md) closed the profile view's
  whole arm family there — the close-site audit showed the
  own-about, own-URL and own-first-life arms rode the same
  hole.

## What is NOT here

- No "request a teleport" from a radar row: the flat
  dialog's Request action (asking the resident to offer
  *us* a teleport) — LANDED Dec 8, 2026 as M6 step 123
  (docs/M6-TELEPORT-REQUEST.md): every radar list row
  carries a REQUEST button at its right end beside OFFER,
  sending a reliable dialog-26 ImprovedInstantMessage with
  the null UUID as its session id.
- No follow from a radar row: the flat dialog's Follow
  action is a separate surface (an autopilot state, not a
  lure) — LANDED Dec 8, 2026 as M6 step 124
  (docs/M6-FOLLOW.md): the IM thread view carries a
  FOLLOW button at the hidden INVENTORY rect, and the
  avatar walks itself toward the resident by steering the
  posed AgentUpdate, walk-only, stopping within 2 m.
- The group mask on the inspector stays unrendered — no
  free band left — and a manual refresh while our own
  profile is open stays a later chunk's layout decision.

## Verification

ProbeHarness section 166 (5 checks, harness 2353 total):
the button sitting inside its row at the row's right end,
the hit test (the button hits before its row, the name
part still opens the thread, a tap past the list misses),
`radarOfferAction` (latch unarmed, from the profile, or
for another resident — send only for this resident from
this view), the render (the button teal on each row, lit
while its resident's arm stands, teal again for another
resident's arm), and the long-name truncation (the button's
left edge stays bare teal fill, the name still reading in
the name area). The Android compile + NDK compile + host
probes + M2 verify ride `verify.sh`, as usual — "M2 verify
OK", full log (stdout) docs/verify-2026-12-08-m6-radar-offer.log.
First run on a Quest still owed.
