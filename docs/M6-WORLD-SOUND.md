# M6 step 182 — world sounds from VR

Dec 9, 2026 (remote 659d78285ab8251ec0354650e3e95cc710783253). The region stayed silent: the
simulator's SoundTrigger / AttachedSound / Preload events
arrived on the circuit and nobody played them — the inventory
preview (step 181) plays one sound, flat, from a tap, but a
looping waterfall, a triggered doorbell, or a script's
llPlaySound never reached the speakers. A world without its
sounds is a diorama: the wearer sees the waterfall and hears
nothing. This step wires the events through the trunk's
SoundScene — the 3D mixer step 181 vendored but left undriven —
to the same SoundPool backend the preview rides.
Still UNVERIFIED-ON-DEVICE: first run on a Quest.

## What landed

- The model (`quest/xr/VrWorldSound.kt`):
  `WORLD_SOUND_TICK_MS` (100 — the flat viewer's
  SoundController cadence: the scene re-places its sounds
  about ten times a second) + `WORLD_SOUND_MAX_CHANNELS`
  (15 — the SoundPool holds 16 streams and the inventory
  preview keeps channel 0, so the scene takes at most 15) +
  `soundEventOf` (the simulator's sound message as the
  scene's event, the flat viewer's `ViewerSession` mapping
  field-for-field — a trigger carries its position and gain,
  an attached sound its flags, a gain change its new gain, a
  preload the distinct sound ids of its entries, the third
  UUID of each triple; gains clamped to 0..1; anything else
  reads null) + `listenerFromHead` (the wearer's head in
  region space: the head joint from the frame loop's latest
  solved frame, placed by the rig placement, its rotation
  giving the facing (+X) and up (+Z) the spatializer pans
  against; null head or null rig reads null, and a non-finite
  joint or placement reads null too — NaN never reaches the
  speakers) + `worldSoundTickDue` (the 100 ms cadence).
- The region connect's `onSoundEvent` listener
  (`session/RegionConnect.kt`): the four sound messages
  dispatch to it through `soundEventOf`, on the circuit's
  collection scope — the scene is synchronized, so no UI post
  is needed. A missing listener drops the event, the other
  listeners' rule.
- The activity wiring (`QuestVrActivity.kt`): the
  `worldSoundScene` (the trunk's `SoundScene` over the same
  backend + fetcher the preview rides, created lazily on the
  first sound event, so a silent region never opens a
  SoundPool for the world alone) + the backend's `onFinished`
  routing scene channels to `scene.onChannelFinished` beside
  the preview's channel-0 finish + `onWorldSoundTick` on the
  frame loop's `onFrameTick` hook (the record-request tick's
  shape): throttled to 100 ms, silent while not connected
  (the scene stops with the disconnect), skipped while the
  head has no solved pose yet — and the tick never creates the
  scene, so a region with no sound event never opens a
  SoundPool for the world. The scene stops outright on a
  region change, a cross-region teleport arrival, a fresh
  login, and Exit VR — the old region's sounds never follow
  the wearer — and onDestroy nulls it beside the backend.

## What the wearer hears

- A looping sound on an object in the world plays, placed
  where the object stands — louder as the wearer walks
  toward it, panned as they turn their head — and stops when
  they walk out of earshot, coming back when they return.
- A triggered one-shot (a doorbell, a llTriggerSound) plays
  once, from where it went off.
- A sound that has not arrived yet waits: the scene asks for
  its bytes and plays it when they land (a triggered one-shot
  gives up after 8 s — a late "bang" is worse than none).
- Crossing into the next region, teleporting away, logging in
  fresh, or leaving VR silences the old region at once; the
  new region's sounds start from its own events.

## Honesty rules (all harness-checked)

- Only the four sound messages reach the scene: anything else
  maps to null and is dropped, never played.
- Gains are clamped to 0..1 at the mapping, the flat viewer's
  rule — a gain the grid sends above 1 never blows the mix.
- A preload's sound ids are its entries' third UUIDs,
  deduplicated — the flat viewer's rule, not the object or
  owner ids the triple also carries.
- The listener is the head, not the body yaw: the flat viewer
  listens from the avatar's position at its body yaw, but in
  VR the ears are where the head is, facing where the head
  faces — a sound pans as the wearer turns their head while
  their body stands still.
- No listener before the first solved frame, no listener
  before login: the tick is skipped, never a guessed
  position — and a non-finite joint or placement skips it
  too.
- The scene's channels start at 1, above the preview's
  channel 0, and it takes at most 15 of the pool's 16 streams:
  a preview tap while the world is at its loudest never finds
  the pool full, and a world sound never steals the preview's
  channel.
- The tick is throttled to 100 ms and never creates the scene:
  a silent region costs no SoundPool, and a ticking scene
  with no events costs no fetch.
- The scene stops on every region boundary — crossing,
  teleport arrival, fresh login, Exit VR, disconnect — so no
  sound from a region the wearer left keeps playing.

## What is NOT here

- No sound settings: the scene runs enabled at full volume —
  the shell carries no soundOn / soundVolume yet, so there is
  no mute and no volume to turn down. The flat viewer's
  AudioSettings is the later chunk the step-181 doc named —
  landed as step 183 (docs/M6-AUDIO-SETTINGS.md): the SOUND
  view on the login panel now carries sound on/off + volume,
  and the scene takes them.
- No sound before Enter VR: the scene only ticks while the
  frame loop runs, in VR — sounds that arrive before Enter VR
  wait in the scene (a one-shot ages out after 8 s, an
  attached sound starts when VR starts). The flat login form
  is silent, like the preview's view.
- No SoundWAV in the world either: the fetcher is Ogg-only by
  the flat viewer's own design, so a WAV the grid triggers
  fails the Ogg check and never plays — the WAV path is a
  flat-viewer gap, not a Quest one.
- No new wire: the four sound messages were already decoded by
  the vendored trunk, byte-identical to linkpoint-base's, so no
  SEAM entry is owed — the only trunk file this step touches is
  none.
