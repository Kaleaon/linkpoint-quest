# M6 step 947 — captive-portal state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–946 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone, Bluetooth A2DP, stream mute, metered
network, VPN. Whether the active network sits behind
a captive portal was still unclaimed: the portal was
named only as a possible cause in the connectivity
(923) and airplane-mode docs, and nothing read the
active network's capabilities for
`NET_CAPABILITY_CAPTIVE_PORTAL` (surveyed by grep). A
captive portal intercepts traffic behind a sign-in
page — hotel, café, airport Wi-Fi — so login and grid
connections fail despite a joined network, and the
shell had no word for the sign-in page standing in
the way. It is distinct from its neighbours:
connectivity (923) is whether a validated network
exists at all (a portal is one reason it may not
validate, but not the only one, and the connectivity
word cannot name it); metered network (945) is what
the link costs; VPN (946) is a tunnel over the link;
Wi-Fi state is the radio; data saver (931) is
restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/CaptivePortalState.kt`, beside the
connectivity, data-saver, metered-network, VPN and
Wi-Fi models whose answers it is not). The activity
reads `(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the VPN
read, before the first render) and re-reads it on
resume beside the VPN refresh. The read asks
`activeNetwork` first, then
`getNetworkCapabilities`, then
`hasCapability(NET_CAPABILITY_CAPTIVE_PORTAL)`: with
no active network, or no capabilities for it, there
is no link whose portal could be named — the
connectivity word already says offline — so those
cases classify unknown rather than letting a
platform default speak for a network that is not
there. No receiver: the only public broadcast in
the family, `CONNECTIVITY_ACTION`, is deprecated
(confirmed in the android-34 jar via javap, beside
`NetworkCapabilities.hasCapability(int)`,
`NET_CAPABILITY_CAPTIVE_PORTAL` and
`ConnectivityManager.getNetworkCapabilities`) and
is not a captive-portal signal, so a portal joined
or cleared while resumed is seen at the next resume,
like VPN (946). The step-923 default-network
callback already fires on capability changes and
could carry this read later; this step keeps the
resume-only shape of its neighbours rather than
widening that callback's job unasked. Reading rides
the `ACCESS_NETWORK_STATE` permission step 923
already declared beside `INTERNET`, so the manifest
is untouched and no permission is added; opening the
portal or its sign-in page, or changing network
settings, is never done. A refused read leaves
whatever the last read gave (or unknown) standing.
Cold start creates nothing heavy: one read, no
receiver.

The pure model classifies the platform's answer:
true PRESENT, false ABSENT, and null for a
refused read, no active network or missing
capabilities UNKNOWN, never guessed at, never
alarmed on, and not ABSENT.

The flat status line always names the state beside
VPN: `Captive portal: present`, `absent`, or
`unknown`.

The in-world loop line speaks only while a portal
is present (`— CAPTIVE PORTAL`), after the VPN
word. Absent and unknown say nothing — the same
rule the network, battery, thermal, power-save,
storage, device-idle, airplane-mode, data-saver,
background-restricted, standby, screen, lock, DND,
ringer, Wi-Fi, microphone, audio-mode, Bluetooth
SCO, speakerphone, Bluetooth A2DP, stream mute,
metered network and VPN lines follow.

Nothing is gated on the state: no login is refused
over a portal, no fetch is throttled by this word,
the circuit is never torn down, and the shell never
opens the portal or its sign-in page or changes
network settings. Reporting only, honestly: signing
in is the wearer's act, in the system's own
surface, and claiming a response the shell does not
make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1001, 12 checks (10557 total): the
doc, the reads' classification, an unread read
reading unknown and not absent, warning only
while present, the flat word, the loop line speaking
only while present, the initial read at create after
the VPN read and before the first render (with the
UNKNOWN-until-read pin), the resume re-read with no
receiver, both status lines carrying the state, the
pure model / no portal-opening ask, a present portal
warning on its own word while connectivity and VPN
may read fine, and each state on its own word. The
step-923 adjacency pin moved with the new read (the
captive-portal read now stands between the VPN read
and the first render) and was updated, and section
1001 is chained at the end of section 1000.
Targeted compile of the pure model + section 1001
ran 12/12 PASS. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Captive portal: absent` beside the VPN word — the
expected word on a plain home network. Join a
network behind a sign-in page (or one the system
flags as a portal), return to Linkpoint: the word
should follow (`present`, with the in-world loop
line gaining its CAPTIVE PORTAL word), and clear to
`absent` once signed in or back on a plain network.
Confirm Horizon OS exposes the capability at all —
unknown forever, or a word that never moves, is the
platform's answer.

## Landing

Remote d904f9bcbe9966739e44d9b77413d28ac9922925,
tree aadd6c3eda117f30f31b84037899b07f1d20d1c2
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 922cda3d. UNVERIFIED-ON-DEVICE.
