# M6 step 921 — OS memory-pressure trim

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

The audio-focus family closed at step 920, so the survey
moved to the next system contract the shell ignores. The
trunk fetchers already knew how to shed: `MeshFetcher`,
`TextureFetcher` and `MaterialFetcher` each carry a
`trimMemory()` that drops completed decoded entries while
the disk cache keeps the raw payloads — a texture or mesh
still on screen re-decodes without hitting the network.
Nothing ever called them: no `onTrimMemory`, no
`onLowMemory`, no caller anywhere in the shell. When
Horizon OS asked for memory back, the viewer held every
decoded pixel, mesh and material it had ever fetched, and
the platform's next answer to that is killing the process
— the wearer dropped out of the world mid-session, circuit
and all. `SoundFetcher` (up to 24 MB of Ogg bytes) and the
SoundPool's loaded samples had no shed path at all.

## Decision

Pure, in `quest/memory/MemoryTrim.kt`: the level codes
mirror `ComponentCallbacks2`, and `memoryTrimAction`
answers by threshold, not exact code, so a level the
platform adds between known codes sheds at least as much
as the code below it.

- Below `RUNNING_MODERATE` (5), and any non-positive
  level: `HOLD` — no request, nothing shed.
- `RUNNING_MODERATE` / `RUNNING_LOW`: `SHED_DECODED` —
  the expensive, re-decodable half goes; sound bytes and
  pool samples stand, so a moderate trim never interrupts
  audio the wearer is hearing.
- `RUNNING_CRITICAL` (15) and everything above —
  `UI_HIDDEN`, `BACKGROUND`, `MODERATE`, `COMPLETE`:
  `SHED_ALL`.
- The legacy `onLowMemory` carries no level and arrives
  when the kill is near: `SHED_ALL`.

## Change

- `RegionConnect.trimMemory()` sheds the texture, mesh
  and material fetchers' decoded caches. The fetchers,
  caps and circuit stand — a cache shed, never a
  disconnect. Null fetchers shed nothing, create nothing.
- `SoundFetcher.trimMemory()` drops completed successes
  only. An in-flight download keeps its waiter; a
  remembered failure keeps its retry clock, so pressure
  never turns into a re-download hammer. A shed sound is
  simply not ready again and the scene re-requests it.
- `AndroidSoundBackend.trimMemory()` unloads every
  loaded sample no standing channel names — sounding,
  gate-paused (steps 917/919) and load-waiting channels
  keep theirs. The next play of a shed sound reloads it
  once the fetcher holds it again.
- Activity: `onTrimMemory(level)` and `onLowMemory()`
  ride one `applyMemoryTrim`; a cold start has no region
  and no backend and creates nothing to shed.

Never shed: scene state, chat/IM logs, inventory, the
circuit, GPU textures already uploaded (the decoded CPU
copy going is the point; the GPU copy is what is on
screen), and in-flight or failed downloads. Sculpt and
animation fetchers are not instantiated in the shell, so
they take no part; if they land, they join
`RegionConnect.trimMemory()`.

Shell-owned, no SEAM entry, no wire.

## Harness

Section 975, 10 checks: the graded thresholds, the
low-memory answer, and source pins for the activity
overrides, the region shed, the sound fetcher's
success-only rule and the backend's idle-only unload.

## First Quest run

Sit in a texture-heavy region until the world is fully
decoded, then background the viewer / open shell apps
until Horizon OS trims: the session must survive, the
world must re-decode from disk on return (no network
stall, no grey prims that never resolve), a looping
attached sound must keep its sample through a critical
trim, and a shed one-shot must re-download and play on
its next trigger rather than finishing silently.

## Landing

Whole verify.sh, two runs: run 1 section 975 all
10 PASS, sole failures the two stale blob pins
(SoundFetcher seam, sound backend port — updated,
SEAM.md divergence recorded); run 2 section 975
all 10 PASS, no FAIL, harness + Android compile
passed (reached native), native 127 expected
(NDK gone). Harness total 10263 checks.

Landed Dec 28, 2026 as remote
00faa4dfdc2b876a66d21b37e5ca74592dd2f956
(tree 4db2bfc61cde661f703605e0bc1f0c727117a92e,
verified local=remote). UNVERIFIED-ON-DEVICE.
