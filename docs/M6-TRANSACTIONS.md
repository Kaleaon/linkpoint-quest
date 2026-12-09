# M6 step 147 — the Transactions ledger from VR

Dec 8, 2026 (remote 6133fb08e46b11d4b4f964dd70c78f1d9fa2cb06). The step-145/146 docs' named next
chunk — the flat viewer's Transactions screen (design §14
U-21) over this login's ledger: every transaction the
session's MoneyBalanceReply confirmations report,
recorded from our side of the books. Still
UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin ledger (`quest/xr/VrTransactions.kt`):
  `TransactionLedgerEntry` (type code, direction,
  counterpart id + group flag, signed amount, settling
  balance, observation time, settled / refused, the
  reply's description) and the immutable
  `TransactionLedger` (EMPTY, `withEntry` / `withReply`,
  `query(incoming?)`, `totals(incoming?)`, `clear()`).
  `ledgerEntryFor` mirrors the base's
  `TransactionHistoryStore.record` rule exactly: the
  direction, the counterpart and the sign come from
  which side of the transfer we are on — a payment to
  us reads incoming with a positive amount, a payment
  from us reads outgoing with a negative amount, and a
  transaction between two strangers records unsigned,
  from the destination's side (the base's rule, where
  neither the source nor the destination is us). A pure
  balance update (both ids the zero UUID — the base's
  `MoneyTransaction.isPureBalanceUpdate`) records
  nothing, and neither does a reply with no self id.
- `transactionKindName`: the base's 47-code
  `MoneyTransactionType` family in words ("GIFT",
  "OBJECT SALE", "GROUP DIVIDEND", "TELEPORT CHARGE",
  "LINDEN GRANT"), the six STIPEND_* codes (10000–10005)
  collapsed to one "STIPEND", the two FAIL codes in
  words, an unknown code reading "TYPE <code>" — a label
  never an invented kind. The row text reads
  "+L$ 50 GIFT Sen - happy birthday" (the sign, the
  kind, the counterpart, the description when the reply
  carried one, " FAILED" when the grid refused it), and
  the summary line reads "EARNED L$ 50 - SPENT L$ 250
  - 2 TRANSACTIONS" — the totals over settled entries
  only, so a refused payment never moves the numbers.
- The tab: `TransactionTab` ALL / PAYMENTS / RECEIPTS
  cycling on one button, the query and the totals both
  reading the same tab's slice, so the rows and the
  summary strip can never disagree about what they
  cover. Nine rows a page, the page clamping on both
  ends (a page that emptied under the wearer never reads
  past the list).
- The ledger view (`quest/xr/VrTransactionsPanel.kt`):
  the title with the page ("TRANSACTIONS (2/3)"),
  "NO TRANSACTIONS YET" on an empty login, settled rows
  bright and refused rows dim, the summary strip in the
  header band below the rows, TAB top-right in the title
  row, PREV / BACK / NEXT in the footer — the objects
  list's shape, so the wearer reads it the same way.
  The rows are read, not pressed: there is nothing to
  do with a past transaction, so a row tap does nothing.
- The chat view's LEDGER button (`quest/xr/VrChatPanel.kt`):
  in the left-hand gap between INVENTORY and DONE, on
  their row — the gap is 0.1015 wide (103 px at 1024),
  the label ("LEDGER", 6 characters) fitting at line
  type (72 px) where it would not at value type (108
  px). The bottom row is full now: INVENTORY / LEDGER /
  DONE / BALANCE / TELEPORT.
- The activity (`QuestVrActivity.kt`): the ledger feeds
  at the top of `onMoneyBalance` — every confirmed
  reply records, whether or not any pay branch claims
  it — and the pay-classification's Other branch asks
  for a counterpart name only where the pay branches do
  not already (a grid notice, a stranger's money, a
  self-to-self notice: the names resolve through the
  same chains — the zero UUID reading "THE GRID", an
  object payment reading the inspect cache, a group
  reading the dividend's group-name chain, a resident
  reading the display-name cache). The pixels provider
  reads the rows fresh each frame, the click dispatch
  cycles the tab and walks the pages, `closeChatPanel`
  closes the view (the ledger itself stands — the rows
  are this login's record, not the view's), and a fresh
  login clears it, so a new account never reads the old
  one's books. The group-session and IM-thread views
  share the chat layout's geometry, so their exhaustive
  dispatches gain a LEDGER arm too — a no-op, since
  neither view draws the button.

## What is NOT here

- No history before this login: the coverage is
  since-login by protocol necessity (design §14 U-21 —
  the viewer protocol serves no grid history, and the
  official viewer has no history surface either; full
  history lives only on the account website). The
  external-ingest path the design names — records
  obtained outside the protocol merging into the ledger
  — landed as step 148 (docs/M6-LEDGER-EXTERNAL.md):
  the first verified source is the shell's own prior
  sessions, persisted on-device per account and merged
  back as EXTERNAL on a fresh login; the account-website
  export stays unbuilt, no format verified.
- No per-row action: a row is a record, not a control —
  no re-send, no dispute, no profile jump from a row.
  The counterpart's name is the row's link to the
  resident / group / object it names; opening either
  from the ledger is a later chunk if Joe wants it.
- No balance graph or daily rollup: the summary strip
  reads this login's earned / spent / count, nothing
  more. The settling balance rides every entry, so a
  graph could read the ledger as it stands.

## Verification

Host-verified by ProbeHarness section 201 (22 checks,
harness 2752 total): a gift to us records incoming
with a positive amount and the right settling balance,
a gift we sent records outgoing and negative, a pure
balance update and a null self id record nothing, a
refused gift records with its status and the unchanged
balance, a stranger-to-stranger transaction records
unsigned from the destination's side, the group flags
ride the counterpart, the kind names cover the common
kinds with the stipends collapsed and an unknown code
reading "TYPE <code>", the totals sum settled entries
only over the tab's slice, the query filters by tab
(newest first), the row text reads the sign, kind,
name, description and failure, the summary line reads
earned / spent / count, the paging clamps and slices
nine a page, the tab cycles ALL → PAYMENTS → RECEIPTS
→ ALL, the LEDGER button sits in the left-hand gap on
the bottom row and fits at line type, the chat render
draws it teal with its label, the panel hit test reads
TAB / PREV / BACK / NEXT with row taps null, and the
panel render draws a bright settled row, a dim refused
row, "NO TRANSACTIONS YET" with the summary strip on
an empty list, PREV dimmed on the first page, NEXT
dimmed on the last, and the TAB button teal with the
current tab's label. The activity wiring is covered by
the Android compile.

## Still owed

- First run on a Quest.
- The account-website export as a second ingest source,
  if a format is ever verified against a primary source.
- A per-row action, if Joe wants one: opening the
  counterpart's profile / group / object from a row.

## Next

Unlisted — the ledger now keeps this login's books
wherever the money moves, whoever sent it, and reaches
back past this login for a returning account (step 148);
the next genuinely workable M6 piece is the next run's
call.
