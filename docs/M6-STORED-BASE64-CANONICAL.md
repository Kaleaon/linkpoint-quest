# M6 step 578 — stored base64 refuses non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `e1814f7f900b9bf74c3967e6cfecbe29425897ad`
(local `ed7f57a82f85306d33aeee4d8c09de2b41e54e26`,
tree `08ba7a1b8daaece367380c4a792d2c316ab72ecb`
verified local = remote).

## The gap

Step 577 surveyed stored-id parsing
and left base64 fields as
"decoder-strict". They are not. Every
on-device store writes text (and the
offer bucket's bytes) with
`Base64.getEncoder()` — canonical
output: padded to a multiple of four,
unused trailing bits zero — but read
them back with `Base64.getDecoder()`
plus `String(bytes, UTF_8)`, which
accept far more:

- missing padding: `"aGVsbG8"` reads
  as `"hello"`, whose canonical form
  is `"aGVsbG8="`;
- non-zero trailing bits: `"QR=="`
  reads as `"A"`, whose canonical form
  is `"QQ=="` — the low bits of the
  second character are ignored, so
  sixteen spellings alias one byte;
- malformed UTF-8: the `String`
  constructor silently replaces a lone
  `0xFF` (`"/w=="`) or an overlong
  encoding (`"wK8="`, C0 AF for `/`)
  with U+FFFD, inventing text the
  store never held.

A torn or hand-edited field could
therefore alias or invent content
where every store parser already
drops a malformed line. The sites are
every stored base64 field: chat
sender/text (`VrChatLogStore.kt`), IM
and group names/text
(`VrImGroupLogStore.kt`), the three
offer logs' names/text and the binary
bucket (`VrOfferLogStore.kt`), the
ledger description
(`VrLedgerExternal.kt`), teleport
history regions
(`VrTeleportHistoryStore.kt`), and
saved-account usernames
(`VrSavedAccounts.kt`).

## The fix

Two shared helpers beside step 577's
`parseStoredUuid` in
`VrChatLogStore.kt`:

- `decodeStoredBase64(field)` decodes,
  then requires the canonical
  re-encoding to equal the field
  exactly; otherwise it throws
  `IllegalArgumentException`, the
  failure every store parser already
  drops the line for. The offer bucket
  (binary) rides this one.
- `decodeStoredText(field)` adds
  strict UTF-8: a `CharsetDecoder`
  with `CodingErrorAction.REPORT` for
  both malformed input and unmappable
  characters, wrapping the coding
  error in `IllegalArgumentException`.

Canonical fields — empty, ordinary,
and non-ASCII (`"é"` as `"w6k="`)
included — read bit-for-bit as
before, because the writers only ever
emit canonical base64 of well-formed
UTF-8.

## Safe, left alone

- Wire/login base64 (LLSD/XML-RPC
  binary): the grid's to name, not the
  store's own format.
- Numeric, boolean, and enum stored
  fields: strict parsers
  (`toLongOrNull`, `toBooleanStrictOrNull`,
  `valueOf` in the drop-the-line catch).
- Stored UUIDs: step 577.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Verification

Harness section 632, 8 checks, 7354
total: canonical exact across chat /
IM / group / offer bucket / ledger /
saved accounts / teleport history;
unpadded, trailing-bit-alias, and
malformed-UTF-8 forms dropped;
unicode and empty text exact; a
source check that no store file
outside the helper home calls
`getDecoder` directly.

Next is the first Quest run
(HOME/reload and Asset Blacklist only
if Joe wants; DRM preparation not
taken).
