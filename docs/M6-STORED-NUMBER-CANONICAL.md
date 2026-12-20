# M6 step 579 — stored numbers refuse non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `986c438231a8ae88c3a2720afebaa9cf22ec955f`
(local `8512b52c1238b9e76b2757d8c81f8b5b95f4b76c`,
tree `bfcde6f13ec96e375d7fd5a28de2b205b6284647`
verified local = remote).

## The gap

Steps 577-578 surveyed stored-id and
stored-text parsing and left numeric
fields as "strict parsers". They are
not. Every on-device store writes
numbers with `Int.toString()` /
`Long.toString()` — the canonical
decimal form: no sign on a positive,
no leading zeros, `"-0"` never — but
read them back with `toIntOrNull()` /
`toLongOrNull()` (and, in the ledger,
the throwing `toInt()` / `toLong()`),
which accept far more:

- a leading plus: `"+1000"` reads as
  1000;
- leading zeros: `"01000"` and `"06"`
  read as 1000 and 6;
- negative zero: `"-0"` reads as 0;
- non-ASCII decimal digits: the
  Arabic-Indic spelling of 1000 reads
  as 1000, because the platform parser
  goes through `Character.digit`.

A torn or hand-edited field could
therefore alias a value the store
never held where every store parser
already drops a malformed line. The
sites are every stored numeric field
(sixteen): the chat arrival time
(`VrChatLogStore.kt`), the IM and
group arrival times
(`VrImGroupLogStore.kt`), the three
offer logs' asset type / fee / arrival
times (`VrOfferLogStore.kt`), teleport
history x / y / z / arrival time
(`VrTeleportHistoryStore.kt`), and the
ledger type code / signed amount /
balance / arrival time
(`VrLedgerExternal.kt`).

## The fix

Two shared helpers beside steps
577-578's in `VrChatLogStore.kt`:
`parseStoredIntOrNull` and
`parseStoredLongOrNull` parse, then
require the value's `toString()` to
equal the field exactly; anything
else reads null, the absent form each
parser already drops the line for.
The ledger's empty balance field still
reads as no balance; a non-empty one
must now be canonical or the line
drops. Canonical fields — zero,
negatives, `Int.MIN_VALUE`,
`Long.MIN_VALUE` / `Long.MAX_VALUE`
included — read bit-for-bit as before.

Safe, left: wire, native-wire, and
user-typed numbers (not this store's
to name — the grid, the runtime, and
the wearer may spell numbers as they
please); boolean stored fields
(`toBooleanStrictOrNull` accepts only
`"true"` / `"false"`) and enum names
(`valueOf` is exact); stored UUIDs
(577) and stored base64 (578).

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 633, 8 checks, 7362
total: canonical exact across chat /
IM / group / the three offer logs /
teleport history / ledger (empty
balance included); signed, padded,
negative-zero, and unicode-digit forms
dropped; extremes exact, overflow
dropped; a source check that no store
file outside the helper home calls the
plain numeric parsers directly.

Next is the first Quest run
(HOME/reload and Asset Blacklist only
if Joe wants; DRM preparation not
taken).
