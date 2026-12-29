# M6 step 940 — Audio mode state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–939 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute. Which audio mode the platform is in
was still unclaimed: nothing read `AudioManager.mode`
(surveyed by grep: no `getMode` / `MODE_IN_CALL` /
`MODE_IN_COMMUNICATION` anywhere in the shell, tools
or docs). When another app or a call holds the audio
path in a communication or call mode, routing and
levels change under the session and the shell had no
word for the cause. It is distinct from its
neighbours: volume (924) is how loud, ringer mode
(937) and do-not-disturb (936) are what may sound,
microphone mute (939) is whether the wearer's voice
can leave at all; this is who holds the audio path
and in what shape.

## Decision

Surface, never gate (pure half in
`quest/audio/AudioModeState.kt`, beside the
microphone-mute model whose voice-leaving answer it
is not). The activity reads `(getSystemService
(AUDIO_SERVICE) as? AudioManager)?.mode` once at
create (after the microphone-mute register, before
the first render) and re-reads it on resume beside
the microphone-mute refresh. There is no
mode-changed broadcast to listen for, so there is
no receiver: a mode taken while backgrounded is
caught on the way back in, and a mode taken while
the activity is already resumed is not seen until
the next resume — stated plainly rather than
polled. Reading needs no permission, so the
manifest is untouched; *changing* the mode is never
done — no `setMode`. A refused read leaves whatever
the last read gave (or unknown) standing. Cold
start creates nothing heavy: one read, no receiver.

The pure model classifies the platform's answer:
0 NORMAL, 1 RINGTONE, 2 IN_CALL, 3
IN_COMMUNICATION, 4 CALL_SCREENING, 5 CALL_REDIRECT,
6 COMMUNICATION_REDIRECT, and null for a refused
read — like -1 MODE_CURRENT, -2 MODE_INVALID and
any other value — UNKNOWN, never guessed at, never
alarmed on, and not NORMAL. The constants, `getMode()`
and `setMode` (exists, never called) were confirmed
in the android-34 jar via javap.

The flat status line always names the state beside
Microphone: `Audio mode: normal`, `ringtone`,
`in call`, `in communication`, `call screening`,
`call redirect`, `communication redirect`, or
`unknown`.

The in-world loop line speaks only while the mode
is not normal (`— AUDIO RINGTONE`, `— AUDIO IN
CALL`, `— AUDIO IN COMMUNICATION`, `— AUDIO CALL
SCREENING`, `— AUDIO CALL REDIRECT`, `— AUDIO
COMMUNICATION REDIRECT`), after the microphone word.
Normal and unknown say nothing — the same rule the
network, battery, thermal, power-save, storage,
device-idle, airplane-mode, data-saver,
background-restricted, standby, screen, lock, DND,
ringer, Wi-Fi and microphone lines follow.

Nothing is gated on the state: audio is never
refused by this word, the circuit is never torn
down, and the shell never sets the mode. Reporting
only, honestly: the mode is the platform's and the
holding app's call, and claiming a response the
shell does not make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 994, 12 checks (10473 total): the
doc, the seven reads' classification, an unread read
(and -1 / -2 / 7) reading unknown and not normal,
warning only while not normal, the flat word, the
loop line speaking only while not normal, the
initial read at create after the microphone-mute
register and before the first render (with the
UNKNOWN-until-read pin), the resume re-read with no
receiver, both status lines carrying the state, the
pure model / no mode-setting ask, a communication
call warning on its own word, and each state on its
own word. The step-923 adjacency pin moved with the
new read (the audio-mode read now stands between
the microphone-mute register and the first render)
and was updated, and section 994 is chained at the
end of section 993. Targeted compile of the pure
model + section 994 ran 12/12 PASS. Whole verify.sh
remains owed from steps 931–939 (box memory
pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Audio mode: normal` beside the Microphone word —
the expected word with no call holding the path.
Take a call in another app, return to Linkpoint:
the word should follow (`in communication`, with
the in-world loop line gaining its AUDIO word), and
clear to `normal` after the call ends and the
activity resumes again. Confirm Horizon OS exposes
the read at all — unknown forever, or a word that
never moves, is the platform's answer.

## Landing

Remote 2bf8a03b2ca586069441f9624388dc0dbf2f7ca8,
tree 1d7c940462a0f0242b7a2417e9ef427cd8589960
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 58ef8e43. UNVERIFIED-ON-DEVICE.
