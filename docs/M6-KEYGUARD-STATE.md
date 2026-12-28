# M6 step 935 — keyguard (device lock) state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–934 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen.
Whether the keyguard is locked was still unclaimed:
nothing read `KeyguardManager.isKeyguardLocked` or
listened for `ACTION_USER_PRESENT` (surveyed by grep:
no `isKeyguardLocked` / `isDeviceLocked` /
`KeyguardManager` / `ACTION_USER_PRESENT` anywhere in
the shell, tools or docs). On a headset with a lock
pattern / PIN, waking to a locked keyguard leaves the
session behind the lock with input going nowhere, and
the shell had no word for the cause. It is distinct
from its nearest neighbour: interactive (934) says the
display is on — a locked headset reads screen on and
lock locked at once, and unlocking moves this word
without moving that one.

## Decision

Surface, never gate (pure half in
`quest/power/KeyguardState.kt`, beside the interactive
model whose display state it is not). The activity
reads `(getSystemService(KEYGUARD_SERVICE) as?
KeyguardManager)?.isKeyguardLocked` once at create
(after the interactive register, before the first
render), re-reads it on every `ACTION_USER_PRESENT`
(unlock) and `ACTION_SCREEN_OFF` (the lock usually
engages as the screen blanks) broadcast for the
activity's life, and re-reads it on resume beside the
storage / background / standby refreshes — the lock
can also move in settings, and no broadcast announces
that. The receiver is unregistered in `onDestroy`
beside the interactive receiver — the same shape as
step 934. The broadcasts are re-read rather than
trusted as the state, so a missed or reordered
broadcast cannot leave a stale word standing. Reading
`isKeyguardLocked` (API 16; minSdk is 29) and
receiving these broadcasts need no permission, so the
manifest does not change. A refused read or
registration leaves whatever the last read gave (or
unknown) standing. Cold start creates nothing heavy:
one read, one receiver.

The pure model classifies the platform's answer: true
LOCKED, false UNLOCKED, and null for a refused read
UNKNOWN, never guessed at, never alarmed on, and not
UNLOCKED. `isKeyguardLocked()`, the
`ACTION_USER_PRESENT` constant and `KEYGUARD_SERVICE`
were confirmed in the android-34 jar via javap.

The flat status line always names the state beside
screen: `Lock: unlocked`, `locked`, or `unknown`.

The in-world loop line speaks only while locked
(`— DEVICE LOCKED`), after the screen word. Unlocked
and unknown say nothing — the same rule the network,
battery, thermal, power-save, storage, device-idle,
airplane-mode, data-saver, background-restricted,
standby and screen lines follow.

Nothing is gated on the state: login is never refused,
the circuit is never torn down, and the shell never
asks to dismiss or show over the lock — no
`requestDismissKeyguard`, no show-when-locked flag.
Reporting only, honestly: whether the device locks is
the wearer's/platform's call, and claiming a response
the shell does not make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 989, 11 checks (10413 total): the doc,
both reads' classification, an unread read reading
unknown and not unlocked, warning only locked, the
flat word, the loop line speaking only locked, the
initial read at create after the interactive register
and before the first render (with the
UNKNOWN-until-read pin), the USER_PRESENT broadcast
and resume re-reading with the receiver unregistered
on destroy, both status lines carrying the state, no
manifest/activity permission / pure model / dismiss
ask, and locked warning on its own word. The step-923
adjacency pin moved with the new register (the
keyguard register now stands between the interactive
register and the first render) and was updated, and
section 989 is chained at the end of section 988.
Targeted compile of the pure model + section 989 ran
11/11 PASS. Whole verify.sh remains owed from steps
931–934 (box memory pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Lock: unlocked` beside the screen word — the expected
word with no lock set or the headset already unlocked.
Set a lock pattern / PIN in Horizon settings, blank
the headset and wake it: the word should read `locked`
while the keyguard stands (with the in-world loop line
gaining `DEVICE LOCKED` if the panel is visible at
all), and clear to `unlocked` after unlocking, via the
USER_PRESENT broadcast or the resume re-read. Confirm
Horizon OS exposes the read at all — unknown forever,
or a word that never moves, is the platform's answer,
and whether Horizon OS locks the keyguard on proximity
blanking is part of what this run learns.

## Landing

Remote `06d5461a418267b98801f75a84bcb094457f898e`
(tree `63b1522f712297792aa1b0bb30a6595af9ae0257`,
verified local=remote, gate OK, 422 standing on
ref-create, patch 200, head re-read separately after
the patch). Local `ef5238ad`. UNVERIFIED-ON-DEVICE.
