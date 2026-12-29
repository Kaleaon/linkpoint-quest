# M6 step 941 — Bluetooth SCO audio state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–940 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode. Whether voice is routed
over a Bluetooth SCO link was still unclaimed:
nothing read `AudioManager.isBluetoothScoOn` or
listened for `ACTION_SCO_AUDIO_STATE_UPDATED`
(surveyed by grep: no Sco / SCO_AUDIO anywhere in
the shell, tools or docs). SCO is the narrowband
voice route a Bluetooth headset takes for calls:
while it holds, world sound and voice degrade to
call quality and the shell had no word for the
cause. It is distinct from its neighbours: audio
mode (940) is who holds the path, microphone mute
(939) is whether voice can leave at all, volume
(924) is how loud; this is which route the voice
takes. The Bluetooth radio state itself was
considered and passed over: querying the adapter
needs the runtime `BLUETOOTH_CONNECT` permission on
Android 12+, and asking for a dangerous permission
just to name the radio is disproportionate — the
controllers are the system's, not this app's.

## Decision

Surface, never gate (pure half in
`quest/audio/BluetoothScoState.kt`, beside the
audio-mode model whose path-holder answer it is
not). The activity reads `(getSystemService
(AUDIO_SERVICE) as? AudioManager)?.isBluetoothScoOn`
once at create (after the audio-mode read, before
the first render), re-reads it on every
`ACTION_SCO_AUDIO_STATE_UPDATED` broadcast and on
resume beside the audio-mode refresh. Each broadcast
re-reads `isBluetoothScoOn` rather than trusting the
intent's state extra. Reading needs no permission,
so the manifest is untouched; *changing* the route
is never done — no `startBluetoothSco`,
`stopBluetoothSco` or `setBluetoothScoOn`. A refused
read leaves whatever the last read gave (or unknown)
standing. Cold start creates nothing heavy: one
read, one receiver.

The pure model classifies the platform's answer:
true ON, false OFF, and null for a refused read
UNKNOWN, never guessed at, never alarmed on, and
not OFF. `isBluetoothScoOn()`,
`ACTION_SCO_AUDIO_STATE_UPDATED` and the
SCO_AUDIO_STATE constants (DISCONNECTED 0,
CONNECTED 1, CONNECTING 2, ERROR -1) were confirmed
in the android-34 jar via javap. `isBluetoothScoOn`
is deprecated in Java (kotlinc warns) but remains
the platform's direct route read; the broadcast
is the live signal either way.

The flat status line always names the state beside
Audio mode: `Bluetooth SCO: on`, `off`, or
`unknown`.

The in-world loop line speaks only while SCO is on
(`— BLUETOOTH SCO ON`), after the audio-mode word.
Off and unknown say nothing — the same rule the
network, battery, thermal, power-save, storage,
device-idle, airplane-mode, data-saver,
background-restricted, standby, screen, lock, DND,
ringer, Wi-Fi, microphone and audio-mode lines
follow.

Nothing is gated on the state: audio is never
refused by this word, the circuit is never torn
down, and the shell never starts or stops SCO.
Reporting only, honestly: the route is the
platform's and the holding app's call, and claiming
a response the shell does not make would be worse
than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 995, 12 checks (10485 total): the
doc, the reads' classification, an unread read
reading unknown and not off, warning only while on,
the flat word, the loop line speaking only while
on, the initial read at create after the audio-mode
read and before the first render (with the
UNKNOWN-until-read pin), the receiver + resume
re-read + unregister, both status lines carrying
the state, the pure model / no route-setting ask,
SCO warning on its own word while the mode may
read normal, and each state on its own word. The
step-923 adjacency pin moved with the new register
(the Bluetooth SCO register now stands between the
audio-mode read and the first render) and was
updated, and section 995 is chained at the end of
section 994. Targeted compile of the pure model +
section 995 ran 12/12 PASS. Whole verify.sh remains
owed from steps 931–940 (box memory pressure) — do
not claim it.

## First Quest run

At the login form, the flat status reads
`Bluetooth SCO: off` beside the Audio mode word —
the expected word with no Bluetooth call route
held. Pair a Bluetooth headset, take a call in
another app, return to Linkpoint: the word should
follow (`on`, with the in-world loop line gaining
its BLUETOOTH SCO word), and clear to `off` after
the call ends. Confirm Horizon OS exposes the read
at all — unknown forever, or a word that never
moves, is the platform's answer.

## Landing

Remote c9f27d1cf3e2fcffcf79b87d9d73bdd5bef97bc0,
tree c5aa4c7ed3bfb3fab441165a1621f6932376cb54
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local d06dc9ad. UNVERIFIED-ON-DEVICE.
