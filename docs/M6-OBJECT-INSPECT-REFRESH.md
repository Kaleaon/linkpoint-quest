# M6, step 84 — the inspector refresh on reopen (Dec 7, 2026)

Steps 81–83 built the inspector and filled it in — but a
cached entry opened without a request, so a sale or a perm
change after the first inspect showed the old record until
the cache cleared on a fresh login. The wearer re-tapping
an object they had already inspected got the stale answer
with no sign it was stale. This step closes the gap: a
re-inspect re-asks, and the old record stays on the panel
until the refresh lands.

## What landed

- The reopen re-asks (`QuestVrActivity.openObjectInspect`):
  the early return for a cached entry is gone — every open
  marks the id loading and sends the same plain
  `requestObjectProperties` (Medium 5, reliable, request
  flags 0) the first inspect sends, so the reply replaces
  the cached record when it lands. The status line says
  "REFRESHING..." while a record is already on show, and
  "LOADING..." on a first inspect — the wearer can tell a
  refresh from a first load. A request with nowhere to go
  (not connected) marks the entry failed and says "NOT
  CONNECTED" on the status line, as before — a failed
  refresh keeps the cached record on the panel, with the
  status line naming the miss. A failed entry still retries
  on reopen (the loading mark clears the old failure).
- The panel keeps the record while the refresh is in flight
  (`VrObjectInspectPanel.renderObjectInspectPanelPixels`):
  a cached entry now wins over loading and failed — the
  `when` reads entry first, then loading, then failed — so a
  refresh in flight, or a refresh that went nowhere, keeps
  the record on show instead of flipping the panel to a
  spinner or an error. LOADING... and COULD NOT LOAD are
  first-inspect states now, when no record exists yet; the
  first-inspect renders are byte-identical to step 81's.
- The cache already carried the shape
  (`VrObjectInspect.markLoading` / `markFailed` /
  `withEntry`): markLoading keeps the entry, markFailed
  keeps the entry, withEntry replaces it — no cache change
  rides this step, only the doc paragraph in
  `VrObjectInspect.kt`, which said the grid's properties do
  not change under the wearer and that a cached entry opens
  without a request; both were wrong, and step 81's doc
  named the refresh a later chunk.

No new wire, no trunk change, no layout change — the
refresh is the same request the first inspect sends, the
same reply replaces the record, and the panel's rows stand
exactly where they were, so no SEAM entry is owed.

## What is NOT here

- The group mask: still unrendered — the panel has no free
  band left for it (the next row down would touch BACK),
  unchanged from step 82. A group line is a later chunk's
  layout decision, not a squeeze.
- The base mask: landed as step 155 (docs/M6-OBJECT-INSPECT-BASE-PERMS.md) — it reads as BASE PERMS, the ceiling the other masks sit under.
- A manual refresh while the inspector is open: landed as
  step 89 (docs/M6-OBJECT-INSPECT-MANUAL-REFRESH.md) — a
  REFRESH button in the free band between BACK and the
  status line, the profile view's edit-band geometry. The
  "no free band" above was true of a row in the log's area;
  the band below BACK is the room.
- The profile's cached open: landed as step 85
  (docs/M6-PROFILE-REFRESH.md) — the same refresh shape, a
  re-open re-asks and the old record stays on show while the
  refresh is in flight or after one that went nowhere.

## Verification

ProbeHarness section 138 (3 checks, harness 2064 total):
the cache (a refresh keeps the entry while loading, the
reply replaces it — a changed sale type and price land —
and a failed refresh keeps the entry) and the panel (an
entry with loading on, and an entry with failed on, keep
the record on show — neither reads as the LOADING... nor
the COULD NOT LOAD panel). Step 89 (docs/M6-OBJECT-
INSPECT-MANUAL-REFRESH.md) tightened the panel half: the
refresh now changes only the REFRESH button (teal to
dimmed), so the check compares the renders outside the
button's rect, and a failed refresh renders byte-identical
to the loaded panel. The Android compile + NDK compile +
host probes + M2 verify ride `verify.sh`, as usual. First
run on a Quest is still owed.

Landed Dec 7, 2026 (remote `9619f7007b12a4c016e855ec742e4dddb9299b00`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.
