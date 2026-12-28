# M6 step 937 — ringer mode state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–936 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb. Whether the ringer mode
lets ring and notification sounds sound, vibrate, or
stay silent was still unclaimed: nothing read
`AudioManager.ringerMode` or listened for
`AudioManager.RINGER_MODE_CHANGED_ACTION` (surveyed
by grep: no `ringerMode` / `RINGER_MODE` anywhere in
the shell, tools or docs). With the ringer silent or
on vibrate, alerts the wearer expects — an IM chime,
a script dialog's sound — never sound, and the shell
had no word for the cause. It is distinct from its
neighbours: volume (924) is how loud, DND (936) is
whether interruptions may sound at all, this is
whether ring/notification sounds sound, vibrate, or
stay silent.

## Decision

Surface, never gate (pure half in
`quest/audio/RingerModeState.kt`, beside the volume
model whose loudness it is not). The activity reads
`(getSystemService(AUDIO_SERVICE) as?
AudioManager)?.ringerMode` once at create (after the
DND register, before the first render), re-reads it
on every `RINGER_MODE_CHANGED_ACTION` broadcast for
the activity's life, and re-reads it on resume
beside the DND refresh — the mode can also move in
settings, and no broadcast may reach a backgrounded
activity. The receiver is unregistered in
`onDestroy` beside the DND receiver — the same shape
as step 936. The broadcast is re-read rather than
trusted as the state, so a missed or reordered
broadcast cannot leave a stale word standing.
Reading `ringerMode` and receiving this broadcast
need no permission — only *setting* the mode is
restricted, which the shell never does — so the
manifest does not change. A refused read or
registration leaves whatever the last read gave (or
unknown) standing. Cold start creates nothing heavy:
one read, one receiver.

The pure model classifies the platform's answer: 0
SILENT, 1 VIBRATE, 2 NORMAL, and null for a refused
read or any unrecognised value UNKNOWN, never
guessed at, never alarmed on, and not NORMAL. The
constants, `getRingerMode()` and
`RINGER_MODE_CHANGED_ACTION` were confirmed in the
android-34 jar via javap.

The flat status line always names the state beside
DND: `Ringer: normal`, `vibrate`, `silent`, or
`unknown`.

The in-world loop line speaks only while the ringer
is silent or on vibrate (`— RINGER SILENT`,
`— RINGER VIBRATE`), after the DND word. Normal and
unknown say nothing — the same rule the network,
battery, thermal, power-save, storage, device-idle,
airplane-mode, data-saver, background-restricted,
standby, screen, lock and DND lines follow.

Nothing is gated on the state: login is never
refused, the circuit is never torn down, and the
shell never sets the mode — no `setRingerMode`.
Reporting only, honestly: whether the ringer sounds
is the wearer's call, and claiming a response the
shell does not make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 991, 12 checks (10437 total): the
doc, the three reads' classification, an unread /
unrecognised read reading unknown and not normal,
warning only while silent/vibrate, the flat word,
the loop line speaking only while silent/vibrate
(each mode on its own word), the initial read at
create after the DND register and before the first
render (with the UNKNOWN-until-read pin), the
mode-changed broadcast and resume re-reading with
the receiver unregistered on destroy, both status
lines carrying the state, no manifest/activity
permission / pure model / mode-setting ask, and a
silent ringer warning on its own word. The step-923
adjacency pin moved with the new register (the
ringer-mode register now stands between the DND
register and the first render) and was updated, and
section 991 is chained at the end of section 990.
Targeted compile of the pure model + section 991
ran 12/12 PASS. Whole verify.sh remains owed from
steps 931–936 (box memory pressure) — do not claim
it.

## First Quest run

At the login form, the flat status reads
`Ringer: normal` beside the DND word — the expected
word with the ringer normal. Set the ringer to
silent / vibrate in Horizon settings if offered:
the word should follow (`silent` / `vibrate`, with
the in-world loop line gaining its ringer word),
and clear to `normal` when restored, via the
broadcast or the resume re-read. Confirm Horizon OS
exposes the read at all — unknown forever, or a
word that never moves, is the platform's answer,
and whether Horizon OS has a ringer-mode surface at
all is part of what this run learns.

## Landing

Remote 925f37c7b275dd67e9d3d4f1a97f5dc9397bc733,
tree 56de733ec7a8ff35295284fa14c9c1744c48f39b
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local c38a9ba0. UNVERIFIED-ON-DEVICE.
