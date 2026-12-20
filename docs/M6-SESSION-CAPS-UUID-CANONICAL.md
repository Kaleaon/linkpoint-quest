# M6 step 585 — session/caps UUIDs refuse non-canonical forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `43fc50c1b668e2bf7ec1e03b63b0058a2b0b0a26`
(local `86f04914350c403a72053c1d50f10943441367d0`,
tree `da83ef3d5b7279fc7e4122a4180b6c046a353ada`
verified local = remote).

## The gap

Step 584 made the login reply's
inventory-root and buddy UUIDs
exact-or-absent and left the shell's
other grid UUID parses. Six sites still
read ids with `UUID.fromString`:

- `ViewerSession.agentUuid` (login
  agent id);
- `RegionFacts.fromLogin` (login
  session id and agent id);
- `DisplayNames.parseReply` (the
  GetDisplayNames reply's string agent
  id);
- `GroupMemberData.parseReply` (the
  GroupMemberData reply's string group
  id and its member map keys).

The grid sends ids in the canonical
36-char lowercase form, but
`UUID.fromString` accepts far more —
short components (`"1-1-1-1-1"`),
uppercase, and a first component wider
than eight digits, which it truncates
(`"123456789-…"` reads as
`"23456789-…"`). A malformed reply
could therefore alias an agent, a
session, a resident or a group the
grid never named — a name plated over
the wrong resident, a member list
attributed to the wrong group, a
connect attempted under a session id
the grid never issued.

## The fix

The login sites reuse step 584's
`parseLoginUuidOrNull`; the capability
sites take a shared
`parseCapsUuidOrNull` beside it in
`VrChatLogStore.kt`, reusing step
577's exactness rule. Canonical form
or null, each site routing null to its
existing absent path — no agent UUID,
no region facts (the caller reports
"no region"), no display name (the
plate stays "Resident"), no group
result / no member entry. Canonical
ids pass bit-for-bit, the zero UUID
included; ids that arrive already
parsed as LLSD `<uuid>` elements are
untouched.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk-core login/model/LLSD UUID
  parses: vendored, a SEAM divergence
  if taken.
- Stored UUIDs: step 577.
- Login inventory/buddy UUIDs:
  step 584.
- User-typed ids: none parsed in
  shell.

## Verification

Harness section 639, 8 checks, 7410
total; `verify.sh` list updated
(the harness file joins the compile
line). Whole `verify.sh`: harness
PASS, Android compile passed,
native 127 (NDK gone).
