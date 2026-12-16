# M6 step 414 — drag-scroll into a focused media page

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 411/413 delivered a click as an
immediate down+up pair on the trigger
press edge, so a held trigger could
never scroll the page — the press was
already released into the page before
the pointer moved, and a second DOWN
for the drag would have made every
scroll start with a click (a link under
the pointer would fire first). The held
pointer's fresh face coordinate also did
not exist: `ObjectDragEvent.Moved`
carried only the grab-plane point and
the grab's hit, whose st is fixed at
grab time. Both gaps are closable
without faking: the drag machine
already picks both hands every frame,
so the held hand's fresh pick rides
`Moved.currentHit`, and the click pair
becomes the tap shape of one unified
gesture.

## What landed

- `quest/session/MediaDragScroll.kt`
  (pure): the gesture state machine.
  A DELIVERED press on a live WEB page
  (plugin WEB, PLAYING, not failed, a
  real frame landed — `mediaPageLive`,
  the parcel decision's gate in shared
  form) dispatches DOWN and holds it.
  Pointer movement past
  `MEDIA_DRAG_THRESHOLD_PX` (12 page px,
  a shell choice) turns the hold into a
  drag: MOVE events mapped through step
  411's st → page mapping (fractional
  wrap over TE repeats, page y against
  st-v, malformed refused). The release
  dispatches UP at the last point; a
  hold under the threshold is exactly
  the click steps 411/413 delivered, so
  a tap stays a click. One touch at a
  time — a new begin cancels the old
  first. The URL is pinned at DOWN on
  every phase.
- `ViewerSession`: `beginMediaTouch`
  from both click paths (object face
  under its key, parcel page under
  `PARCEL_MEDIA_KEY` with the struck
  prim remembered), `moveMediaTouch`
  (off-face / wrong-face updates move
  nothing and the touch stands; a page
  that died, lost focus, or moved URL
  cancels whole), `endMediaTouch`
  (UP / CANCEL), phase counters
  (`mediaClicksForwarded` still counts
  delivered DOWNs), and cancel checks
  in `snapshot`, `clearWorld`, and
  `disconnect` (before the decoder
  stops, so the page releases its press
  first). The hook is renamed
  `mediaTouchDelivery`. A DELIVERED
  press on a face that is not a live
  WEB page (VIDEO, loading, paused,
  failed) now begins nothing — steps
  411/413 forwarded a down+up the
  source dropped under its own guards;
  nothing is claimed now, and the
  object drag stands for those faces.
- `MediaDecoderSource.deliverTouch`
  (renamed from `deliverClick`) and the
  Android source: main-thread phase
  dispatch with step 411's guards —
  standing WEB decoder, URL pinned,
  page finished, not paused — for
  DOWN/MOVE. UP/CANCEL need only the
  standing decoder on the pinned URL:
  a press the page took is released
  even if the page paused under the
  hold. MOVE/UP/CANCEL with no standing
  press (the DOWN dropped) drop whole,
  so the page never sees half a
  gesture. The DOWN's time rides every
  later phase, as MotionEvent gesture
  identity requires.
- `VrObjectDrag`: `Moved.currentHit`
  (the held hand's fresh pick; null
  off-object, another object when
  occluded) and `Released.cancelled`
  (idle/panel-open release vs trigger
  release).
- Activity: while a media touch stands
  for the held object, drag updates
  scroll the page instead of sending
  `ObjectGrabUpdate` — a media drag
  does not also drag the object. The
  script grab/degrab still ride as
  before (recorded in step 411, not
  silently changed); only the drag
  updates are the page's. Status reads
  MEDIA DRAG / PARCEL DRAG once the
  threshold crosses and stands on
  release; a consumed hold opens no
  inspector, the step-411 rule. A
  panel opening cancels the touch
  (CANCEL, not UP).

## Recorded choices and gaps

- MOVE cadence is the drag machine's:
  an update fires once the grab-plane
  point moved 1 cm, so small pointer
  movements accumulate before the page
  sees a MOVE. Finer cadence would need
  a per-frame pointer feed the loop
  does not currently deliver.
- Pointer off the struck face moves
  nothing; UP lands at the last point
  on the page. No clamped edge point is
  invented from a hit that is not on
  the face, so dragging past the edge
  does not keep scrolling.
- Crossing a TE repeat boundary jumps
  across the page — each tile is the
  whole page (step 411's mapping), and
  the jump is what the tiled texture
  shows.
- A long press is now a real held
  DOWN (steps 411/413 released at
  once): pages may show long-press
  behaviour. That is touch semantics,
  recorded, and a device check.
- No keyboard into a focused field;
  frame V orientation remains the
  standing device check. URLs never
  logged.

Harness section 468
(`tools/ProbeHarnessMediaDragScroll.kt`),
12 checks: pure tap/drag/malformed/
wrap/one-touch, the live gate, session
object + parcel drag with counters,
non-live begins nothing, snapshot keeps
/ pause cancels, fresh currentHit +
cancelled idle release, activity and
platform pins. Sections 465/467 updated
for the unified gesture (live frame
before a delivered press, phase
dispatch pins). No check claims a page
scrolled.

## Next

First Quest run (WebView draw + touch
dispatch incl. drag-scroll, ImageReader
format, V orientation, parcel video +
page click/drag on a real screen prim)
or the next M6 parity piece. Asset
Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
2bdb48bc825f1154bee5a25305ae5de0bd1ecdaf,
tree 0a367c0dcf6ba8c434a2de4ba225f6ea423d92f8
verified local = remote, sync gate OK, 422
ref-create standing, patch_ref 200, head
re-read separately. Verify: one run, exit 0,
"M2 verify OK", section 468 all PASS, 5574
total. UNVERIFIED-ON-DEVICE.
