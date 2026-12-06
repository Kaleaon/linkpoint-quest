# Session — M2 caps environment fetch (Dec 4, 2026)

Fifteenth work run of the `linkpoint-quest-work` job. Tenth M2
step: the seed capability → environment sample into
`ViewerSession.applyEnvironment`. The step was written and
verified in the fifteenth run, which was interrupted before the
docs, commit, and push; the sixteenth run re-ran the full
verification, wrote the docs, and landed it. LANDED on main.

## How this run started

- No execution-risk flag on either run's first exec — the work
  proceeded per the standing pattern (flag absent ⇒ work;
  flag present ⇒ stop).
- Remote head at run start: `83df8756` (the M2 region-connect
  doc fixup, tree `3679c085`, unchanged since the last run).
  Working tree held the step uncommitted (the fifteenth run's
  code + harness, no docs yet). Disk 52 GB free, below the
  55 GB floor — source-only work, no downloads.

## What landed

- Vendored byte-identical from the trunk (`Linkpoint-Android`
  main head `6d1e7a7f`, "fix(water): disable post-processing on
  the refraction pass", Dec 4, 2026 — the trunk has MOVED since
  the `e5839404` pin the other vendored files carry; these five
  are pinned at the new head, the rest stay at `e5839404`):
  `core/env/Environment.kt`, `core/env/RegionEnvironment.kt`,
  `core/env/Amblit.kt`, `core/env/DynamicSH.kt`,
  `core/net/Caps.kt` (pins in docs/SEAM.md). The fetch came
  from `raw.githubusercontent.com` with each SHA verified
  against the remote tree before the file was copied in.
