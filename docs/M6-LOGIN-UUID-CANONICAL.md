# M6 step 584 — login UUIDs refuse non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Step 577 made the on-device stores'
UUID fields exact-or-absent and left
grid-wire UUIDs unnamed. The shell's
two login-reply parsers are resolvable
the same way: the grid sends ids in the
canonical 36-char lowercase form, but
the inventory-root parse
(`VrInventory.fromLogin`) and the buddy
parse (`VrFriends.fromLogin`) read them
with `UUID.fromString`, which accepts
far more — short components
(`"1-1-1-1-1"`), uppercase, and a first
component wider than eight digits,
which it truncates (`"123456789-…"`
reads as `"23456789-…"`). A malformed
reply could therefore alias an
inventory root or a buddy the grid
never named — the calling-card folder
falling back to a folder that is not
the root, a friend entry for a resident
who was never listed.

## The fix

Shared `parseLoginUuidOrNull`
(`VrChatLogStore.kt`, beside step 577's
`parseStoredUuid`, whose exactness rule
it reuses): the canonical form or null,
each site routing null to its existing
absent path — no root (the calling-card
chain falls through to the zero UUID),
no buddy entry. Canonical ids pass
bit-for-bit, the zero UUID included.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk-core login/model UUID parses:
  vendored, a SEAM divergence if taken.
- Stored UUIDs: step 577.
- User-typed ids: none parsed in shell.

## Verification

Harness section 638, 8 checks, 7402
total; `verify.sh` list updated
(the harness file joins the compile
line). Whole `verify.sh`: harness
PASS, Android compile passed,
native 127 (NDK gone).
