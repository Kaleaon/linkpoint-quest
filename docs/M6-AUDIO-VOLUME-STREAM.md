# M6 step 924 — audio volume stream

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 921 named three unclaimed system contracts; 922 took
becoming-noisy, 923 connectivity, this takes the last:
the volume stream. Every sounding surface in the shell
plays on the music stream — parcel streams
(`StreamPlayer`) and object-media decoders
(`AndroidMediaDecoderSource`) carry `USAGE_MEDIA`, the
SoundPool world/preview sounds (`AndroidSoundBackend`)
carry `USAGE_GAME`, and Android routes both usages to
`STREAM_MUSIC`. But nothing ever set the activity's
`volumeControlStream`, so the hardware volume keys kept
the platform-default target (the ring stream): pressing
volume up on the headset or a paired keyboard while
parcel music played could move a stream nothing in the
viewer sounds on. And the wearer had no word of the
system volume at all — headset volume at zero read
exactly like the step-183 sound settings at zero,
though they are different knobs, and only one of them
is in the viewer's panel.

## Decision

One standing claim, made at create and never moved
(pure half in `quest/audio/VolumeStream.kt`):
`volumeControlStream = AudioManager.STREAM_MUSIC`,
sounding or silent, logged in or not — so the level can
be set before login and is always the stream the viewer
will sound on. The pure `volumeStreamForUsage` records
why: `USAGE_MEDIA` and `USAGE_GAME` both route to
`STREAM_MUSIC`; any other usage is a surface this
viewer never plays and answers null rather than a
guessed stream.

The step-183 in-viewer sound/music volumes stay what
they were: per-surface gains under the system stream.
This step adds no second system knob — nothing calls
`setStreamVolume` or `adjustStreamVolume`; the keys
and the Horizon OS volume UI remain the wearer's.

The flat status line names the system volume beside
the network word (`Volume: 60% / muted / unknown`),
read live on each render (`getStreamVolume` /
`getStreamMaxVolume` on `STREAM_MUSIC`). Zero reads
"muted" — the word that explains a silent headset at
the login form. A range that cannot answer (max at or
below zero) or a refused read reads "unknown", never a
guessed percent. The index clamps into the range; a
platform read past either end is dust, not a percent
over 100. The in-world loop line does not carry it:
in-world the wearer has the panel's sound view, and a
standing volume word would bury the lines that matter.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 978, 10 checks (10294 total): the
usage-to-stream routing (media + game to music, other
usages null), the three surfaces carrying those usages,
percent clamp/round, unanswerable range null, the
muted/unknown/percent words, the single claim inside
`onCreate` before the login binding, no other stream
claimed and no `setStreamVolume`, the status line
reading live with unknown on refusal, and no
`adjustStreamVolume` second knob.

## First Quest run

At the login form, press the headset volume keys: the
Horizon OS volume UI moves the media level and the flat
status `Volume:` word follows on the next render.
Turn it to zero: status reads `muted`, parcel music and
world sounds silent though the panel volumes stand;
raise it: both sound again at the panel gains. Confirm
Horizon OS routes the keys to the activity's claimed
stream in flat mode and in VR, and whether its own
volume UI already targets media regardless — if it
does, this claim is the flat/keyboard half and the
status word is the diagnosable half; either way nothing
here fights the OS.

## Landing

Landed Dec 28, 2026: remote
5a031819702a1c6ab6718e8b60c9b6d069610288, tree
5771e9d37428f84484026f20c70c46c04c6d830c verified
local=remote. Whole verify.sh, one run: section 978
all 10 PASS, no FAIL, harness + Android compile passed
(reached native), native 127 expected (NDK gone).
UNVERIFIED-ON-DEVICE.
