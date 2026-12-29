# M6 step 962 — network USB-transport state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–961 claimed the system contracts around the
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
network not-VPN, network not-metered, network
temporarily-not-metered, network Wi-Fi P2P, network
prioritize latency, network prioritize bandwidth,
network local network, network ethernet. The public
capability words are exhausted: claimed public
capabilities already include CAPTIVE_PORTAL,
FOREGROUND, INTERNET, LOCAL_NETWORK, NOT_CONGESTED,
NOT_METERED, NOT_RESTRICTED, NOT_SUSPENDED, NOT_VPN,
PRIORITIZE_BANDWIDTH, PRIORITIZE_LATENCY,
TEMPORARILY_NOT_METERED, TRUSTED, VALIDATED and
WIFI_P2P, and the remaining unclaimed public
capabilities are carrier/telephony words
(CBS/DUN/EIMS/ENTERPRISE/FOTA/HEAD_UNIT/IA/IMS/MCX/
MMS/MMTEL/RCS/SUPL/XCAP) and NOT_ROAMING (no cellular
radio on Quest) — passed over. Of the transport
words, VPN (946) reads TRANSPORT_VPN and network
ethernet (961) reads TRANSPORT_ETHERNET.
TRANSPORT_WIFI is deliberately passed over this
step: Wi-Fi presence is the normal Quest state, so
noting it in-world would always speak and say
nothing. Whether the active network rides USB was
still unclaimed: nothing read the active network's
capabilities for `TRANSPORT_USB` (surveyed by grep;
the only USB mentions in the shell, tools or docs
were export docs). A Quest whose active network
arrives over USB — USB tethering from a host, or a
USB network gadget — is on an unusual link worth
naming: it can explain tether latency, a
host-imposed data cap, or a link that vanishes when
the cable does, and the shell had no word for the
session riding it.
It is distinct from its neighbours: network ethernet
(961) is a wired adapter or dock, not a USB tether
or gadget; Wi-Fi radio (938) is whether the radio
itself is enabled, not what the active network
rides; connectivity (923) is whether a validated
network exists at all; VPN (946) and network
not-VPN (954) are the tunnel words; network local
network (960) is a local-network-only scope; network
congested (949) is traffic delayed by congestion, an
observed condition; network suspended (948) is
traffic stalled outright; network restricted (950)
is a network not available for general use; network
trusted (951) is whether the platform vouches for
the link; network foreground (952) is foreground
availability; network internet (953) is internet
access; network not-metered (955) and
temporarily-not-metered (956) are the metering
words; network Wi-Fi P2P (957) is a direct peer
link; network prioritize latency (958) and network
prioritize bandwidth (959) are the priority
affirmations; data saver (931) is restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkUsbState.kt`,
beside the connectivity, data-saver, metered-network,
VPN, captive-portal, network-suspended,
network-congested, network-restricted,
network-trusted, network-foreground,
network-internet, network-not-VPN,
network-not-metered, network-temporarily-not-metered,
network-Wi-Fi-P2P, network-prioritize-latency,
network-prioritize-bandwidth,
network-local-network, network-ethernet and
Wi-Fi models whose answers it
is not). The activity reads
`(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
network-ethernet read, before the first
render) and re-reads it on resume beside the
network-ethernet refresh. The read asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasTransport(TRANSPORT_USB)`.
With no active network, or no capabilities for it,
there is no link whose transport could be named — the
connectivity word already says offline — so those
cases classify unknown rather than letting a
platform default speak for a network that is not
there. No receiver: the only public broadcast in the
family, `CONNECTIVITY_ACTION`, is deprecated
(confirmed in the android-34 jar via javap, beside
`NetworkCapabilities.hasTransport(int)`,
`TRANSPORT_USB` = 8 and
`ConnectivityManager.getNetworkCapabilities`) and is
not a USB signal, so the transport
gained or lost while resumed is seen at the next
resume, like network ethernet (961). The step-923
default-network callback already fires on capability
changes and could carry this read later; this step
keeps the resume-only shape of its neighbours rather
than widening that callback's job unasked. Reading
rides the `ACCESS_NETWORK_STATE` permission step 923
already declared beside `INTERNET`, so the manifest
is untouched and no permission is added; changing
network settings is never done, and the platform is
never asked to reroute anything. The constant is
a compile-time int, so asking a runtime older than
the transport is safe: it simply answers absent. A
refused read leaves whatever the last read gave (or
unknown) standing. Cold start creates nothing heavy:
one read, no receiver.

The pure model classifies the platform's answer:
true (TRANSPORT_USB present — the
platform affirms the link rides USB)
USB, false NOT_USB,
and null for a refused read, no active network or
missing capabilities UNKNOWN, never guessed at,
never alarmed on, and not USB.

The honest shape matches steps 956–961, and the
difference from the warning steps is deliberate:
absence of this transport is the normal
Wi-Fi state of almost every Quest session, and
it proves nothing wrong. Warning on absence here would cry
wolf on every plain Wi-Fi session. So absence is
silent in-world, and the in-world line speaks only
while the transport is present, as a positive note.
The pure model's noted predicate is named for that
(IsNoted, not IsWarning) so no later reader mistakes
it for an alarm.

The flat status line always names the state beside
network ethernet:
`Network usb: usb`,
`not usb`, or `unknown`.

The in-world loop line speaks only while a
USB-riding link is present
(`— NETWORK USB`), after the
network-ethernet word. Not-usb and
unknown say nothing — absence is ordinary, and
silence is the honest word for it.

Nothing is gated on the state: no login is refused
over a network without the transport, no fetch is
throttled by this word, the circuit is never torn
down, the shell never asks the platform to
reroute traffic on its own say-so, and it never
changes network settings. Reporting only, honestly:
claiming a response the shell does not make would be
worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1016, 12 checks (10737 total): the
doc, the reads' classification, an unread read
reading unknown and not USB, noted
only while present, the flat word, the loop line
noting only a present USB transport, the
initial read at create after the
network-ethernet read and before the first render (with the
UNKNOWN-until-read pin), the resume re-read with no
receiver, both status lines carrying the state, the
pure model / no network-changing ask, absence never
reading as a fault, and each state on its own word.
The step-923 adjacency pin moved with the new read
(the network-USB read now stands
between the network-ethernet read and
the first
render) and was updated, and section 1016 is chained
at the end of section 1015. Targeted compile of the
pure model + section 1016 ran 12/12 PASS. Whole
verify.sh remains owed from step 931 (box memory
pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Network usb: not usb`
beside the network-ethernet word — the
expected word on a plain Wi-Fi session. On a
USB-tethered Quest (or one whose active network
Horizon OS exposes as a USB transport), the word
should follow
(`usb`, with the in-world loop line
gaining its NETWORK USB note), and
clear once the headset returns to Wi-Fi.
Confirm Horizon OS exposes the transport at all —
unknown forever, or a word that never moves, is the
platform's answer.

## Landing

Local 3c1a1441 landed remote deab90cf, tree
d06426f9 verified local=remote, patch 200, head
re-read separately. UNVERIFIED-ON-DEVICE.
