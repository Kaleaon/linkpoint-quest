# M5 social, part 1 — presence + nameplates (landed Dec 5, 2026)
# M5 social, part 2 — the GetDisplayNames lookup (landed Dec 5, 2026)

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

## Part 2 — the GetDisplayNames lookup (landed Dec 5, 2026)

Part 1 left every plate reading "Resident": the simulator's
ObjectUpdate carries no display name, and the `names` map
`presenceFromSnapshot` already took was always empty. Part 2
fills it.

- **The fetch** (`session/DisplayNames.kt`, pure + suspend):
  `DisplayNames.fetch` POSTs an LLSD map `{"ids": [<uuid>,
  ...]}` (ids as LLSD `<uuid>` elements, the viewer name-cache
  shape) to the region's GetDisplayNames capability URL, with
  `Accept: application/llsd+xml` and a 30 s timeout, and parses
  the reply's `agents` array into id → display-name pairs.
  Only `id` + `display_name` are read — `username`, the legacy
  names, `is_display_name_default` and `bad_ids` are ignored,
  so a reply that carries extra keys, or drops `bad_ids`,
  still parses. An id the reply does not answer, answers with
  a blank display name, or answers with an unparseable id
  stays unresolved — a name is never invented, and a failed
  lookup is an empty map, never a throw (except on
  cancellation). The request body and the reply parse are
  pure functions (`requestBody` / `parseReply`), so the
  harness checks the wire shape without HTTP.
- **The capability** (`session/RegionConnect.kt`): the seed
  fetch asks for `GetDisplayNames` explicitly — it is not in
  the trunk's `Caps.WANTED` list (the trunk has no name
  lookup, so the vendored `Caps.kt` is untouched) — and the
  URL lands in the caps map as `displayNameCapability`. No
  capability URL, no client, or no unresolved ids: the lookup
  is a no-op and the plates stay as they are.
- **The cache** (`DisplayNameCache`, same file): resolved
  names + the ids already asked for, per region. `lookup`
  only ever POSTs for ids it has neither resolved nor asked
  about, so a presence change that re-reports the same
  residents costs no second request, and an id the region
  never answers is not retried in a loop (the LSL docs warn
  a name may never come back while the avatar is in the
  region). `names` is volatile — the render thread reads it
  through the scene's provider while the activity's IO scope
  writes it — and a lookup's merge replaces the whole map,
  never mutates it in place. `closeCircuit` clears the cache
  with the caps map, so the next region never plates the old
  region's names.
- **The trigger** (`QuestVrActivity.kt`): the presence
  listener — which already fires only on set changes, never
  on motion — now also launches the lookup for the
  unresolved ids on the region scope. When the answers land,
  the scene's next frame reads them through its new
  `namesProvider` (`render/SyncedWorldScene.kt`), the plate
  text changes, the signature changes, and the listener fires
  again with every resident resolved — so no second lookup
  is launched. The scene itself does no I/O: it only reads
  the cache.
- **The plate** rebuilds on a resolving name exactly as part
  1 built it to: a plate whose text changed rebuilds texture
  + material instance, so no frame renders a face bound to a
  destroyed texture; a plate whose text is unchanged only
  moves.

## Orientation note (unverified)

The plate's texture orientation follows the baked-texture upload
exactly — same `Texture.Builder` + `setImage`, same prim
material, same 0..1 UVs — so whatever orientation the trunk's
textures render at on-device, the plates render at too. Whether
that is upright is UNVERIFIED-ON-DEVICE, like the baked faces:
the first headset run has to look at a plate and a baked face
together.

## What is NOT here yet

- **Face-driven social cues for others** — another resident's
  expressions over the Layer 2 pose stream; blocked on the base
  surface (linkpoint-base remote main still `f251ca87`, no
  gaze→LookAt surface yet). Our own face drive already shows on
  our own avatar (docs/M5-FACE-DRIVE.md).
- **First run on a Quest Pro.**

## Verification

`hidden_files/verify.sh`, exit 0, "M2 verify OK":

- Harness **831 checks, 0 failures** (was 815; +16 lookup
  checks, section 47: the request body's ids as LLSD uuids +
  the empty-ids array, a two-agent reply resolving both names,
  a blank display name / a missing display name / an
  unparseable id staying unresolved, a non-map reply and a
  reply without `agents` resolving nothing, the fetch POSTing
  the ids to the capability URL, a non-2xx answer and a
  garbage body resolving nothing, no POST for no ids, the
  cache merging a lookup and asking once per id, an
  unanswered id not re-requested, no POST with no client or
  no capability URL, `clear` forgetting names and asked ids
  so the next lookup POSTs again, and a resolved name plating
  through `presenceFromSnapshot`). One fix between verify
  runs: the cache merged every name the reply carried, so a
  lookup that asked for one id cached the other agent's name
  too — `lookup` now merges only the ids it asked about.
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
real residents — and confirm they read upright. The lookup
itself has never met a live region: the GetDisplayNames wire
shape is the viewer name-cache capability's, parsed
tolerantly, but only a real region connect proves the region
answers it and the plates fill with real names.
