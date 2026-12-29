# M6 step 946 — VPN state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–945 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode, Wi-Fi radio,
microphone mute, audio mode, Bluetooth SCO,
speakerphone, Bluetooth A2DP, stream mute, metered
network. Whether the active network runs over a VPN
was still unclaimed: nothing read the active
network's capabilities for `TRANSPORT_VPN` (surveyed
by grep: no `VPN`, `Vpn`, `TRANSPORT_VPN` or
`hasTransport` anywhere in the shell, tools or
docs; roaming was also unclaimed but passed over —
a Quest has no cellular radio to roam with, while a
sideloaded VPN is a real configuration). A VPN
tunnel reroutes every grid connection this shell
makes — extra latency, a far exit node, a login
that fails from an unexpected address — and the
shell had no word for the tunnel. It is distinct
from its neighbours: connectivity (923) is whether
a validated network exists at all; metered network
(945) is what the link costs, which a tunnel
neither implies nor removes; Wi-Fi state is the
radio under the tunnel; data saver (931) is
restraint policy.

## Decision

Surface, never gate (pure half in
`quest/network/VpnState.kt`, beside the
connectivity, data-saver, metered-network and
Wi-Fi models whose answers it is not). The activity
reads `(getSystemService(CONNECTIVITY_SERVICE) as?
ConnectivityManager)` once at create (after the
metered network read, before the first render) and
re-reads it on resume beside the metered network
refresh. The read asks `activeNetwork` first, then
`getNetworkCapabilities`, then
`hasTransport(TRANSPORT_VPN)`: with no active
network, or no capabilities for it, there is no
link whose transport could be named — the
connectivity word already says offline — so those
cases classify unknown rather than letting a
platform default speak for a network that is not
there. No receiver: the only public broadcast in
the family, `CONNECTIVITY_ACTION`, is deprecated
(confirmed in the android-34 jar via javap, beside
`NetworkCapabilities.hasTransport(int)`,
`TRANSPORT_VPN` and
`ConnectivityManager.getNetworkCapabilities`) and
is not a VPN signal, so a tunnel raised while
resumed is seen at the next resume, like metered
network (945). The step-923 default-network
callback already fires on capability changes and
could carry this read later; this step keeps the
resume-only shape of its neighbours rather than
widening that callback's job unasked. Reading rides
the `ACCESS_NETWORK_STATE` permission step 923
already declared beside `INTERNET`, so the manifest
is untouched and no permission is added; starting,
stopping or reconfiguring a VPN is never done. A
refused read leaves whatever the last read gave (or
unknown) standing. Cold start creates nothing
heavy: one read, no receiver.

The pure model classifies the platform's answer:
true ACTIVE, false INACTIVE, and null for a
refused read, no active network or missing
capabilities UNKNOWN, never guessed at, never
alarmed on, and not INACTIVE.

The flat status line always names the state beside
metered network: `VPN: active`, `inactive`, or
`unknown`.

The in-world loop line speaks only while a VPN is
active (`— VPN ACTIVE`), after the metered network
word. Inactive and unknown say nothing — the same
rule the network, battery, thermal, power-save,
storage, device-idle, airplane-mode, data-saver,
background-restricted, standby, screen, lock, DND,
ringer, Wi-Fi, microphone, audio-mode, Bluetooth
SCO, speakerphone, Bluetooth A2DP, stream mute and
metered network lines follow.

Nothing is gated on the state: no login is refused
over a tunnel, no fetch is throttled by this word,
the circuit is never torn down, and the shell never
starts, stops or reconfigures a VPN. Reporting
only, honestly: the tunnel is the wearer's choice,
and claiming a response the shell does not make
would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1000, 12 checks (10545 total): the
doc, the reads' classification, an unread read
reading unknown and not inactive, warning only
while active, the flat word, the loop line speaking
only while active, the initial read at create after
the metered network read and before the first
render (with the UNKNOWN-until-read pin), the
resume re-read with no receiver, both status lines
carrying the state, the pure model / no
VPN-changing ask, an active VPN warning on its own
word while connectivity and metered network may
read fine, and each state on its own word. The
step-923 adjacency pin moved with the new read (the
VPN read now stands between the metered-network
read and the first render) and was updated, and
section 1000 is chained at the end of section 999.
Targeted compile of the pure model + section 1000
ran 12/12 PASS. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`VPN: inactive` beside the metered network word —
the expected word with no tunnel up. Raise a VPN
(sideloaded client), return to Linkpoint: the word
should follow (`active`, with the in-world loop
line gaining its VPN ACTIVE word), and clear to
`inactive` once the tunnel drops. Confirm Horizon
OS exposes the transport at all — unknown forever,
or a word that never moves, is the platform's
answer.

## Landing

Remote 5a74583374de1c9cf182ea6e68041eb675ff2724,
tree ae86285c91fe24638ee54302b8270eceb8da86e8
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local 9dc07959. UNVERIFIED-ON-DEVICE.
