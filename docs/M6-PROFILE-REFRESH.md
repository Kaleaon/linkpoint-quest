# M6, step 85 — the profile refresh on reopen (Dec 7, 2026)

Step 46 built the profile view and step 84 fixed the same
stale shape on the inspector — but a cached profile still
opened without a request, so an about text or a partner
changed after the first open showed the old record until
the cache cleared on a fresh login. The wearer re-opening
a profile they had already read got the stale answer with
no sign it was stale. This step closes the gap: a re-open
re-asks, and the old record stays on the panel until the
refresh lands.

## What landed

- The reopen re-asks (`QuestVrActivity.openProfile`):
  the early return for a cached entry is gone — every open
  marks the peer loading and sends the same plain
  `AvatarPropertiesRequest` (Low 169, reliable) the first
  open sends, so the reply replaces the cached record when
  it lands. The status line says "REFRESHING..." while a
  record is already on show, and "LOADING..." on a first
  open — the wearer can tell a refresh from a first load.
  A request with nowhere to go (not connected) marks the
  profile failed and says "NOT CONNECTED" on the status
  line, as before — a failed refresh keeps the cached
  record on the panel, with the status line naming the
  miss. A failed profile still retries on reopen (the
  loading mark clears the old failure) — and a failed
  profile with no record on show retries from the view's
  RETRY button too, step 93, docs/M6-PROFILE-RETRY.md.
- The panel keeps the record while the refresh is in flight
  (`VrProfilePanel.renderProfilePanelPixels`): a cached
  entry now wins over loading and failed — the `when`
  reads entry first, then loading, then failed — so a
  refresh in flight, or a refresh that went nowhere, keeps
  the record on show instead of flipping the panel to a
  spinner or an error. LOADING... and COULD NOT LOAD are
  first-open states now, when no record exists yet; the
  first-open renders are byte-identical to step 46's.
- The cache already carried the shape
  (`VrProfile.markLoading` / `markFailed` /
  `withEntry`): markLoading keeps the entry, markFailed
  keeps the entry, withEntry replaces it — no cache change
  rides this step, only the doc paragraph in
  `VrProfile.kt`, which said the grid's profiles do not
  change under the wearer and that a cached profile opens
  without a request; both were wrong, and step 84's doc
  named the profile's refresh its own step.

No new wire, no trunk change, no layout change — the
refresh is the same request the first open sends, the
same reply replaces the record, and the panel's rows stand
exactly where they were, so no SEAM entry is owed.

## What is NOT here

- The profile picture: the entry carries the image id, but
  the panel is text — fetching the picture over GetTexture
  and drawing it is a later chunk, unchanged from step 46.
- Editing our own profile's about text: landed as M6 step
  86 (docs/M6-OWN-PROFILE-EDIT.md) — EDIT ABOUT on our own
  profile sends the AvatarPropertiesUpdate (Low 174), and
  the re-ask after a sent edit is the same refresh this doc
  describes.
- A manual refresh while the profile is open: landed as M6
  step 94 (docs/M6-PROFILE-MANUAL-REFRESH.md) — REFRESH full
  width in the edit band, exactly while a peer's profile has
  a record on show; our own profile keeps the edit halves
  there, its refresh riding reopening (and the re-ask after
  a sent about edit).
- The group mask on the inspector: still unrendered — the
  panel has no free band left for it, unchanged from step
  82. A group line is a later chunk's layout decision, not
  a squeeze.

## Verification

ProbeHarness section 139 (3 checks, harness 2067 total):
the cache (a refresh keeps the entry while loading, the
reply replaces it — a changed about text and partner land —
and a failed refresh keeps the entry) and the panel (an
entry with loading on renders exactly the loaded panel
outside the edit band — REFRESH dimmed inside it — and an
entry with failed on renders exactly the loaded panel, a
failed refresh changing nothing at all; neither reads as the
LOADING... nor the COULD NOT LOAD panel). The Android
compile + NDK compile + host probes + M2 verify ride
`verify.sh`, as usual. First run on a Quest is still owed.

Landed Dec 7, 2026 (remote `1c0acd3d1f3d24503393bb76985c4106b0f6797f`). Still UNVERIFIED-ON-DEVICE: nothing here has
run on a Quest.
