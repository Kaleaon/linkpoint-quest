# M6 step 945 — Metered network state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–944 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone, Bluetooth A2DP, stream mute. Whether
the active network is metered was still unclaimed:
nothing read `ConnectivityManager.isActiveNetworkMetered`
(surveyed by grep: no `isActiveNetworkMetered`
anywhere in the shell, tools or docs; metered was
only mentioned inside the data-saver and Wi-Fi
docs). On a metered link — a phone hotspot, a
cellular tether — every asset and texture fetch this
shell makes costs the wearer data, and the shell had
no word for that cost. It is distinct from its
neighbours: connectivity (923) is whether a validated
network exists at all; data saver (931) is the
wearer's restraint policy, which can be on over an
unmetered link or off over a metered one; Wi-Fi state
is the radio, and a Wi-Fi link to a hotspot is
exactly the metered case Wi-Fi state cannot name;
airplane mode is no radio at all.

## Decision

Surface, never gate (pure half in
`quest/network/MeteredNetworkState.kt`, beside the
connectivity, data-saver and Wi-Fi models whose
answers it is not). The activity reads
`(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
stream mute read, before the first render) and
re-reads it on resume beside the stream mute
refresh. The read asks `activeNetwork` first and
only then `isActiveNetworkMetered`: with no active
network there is no link whose metering could be
named — the connectivity word already says offline —
so that case classifies unknown rather than letting
a platform default speak for a network that is not
there. No receiver: the only public broadcast in
the family, `CONNECTIVITY_ACTION`, is deprecated
(confirmed in the android-34 jar via javap, beside
`isActiveNetworkMetered()`) and is not a metered
signal, so a network swap while resumed is seen at
the next resume, like audio mode (940). The step-923
default-network callback already fires on capability
changes and could carry this read later; this step
keeps the resume-only shape of its neighbours rather
than widening that callback's job unasked. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared beside `INTERNET`, so the manifest
is untouched and no permission is added; *changing*
network settings is never done. A refused read
leaves whatever the last read gave (or unknown)
standing. Cold start creates nothing heavy: one
read, no receiver.

The pure model classifies the platform's answer:
true METERED, false UNMETERED, and null for a
refused read or no active network UNKNOWN, never
guessed at, never alarmed on, and not UNMETERED.

The flat status line always names the state beside
stream mute: `Metered network: metered`,
`unmetered`, or `unknown`.

The in-world loop line speaks only while the
network is metered (`— METERED NETWORK`), after the
stream mute word. Unmetered and unknown say nothing
— the same rule the network, battery, thermal,
power-save, storage, device-idle, airplane-mode,
data-saver, background-restricted, standby, screen,
lock, DND, ringer, Wi-Fi, microphone, audio-mode,
Bluetooth SCO, speakerphone, Bluetooth A2DP and
stream mute lines follow.

Nothing is gated on the state: no fetch is refused
or throttled by this word, login is never blocked,
the circuit is never torn down, and the shell never
changes network settings. Reporting only, honestly:
restraint on a metered link is data saver's policy
and the wearer's call, and claiming a response the
shell does not make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 999, 12 checks (10533 total): the
doc, the reads' classification, an unread read
reading unknown and not unmetered, warning only
while metered, the flat word, the loop line
speaking only while metered, the initial read at
create after the stream mute read and before the
first render (with the UNKNOWN-until-read pin), the
resume re-read with no receiver, both status lines
carrying the state, the pure model / no
network-changing ask, a metered network warning on
its own word while connectivity and data saver may
read fine, and each state on its own word. The
step-923 adjacency pin moved with the new read (the
metered-network read now stands between the stream
mute read and the first render) and was updated,
and section 999 is chained at the end of section
998. Targeted compile of the pure model + section
999 ran 12/12 PASS. Whole verify.sh remains owed
from step 931 (box memory pressure) — do not claim
it.

## First Quest run

At the login form, the flat status reads
`Metered network: unmetered` beside the stream mute
word — the expected word on home Wi-Fi. Join a phone
hotspot (or mark the network metered in system
settings), return to Linkpoint: the word should
follow (`metered`, with the in-world loop line
gaining its METERED NETWORK word), and clear to
`unmetered` back on an unmetered link. Confirm
Horizon OS exposes the read at all — unknown
forever, or a word that never moves, is the
platform's answer.

## Landing

Remote 9b9bad95f3e4098ec60d5d3f20667e7bc732945d,
tree 65496ae35251da360d4753968a56faa67b867d7e
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 41f4f339. UNVERIFIED-ON-DEVICE.
