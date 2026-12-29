# M6 step 942 — Speakerphone audio state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–941 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO. Whether
communication audio is routed to the speakerphone was
still unclaimed: nothing read
`AudioManager.isSpeakerphoneOn` or listened for
`ACTION_SPEAKERPHONE_STATE_CHANGED` (surveyed by grep:
no speakerphone anywhere in the shell, tools or docs).
While speakerphone holds, voice chat plays out loud
where the room can hear it and echo back into the
microphone, and the shell had no word for the cause.
It is distinct from its neighbours: Bluetooth SCO
(941) is the narrowband headset route, audio mode
(940) is who holds the path, microphone mute (939) is
whether voice can leave at all, volume (924) is how
loud; this is whether voice comes out of the speaker
for the room. Music-active and wired-headset were
considered and passed over: `isMusicActive` has no
broadcast and cannot tell this app's own parcel music
from another app's, and the wired-headset plug
broadcast is already the becoming-noisy contract's
territory (step 922).

## Decision

Surface, never gate (pure half in
`quest/audio/SpeakerphoneState.kt`, beside the
Bluetooth SCO model whose route answer it is not).
The activity reads `(getSystemService
(AUDIO_SERVICE) as? AudioManager)?.isSpeakerphoneOn`
once at create (after the Bluetooth SCO register,
before the first render), re-reads it on every
`ACTION_SPEAKERPHONE_STATE_CHANGED` broadcast and on
resume beside the Bluetooth SCO refresh. Each
broadcast re-reads `isSpeakerphoneOn` rather than
trusting any intent extra. Reading needs no
permission, so the manifest is untouched; *changing*
the route is never done — no `setSpeakerphoneOn`. A
refused read leaves whatever the last read gave (or
unknown) standing. Cold start creates nothing heavy:
one read, one receiver.

The pure model classifies the platform's answer:
true ON, false OFF, and null for a refused read
UNKNOWN, never guessed at, never alarmed on, and
not OFF. `isSpeakerphoneOn()`,
`ACTION_SPEAKERPHONE_STATE_CHANGED` and
`setSpeakerphoneOn` (never called) were confirmed
in the android-34 jar via javap. `isSpeakerphoneOn`
is deprecated in Java (kotlinc warns) but remains
the platform's direct route read; the broadcast
is the live signal either way.

The flat status line always names the state beside
Bluetooth SCO: `Speakerphone: on`, `off`, or
`unknown`.

The in-world loop line speaks only while
speakerphone is on (`— SPEAKERPHONE ON`), after the
Bluetooth SCO word. Off and unknown say nothing —
the same rule the network, battery, thermal,
power-save, storage, device-idle, airplane-mode,
data-saver, background-restricted, standby, screen,
lock, DND, ringer, Wi-Fi, microphone, audio-mode and
Bluetooth SCO lines follow.

Nothing is gated on the state: audio is never
refused by this word, the circuit is never torn
down, and the shell never sets speakerphone.
Reporting only, honestly: the route is the
platform's and the holding app's call, and claiming
a response the shell does not make would be worse
than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 996, 12 checks (10497 total): the
doc, the reads' classification, an unread read
reading unknown and not off, warning only while on,
the flat word, the loop line speaking only while
on, the initial read at create after the Bluetooth
SCO register and before the first render (with the
UNKNOWN-until-read pin), the receiver + resume
re-read + unregister, both status lines carrying
the state, the pure model / no route-setting ask,
speakerphone warning on its own word while SCO may
read off, and each state on its own word. The
step-923 adjacency pin moved with the new register
(the speakerphone register now stands between the
Bluetooth SCO register and the first render) and was
updated, and section 996 is chained at the end of
section 995. Targeted compile of the pure model +
section 996 ran 12/12 PASS. Whole verify.sh remains
owed from step 931 (box memory pressure) — do
not claim it.

## First Quest run

At the login form, the flat status reads
`Speakerphone: off` beside the Bluetooth SCO word —
the expected word with no call holding the speaker.
Take a call in another app with speakerphone on,
return to Linkpoint: the word should follow (`on`,
with the in-world loop line gaining its SPEAKERPHONE
word), and clear to `off` after the call ends.
Confirm Horizon OS exposes the read at all — unknown
forever, or a word that never moves, is the
platform's answer.

## Landing

Remote 0c2b78e5ba60fd3fef222b23e494336c8d433ead,
tree fbcb1290f7b782bd6e602ee672c0b272c6c34aa4
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 933c3de9. UNVERIFIED-ON-DEVICE.
