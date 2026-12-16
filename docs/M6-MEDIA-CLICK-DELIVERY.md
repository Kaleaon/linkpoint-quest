# M6 step 411 — focused-face click delivery into the WebView

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 407 decided a media click
(DELIVERED / FOCUS_ONLY / REFUSED_PERMS)
and step 410 landed the live WebView, but
the two never met: `clickMedia` had no
production caller and the decoder source
had no input verb, so a focused face
could never receive the mouseDown the
first-click rule allows. The hit
coordinates already existed — the object
drag's grab hit carries the
TE-transformed `st` (step 23) — so the
full wire lands in one step: caller,
pure mapping/gating, session forwarding,
Android dispatch.

## What landed

- `quest/session/MediaClickDelivery.kt`
  (pure): the page point for a hit —
  fractional wrap over TE repeats (each
  tile is the whole page, negative
  offsets wrap too), page x with st-u,
  page y against st-v (`boxFaceUv` v = 0
  at the face's low edge, frame pack row
  0 at the page top, so v = 1 is the page
  top), edge st to edge pixels, NaN /
  infinite / degenerate refused. The
  owed-delivery gate answers non-null
  only for DELIVERED — FOCUS_ONLY and
  REFUSED_PERMS deliver nothing, by
  construction, not caller discipline.
  The delivery carries the URL the impl
  stood on (never logged) so a replaced
  decoder cannot receive a stale click.
- `ViewerSession.clickMedia` takes the
  hit's optional st; a DELIVERED click
  with a standing point forwards through
  the new `mediaClickDelivery` hook
  (counted in `mediaClicksForwarded`,
  cleared on disconnect). No hit point
  or no hook: the decision and focus
  stand, nothing reaches a page,
  recorded not hidden.
- `MediaDecoderSource.deliverClick`
  (default drops — a source that cannot
  take input must not pretend it did) and
  the Android implementation: main-thread
  marshal like every command, lookup +
  dispatch in one step so the standing
  decoder is the current generation by
  construction. Dropped whole when no
  WEB decoder stands for the face, the
  URL moved since the click, the page
  has not finished (the face has not
  switched to it), or it stands paused
  (capture stopped, page frozen). A VIDEO
  face has no page to click. Dispatch is
  a down+up `MotionEvent` pair at the
  page point — the trigger press edge is
  the mouseDown and no drag-into-page
  verb exists yet, so the up follows at
  once instead of holding a press the
  page never sees released. The capture
  clock resets so the page's reaction
  shows without waiting out the cadence.
- Activity caller: the object-drag grab
  (trigger press edge) decides the click
  on the struck face with the hit st,
  beside the existing grab — the script
  touch is not suppressed for media
  faces; that is recorded here rather
  than silently changed, and whether the
  official viewer's media click also
  suppresses the grab is a device/grid
  check. Status reads MEDIA CLICK /
  MEDIA FOCUS for a consumed tap, and a
  consumed tap's release opens no
  inspector (page interaction, not a
  selection); a refused or non-media tap
  keeps the inspector. The login wiring
  forwards deliveries to the same source
  beside the decoder commands.

Known gaps, recorded: no drag/scroll
into the page (down+up only), no
keyboard into a focused page field, the
frame V orientation and per-face u
mirroring remain the standing device
checks (steps 404/23) — the mapping is
defined against the intended
orientation, so a frame flip on device
does not invert the click.

Harness section 465
(`tools/ProbeHarnessMediaClickDelivery.kt`),
10 checks: mapping centre/edges/wrap/
refusals, DELIVERED-only gate, session
forwarding (delivered only, refused
takes no focus, no-point forwards
nothing), source + activity pins. No
check claims a page received a click.

## Landing

Step landed Dec 16, 2026: remote
09cb321c14bb450a7cbf9ce7ab764e1d95ba563f, tree
68bf1e8d1fd4137e6434f53712f77ccb231f1a55 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 section 465 all PASS, killed by a
service restart during the Android compile; run 2
exit 0, "M2 verify OK", 5537 total.
UNVERIFIED-ON-DEVICE.

## Next

First Quest run (offscreen WebView draw
+ touch dispatch, ImageReader format, V
orientation, capture timing) — or the
next M6 parity piece: parcel video on
the step-410 source, drag/scroll into a
focused page. Asset Blacklist only if
Joe wants.
