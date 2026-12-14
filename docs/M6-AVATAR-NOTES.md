# M6 step 349 — private avatar notes from VR

UNVERIFIED-ON-DEVICE: no Quest hardware here; everything
below is host-verified only until a real Quest runs it.
Step 349 landed Dec 14, 2026 (remote de29772e12c9f356db6b088fd313c09d10b2981c).

## Survey

Step 348's outbound-builder survey named the remainder:
`avatarNotesUpdate` is trunk-used but Quest had no notes
surface. Checking the wire halves:

- Inbound already existed vendored: `Incoming
  .AvatarNotesReply` (Low 176) decodes target id + notes
  text in the trunk `Messages` — nothing dispatched it.
- Outbound update already existed vendored:
  `Messages.avatarNotesUpdate` (Low 177, reliable, notes
  capped at 4096 in this builder; the base caps at
  65534 — the shell trims to its own builder's cap).
- The ask is a GenericMessage `"avatarnotesrequest"` with
  one parameter, the avatar id — the base
  `ViewerSession`'s shape; the vendored `genericMessage`
  builder's `str1` parameter carries the trailing NUL
  the base appends by hand, so no new builder is owed.
- Base discipline: the stored copy updates at once after
  the send. The shell echoes into its cache only after a
  successful send, the folder-move rule.

No trunk change rides this step, so no SEAM entry is
owed. The link-picker FILTER band stays a later piece.

## What landed

- `VrAvatarNotes` (new, pure): this login's notes cache
  keyed by resident — blank is the grid's "no notes",
  kept distinct from never-asked and from
  asked-and-failed; loading/failed marks, the profile
  cache's shape. Plus `validateAvatarNotes` (only the
  unchanged draft refuses; blank clears), the visibility
  rules, and the block-text states.
- Profile view: a NOTES tab button in the title row
  (x 600..812, clear of the centred title and the
  picture box), drawn only while a peer's record stands
  — notes about ourselves are never offered. Opening
  the tab asks the grid; the ABOUT block becomes "MY
  NOTES:" with the notes wrapped, paged and filtered
  exactly like the about (FILTER / PREV / NEXT ride the
  same query, cleared on every tab flip). Cached notes
  stay on show while a re-ask is in flight or after one
  that went nowhere; with nothing cached the block
  reads "LOADING..." or "COULD NOT LOAD", and a blank
  answer reads the label's dash.
- EDIT NOTES halves the edit band with REFRESH while
  the tab shows (the profile tab keeps REFRESH full
  width; the tab's REFRESH re-asks the notes beside the
  profile). The edit is the own-about arm's shape:
  first tap opens the VR keyboard (`PROFILE_NOTES`)
  prefilled, DONE leaves the draft standing with the
  status naming the edit or the refusal, second tap
  sends `AvatarNotesUpdate` send-first and echoes into
  the cache only on success. Notes never answered for
  refuse ("NO NOTES LOADED") rather than editing blind
  over text the wearer never saw; a send with nowhere
  to go stays armed.
- `RegionConnect.requestAvatarNotes` /
  `updateAvatarNotes` (false and nothing sent when not
  CONNECTED) and the `onAvatarNotes` listener dispatch
  in the message arm. The notes ask ages out on its own
  record-timeout clock beside the profile's.
- Arm/tab/cache clear with the profile (BACK, panel
  down), on tab flips, on a fresh profile, on login
  (cache included), and on Exit VR.

Harness section 403, 10 checks — 4767 total.
