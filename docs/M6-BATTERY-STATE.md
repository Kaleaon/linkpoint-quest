# M6 step 925 — battery state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–924 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream. The battery was still unclaimed: nothing
in the shell read it at all. On the flat panel that is
Horizon OS's word to give, but immersed the wearer has
no battery gauge: a Quest session runs the battery
down in a couple of hours, and the first word of it
was the headset dying mid-world — the avatar ghosting
until the simulator timed the circuit out, with no
chance to plug in, finish a conversation, or log out
clean. "Should I plug in before I go in?" also had no
answer at the login form.

## Decision

Surface, never gate (pure half in
`quest/power/BatteryState.kt`). The activity takes the
sticky `ACTION_BATTERY_CHANGED` read at create (the
null-receiver call returns the last battery intent
without registering anything) and registers a receiver
for the activity's life, unregistered in `onDestroy`.
No permission is needed for this broadcast, so the
manifest does not change. A refused registration
leaves whatever the sticky read gave — or unknown —
standing.

The flat status line always names the charge beside
network and volume: `Battery: 82%`, `15% (low,
charging)`, `100% (full)`, or `unknown` when no read
could answer. The percent folds the intent's
level/scale pair (clamped; a negative level or a
scale at or below zero cannot answer and reads
unknown, never a guessed percent). Charging and full
read the status extra only — plugged-but-not-charging
is not claimed as charging.

The in-world loop line speaks only when the charge
threatens the session: low at or below 20%
(`— BATTERY LOW 15%`), critical at or below 10%
(`— BATTERY CRITICAL 8% — PLUG IN`). Charging marks
the warning (`(CHARGING)`) instead of silencing it —
a weak charger can lose ground under a VR load, and
the wearer watching whether the cable keeps up needs
the number. OK and unknown say nothing, the same rule
the network line follows: a standing battery word
would bury the lines that matter.

Nothing is gated on the battery: login is never
refused, the circuit is never torn down, no wake lock
is held. The wearer decides; the viewer's job is
that they can see the number in time to decide.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 979, 11 checks (10305 total): percent
from level/scale with clamp/round, unanswerable pair
null, threshold classification at both edges, the
mirrored status constants, the flat word's qualifiers
(including low+charging together), the loop line
warning only when low/critical with charging marked
not silenced, the sticky read + receiver registered
at create before the first render, the receiver
unregistered in `onDestroy`, both status lines
carrying the charge, and no manifest permission /
wake lock / low-battery gate. Whole verify.sh result
is recorded in the landing note below.

## First Quest run

At the login form, the flat status reads
`Battery: <percent>%` matching the Horizon OS gauge;
plug the cable in and it gains `(charging)`, unplug
and the qualifier drops. Run the headset down (or
start low): at 20% the in-world line gains
`BATTERY LOW`, at 10% `BATTERY CRITICAL — PLUG IN`;
plug in while low and the warning stays, marked
`(CHARGING)`, clearing only once the charge climbs
past 20%. Confirm Horizon OS delivers
`ACTION_BATTERY_CHANGED` to a VR activity with the
not-exported flag (the step-922 receiver shape), and
whether its own low-battery UI already interrupts
immersive apps — if it does, this is the earlier,
quieter word, and either way nothing here fights it.

## Landing

Landed Dec 28, 2026: remote
f2bf317faea91b3c554bf51f22d77d6143f01e40, tree
0aafa49ea0ccea298db66d21b69d1f67af5888bc verified
local=remote. Whole verify.sh, two runs: run 1
section 979 10/11 PASS, sole failures the new
sticky-read pin's anchor and the step-923
adjacency pin the battery register moved between
(both pins updated); run 2 section 979 all 11
PASS, no FAIL, harness + Android compile passed
(reached native), native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
