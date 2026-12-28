# M6 step 927 — power-save state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–926 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal. Power-save mode was
the last one beside battery and thermal still
unclaimed: nothing read `PowerManager.isPowerSaveMode`
or listened for `ACTION_POWER_SAVE_MODE_CHANGED`
(surveyed by grep: no `isPowerSaveMode`, no
`ACTION_POWER_SAVE_MODE_CHANGED`, no
`isIgnoringBatteryOptimizations` anywhere in the shell
or tools). When battery saver turns on — the wearer's
choice in Horizon OS settings, or the platform's at low
charge — background work is deferred, sync and location
are throttled, and on stock Android the mode can also
cap performance. Immersed, the wearer saw only the
symptoms (a suddenly slower world, fetches that lag)
with no word for the cause. "Did saver turn itself on
at low battery?" also had no answer at the login form.
This is the battery and thermal gauges' hole (steps
925–926) for a platform policy instead of charge or
heat.

## Decision

Surface, never gate (pure half in
`quest/power/PowerSaveState.kt`). The activity reads
`PowerManager.isPowerSaveMode` once at create and
registers a receiver for
`ACTION_POWER_SAVE_MODE_CHANGED` for the activity's
life, unregistered in `onDestroy`, `RECEIVER_NOT_EXPORTED`
on API 33+ (the battery receiver's shape). The
broadcast carries no state of its own, so each one
re-reads `isPowerSaveMode`. No permission is needed,
so the manifest does not change. A null or refused
`PowerManager`, a refused read, or a refused
registration leaves unknown standing. Cold start
creates nothing heavy: one system-service lookup and
one receiver.

The pure model classifies the read exactly: `true` is
ON, `false` is OFF, and a read that could not answer
(null) is UNKNOWN — never guessed at, never alarmed
on, and not off: an unanswered read is not evidence
saver is off.

The flat status line always names the state beside
network, volume, battery and thermal: `Power save:
off`, `on`, or `unknown` when no read could answer.

The in-world loop line speaks only while saver is on
(`— POWER SAVE ON`). Off is the normal state; a
standing word for it would bury the lines that matter,
the same rule the network, battery and thermal lines
follow. Unknown says nothing.

Nothing is gated on the power-save state: login is
never refused, the circuit is never torn down, no wake
lock is held, and no battery-optimization exemption is
asked for. Reporting only, honestly: this step does
not change any fetch cadence or shed load in answer to
saver — claiming a response the shell does not make
would be worse than none, and fighting the wearer's
own saver choice would be worse still. The wearer gets
the word and can turn saver off themselves if they
want the full session back.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 981, 10 checks (10326 total): the read
classifying on/off, an unread state reading unknown
and not off, warning only while on, the flat word for
every state, the loop line speaking only on, the
initial read + change receiver registered at create
after thermal and before the first render (with the
UNKNOWN-until-read pin), the receiver removed in
`onDestroy`, both status lines carrying the state, and
no manifest permission / pure model / exemption ask /
wake lock. The step-923 adjacency pin moved with the
new register (power-save now stands between the
thermal register and the first render) and was updated.
Whole verify.sh result is recorded in the landing note
below.

## First Quest run

At the login form, the flat status reads
`Power save: off` beside the thermal word. Turn
battery saver on in Horizon OS settings (or let low
battery turn it on) and return: the flat word reads
`on`, and in-world the loop line gains
`POWER SAVE ON` — that pairing is the check that
Horizon OS delivers the broadcast to a VR activity and
reports the mode the way stock Android does. Turn
saver back off: both words clear. Note whether saver
visibly slows this viewer (frame rate, fetch lag) —
if it does, a cadence answer is a future chunk tuned
on hardware, not a claim made here; if Horizon OS has
no saver mode at all and the word reads `off` forever,
that is the platform's answer and the reporting stands
harmless.

## Landing

Landed Dec 28, 2026: remote
4f753a2f867d0b74f9d067a920291698a29e9310, tree
284fc3bf29e1d2e389a10b980e519bfcaee5f2cc verified
local=remote. Whole verify.sh, two runs: run 1
section 981 all 10 PASS, sole failures two unrelated
connect timing checks (region-crossing re-enter,
texture-fetcher create — the flake class step 926
also hit, a different check each run). Run 2 no FAIL,
harness + Android compile passed (reached native),
native 127 expected (NDK gone).
