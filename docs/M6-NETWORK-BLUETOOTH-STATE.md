# M6 step 963 — network Bluetooth-transport state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–962 claimed the system contracts around the
session, through network ethernet (961) and network USB
(962). The public capability words are exhausted apart
from carrier/telephony words and NOT_ROAMING (no cellular
radio on Quest), passed over. Of the transport words,
VPN (946) reads TRANSPORT_VPN, ethernet (961) reads
TRANSPORT_ETHERNET and USB (962) reads TRANSPORT_USB.
TRANSPORT_WIFI stays deliberately passed over: Wi-Fi
presence is the normal Quest state, so noting it
in-world would always speak. Whether the active network
rides Bluetooth was still unclaimed: nothing read
`TRANSPORT_BLUETOOTH` (surveyed by grep; the Bluetooth
mentions in the shell were the SCO (941) and A2DP (943)
audio routes — where voice and music go, not what the
network rides). A Quest tethered over Bluetooth is on a
narrow, high-latency link: region asset, texture and
mesh streaming will crawl, and the shell had no word
naming why. It is distinct from its neighbours:
Bluetooth SCO/A2DP are audio routes; ethernet (961) is a
wired adapter or dock; USB (962) is a tether or gadget;
Wi-Fi radio (938) is whether the radio is enabled;
connectivity (923) is whether a validated network
exists; VPN (946) is the tunnel word; network congested
(949) is an observed condition, not the transport.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkBluetoothState.kt`). The activity
reads ConnectivityManager once at create (after the
network-USB read, before the first render) and re-reads
on resume beside it: `activeNetwork`, then
`getNetworkCapabilities`, then
`hasTransport(TRANSPORT_BLUETOOTH)`. No active network
or no capabilities classify unknown — the connectivity
word already says offline. No receiver:
`CONNECTIVITY_ACTION` is deprecated (confirmed in the
android-34 jar via javap, beside
`NetworkCapabilities.hasTransport(int)`,
`TRANSPORT_BLUETOOTH` = 2 and
`ConnectivityManager.getNetworkCapabilities`) and is not
a Bluetooth signal, so a transport gained or lost while
resumed is seen at the next resume, like network USB
(962). Reading rides the `ACCESS_NETWORK_STATE`
permission step 923 already declared, so the manifest is
untouched. The constant is a compile-time int, so asking
an older runtime is safe: it simply answers absent. A
refused read leaves the last state (or unknown)
standing. One read, no receiver, nothing heavy.

The pure model classifies: true BLUETOOTH, false
NOT_BLUETOOTH, null UNKNOWN — never guessed at, never
alarmed on, and not Bluetooth.

Absence is the normal Wi-Fi state and proves nothing
wrong, so it is silent in-world. Presence is the
warning — a Bluetooth link is narrow enough that
streaming trouble is expected — so the predicate is
named IsWarning and the in-world line speaks only while
present (`— NETWORK BLUETOOTH`, after the network-USB
word). The flat status always names the state beside
network USB: `Network bluetooth: bluetooth`,
`not bluetooth`, or `unknown`.

Nothing is gated: no login refused, no fetch throttled,
no circuit torn down, no reroute asked for, no network
settings changed. Reporting only.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1017, 12 checks (10749 total): the doc,
classification, unread reading unknown and not
Bluetooth, warning only while present, the flat word,
the loop line, the initial read at create after the
network-USB read and before the first render (with the
UNKNOWN-until-read pin), the resume re-read with no
receiver, both status lines, the pure model / no
network-changing ask, absence never reading as a fault,
and each state on its own word. The step-923 adjacency
pin moved with the new read (steps 925-963) and section
1017 is chained at the end of section 1016. Targeted
compile of the pure model + section 1017 ran 12/12
PASS; the activity read shape was compile-checked
against android.jar. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network bluetooth: not bluetooth` beside the
network-USB word — expected on plain Wi-Fi. On a
Bluetooth-tethered Quest the word should follow
(`bluetooth`, with the in-world NETWORK BLUETOOTH
warning) and clear back on Wi-Fi. Confirm Horizon OS
exposes the transport at all — unknown forever, or a
word that never moves, is the platform's answer.

## Landing

Landed remote d388ce39b5dd58f2ebfb306bbb5f9def73809d19
(tree 2d6d2605, verified local=remote), patch 200,
head re-read. UNVERIFIED-ON-DEVICE.
