# M6 step 929 — device idle state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–928 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage.
Device idle (Doze) was still unclaimed: nothing read
`PowerManager.isDeviceIdleMode` or listened for
`ACTION_DEVICE_IDLE_MODE_CHANGED` (surveyed by grep:
no `isDeviceIdleMode`, no `DEVICE_IDLE` anywhere in
the shell, tools or docs). Idle is not power-save
(step 927): saver is a wearer/platform policy that
defers background work, while device idle is the
platform deciding the headset itself has been still
and unplugged long enough to defer network access
and jobs to maintenance windows. For a live grid
circuit that is packets flowing versus packets
waiting for a window — returning to a headset left
sitting, the wearer saw a frozen or ghosted session
with no word for the cause. This is the battery,
thermal and power-save gauges' hole (steps 925–927)
for a platform sleep state instead of charge, heat
or policy.

## Decision

Surface, never gate (pure half in
`quest/power/DeviceIdleState.kt`, beside the
power-save model it is distinct from). The activity
reads `PowerManager.isDeviceIdleMode` once at create
and re-reads it on every
`ACTION_DEVICE_IDLE_MODE_CHANGED` broadcast for the
activity's life — the broadcast carries no state of
its own, the same shape as step 927's power-save
receiver, including the `RECEIVER_NOT_EXPORTED`
registration on API 33+. No permission is needed for
this broadcast, so the manifest does not change. A
refused read or registration leaves whatever the
initial read gave (or unknown) standing, and the
receiver unregisters on destroy so none outlives the
activity. Cold start creates nothing heavy: one
receiver.

The pure model classifies the read: idle on is ON,
idle off is OFF, and a read that could not answer
(null — no PowerManager, a refused read) is UNKNOWN,
never guessed at, never alarmed on, and not OFF: an
unanswered read is not evidence the device is awake.

The flat status line always names the state beside
storage: `Device idle: off`, `on`, or `unknown` when
no read could answer.

The in-world loop line speaks only while idle is on
(`— DEVICE IDLE`). Off is the normal state; a
standing word for it would bury the lines that
matter, the same rule the network, battery, thermal,
power-save and storage lines follow. Unknown says
nothing.

Nothing is gated on the idle state: login is never
refused, the circuit is never torn down, no battery-
optimization exemption is asked for, and no wake
lock is held. Reporting only, honestly: this step
does not change any circuit cadence in answer to
idle — claiming a response the shell does not make
would be worse than none, and fighting the
platform's sleep decision would be worse still. The
wearer gets the word; picking the headset up is
what ends idle.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 983, 10 checks (10347 total): the
three classifications, unread reading unknown and
not off, warning only on, the flat word, the loop
line speaking only on, the initial read at create
after storage and before the first render (with the
UNKNOWN-until-read pin), the broadcast re-read and
the destroy unregister, both status lines carrying
the state, and no manifest permission / pure model /
wake lock / exemption. The step-923 adjacency pin
moved with the new register (device idle now stands
between the storage read and the first render) and
was updated. Whole verify.sh result is recorded in
the landing note below.

## First Quest run

At the login form, the flat status reads
`Device idle: off` beside the storage word — that is
the expected word on a headset in hand. Leave the
headset still and unplugged long enough for Horizon
OS to idle it (if it idles VR activities at all),
then return: the word should read `on`, and in-world
the loop line gains `DEVICE IDLE`; picking it up and
moving should clear both on the broadcast. Confirm
Horizon OS delivers the broadcast to a VR activity
and whether it has a device-idle mode at all — off
forever is the platform's answer, and whether an
idle entry actually stalls this circuit's packets is
the pairing to note if it ever reads on mid-session.

## Landing

Landed Dec 28, 2026: remote
bebfe53b2a44770020abd22c6fb371bc966f425c, tree
0f13d2c2456993a9b20a386f7a89289073efba0d verified
local=remote. Whole verify.sh, one run: section 983
all 10 PASS, no FAIL, harness + Android compile
passed (reached native), native 127 expected (NDK
gone).
