# M6 step 956 — network temporarily-not-metered state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–955 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone, Bluetooth A2DP, stream mute, metered
network, VPN, captive portal, network suspended,
network congested, network restricted, network
trusted, network foreground, network internet,
network not-VPN, network not-metered. Whether the
platform says the active network is temporarily not
metered was still unclaimed: nothing read the active
network's capabilities for
`NET_CAPABILITY_TEMPORARILY_NOT_METERED` (surveyed by
grep; no TEMPORARILY_NOT_METERED,
TemporarilyNotMetered or temporarily-not-metered
anywhere in the shell, tools or docs). The capability
marks a network that is normally metered but is, for
now, not charging against a meter — a grace window
the platform affirms — and the shell had no word for
it.
It is distinct from its neighbours: network
not-metered (955) is the standing not-metered
affirmation, a different capability read side by side
(the not-VPN step 954 set that precedent against the
VPN transport, and 955 against metered network);
metered network (945) is the `isActiveNetworkMetered`
read; connectivity (923) is whether a validated
network exists at all; VPN (946) and network not-VPN
(954) are the tunnel words; captive portal (947) is a
sign-in page intercepting traffic; network suspended
(948) is traffic stalled outright; network congested
(949) is traffic delayed by congestion; network
restricted (950) is a network not available for
general use; network trusted (951) is whether the
platform vouches for the link; network foreground
(952) is foreground availability; network internet
(953) is internet access; Wi-Fi state is the radio;
data saver (931) is restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkTemporarilyNotMeteredState.kt`,
beside the connectivity, data-saver, metered-network,
VPN, captive-portal, network-suspended,
network-congested, network-restricted, network-trusted,
network-foreground, network-internet, network-not-VPN,
network-not-metered and Wi-Fi models whose answers it
is not). The activity reads
`(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
network-not-metered read, before the first render) and
re-reads it on resume beside the network-not-metered
refresh. The read asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasCapability(NET_CAPABILITY_TEMPORARILY_NOT_METERED)`.
With no active network, or no capabilities for it,
there is no link whose grace window could be named —
the connectivity word already says offline — so those
cases classify unknown rather than letting a platform
default speak for a network that is not there. No
receiver: the only public broadcast in the family,
`CONNECTIVITY_ACTION`, is deprecated (confirmed in the
android-34 jar via javap, beside
`NetworkCapabilities.hasCapability(int)`,
`NET_CAPABILITY_TEMPORARILY_NOT_METERED` = 25 and
`ConnectivityManager.getNetworkCapabilities`) and is
not a temporarily-not-metered signal, so a grace
window gained or lost while resumed is seen at the
next resume, like network not-metered (955). The
step-923 default-network callback already fires on
capability changes and could carry this read later;
this step keeps the resume-only shape of its
neighbours rather than widening that callback's job
unasked. Reading rides the `ACCESS_NETWORK_STATE`
permission step 923 already declared beside `INTERNET`,
so the manifest is untouched and no permission is
added; changing network settings is never done. A
refused read leaves whatever the last read gave (or
unknown) standing. Cold start creates nothing heavy:
one read, no receiver.

The pure model classifies the platform's answer: true
(TEMPORARILY_NOT_METERED capability present — the
platform affirms a not-metered grace window)
TEMPORARILY_NOT_METERED, false
NOT_TEMPORARILY_NOT_METERED, and null for a refused
read, no active network or missing capabilities
UNKNOWN, never guessed at, never alarmed on, and not
TEMPORARILY_NOT_METERED.

The honest shape differs from the warning steps, and
the difference is deliberate: absence of this
capability is the normal state of almost every
network, and it does not prove the network is metered
— that verdict belongs to NOT_METERED (955), whose
absence does mean metered. Warning on absence here
would cry wolf on every plain home network and would
claim a metered verdict this signal cannot make. So
absence is silent in-world, and the in-world line
speaks only while the capability is present, as a
positive note. The pure model's noted predicate is
named for that (IsNoted, not IsWarning) so no later
reader mistakes it for an alarm.

The flat status line always names the state beside
network not metered:
`Network temporarily not metered: temporarily not metered`,
`not temporarily not metered`, or `unknown`.

The in-world loop line speaks only while a grace
window is present (`— NETWORK TEMPORARILY NOT
METERED`), after the network-not-metered word.
Not-temporarily-not-metered and unknown say nothing —
absence is ordinary, and silence is the honest word
for it.

Nothing is gated on the state: no login is refused
over the grace window, no fetch is throttled or
unthrottled by this word, the circuit is never torn
down, the shell never spends the grace window on its
own say-so, and it never changes network settings.
Reporting only, honestly: claiming a response the
shell does not make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1010, 12 checks (10665 total): the
doc, the reads' classification, an unread read reading
unknown and not temporarily-not-metered, noted only
while present, the flat word, the loop line noting
only a present grace window, the initial read at
create after the network-not-metered read and before
the first render (with the UNKNOWN-until-read pin),
the resume re-read with no receiver, both status lines
carrying the state, the pure model / no
network-changing ask, absence never reading as
metered (step 955's verdict, not this signal's), and
each state on its own word. The step-923 adjacency
pin moved with the new read (the
network-temporarily-not-metered read now stands
between the network-not-metered read and the first
render) and was updated, and section 1010 is chained
at the end of section 1009. Targeted compile of the
pure model + section 1010 ran 12/12 PASS. Whole
verify.sh remains owed from step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Network temporarily not metered: not temporarily not metered`
beside the network-not-metered word — the expected
word on a plain home network, where no grace window
exists because nothing is metered in the first place.
On a normally-metered link inside a platform grace
window, the word should follow
(`temporarily not metered`, with the in-world loop
line gaining its NETWORK TEMPORARILY NOT METERED
note), and clear once the window ends or the headset
returns to an ordinary link. Confirm Horizon OS
exposes the capability at all — unknown forever, or a
word that never moves, is the platform's answer.

## Landing

Remote e9da49aaa85d9d582e10d19a06f2e38a4bfe6361,
tree d6eaa292973743883b6abe56a49a4654e5f86ce3
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 609067be. UNVERIFIED-ON-DEVICE.
