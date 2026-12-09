# M6 step 146 — the grid paying us, named from VR

Dec 8, 2026 (remote 5664abf9d5ab6b213c8501186473989a7e14b667). The step-145 doc's named later
chunk — the zero-source inbound naming: a stipend to us
still read through the Received branch, whose source the
grid names as itself, so it read "L$ 50 FROM Resident".
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin `PayNotice.Received.isGrid`
  (`quest/xr/VrPay.kt`): a settled MoneyBalanceReply to
  us from the zero UUID — a stipend, a Linden grant, a
  dwell bonus — is tagged as a grid payment at
  classification. The type does not decide it: the
  base's `MoneyTransactionType` names the grid-pays-us
  family (STIPEND_BASIC 10000 through STIPEND_DELTA
  10005, LINDEN_GRANT 9001, LINDEN_ADJUSTMENT 9000,
  EVENT_PRIZE 9004, DWELL_BONUS 5007, REFER_BONUS 5003),
  but the rule is the source id — any settled notice to
  us from the zero UUID is the grid paying us (the
  base's `MoneyTransaction` rule: a reply whose source
  and destination are both the null id is a pure balance
  update, so a reply to us from the null id is the grid
  paying us). The flag never stands with the object /
  dividend flags: a zero source is neither an object id
  nor a group id, so `classifyPayNotice` guards both
  type-derived flags with `sourceId != UUID(0, 0)`.
- The flat line reads "L$ 50 FROM THE GRID"
  (`PAY_GRID_SOURCE_NAME`): the grid's own name for it,
  checked first in `payNoticeLine`, so a reply whose
  type and source disagree still reads as the grid —
  and none of the three resolvers is called for it (no
  display-name lookup, no object-properties request, no
  group-profile request: the zero UUID can never answer
  any of them).
- The activity's `onMoneyBalance` Received arm
  (`QuestVrActivity.kt`) takes the same rule: a grid
  notice sets `paymentNotice` and asks for nothing — no
  profile write (no profile view can stand on the zero
  UUID), no object / group / resident lookup — so the
  zero UUID never goes to `resolveDisplayNames`, which
  would have launched a GetDisplayNames request for an
  id the grid can never name. The pending match still
  wins for a payment this shell sent, and a failed
  stipend stays silent (the Received branch requires
  success, as before).

## What is NOT here

- No per-type naming: a stipend and a Linden grant
  both read "FROM THE GRID" — the line names the
  counterparty, not the transaction kind. Naming the
  kind ("STIPEND", "GRANT") is ledger work, and the
  ledger is the next chunk (design §14 U-21), which
  carries the type on every row.
- No Transactions ledger: the base's
  `TransactionHistory` (design §14 U-21) keeps every
  transaction this session observed as a session-local
  ledger behind a Transactions screen — this step
  surfaces the latest notice on the flat status line
  only; a ledger view with earned / spent / count is
  still the next chunk, and it starts from the same
  MoneyBalanceReply confirmations, not from a new wire.
- No change to the Sent guards: a payment we sent
  elsewhere still needs a real destination and a
  positive amount (step 145), and the zero-UUID
  destination still stays silent there — the grid
  keeping money (an upload, a teleport, a tax) is not
  a payment to anyone, while the grid paying us is a
  payment from someone, and the two rules are the two
  sides of the same zero UUID.

## Verification

Host-verified by ProbeHarness section 200 (6 checks,
harness 2730 total): the stipend (type 10000) and the
Linden grant (type 9001) from the zero UUID both
classify as Received with isGrid true, while a resident
gift keeps isGrid false; a zero source never tags as an
object payment (type 5009) or a dividend (type 6004);
a failed stipend stays silent and a stipend arriving
while a gift is pending never confirms that gift; the
line reads "L$ 50 FROM THE GRID" with zero resolver
calls; the grid wins the precedence when the flags
would disagree; and a resident gift still reads from
the display name. The activity wiring is covered by
the Android compile.

## Still owed

- First run on a Quest.
- The Transactions ledger (design §14 U-21) — landed as
  step 147 (docs/M6-TRANSACTIONS.md).

## Next

Unlisted — the flat status line now names the grid as
well as residents, groups, and objects, whoever the
money moves between; the next genuinely workable M6
piece is the next run's call.
