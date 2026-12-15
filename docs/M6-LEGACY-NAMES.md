# M6 — legacy name fallback (step 371)

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 370's parity survey left `uuidNameRequest` /
`uuidGroupNameRequest` "for a name-cache step of their
own". Both builders (Low 235 / 237) and both reply decodes
(UUIDNameReply Low 236, UUIDGroupNameReply Low 238) sat
vendored with no caller. Consequences: on a region that
offers no GetDisplayNames capability — or for an id the
capability leaves unanswered — every plate, friend row and
owner line read "Resident" forever; and a group session
for a group the wearer's own AgentGroupDataUpdate list
never carried read "Group chat" forever.

No new wire, no trunk change, no SEAM entry: builders and
decodes were already vendored.

## What landed

- `DisplayNameCache` grows the legacy half: `legacyRequested`
  / `markLegacyRequested` / `mergeLegacyNames` and the
  group twin `groupNames` / `groupRequested` /
  `markGroupRequested` / `mergeGroupNames`, all under the
  capability path's discipline — each id asked once per
  region, never the zero UUID, only asked ids merge, a
  name already held is never overwritten (a capability
  display name outranks the legacy pair), a blank answer
  names nothing. `clear()` forgets both halves with the
  rest. Pure helpers `legacyFullName` (the base's
  `AgentName.fullName` shape, "First Last" trimmed) and
  `legacyNameChunks` (the builders' 255-id u8 cap).
- `RegionConnect.resolveDisplayNames` now falls back: after
  the capability lookup, whatever it left unresolved is
  asked once over UUIDNameRequest, chunked. Not CONNECTED
  or no circuit sends nothing and marks nothing, so a
  later connected call still asks. Every existing caller
  (presence, friends, owners, partners, creators) gains
  the fallback with no call-site change. The reply merges
  on the circuit scope; readers already read the cache
  per frame.
- Group names: `RegionConnect.requestGroupNames` +
  the `onGroupNames` listener; the activity asks for
  unnamed sessions' group ids when a group line arrives
  (`VrGroupLog.unnamedGroupIds`) and names sessions from
  the reply (`VrGroupLog.applyGroupNames`, the
  `applyGroupData` by-group-id shape; a reply name is
  grid truth and may rename, a blank names nothing).

Honest limits: a legacy answer is the legacy name, not a
display name — it fills the same cache slot, so a later
capability answer for the same id will not replace it
this region (the asked-once discipline; the cache clears
per region). Ids the grid never answers stay "Resident" /
"Group chat", asked once, never retried in a loop.

## Verification

Harness section 425 (`tools/ProbeHarnessLegacyNames.kt`),
10 checks: full-name shape, chunking, mark-once/zero,
merge fill/blank, unasked ignored + no overwrite, named
never re-asked, group twin discipline, clear, apply by
group id, rename-on-truth. 5026 total expected.

## Landing

Step 371 landed on GitHub main as
`66567eab9fe1ff8a817f9da3a48d60a35eea40a7` (tree
`d4c46f395082c44c9fe916daac68a6362fae98aa`, verified
against the local tree). Verify: one run, exit 0,
"M2 verify OK", all 10 new checks PASS, 5026 total.
UNVERIFIED-ON-DEVICE.
