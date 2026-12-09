# M6, step 89 — the manual refresh on the object inspector while it is open (Dec 7, 2026)

Steps 81–84 built the inspector and its reopen refresh — but
a wearer already reading an object had no way to re-ask
without closing the view and tapping the object again: the
refresh rode reopening, not a button. A sale or a perm change
after the first inspect showed the old record until the
wearer left and came back. This step closes the gap: a
REFRESH button on the inspector itself, re-sending the same
plain request the first inspect sends.

## What landed

- The REFRESH button (`VrObjectInspectPanel`): full width
  in the free band between BACK and the status line — the
  profile view's edit-band geometry (step 86's EDIT ABOUT
  sat full width in this same band before step 87 halved
  it): `PanelRect(0.0469f, 0.8594f, 0.9062f, 0.0625f)` —
  BACK ends at y 0.8516, the status line sits at y 0.935, so
  the row at y 0.8594, h 0.0625, touches neither. The
  step-84 doc said the panel had no free band for a REFRESH
  row — true of a row in the log's area, where the next row
  down would touch BACK; the band below BACK is the room,
  and the profile view already proved the geometry there.
  Teal while idle, lit on hover, dimmed while a request is
  in flight.
- The re-ask, extracted (`QuestVrActivity.refreshObjectInspect`):
  the reopen refresh's body — `markLoading` (which keeps
  the cached entry), "REFRESHING..." / "LOADING..." on the
  status line, the same plain `requestObjectProperties`
  (Medium 5, reliable, request flags 0), "NOT CONNECTED" +
  `markFailed` when the send has nowhere to go — now one
  function ridden by both the reopen path (step 84) and the
  REFRESH tap (this step). A failed first inspect retries
  from the same button: REFRESH stays teal on "COULD NOT
  LOAD", so it reads as the retry that needs no reopen.
- The in-flight guard (the activity's REFRESH dispatch): a
  tap while a request is already in flight is inert — the
  button is dimmed then, so the tap promises nothing (the
  invite view's in-flight guard, step 51) — and a refresh
  can never stack two requests. The reopen path keeps its
  own rule: a re-tap re-asks by design, even while loading.
- The panel keeps the record while the refresh is in flight
  (step 84's rule, unchanged): a refresh changes only the
  button, teal to dimmed — the record rows are untouched
  until the reply replaces them.

No new wire, no trunk change — the refresh is the same
request the first inspect sends, the same reply replaces
the record, and the panel's rows stand exactly where they
were, so no SEAM entry is owed.

## What is NOT here

- The group mask: still unrendered — the panel has no free
  band left for it in the log's area (the next row down
  would touch BACK), unchanged from step 82. A group line
  is a later chunk's layout decision, not a squeeze.
- The base mask: landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md) — it reads as BASE PERMS, the ceiling the other masks sit under.
- Clearing the status line when the reply lands: landed as
  step 90 (docs/M6-STATUS-CLEAR-ON-LANDING.md) — the
  reply's listener clears the loading narration
  ("LOADING..." / "REFRESHING...") on the open view's
  status line, on the inspector and on the profile alike,
  so a blank line beside a record on show is the idle
  signal next to the button going teal again. A
  confirmation, an instruction, or an error stands, and a
  reply for another subject clears nothing.
- Buying the object from the inspector: LANDED as step 95
  (docs/M6-OBJECT-BUY.md) — a BUY button on the inspector
  itself, halving the band with REFRESH while the grid
  lists the object, sending the grid's ObjectBuy (Low 102,
  verified field-for-field against Lumiya's PackPayload in
  that step) on a two-tap arm and confirming it the pay
  flow's way on the MoneyBalanceReply.
- Paying the object from the inspector: LANDED as step 109
  (docs/M6-OBJECT-PAY.md) — a PAY button in the band
  (thirding it with REFRESH / BUY while both show) opening
  a pay view with the grid's quick-pay buttons and a custom
  amount, sending the grid's MoneyTransferRequest
  TRANS_PAY_OBJECT 5008 on a two-tap arm and confirming it
  the pay flow's way on the MoneyBalanceReply. The refresh
  re-asks the pay price alongside the properties, so a
  changed price lands on the panel.

## Verification

ProbeHarness section 143 (6 checks, harness 2101 total):
the hit test (REFRESH at its centre and edges, BACK first,
the gap between BACK and REFRESH null, below REFRESH null,
a non-finite UV null), the geometry (REFRESH below BACK,
above the status line, full width), the render (teal when
idle, dimmed while loading, lit on hover), the record
kept while refreshing (the refreshing panel differs from
the loaded one only in the button, and is not the
LOADING... spinner), and the failed first inspect showing
REFRESH teal — the retry. The pre-existing section-138
render check was updated, not weakened: the refresh now
changes only the REFRESH button, so the check compares the
renders outside the button's rect (and pins a failed
refresh byte-identical to the loaded panel) instead of
comparing the whole panels. The Android compile + NDK
compile + host probes + M2 verify ride `verify.sh`, as
usual. First run on a Quest is still owed.

Landed Dec 7, 2026 (remote `6cf0fb4ab845cba464f33c2a45d922d23e2bd84e`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.
