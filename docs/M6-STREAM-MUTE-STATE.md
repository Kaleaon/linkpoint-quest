# M6 step 944 — Stream mute state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–943 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone, Bluetooth A2DP. Whether the music
stream is muted at platform level was still
unclaimed: nothing read `AudioManager.isStreamMute`
(surveyed by grep: no `isStreamMute` anywhere in the
shell, tools or docs). While the stream is muted,
world sound and parcel music are silenced by the
platform however healthy every other audio word
reads, and the shell had no word for the cause. It
is distinct from its neighbours: volume (924) is how
loud — a zero there cannot say whether the level was
turned down or the stream was muted, and unmuting
restores the level mute preserved; microphone mute
(939) silences voice going out, this silences sound
coming in; ringer mode and do-not-disturb govern
ringing and notifications; audio mode (940) is who
holds the path; the SCO (941), speakerphone (942)
and A2DP (943) words are routes — a muted stream is
silent on every route.

Scope is `STREAM_MUSIC` only, deliberately: every
sound this shell makes lands there (`USAGE_MEDIA`
and `USAGE_GAME`, step 924; `volumeControlStream`
likewise), and no voice-call stream is used anywhere
in the shell, so also reading `STREAM_VOICE_CALL`
would name a stream nothing here plays on. If a
voice path ever lands on another stream, its mute
earns its own word then.

## Decision

Surface, never gate (pure half in
`quest/audio/StreamMuteState.kt`, beside the A2DP
model whose route answer it is not). The activity
reads `(getSystemService(AUDIO_SERVICE) as?
AudioManager)?.isStreamMute(AudioManager
.STREAM_MUSIC)` once at create (after the Bluetooth
A2DP read, before the first render) and re-reads it
on resume beside the A2DP refresh. No receiver:
`AudioManager` publishes no public stream-mute
broadcast — confirmed in the android-34 jar via
javap, its `ACTION_*` family covers becoming-noisy,
microphone mute, SCO, speakerphone, headset and
HDMI, not stream mute — so a mute taken while
resumed is seen at the next resume, like audio mode
(940). Reading needs no permission, so the manifest
is untouched; *changing* the mute is never done — no
`setStreamMute`, no `adjustStreamVolume`. A refused
read leaves whatever the last read gave (or unknown)
standing. Cold start creates nothing heavy: one
read, no receiver.

The pure model classifies the platform's answer:
true MUTED, false UNMUTED, and null for a refused
read UNKNOWN, never guessed at, never alarmed on,
and not UNMUTED. `isStreamMute(int)`, `STREAM_MUSIC`
(3), `STREAM_VOICE_CALL` (0, not read — see scope
above) and `setStreamMute` / `adjustStreamVolume`
(never called) were confirmed in the android-34 jar
via javap.

The flat status line always names the state beside
Bluetooth A2DP: `Stream mute: muted`, `unmuted`, or
`unknown`.

The in-world loop line speaks only while the stream
is muted (`— STREAM MUTED`), after the Bluetooth
A2DP word. Unmuted and unknown say nothing — the
same rule the network, battery, thermal, power-save,
storage, device-idle, airplane-mode, data-saver,
background-restricted, standby, screen, lock, DND,
ringer, Wi-Fi, microphone, audio-mode, Bluetooth
SCO, speakerphone and Bluetooth A2DP lines follow.

Nothing is gated on the state: audio is never
refused by this word, the circuit is never torn
down, and the shell never sets or clears the mute.
Reporting only, honestly: the mute is the wearer's
and the platform's call, and claiming a response the
shell does not make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 998, 12 checks (10521 total): the
doc, the reads' classification, an unread read
reading unknown and not unmuted, warning only while
muted, the flat word, the loop line speaking only
while muted, the initial read at create after the
Bluetooth A2DP read and before the first render
(with the UNKNOWN-until-read pin), the resume
re-read with no receiver, both status lines carrying
the state, the pure model / no mute-setting ask, a
muted stream warning on its own word while volume
and routes may read fine, and each state on its own
word. The step-923 adjacency pin moved with the new
read (the stream-mute read now stands between the
Bluetooth A2DP read and the first render) and was
updated, and section 998 is chained at the end of
section 997. Targeted compile of the pure model +
section 998 ran 12/12 PASS. Whole verify.sh remains
owed from step 931 (box memory pressure) — do
not claim it.

## First Quest run

At the login form, the flat status reads
`Stream mute: unmuted` beside the Bluetooth A2DP
word — the expected word with the music stream
live. Mute the stream (platform volume controls),
return to Linkpoint: the word should follow
(`muted`, with the in-world loop line gaining its
STREAM MUTED word), and clear to `unmuted` after
unmuting. Confirm Horizon OS exposes the read at
all — unknown forever, or a word that never moves,
is the platform's answer.

## Landing

Remote bd6043cce08a9b933a4b157139068097953b3a68,
tree 775154023da2cb23864ea7009127cd72e6bcb523
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 7b33c54f. UNVERIFIED-ON-DEVICE.
