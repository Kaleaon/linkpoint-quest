# M6 step 943 — Bluetooth A2DP audio state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–942 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone. Whether media audio is routed over
Bluetooth A2DP was still unclaimed: nothing read
`AudioManager.isBluetoothA2dpOn` (surveyed by grep: no
A2DP anywhere in the shell, tools or docs). While A2DP
holds, world sound and parcel music play into paired
Bluetooth headphones or a speaker instead of the
headset speakers, with Bluetooth latency, and the shell
had no word for the cause. It is distinct from its
neighbours: Bluetooth SCO (941) is the narrowband
voice route, speakerphone (942) is voice out loud for
the room, audio mode (940) is who holds the path,
volume (924) is how loud; this is where media audio
goes. Sensor-privacy was considered and passed over:
its read is not public API in the android-34 jar, only
the toggle-support probe is, so claiming it would need
a hidden-API reach the shell does not make.

## Decision

Surface, never gate (pure half in
`quest/audio/BluetoothA2dpState.kt`, beside the
speakerphone model whose route answer it is not).
The activity reads `(getSystemService
(AUDIO_SERVICE) as? AudioManager)?.isBluetoothA2dpOn`
once at create (after the speakerphone register,
before the first render) and re-reads it on resume
beside the speakerphone refresh. No receiver: the
A2DP profile broadcast family
(`BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED`)
sits behind the runtime `BLUETOOTH_CONNECT`
permission on modern Android — the same
disproportion step 941 passed the Bluetooth radio
over — so a route taken while resumed is seen at
the next resume, like audio mode (940). Reading
needs no permission, so the manifest is untouched;
*changing* the route is never done — no
`setBluetoothA2dpOn`. A refused read leaves whatever
the last read gave (or unknown) standing. Cold start
creates nothing heavy: one read, no receiver.

The pure model classifies the platform's answer:
true ON, false OFF, and null for a refused read
UNKNOWN, never guessed at, never alarmed on, and
not OFF. `isBluetoothA2dpOn()`,
`ROUTE_BLUETOOTH_A2DP` (16) and
`setBluetoothA2dpOn` (never called) were confirmed
in the android-34 jar via javap.
`isBluetoothA2dpOn` is deprecated in Java (kotlinc
warns) but remains the platform's direct route
read, the same standing as its SCO and speakerphone
neighbours.

The flat status line always names the state beside
Speakerphone: `Bluetooth A2DP: on`, `off`, or
`unknown`.

The in-world loop line speaks only while A2DP is on
(`— BLUETOOTH A2DP ON`), after the speakerphone
word. Off and unknown say nothing — the same rule
the network, battery, thermal, power-save, storage,
device-idle, airplane-mode, data-saver,
background-restricted, standby, screen, lock, DND,
ringer, Wi-Fi, microphone, audio-mode, Bluetooth SCO
and speakerphone lines follow.

Nothing is gated on the state: audio is never
refused by this word, the circuit is never torn
down, and the shell never sets the A2DP route.
Reporting only, honestly: the route is the
platform's and the paired device's call, and
claiming a response the shell does not make would
be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 997, 12 checks (10509 total): the
doc, the reads' classification, an unread read
reading unknown and not off, warning only while on,
the flat word, the loop line speaking only while
on, the initial read at create after the
speakerphone register and before the first render
(with the UNKNOWN-until-read pin), the resume
re-read with no receiver, both status lines
carrying the state, the pure model / no
route-setting ask, A2DP warning on its own word
while speakerphone may read off, and each state on
its own word. The step-923 adjacency pin moved with
the new read (the A2DP read now stands between the
speakerphone register and the first render) and was
updated, and section 997 is chained at the end of
section 996. Targeted compile of the pure model +
section 997 ran 12/12 PASS. Whole verify.sh remains
owed from step 931 (box memory pressure) — do
not claim it.

## First Quest run

At the login form, the flat status reads
`Bluetooth A2DP: off` beside the Speakerphone word —
the expected word with no Bluetooth media device
holding the route. Pair Bluetooth headphones, play
media so A2DP takes the route, return to Linkpoint:
the word should follow (`on`, with the in-world loop
line gaining its BLUETOOTH A2DP word), and clear to
`off` after disconnecting. Confirm Horizon OS
exposes the read at all — unknown forever, or a word
that never moves, is the platform's answer.

## Landing

Remote 23d06861943dca955ac7951605d3111690286c3c,
tree 51c55aa2c20d1b63b27032ccfcc498d48429735f
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local afc785d3. UNVERIFIED-ON-DEVICE.