- Shell-owned `quest/session/EnvironmentFetch.kt`: `Caps.fetch`
  posts the wanted-capability list as LLSD to the seed URL,
  then the `ExtEnvironment` URL is fetched with
  `?parcelid=-1` and `Accept: application/llsd+xml` (30 s),
  parsed through `RegionEnvironment.fromLlsd` and sampled at
  the given time. Any failure returns null — the session keeps
  drawing the sky (the trunk's "keep the estimated sky").
  Cancellation is rethrown, never swallowed.
- `WorldEnvironment.fromSample` (companion on the data class
  in `quest/render/WorldSync.kt`): the trunk's
  `EnvironmentRenderer.update` mapping at the new head —
  light direction from `state.lightDirection`, light colour
  from `state.lightDiffuse` (sun / moon / black when neither
  body is up), ambient from the sample's raw sky ambient by
  day (`EnvSample.ambientColor`), sky from the tone-mapped
  horizon colour, water height from the RegionHandshake.
- Wiring in `quest/session/RegionConnect.kt`: after CONNECTED
  the fetch runs on the connect scope (fire-and-forget —
  `connect` still returns as soon as movement completes); a
  null fetch leaves the session alone; `disconnect` cancels
  the in-flight fetch and the apply is guarded on CONNECTED,
  so a stale environment never lands after the region is
  gone. The activity passes `UrlConnectionHttp` explicitly;
  a null http (the harness default) means no fetch — so the
  harness opens no real socket. The seed capability is a URL,
  not a secret, but it is never logged.
- Docs: new `docs/M2-ENVIRONMENT.md`; SCOPE.md
  environment-fetch box checked; SEAM.md environment-fetch
  section with the new-head pins.

## Findings (trunk drift — read before re-vendoring)

- The trunk's env package grew substantially since
  `e5839404` (new files: Amblit, CloudBind, DynamicCubemap,
  DynamicSH, EnvironmentMapBind, FixedEnvironment,
  ParcelEnvironment, StarBind, WaterFog, …). The four files
  this step needs all CHANGED at the new head:
  - `Environment.kt`: Sky/Water gained cloud/texture/
    rainbow/halo/probe fields; `SkyState` gained
    `lightDiffuse`; `EnvSample.ambientColor` is now the RAW
    sky ambient by day, not the cloud-shadow-raised
    `sunAmbient`; `EnvSample` gained `shIrradiance`
    (DynamicSH), `waterNext`/`skyNext` blends.
  - `RegionEnvironment.kt`: fixed-environment support (W-5);
    the no-cycle sample is now the viewer's built-in default
    (W-6) — the WindLight wall-clock estimate is GONE; the
    default `day_offset` in `fromLlsd` is now 57600.0.
  - `Windlight.kt`: the presets are no longer the
    pre-first-environment fallback — they remain only for the
    legacy preset-conversion path.
  - `Caps.kt`: only the WANTED list grew (InventoryAPIv3,
    voice signalling, ObjectMedia, ChatSessionRequest, …);
    `fetch` and `EventQueue` are otherwise unchanged.
- Consequence for this repo: `Windlight.kt` and the eight
  windlight XML presets are NOT vendored — nothing in the
  closure references them at the new head, and
  `RegionEnvironment.FALLBACK.sample()` returns the built-in
  default with no resource load. A future run must not "fix"
  their absence.
- The closure the fetch needs is exactly the five files
  above: `Environment.kt` references `Amblit` (default
  param), `RegionEnvironment.kt` references `DynamicSH`
  (default param); both are pure-Kotlin math, no
  Android/Filament imports; everything else they use is the
  already-vendored `Llsd`/`Http`. The mixed pin (these five
  at `6d1e7a7f`, the rest at `e5839404`) is recorded in
  SEAM.md; the older pins still verify because those files
  were not re-vendored.

## Contract

- The event queue runs (M6 step 20, docs/M6-EVENT-QUEUE.md): the
  long-poll starts once the caps land, and a TeleportFinish
  re-enters on the destination region.
- No day-cycle re-sampling yet — this fetch samples once per
  connect; the stored cycle's next sample as time passes is
  a follow-up (the sync re-reads the snapshot each frame, so
  a re-sample would land through `applyEnvironment` the same
  way).
- No real grid login attempted yet; no circuit opened against
  a real simulator. Everything is UNVERIFIED-ON-DEVICE.

## Verification

`hidden_files/verify.sh`, exit 0, "M2 verify OK" (re-run in
full by the landing run after the first run's verify was cut
short by a runtime restart mid-way — the harness half had
already passed 317/317; the re-run confirms the whole suite):

- Harness **317 checks, 0 failures** (was 299; +16 env
  checks and +2 from the fake-list fix — see below). The env
  checks encode the trunk's wire and math: the seed POST
  carries the wanted caps as an LLSD list (ExtEnvironment +
  EventQueueGet present), the environment GET is
  `$url?parcelid=-1` with the LLSD Accept header, the noon
  sample points the light straight up with the raw ambient
  (0.25 — the raised sunAmbient would be ~0.35) and real
  attenuated sunlight, the two-keyframe cycle moves the sun
  from the eastern horizon to overhead, and every failure
  mode returns null without touching the session (blank seed,
  seed 500, no ExtEnvironment, env 404, no day cycle, bad
  LLSD). The fallback sample is the built-in default at any
  time (not an estimate). The connect wiring applies the
  sample after movement completes (water height from the
  handshake), leaves the sky alone without ExtEnvironment,
  and cancels an in-flight fetch on disconnect.
- Android compile clean (activity + login + session sources
  against android.jar).
- NDK compile clean (real + stub).
- Host probe 5/5 stub + 4/4 real; host session 12/12 stub +
  14/14 real; host swapchain 17/17 stub + 18/18 real; host copy
  22/22 stub + 23/23 real; host frame 19/19 stub + 20/20 real.
- No SDK downloaded; disk 52 GB free (below the 55 GB floor)
  — source-only work. Gradle never invoked. Nothing has run
  on a Quest.

## Verification fixes

- The full verify run flaked on two PRE-EXISTING connect
  checks ("CompleteAgentMovement" false, "RegionHandshake
  reply + throttle" ConcurrentModificationException): the
  1 s agent-update loop appends to the fake circuit's `sent`
  list while the checks iterate it, and a synchronized list
  throws on concurrent iteration. The fake's list is now a
  `CopyOnWriteArrayList` (snapshot iteration, same
  cross-thread visibility) — harness-only change, no
  production code touched. A straight harness re-run before
  the fix already passed 317/317, confirming flake, not a
  regression from this step; the full verify re-run after the
  fix passed clean.

## Transport notes

- The trunk remote head moved (`e5839404` →
  `6d1e7a7f`, Dec 4, 11:59 UTC, "fix(water): disable
  post-processing on the refraction pass"). The env files
  were fetched from `raw.githubusercontent.com` (no auth)
  with SHAs verified against the tree — the `gh.py`
  recursive-tree fetch truncates at GH_LIMIT 100000, so the
  per-directory contents API was used for the SHAs instead.
  The local android-seed is stale for these files (its
  copies differ from both heads); the remote is authoritative.
- The `gh.py` flaps seen on earlier runs did not recur this
  run (contents API calls returned 200 throughout).

## Landing

Landed on main Dec 4, 2026 (remote commit filled by the
landing run — the per-run landing record lives in the run's
session note under the goal's `hidden_files/`, not in this
doc).

## Notes

- No execution-risk flag fired on either run.
- Next M2 step: the CrossedRegion auto re-enter
  (`pendingCrossing` → fresh `RegionConnect.connect` on the
  neighbour), then terrain.
- Open questions for Joe unchanged (batched, not pinged):
  eye-tracking toggle defaults, Quest Pro access for M3,
  mirror rotation vs own loop vs manual, distribution route.
