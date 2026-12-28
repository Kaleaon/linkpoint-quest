# M6 step 936 — do-not-disturb (interruption filter) state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–935 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard. Whether do-not-disturb is filtering
interruptions was still unclaimed: nothing read
`NotificationManager.currentInterruptionFilter` or
listened for `ACTION_INTERRUPTION_FILTER_CHANGED`
(surveyed by grep: no `currentInterruptionFilter` /
`INTERRUPTION_FILTER` anywhere in the shell, tools or
docs). With DND on, alerts the wearer expects — an IM
chime, a script dialog's sound — are silenced by the
platform, and the shell had no word for the cause. It
is distinct from its neighbours: volume (924) is how
loud, this is whether interruptions may sound at all;
keyguard (935) is the lock, this filters while
unlocked and in-world.

## Decision

Surface, never gate (pure half in
`quest/power/DoNotDisturbState.kt`, beside the
keyguard model whose lock state it is not). The
activity reads `(getSystemService(NOTIFICATION_SERVICE)
as? NotificationManager)?.currentInterruptionFilter`
once at create (after the keyguard register, before
the first render), re-reads it on every
`ACTION_INTERRUPTION_FILTER_CHANGED` broadcast for the
activity's life, and re-reads it on resume beside the
keyguard refresh — the filter can also move in
settings on a schedule, and no broadcast may reach a
backgrounded activity. The receiver is unregistered
in `onDestroy` beside the keyguard receiver — the
same shape as step 935. The broadcast is re-read
rather than trusted as the state, so a missed or
reordered broadcast cannot leave a stale word
standing. Reading `currentInterruptionFilter` (API 23;
minSdk is 29) and receiving this broadcast need no
permission — only *setting* the filter needs policy
access, which the shell never asks for — so the
manifest does not change. A refused read or
registration leaves whatever the last read gave (or
unknown) standing. Cold start creates nothing heavy:
one read, one receiver.

The pure model classifies the platform's answer: 1
ALL, 2 PRIORITY, 3 NONE, 4 ALARMS, and null for a
refused read, the platform's own UNKNOWN (0), or any
unrecognised value UNKNOWN, never guessed at, never
alarmed on, and not ALL. The constants,
`getCurrentInterruptionFilter()` and
`ACTION_INTERRUPTION_FILTER_CHANGED` were confirmed
in the android-34 jar via javap.

The flat status line always names the state beside
lock: `DND: off`, `priority`, `on`, `alarms only`,
or `unknown`.

The in-world loop line speaks only while a filter is
actually filtering (`— DO NOT DISTURB` for total
silence, `— DND PRIORITY`, `— DND ALARMS ONLY`),
after the lock word. Off and unknown say nothing —
the same rule the network, battery, thermal,
power-save, storage, device-idle, airplane-mode,
data-saver, background-restricted, standby, screen
and lock lines follow.

Nothing is gated on the state: login is never
refused, the circuit is never torn down, and the
shell never sets the filter — no
`setInterruptionFilter`, no notification-policy
access ask. Reporting only, honestly: whether DND is
on is the wearer's call, and claiming a response the
shell does not make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 990, 12 checks (10425 total): the
doc, the four reads' classification, an unread /
platform-unknown / unrecognised read reading unknown
and not off, warning only while filtering, the flat
word, the loop line speaking only while filtering
(each filter on its own word), the initial read at
create after the keyguard register and before the
first render (with the UNKNOWN-until-read pin), the
filter-changed broadcast and resume re-reading with
the receiver unregistered on destroy, both status
lines carrying the state, no manifest/activity
permission / pure model / filter-setting ask, and a
filtering state warning on its own word. The step-923
adjacency pin moved with the new register (the DND
register now stands between the keyguard register and
the first render) and was updated, and section 990 is
chained at the end of section 989. Targeted compile
of the pure model + section 990 ran 12/12 PASS.
Whole verify.sh remains owed from steps 931–935 (box
memory pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads `DND: off`
beside the lock word — the expected word with DND
off. Turn DND on in Horizon settings (each mode if
offered): the word should follow (`on` / `priority` /
`alarms only`, with the in-world loop line gaining
its DND word), and clear to `off` when DND is turned
off, via the broadcast or the resume re-read. Confirm
Horizon OS exposes the read at all — unknown forever,
or a word that never moves, is the platform's
answer, and whether Horizon OS has a DND surface at
all is part of what this run learns.

## Landing

Remote 030220506920c1b8f488524dd07fb600cdf946af,
tree d6813d7fc956091d1f608b48cd3758caa493b7c9
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local b139393d. UNVERIFIED-ON-DEVICE.
