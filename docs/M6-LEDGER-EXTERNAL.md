# M6 step 148 — the Transactions ledger's external-ingest path from VR

Dec 8, 2026 (remote 879a3f72). The step-147 doc's named next
chunk — the external-ingest path design §14 U-21 names:
records obtained outside the protocol merging into the
ledger. The source that exists and is verifiable now is
the shell's own prior sessions: the ledger persists
on-device per account and merges back on a fresh login
as EXTERNAL, so a returning account's ledger reaches
back past this login while a new account still starts
empty. Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The pure-Kotlin source (`quest/xr/VrTransactions.kt`):
  `TransactionLedgerSource` SESSION / EXTERNAL — the
  base's `TransactionHistorySource`, rebuilt for the
  shell — carried on `TransactionLedgerEntry` (default
  SESSION, so every existing construction stands) +
  `TransactionLedger.withExternal` (the base's
  `TransactionHistoryStore.addExternal` rule: the source
  is forced EXTERNAL on every merged entry — a shell
  cannot mint session observations — and the merged list
  stays newest-first by observation time, the sort
  stable so a session entry and an external one stamped
  the same millisecond keep the session entry first; an
  empty merge stands pat). The row text does not mark
  the source: the ledger reads the same either way, and
  the totals and the query read external entries like
  session ones — a refused external entry stays visible
  and out of the totals, the settled rule.
- The pure-Kotlin store (`quest/xr/VrLedgerExternal.kt`):
  `serializeLedgerEntries` / `parseLedgerEntries` over
  the ledger's own line format — nine `|`-separated
  fields per line, newest first: typeCode | incoming |
  signedAmount | balanceAfter | atEpochMs | success |
  counterpartIsGroup | counterpartId | description
  (base64) — the description base64'd because a payment
  memo can carry anything, including the separator and
  newlines (the Llsd.kt base64 idiom), a null settling
  balance as an empty field, the source NOT a field
  (the parser forces EXTERNAL on everything it reads).
  `LEDGER_EXTERNAL_CAP` 200: the store keeps the newest
  200 entries per account. The parser drops a malformed
  line (wrong field count, a number / boolean / UUID /
  base64 that does not parse) and keeps the good ones,
  an empty or blank store parses to no entries, and the
  parse re-sorts newest-first and caps, so a torn write
  or a hand edit costs that row, never the ledger.
- The activity (`QuestVrActivity.kt`): `LEDGER_PREFS`
  (`"linkpoint_quest_ledger"`, the mute cache's idiom —
  one key per agent id) + `loadLedgerExternal` /
  `saveLedgerExternal`. The fresh-login reset merges the
  returning account's stored rows into the cleared
  ledger (`TransactionLedger.EMPTY.withExternal(...)`),
  keyed by this login's agent id, so another account's
  books can never ride along. The feed in
  `onMoneyBalance` writes the whole ledger through on
  every record — session entries plus the external ones
  already merged — so a crash loses nothing and the next
  login re-reads exactly what this one recorded. The
  load runs on the UI thread at login (a small string
  read); the save runs on the region scope with
  `apply()`, the mute cache's shape.

## What is NOT here

- The account-website export the design names as the
  example source: no website format is parsed here,
  because none could be verified against a primary
  source — the website needs an authenticated web
  session, and this core does not invent wire formats
  (the base's rule, carried verbatim). The store is the
  first verified source; the export stays a later chunk
  if a format is ever verified.
- No per-row action: a row is still a record, not a
  control — no re-send, no dispute, no profile jump
  from a row. The counterpart's name is the row's link
  to the resident / group / object it names; opening
  either from the ledger is a later chunk if Joe wants
  it.
- No balance graph or daily rollup, and no cross-device
  history: the store lives on this device, under this
  account — a login on another device starts from its
  own stored rows, never this one's.

## Verification

Host-verified by ProbeHarness section 202 (12 checks,
harness 2764 total): withExternal forces EXTERNAL on a
merged session entry, merges newest-first by
observation time, and keeps session entries first on
equal times; the serialize → parse round-trip keeps
every field (a description carrying `|` and a newline,
a negative amount, a null balance, a refused entry, a
group counterpart); the parse drops malformed lines
(short, bad int, bad UUID, bad base64) and keeps the
good ones; empty / blank text parses to no entries and
an empty list serializes to an empty string; serialize
and parse each keep only the newest 200; the parse
sorts a shuffled file newest-first; the totals and the
query read external entries like session ones; the row
text reads an external entry like a session one; a
refused external entry stays visible and out of the
totals; the parse reads a null balance as null and a
zero balance as zero. The activity wiring is covered
by the Android compile.

## Still owed

- First run on a Quest.
- The account-website export as a second ingest source,
  if a format is ever verified against a primary source.
- A per-row action, if Joe wants one: opening the
  counterpart's profile / group / object from a row.

## Next

Unlisted — the ledger now reaches back past this login
for a returning account; the next genuinely workable
M6 piece is the next run's call.
