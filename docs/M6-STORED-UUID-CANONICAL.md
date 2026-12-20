# M6 step 577 — stored UUIDs refuse non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `22faef66d1d70f5a35413d4d00d7744f4861f474`
(local `7c3bf7735e179c0a813c08f594fa5dd136f6badd`,
tree `b1d60a67d0a6515e3e16745d7bd28beeb7173a25`
verified local = remote).

## The gap

Steps 559-576 surveyed shell numeric
conversions and formatting extremes
that saturate, wrap, or alias. This
step surveyed stored-id parsing. Every
on-device store writes ids with
`UUID.toString()` — the canonical
36-char lowercase form — but read them
back with `UUID.fromString`, which
accepts far more (verified on the host
JVM):

- short components: `"1-1-1-1-1"` reads
  as `00000001-0001-0001-0001-000000000001`,
  and `"0-0-0-0-0"` as the zero UUID;
- uppercase hex, which no writer here
  emits;
- a first component wider than eight
  digits, truncated:
  `"123456789-0001-0001-0001-000000000001"`
  reads as
  `23456789-0001-0001-0001-000000000001`
  — a different id than the field
  names, aliasing one the store may
  genuinely hold.

The sites are every stored id field:
the chat log's sender id
(`VrChatLogStore.kt`), the IM peer id
and the group session / group /
sender ids (`VrImGroupLogStore.kt`),
the three offer logs' session / from /
group ids and their nullable ids
(`VrOfferLogStore.kt`), and the
ledger's counterpart id
(`VrLedgerExternal.kt`) — twelve
`UUID.fromString` sites. A torn or
hand-edited store could therefore
restore a line under an id it never
held — a chat line tappable to the
wrong resident, an offer answerable
on a session that was never offered —
where every parser already drops a
malformed line whole.

## The fix

Shell-owned only, no trunk change, so
no SEAM entry is owed:

- One shared `parseStoredUuid` in
  `VrChatLogStore.kt` serves all
  twelve sites. It parses, then
  requires the field to be exactly
  `id.toString()` — the form every
  writer emits — and throws
  `IllegalArgumentException` otherwise,
  the failure each parser already
  drops the line for.
- Canonical ids (the zero UUID
  included) round-trip bit-for-bit;
  short, uppercase, and over-wide
  forms drop their line, never alias.

Safe and left alone: wire/login UUID
strings (the grid names those, not
the store's own format — a grid that
sends uppercase still reads), numeric
stored fields (a `+5` or `007` still
names its exact value), and base64
fields (the decoder is strict about
its alphabet and padding).

## Verification

Harness section 631
(`tools/ProbeHarnessStoredUuidCanonical.kt`),
8 checks, 7346 total; verify.sh list
updated. UNVERIFIED-ON-DEVICE.

Next: first Quest run; HOME/reload and
Asset Blacklist only if Joe wants; DRM
preparation not taken.
