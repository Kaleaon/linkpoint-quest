# M6 step 407 — media controls + first-click

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 404–406 landed object-media
resolution, the HEAD probe and outbound
navigation, recording the decoder chunk as
next: frame source, controls/volume,
first-click, with parcel video sharing it.
Of those, controls + first-click is the
piece genuinely workable blind in one
source-only step — it is pure decision +
session state over the vendored model, no
decode to fake — and the decoder will need
it the moment a wearer can tap a face or a
play button. Group-membership data was
surveyed and set aside again: membership
exists in the activity
(`VrMembership` from `AgentGroupDataUpdate`)
but no object group id is decoded into
`SimObject`, so there is still nothing to
test membership against; that needs a
vendored-decoder change (SEAM) or a
quest-side group-id side channel, its own
step.

What already stood: the vendored trunk
model pins the control contract
(`ObjectMediaPlayback` play/pause/start/
stop/seek + `firstClickShouldInteract`,
viewer cf58687) and the entry carries
`controls` (0 STANDARD, 1 MINI),
`first_click_interact`, `perms_interact`
and `perms_control` — with no caller:
`focused` was never set, `perms_control`
never read, and the session had no
control/click/volume entry point for the
decoder chunk to report into.

## What landed

- `quest/session/MediaControls.kt`: the
  pure decisions. `decideMediaControl`
  gates on `perms_control` (the vendored
  PERM_* bit check — one bit layout for
  interact/control), PLAY loads an
  idle/stopped impl's current (else
  effective entry) URL through
  `navigateTo` or resumes a paused impl
  through `start`, PAUSE/STOP/SEEK go
  through the vendored helpers whole
  including their no-source-yet memory
  (`previousState`/`previousTime`).
  `decideMediaClick` gates on
  `perms_interact`, focuses the face, and
  delivers the mouseDown only when the
  vendored first-click rule allows.
  `mediaControlsStyle` resolves
  STANDARD/MINI (unknown reads STANDARD);
  `clampMediaVolume` clamps viewer-local
  volume 0..1 and refuses NaN.
- `ViewerSession.controlMedia` /
  `clickMedia` / `setMediaVolume` +
  `mediaVolume`: ownership off the standing
  object, group membership false unless a
  caller knows better (step 406's gap —
  can only refuse), applied actions queue
  a `MediaControlCommand` through the new
  `mediaControlCommand` hook for the
  decoder chunk, counters for
  applied/refused controls and
  delivered/focus-only clicks, one focused
  media face at a time (a permitted click
  unfocuses the rest; a perms-refused
  click takes no focus). Volumes are
  per-face, per-region (cleared with the
  world/disconnect, hook dropped on
  disconnect). The first-click setting
  verdict stands true as a named value
  (`mediaFirstClickSettingAllows`), like
  step 404's auto-play flags — no settings
  row exists yet.
- A pause saved before the first frame
  lands PAUSED, not PLAYING:
  `submitMediaFrame` honours the vendored
  pause's `previousState` memory, so the
  frame uploads and the face switches but
  playback waits for the wearer's PLAY.

Honesty rules: PLAY never makes PLAYING
and never sets `hasSource` — only a
decoded frame does (step 404); the
vendored `play` (init source + load +
PLAYING) is the decoder chunk's to call
when a source exists. Volume is
viewer-local with a full-volume default —
this shell's choice, not a pinned viewer
value — and carries no perms gate, since
it changes only what this wearer hears.
Which buttons each controls style draws
is the panel chunk's, unpinned here. No
wire, no trunk change, so no SEAM entry
is owed and RegionConnect is untouched
(there is nothing to POST).

Harness section 461
(`tools/ProbeHarnessMediaControls.kt`),
13 checks. Host-verified by the fixed
verify script; see the session note for
the run record.

## Next

Media decoder frame source (WebView /
MediaPlayer; parcel video shares it) —
now with navigation, controls, first-click
and volume entry points waiting for it —
or group-id decode for perms, or the next
M6 parity piece. First Quest run still
owed. Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
03453072606e734b6943d602233941d615494f45, tree
6fa590dcc5a61f31cc7186695b0f6c4564e63b99 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 exit 0, "M2 verify OK", 5487 total
(section 461 all PASS, no flakes).
UNVERIFIED-ON-DEVICE.
