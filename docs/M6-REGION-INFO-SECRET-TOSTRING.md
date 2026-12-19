# M6 step 531 — region info secret toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 492/493 redacted `CrossedRegionFacts`
and `RegionFacts` (seed capability, circuit
code, session id), but `RegionInfo` — the
region the wearer is actually in — was left
a plain data class: its generated toString
printed the region name, the region handle,
and the wearer's own position and look
direction whole, and
`RegionConnectResult.Connected` /
`RegionChange.Crossed` nested it, so any
log, status word or bug report interpolating
a connect result named where the wearer
stands. Later surveys already treat that
fact as the wearer's: coarse-nearby
positions redacted at step 524, teleport
destinations at step 526. The step-493
harness even asserted the region name stood
visible in the connect word — that check is
updated to the new rule.

Shell-owned file only, so no SEAM entry is
owed; no vendored trunk type is touched.
`TerrainInfo` is trunk-owned and stays as
is; the word reports only its presence.

## Change

- `RegionInfo` overrides toString: name,
  region handle, position and lookAt stand
  `<redacted>`; simAccess, waterHeight and
  terrain presence (`<present>` / null) stay
  for diagnosis. Fields are untouched, so
  the status line and scene read the name
  and position exactly as before.
- Connected / Crossed inherit the redaction
  through the nested word; the crossing
  count stays.
- Judged public, left alone: the Failed
  reasons (fixed viewer wording, no region
  facts), `RegionLookup.Found` (a handle the
  wearer asked to look up by name — the
  search-teleport targets at step 525 were
  stored destinations, this is a transient
  answer), enums.

## Verification

Harness section 585, 8 checks: name hidden,
handle/position hidden with redacted
markers, access/water/terrain-presence
kept, fields intact, Connected and Crossed
inherit (count kept), empty-name region
redacts without crashing, override present
in source. The step-493 harness check that
asserted the name visible now asserts it
hidden, and its override count moves
3 → 4 in that file. No check claims a
connect ran on a headset.
