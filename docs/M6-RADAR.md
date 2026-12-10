# M6 radar panel — step 27 (Dec 6, 2026)

Step 27 landed Dec 6, 2026 (remote f8ace0ef87614fb54c6bbf700c94cdb84cbe10cd).

The flat viewer's radar, rebuilt for the VR panel. The flat
radar (`RadarScreen` in Linkpoint-Android) plots the nearby
avatars of this region on a north-up plot — the wearer as a
white dot — with a list under it that opens an IM on tap.
The Quest radar plots what the snapshot knows: the
residents in `ResidentPresence`, inside 32 m of the head.

## What landed

- The pure-Kotlin `VrRadar`
  (`app/linkpoint/quest/xr/VrRadar.kt`):
  - the plot: `radarPlotFor(presence, headPosition)` — one
    dot per resident in range, nearest first, at most 16
    (the plate cap). North-up: region +X east is right,
    region +Y north is up. Distances are horizontal — the
    plot is top-down, so a resident on a sky platform above
    reads by their ground distance, not their 3D distance,
    and the list row shows the same number the dot's place
    uses. Out-of-range and non-finite residents plot
    nothing, never a dot at a garbage place.
  - the list: `radarRowsFor(plot)` — the nearest nine
    residents, "NAME - 12 M", the unresolved name reading
    "Resident", never a UUID fragment.
  - the toggle: `RadarPanelToggle` — the X button (left
    primary) press edge. X / Y / menu are unbound by
    locomotion; Y is the chat toggle, A jumps, B toggles
    flying, menu is Horizon OS's universal menu — X is the
    free face button, and a held X never re-fires.
  - the layout: `RadarPanelLayout` — the plot a 400 px
    square on the left, the list on the right with an
    "N NEARBY" header and nine 28 px rows, BACK under the
    list (the chat view's DONE slot would have covered the
    plot's corner). The layout is the single source of truth
    for the pixels and the hit test, the same discipline as
    the form, the keyboard and the chat view: `itemAt`
    maps a click's UV to BACK or one list row, a row past
    the listed residents is no hit, and the plot itself is
    read, not pressed — dots are small targets, rows are
    the tap surface.
  - the rasterizer: `renderRadarPanelPixels` — the plot's
    border, the half- and full-range rings, "N" at the top,
    the wearer's white dot at the centre (drawn last, so it
    stays white even when a resident stands on top of us),
    each resident a teal dot (dim slate while their name is
    unresolved), an empty plot reading "NO RESIDENTS
    NEARBY" below the centre, the list rows bright when
    resolved and dim when not, BACK teal, the status line
    at the bottom. The circles ride two new panel
    primitives in `PanelPixels.kt` (`drawCircleOutline` /
    `fillCircle`, midpoint circle, clipped at the image
    edge — `setPixel` does not clip).
- The capture sampler (`CaptureSampler.kt`): the radar
  toggle stepped on every good sample, like the chat
  toggle, with `lastRadarTogglePresses` for the frame loop
  to mirror; reset alongside the chat toggle.
- The frame loop (`FrameLoop.kt`): the `onRadarToggle`
  delivery — once per X press, never twice for a mirrored
  state, a handler failure counted and the frame rendered
  on, the toggle not panel-gated (it is how a hidden panel
  comes back).
- The activity (`QuestVrActivity.kt`): `radarOpen` + the
  pixel cache + `onRadarToggle` (X before login does
  nothing — the panel is the form then; after login it
  opens the radar, closing the chat view first, or closes
  it again) + `closeRadarPanel` + the pixels-provider
  branch (the plot read fresh from the scene's presence
  each frame, so a resident walking in or out moves their
  dot the frame the snapshot says so, and a name resolving
  lights their dot up at once; the centre is the rig
  placement's avatar position — the head is directly above
  the feet, so the plot's x / y are the head's; with no
  placement yet the plot draws empty and the status reads
  "NOT CONNECTED") + the click branch (BACK closes; a row
  opens that resident's IM thread — the log gains an empty
  thread first, `VrImLog.ensureThread`, so the composer
  works at once, the flat radar's tap-to-IM with the same
  target) + the radar closing with the chat view on Exit VR
  and on a fresh login.
- `VrImLog.ensureThread` (`VrInstantMessage.kt`): the
  thread for a peer, created empty when they have never
  messaged — a second call returns the log unchanged, and
  the latest-peer pointer never moves: an empty thread the
  wearer opened is not the thread that spoke last. A later
  incoming line still appends into it, and the first own
  send still logs through `appendOwn`.
- Host-verified by ProbeHarness section 81 (14 checks,
  harness 1343 total). Section 46 keeps the presence checks
  this plot reads from.

## Honesty notes

- The radar's range is 32 m, not the flat radar's whole
  256 m region: the snapshot is the only nearby list this
  shell has, and the presence caps at 32 m. A resident at
  40 m is not on the radar, and the panel never claims the
  whole region — the header counts who is in range, and the
  rings are labelled by the range they are.
- The flat radar's positions are the simulator's coarse
  locations; the Quest radar's are the snapshot's ObjectUpdate
  positions, which are exact — the dots sit where the sim
  put the avatars, not on a 4 m grid.
- A dot at exactly full range lands on the full ring, and
  its edge is clamped inside the plot border — it never
  paints over the border.
- The X binding is the only free face button: Y is chat, A
  jumps, B toggles flying, menu is the OS's. If Joe wants
  the radar on another binding, that is a one-line change
  in the toggle plus the doc.

## Still owed

- First run on a Quest (the plot against real residents,
  the rings against real distances, the row tap opening a
  thread for a resident who has never messaged).
- A whole-region radar waited on a nearby list beyond the
  snapshot's 32 m — LANDED Dec 6, 2026 as M6 step 28
  (docs/M6-COARSE-NEARBY.md): the coarse nearby feed
  (`CoarseLocationUpdate`) now drives a REGION mode on this
  same panel, the flat radar's 256 m square at absolute
  coords, with the RANGE button flipping between NEARBY
  and REGION.
- Offering a teleport from a radar row — LANDED Dec 8, 2026
  as M6 step 112 (docs/M6-RADAR-OFFER.md): each list row
  carries an OFFER button on its right end, latching the
  shared lure arm for that resident (the profile arm's
  two-tap shape), the row's name part still opening the IM
  thread.
- Requesting a teleport from a radar row — LANDED Dec 8, 2026
  as M6 step 123 (docs/M6-TELEPORT-REQUEST.md): each list row
  also carries a REQUEST button at its right end beside OFFER
  (the OFFER shrunk to 100 px), asking to be teleported to
  that resident on the radar-only request arm.
- In-world sound control from the radar — LANDED Dec 9, 2026
  as M6 step 184 (docs/M6-AUDIO-IN-WORLD.md): the title row
  carries a SOUND button (the teleport PLACES geometry) opening
  the same sound settings view the login form opens, DONE
  returning to the radar; the button dims while sound is off.
