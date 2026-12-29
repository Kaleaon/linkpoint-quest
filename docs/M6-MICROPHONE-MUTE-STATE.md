# M6 step 939 — Microphone mute state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–938 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio.
Whether the platform microphone is muted was still
unclaimed: nothing read `AudioManager.isMicrophoneMute`
or listened for `ACTION_MICROPHONE_MUTE_CHANGED`
(surveyed by grep: no `isMicrophoneMute` /
`ACTION_MICROPHONE_MUTE_CHANGED` anywhere in the
shell, tools or docs). With the microphone muted at
platform level, voice would go nowhere and the shell
had no word for the cause. It is distinct from its
neighbours: volume (924) is how loud, ringer mode
(937) and do-not-disturb (936) are what may sound;
this is whether the wearer's own voice can leave
at all.

## Decision

Surface, never gate (pure half in
`quest/audio/MicrophoneMuteState.kt`, beside the
ringer-mode model whose what-may-sound answer it is
not). The activity reads `(getSystemService
(AUDIO_SERVICE) as? AudioManager)?.isMicrophoneMute`
once at create (after the Wi-Fi register, before the
first render), re-reads it on every
`ACTION_MICROPHONE_MUTE_CHANGED` broadcast for the
activity's life, and re-reads it on resume beside
the Wi-Fi refresh — the mute can also move in
settings, and no broadcast may reach a backgrounded
activity. The receiver is unregistered in
`onDestroy` beside the Wi-Fi receiver — the same
shape as step 938. The broadcast is re-read rather
than trusted as the state, so a missed or reordered
broadcast cannot leave a stale word standing.
Reading needs no permission, so the manifest is
untouched; *changing* the mute is never done — no
`setMicrophoneMute`. A refused read or registration
leaves whatever the last read gave (or unknown)
standing. Cold start creates nothing heavy: one
read, one receiver.

The pure model classifies the platform's answer:
true MUTED, false UNMUTED, and null for a refused
read UNKNOWN, never guessed at, never alarmed on,
and not UNMUTED. `isMicrophoneMute()`,
`ACTION_MICROPHONE_MUTE_CHANGED` and
`setMicrophoneMute` (exists, never called) were
confirmed in the android-34 jar via javap.

The flat status line always names the state beside
Wi-Fi: `Microphone: muted`, `unmuted`, or `unknown`.

The in-world loop line speaks only while muted
(`— MIC MUTED`), after the Wi-Fi word. Unmuted and
unknown say nothing — the same rule the network,
battery, thermal, power-save, storage, device-idle,
airplane-mode, data-saver, background-restricted,
standby, screen, lock, DND, ringer and Wi-Fi lines
follow.

Nothing is gated on the state: voice is never
refused by this word, the circuit is never torn
down, and the shell never toggles the mute.
Reporting only, honestly: whether the microphone
is muted is the wearer's call, and claiming a
response the shell does not make would be worse
than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 993, 12 checks (10461 total): the
doc, the two reads' classification, an unread read
reading unknown and not unmuted, warning only
while muted, the flat word, the loop line speaking
only while muted, the initial read at create after
the Wi-Fi register and before the first render
(with the UNKNOWN-until-read pin), the
mute-changed broadcast and resume re-reading with
the receiver unregistered on destroy, both status
lines carrying the state, the pure model / no
mute-toggling ask, a muted microphone warning on
its own word, and each state on its own word. The
step-923 adjacency pin moved with the new register
(the microphone-mute register now stands between
the Wi-Fi register and the first render) and was
updated, and section 993 is chained at the end of
section 992. Targeted compile of the pure model +
section 993 ran 12/12 PASS. Whole verify.sh
remains owed from steps 931–938 (box memory
pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Microphone: unmuted` beside the Wi-Fi word — the
expected word with the microphone live. Mute the
microphone in Horizon settings: the word should
follow (`muted`, with the in-world loop line
gaining its MIC MUTED word), and clear to
`unmuted` when restored, via the broadcast or the
resume re-read. Confirm Horizon OS exposes the
read at all — unknown forever, or a word that
never moves, is the platform's answer.

## Landing

Remote a68a3866dc577186ac82db02ec275dbd58b30c57,
tree 6b70f53c0cda2b31540fdcbbeeed3a3d308a3b68
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 0a9cf2bc. UNVERIFIED-ON-DEVICE.
