# M6 step 964 — network Wi-Fi Aware-transport state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–963 claimed the system contracts around the
session, through network USB (962) and network Bluetooth
(963). Of the transport words, VPN (946) reads
TRANSPORT_VPN, ethernet (961) reads TRANSPORT_ETHERNET,
USB (962) reads TRANSPORT_USB and Bluetooth (963) reads
TRANSPORT_BLUETOOTH. TRANSPORT_WIFI stays deliberately
passed over: Wi-Fi presence is the normal Quest state,
so noting it in-world would always speak. Whether the
active network rides Wi-Fi Aware was still unclaimed:
nothing read `TRANSPORT_WIFI_AWARE` (surveyed by grep;
the Wi-Fi mentions in the shell were the radio state
(938) and the `NET_CAPABILITY_WIFI_P2P` capability word,
neither of which asks what transport the active network
rides). Wi-Fi Aware (NAN) is a peer link between nearby
devices, not an infrastructure connection: if it is the
active network there is ordinarily no route to the
internet or the grid over it, so login and streaming
would fail with no word naming why. It is distinct from
its neighbours: Wi-Fi radio (938) is whether the radio
is enabled; the WIFI_P2P capability word is a capability
of the network, noted rather than warned on; ethernet
(961) is a wired adapter or dock; USB (962) is a tether
or gadget; Bluetooth (963) is a narrow tether;
connectivity (923) is whether a validated network
exists; VPN (946) is the tunnel word; network congested
(949) is an observed condition, not the transport.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkWifiAwareState.kt`). The activity
reads ConnectivityManager once at create (after the
network-Bluetooth read, before the first render) and
re-reads on resume beside it: `activeNetwork`, then
`getNetworkCapabilities`, then
`hasTransport(TRANSPORT_WIFI_AWARE)`. No active network
or no capabilities classify unknown — the connectivity
word already says offline. No receiver:
`CONNECTIVITY_ACTION` is deprecated and is not a Wi-Fi
Aware signal, so a transport gained or lost while
resumed is seen at the next resume, like network
Bluetooth (963). Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The constant is
a compile-time int (`TRANSPORT_WIFI_AWARE` = 5 in
android-34, confirmed via javap beside
`NetworkCapabilities.hasTransport(int)`), so asking an
older runtime is safe: it simply answers absent. A
refused read leaves the last state (or unknown)
standing. One read, no receiver, nothing heavy.

The pure model classifies: true WIFI_AWARE, false
NOT_WIFI_AWARE, null UNKNOWN — never guessed at, never
alarmed on, and not Wi-Fi Aware.

Absence is the normal Wi-Fi state and proves nothing
wrong, so it is silent in-world. Presence is the
warning, not merely noted: unlike the WIFI_P2P
capability word, this asks about the active network's
own transport, and a peer link in that seat ordinarily
has no internet route to the grid — so the predicate is
named IsWarning and the in-world line speaks only while
present (`— NETWORK WIFI AWARE`, after the
network-Bluetooth word). The flat status always names
the state beside network Bluetooth:
`Network wifi aware: wifi aware`, `not wifi aware`, or
`unknown`.

Nothing is gated: no login refused, no fetch throttled,
no circuit torn down, no reroute asked for, no network
settings changed. Reporting only.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1018, 12 checks (10761 total): the doc,
classification, unread reading unknown and not Wi-Fi
Aware, warning only while present, the flat word, the
loop line, the initial read at create after the
network-Bluetooth read and before the first render
(with the UNKNOWN-until-read pin), the resume re-read
with no receiver, both status lines, the pure model /
no network-changing ask, absence never reading as a
fault, and each state on its own word. The step-923
adjacency pin moved with the new read (steps 925-964)
and section 1018 is chained at the end of section 1017.
Targeted compile of the pure model + section 1018 ran
12/12 PASS; the activity read shape was compile-checked
against android.jar. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network wifi aware: not wifi aware` beside the
network-Bluetooth word — expected on plain Wi-Fi. On a
Quest whose active network is a Wi-Fi Aware peer link
the word should follow (`wifi aware`, with the in-world
NETWORK WIFI AWARE warning) and clear back on Wi-Fi.
Confirm Horizon OS exposes the transport at all —
unknown forever, or a word that never moves, is the
platform's answer.

## Landing

Landed remote 8d16720c777121b1647ff19fe20354f83e6d86f9
(tree 1d06b5fb, verified local=remote), patch 200,
head re-read. UNVERIFIED-ON-DEVICE.
