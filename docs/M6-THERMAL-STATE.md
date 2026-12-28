# M6 step 926 — thermal state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–925 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery. Thermal state was still
unclaimed: nothing in the shell read `PowerManager`'s
thermal status at all (surveyed by grep: no
`getCurrentThermalStatus`, no
`OnThermalStatusChangedListener`, no `THERMAL_STATUS`
anywhere in the shell or tools). A Quest under a
sustained VR load heats until Horizon OS throttles it —
frame rate first, then brightness and refresh — and at
the top of the scale the device shuts itself down to
protect the hardware. Immersed, the wearer saw only the
symptoms (a suddenly juddering world) with no word for
the cause, and a thermal shutdown ghosted the avatar
until the simulator timed the circuit out, with no
chance to take the headset off, let it cool, or log out
clean. "Is it already hot from the last session?" also
had no answer at the login form. This is the battery
gauge's hole (step 925) for heat instead of charge.

## Decision

Surface, never gate (pure half in
`quest/power/ThermalState.kt`). The activity reads
`PowerManager.currentThermalStatus` once at create and
registers an `OnThermalStatusChangedListener` on the
main executor for the activity's life, removed in
`onDestroy`. The thermal APIs are API 29 and minSdk is
29, so no version guard is needed. No permission is
needed to read thermal status, so the manifest does
not change. A null or refused `PowerManager`, a refused
read, or a refused registration leaves unknown standing.
Cold start creates nothing heavy: one system-service
lookup and one listener.

The pure model mirrors the platform scale exactly —
`THERMAL_STATUS_NONE` 0, `LIGHT` 1, `MODERATE` 2,
`SEVERE` 3, `CRITICAL` 4, `EMERGENCY` 5, `SHUTDOWN` 6 —
and anything outside that scale (a future level this
shell does not know, a refused read's dust) classifies
UNKNOWN, never guessed at and never alarmed on: a level
we cannot name is not evidence of heat.

The flat status line always names the level beside
network, volume and battery, in the platform's own
vocabulary: `Thermal: none`, `light`, `moderate`,
`severe`, or `unknown` when no read could answer.

The in-world loop line speaks only at severe and above
(`— THERMAL SEVERE`, `— THERMAL CRITICAL — COOL DOWN`,
`— THERMAL EMERGENCY — COOL DOWN NOW`,
`— THERMAL SHUTDOWN — DEVICE SHUTTING DOWN`). Light
and moderate are the platform quietly managing
thermals the way it is designed to; a standing word for
them would bury the lines that matter, the same rule
the network and battery lines follow. Unknown says
nothing.

Nothing is gated on the thermal state: login is never
refused, the circuit is never torn down, no wake lock
is held. Reporting only, honestly: this step does not
throttle rendering, drop resolution, or shed load in
answer to heat — claiming a thermal response the shell
does not make would be worse than none. A render-scale
answer is future work that needs hardware to tune
against; until then the wearer gets the word in time to
act on it themselves.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 980, 11 checks (10316 total): the
mirrored platform constants and warning threshold, the
full 0–6 scale classifying, off-scale statuses reading
unknown, warning only at severe and above, the flat
word for every level, the loop line speaking only
severe+ with escalating wording, the initial read +
main-executor listener registered at create before the
first render (with the UNKNOWN-until-read pin), the
listener removed in `onDestroy`, both status lines
carrying the level, and no manifest permission / pure
model / wake lock. The step-923 adjacency pin moved
with the new register (thermal now stands between the
battery register and the first render) and was updated.
Whole verify.sh result is recorded in the landing note
below.

## First Quest run

At the login form, the flat status reads
`Thermal: none` (or `light`/`moderate` on a warm
headset) beside the battery word. Run a long session,
ideally charging in a warm room: if the level climbs to
severe the in-world line gains `THERMAL SEVERE` as the
world starts to judder — that pairing (word + symptom)
is the check that Horizon OS reports thermal status to
a VR activity the way stock Android does, and which
levels a Quest actually reaches under this viewer's
load. Confirm whether Horizon OS's own thermal UI
already interrupts immersive apps before severe — if it
does, this is the earlier, quieter word, and either way
nothing here fights it. If severe is routine under
normal load, the warning threshold (not the reporting)
is what gets revisited, with the render-scale answer as
the follow-up chunk.

## Landing

Landed Dec 28, 2026: remote
237f0bb84d1a8a8d04e59ebbec3b7e6c40dbbbf4, tree
ad55687ac5a4da1796daaa5a24a6acf938596045 verified
local=remote. Whole verify.sh, three runs: section
980 all 11 PASS in every run; runs 1-2 each stopped
at the harness on one unrelated timing failure
(run 1 "kick mid-handshake fails the connect with
the reason", run 2 "connect falls back to GetMesh
when GetMesh2 is absent" — a different check each
run, neither near this step); run 3 no FAIL, harness
+ Android compile passed (reached native), native
127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
