# M6 step 417 — media controls panel

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Step 416 named the next piece: a caller
for the callerless `controlMedia`. The
survey confirmed it: `ViewerSession
.controlMedia` (step 407) and
`setMediaVolume` had harness callers only
— no production path could pause, stop
or quiet an object-media face, however
live its decoder. `clickMedia` got its
caller at step 411 (the grab), the
keyboard at 415; controls never did.

Where the caller honestly lives: the
desktop viewer draws controls on the
face itself, but this shell has no
in-world overlay surface — its panels
are the control surface, and the object
inspector is the per-object one. The
inspector's bands are full (BACK,
REFRESH/BUY/PAY/TAKE band, status), so
the pay/contents precedent applies: a
MEDIA button opening a sub-view. The
BASE PERMS row's right span is free
(EDIT/DELINK geometry on the last field
row; the line is short and fixed), so
the button rides there and no rect
moves. X/Y controller buttons are
unbound, but an invisible binding with
no STOP/volume and no face choice would
be invented UX; the panel is
discoverable and complete.

## What landed

- `xr/VrMediaControlsPanel.kt`: the pure
  view. One row per media face —
  "FACE n STATE VOL%" (teal label while
  the face holds focus, FAILED for a
  retired impl) plus PLAY / PAUSE / STOP
  / VOL- / VOL+ buttons; BACK returns to
  the inspector. Layout is the single
  source for pixels and hit test, the
  pay view's discipline.
- `session/MediaControls.kt` gains the
  pure model: `MediaFaceControls` +
  `mediaFaceControls` (rows only where
  entry AND impl both stand, face order),
  `mediaVolumeStepped` (0.1 a tap, the
  audio rows' rule, clean tenths,
  clamped, NaN refused), and the status
  lines (`mediaControlStatusLine`,
  `mediaVolumeStatusLine`).
- `ViewerSession.mediaControlRows
  (objectId)` reads the standing object,
  impls and volumes into rows — the
  inspector button and the panel both
  read it, so MEDIA never shows for a
  face `controlMedia` would answer null
  on.
- Inspector: `mediaVisible` state, the
  MEDIA hit/button on the BASE PERMS
  row's right span, drawn and hit-tested
  only while media stands.
- Activity: the sub-view over the
  inspector in render + click dispatch
  (the pay shape), rows read live each
  frame so LOADING → PLAYING shows at
  once, a view whose object/media left
  closes itself. Taps ride
  `controlMedia` (PLAY/PAUSE/STOP,
  `perms_control` gated in the session)
  and `setMediaVolume`; the status line
  reports the session's decision —
  PLAY applied reads LOADING/RESUMING,
  never PLAYING (only a frame makes
  PLAYING, step 407), a refused perm
  reads NO CONTROL PERM, a face gone
  under the panel reads MEDIA GONE.
  Lifecycle follows the pay view: closes
  with the inspector, on a new object's
  inspector, on panel teardown and on
  fresh login.

## Recorded choices and gaps

- MINI (`controls` 1) draws no STOP —
  PLAY/PAUSE/volume is this shell's
  reading of the style step 407 left
  unpinned ("which buttons each style
  draws is the panel chunk's"). Joe can
  re-pin it; the empty slot hit-tests as
  nothing meanwhile.
- No SEEK button: no duration or
  position stands in the impl to seek
  against, so a seek control would
  invent its target. SEEK stays
  session-only until a decoder reports
  position.
- At most eight rows draw (a prim's face
  count); a longer list is cut, not
  scrolled.
- Parcel media is not in this view: it
  has no object/entry, its PLAY/PAUSE
  already rides the audio MEDIA row
  (step 186) and its page the click/
  drag/keyboard path (steps 413–416).
- Volume is viewer-local with no perms
  gate, step 407's rule unchanged.

Harness section 471
(`tools/ProbeHarnessMediaControlsPanel
.kt`), 10 checks: row building (entry+
impl only, style/volume defaults),
volume stepping, status lines, panel
hits (MINI stop slot empty, BACK,
non-finite), the eight-row cut, the
inspector MEDIA hit gate, a session
end-to-end (rows → panel hit →
`controlMedia` APPLIED, volume step
standing), both renders, activity pins.
No check claims a decoder ran.

## Next

First Quest run (media draw/touch/drag/
type/ENTER + this panel on a real media
prim) or the next M6 parity piece
(a caller for `navigateMedia` — outbound
navigation still has none — or seek once
a decoder reports position). Asset
Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
da7da033fb73b6d13859aea4833875bf044c9c7d,
tree fa27c6e588364f09fb641e9d39cafcd6adc9bc55
verified local = remote, sync gate OK,
422 ref-create standing, patch_ref 200,
head re-read separately. Verify: one run
exit 0, "M2 verify OK", section 471 all
PASS, 5607 total. UNVERIFIED-ON-DEVICE.
