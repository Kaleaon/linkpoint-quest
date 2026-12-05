# M5 social, part 1 — presence + nameplates (landed Dec 5, 2026)

The first half of the M5 social step (SCOPE.md): who else is in
the region, and their nameplates in-world. The face-driven
social cues for OTHER residents are not here — the grid carries
no face weights natively, so another resident's expressions can
only arrive over the Layer 2 pose stream (blocked on the base
gaze→LookAt surface, like LookAt) — see "Still owed" below.

## What landed

- **Presence** (`quest/xr/ResidentPresence.kt`, pure Kotlin):
  `presenceFromSnapshot` turns the session feed's `WorldSnapshot`
  into a `ResidentPresence` — every other avatar in range,
  nearest first, with one billboarded nameplate plan each. A
  resident is an avatar-pcode object with a non-null agent UUID,
  not parented (attachments ride on avatars), not our own avatar
  (excluded by agent id — the wearer never gets a plate), with a
  finite position, within `NAMEPLATE_RANGE_M` (32 m) of the head.
  A non-finite position is dropped, never plated at a garbage
  place. The count in `describe()` names everyone in range
  ("3 residents nearby"); only the nearest `NAMEPLATE_MAX_COUNT`
  (16) get plates.
- **Names are unresolved until the lookup lands.** The
  simulator's ObjectUpdate carries NO display name — a name
  arrives over the region's GetDisplayNames capability, which
  this shell does not fetch yet. So a resident carries
  `displayName = null`, `nameResolved = false`, and the plate
  reads "Resident" — never a UUID fragment dressed up as a name,
  never a name the grid did not give us. `presenceFromSnapshot`
  already takes the `names` map the lookup will fill, so the
  follow-up is a fetch, not a redesign.
- **The plate** (`plateFor`): its centre sits
  `NAMEPLATE_HEIGHT_ABOVE_M` (1.15 m) above the avatar's
  snapshot position — the placeholder prim is 1.8 m tall centred
  there, so the plate floats just above the head — its +Z faces
  the head (yaw only, plates never tilt), its height is
  `NAMEPLATE_HEIGHT_M` (0.14 m) and its width follows the
  rasterized text's aspect, so a long name makes a wider plate,
  not smaller text. Text is capped at `NAMEPLATE_MAX_TEXT_CHARS`
  (15) characters: a 31-character display name would otherwise
  make a ~2 m plate. All three sizes are starting values to tune
  on-device.
- **The rasterizer** (`quest/xr/NameplatePixels.kt`, pure Kotlin):
  `renderNameplatePixels` draws the text into RGBA8, top row
  first, with the shared 5×7 font (`PanelPixels.kt`) — a plate
  and a login panel never disagree about a glyph — dark
  panel-bottom background, title-white centred text. The text
  renders UPPERCASE (the font has no lowercase, the same as
  every panel). `nameplatePixelSize` is the single source of
  truth for the plate's aspect: the plan sizes the world plate
  from these same pixels.
- **The draw** (`render/SyncedWorldScene.kt`): the scene
  computes presence from the snapshot it already pulls (the
  frame loop never sees snapshots), and draws one textured quad
  per planned plate — the rasterized pixels become a Filament
  texture through the same Builder + setImage the white texture
  uses (a local upload, not the GetTexture path, so it needs no
  fetcher), bound through a caller-owned material instance
  (`WorldMaterials.unsharedFace`, `NAMEPLATE_APPEARANCE` — white,
  fullbright, so a plate reads like UI, not like a lit prim).
  The quad is the single-face `nameplateFace()` (one +Z face,
  UVs 0..1): a thin box would show the name mirrored on its
  back face; one face has no back to mirror. The face geometry
  is uploaded once and shared; a plate whose text is unchanged
  only moves (its transform updates in place); a plate whose
  text changed — a name resolving — rebuilds texture + instance,
  so no frame renders a face bound to a destroyed texture; a
  resident who leaves has their plate destroyed. No snapshot
  (no region) clears the plates and tells the listener the
  region is empty. The scene's `lastPresence` + `nameplatesDrawn`
  expose the state; `destroy()` clears the plates and the shared
  face before the materials go.
- **The status line** (`QuestVrActivity.kt`): the scene's
  `presenceListener` fires only when the plated set changes (a
  resident joins, leaves, or their plate text resolves) — never
  on motion, so the flat status line does not repaint every
  frame — and the activity appends "— 3 residents nearby" to
  the VR status line (`presenceLine()`, on the render thread's
  report, hopped to the UI thread). An empty presence reads as
  nothing, never as "0 residents". Our own agent id rides
  `ownAgentIdProvider` from the session, so the wearer is never
  plated.

## Orientation note (unverified)

The plate's texture orientation follows the baked-texture upload
exactly — same `Texture.Builder` + `setImage`, same prim
material, same 0..1 UVs — so whatever orientation the trunk's
textures render at on-device, the plates render at too. Whether
that is upright is UNVERIFIED-ON-DEVICE, like the baked faces:
the first headset run has to look at a plate and a baked face
together.

## What is NOT here yet

- **GetDisplayNames lookup** — the fetch that fills the `names`
  map (region caps), so plates read real names instead of
  "Resident". The model already takes the map.
- **Face-driven social cues for others** — another resident's
  expressions over the Layer 2 pose stream; blocked on the base
  surface (linkpoint-base remote main still `f251ca87`, no
  gaze→LookAt surface yet). Our own face drive already shows on
  our own avatar (docs/M5-FACE-DRIVE.md).
- **First run on a Quest Pro.**

## Verification

`hidden_files/verify.sh`, exit 0, "M2 verify OK":

- Harness **815 checks, 0 failures** (was 799; +16 social
  checks, section 46: empty region, one unresolved resident +
  "Resident" plate, own-avatar / no-id / parented / non-avatar
  exclusion, the 32 m range edge, nearest-first sort, a resolved
  name plating in full + a long name truncating to 15, the plate
  floating 1.15 m above the head, the plate's +Z facing the head
  ahead and to the side, the width following the raster aspect
  at the fixed 0.14 m height, the 16-plate cap over 17 residents,
  a non-finite position dropped, the single-face +Z quad's
  geometry + winding, and the rasterizer's size + white glyphs
  on the dark plate + uppercase equivalence).
- Android compile clean (the pre-existing warnings only:
  deprecated PixelBufferDescriptor, unnecessary `!!` / `?.`).
- NDK compile clean (real + stub).
- Host probe 5/5 stub + 4/4 real; host session 23/23 stub +
  25/25 real; host swapchain 17/17 stub + 18/18 real; host copy
  22/22 stub + 23/23 real; host frame 19/19 stub + 20/20 real;
  host sample 19/19 stub + 20/20 real; host filament 13/13 stub
  + 19/19 real; host quad 36/36 stub + 37/37 real; host face
  18/18 stub + 19/19 real.
- No SDK downloaded; disk 59 GB free (above the 55 GB floor) —
  source-only work. Gradle never invoked. Nothing has run on a
  Quest.

## UNVERIFIED-ON-DEVICE

Nothing here has run on a Quest. The presence is
harness-verified (pure decisions) + compile-verified (Filament
calls); the first headset run still has to show plates above
real residents — and confirm they read upright.
