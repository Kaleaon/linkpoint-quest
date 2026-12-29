# M6 step 938 — Wi-Fi radio state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–937 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction, app standby bucket, interactive screen,
keyguard, do-not-disturb, ringer mode. Whether the
Wi-Fi radio itself is enabled was still unclaimed:
nothing read `WifiManager.wifiState` or listened for
`WifiManager.WIFI_STATE_CHANGED_ACTION` (surveyed by
grep: no `wifi` / `WIFI_STATE` anywhere in the shell,
tools or docs). On a Quest the radio is the grid
path — with it disabled, login and the circuit cannot
reach anything, and the shell could only say
"offline" with no word for the cause. It is distinct
from its neighbours: connectivity (923) is whether a
network is up, airplane mode (930) is the master
radio switch, data saver (931) is metered restraint;
this is whether the Wi-Fi radio itself is on, off,
or in transit.

## Decision

Surface, never gate (pure half in
`quest/network/WifiState.kt`, beside the connectivity
model whose network-up answer it is not). The
activity reads `(applicationContext.getSystemService
(WIFI_SERVICE) as? WifiManager)?.wifiState` once at
create (after the ringer register, before the first
render), re-reads it on every
`WIFI_STATE_CHANGED_ACTION` broadcast for the
activity's life, and re-reads it on resume beside
the ringer refresh — the radio can also move in
settings, and no broadcast may reach a backgrounded
activity. The receiver is unregistered in
`onDestroy` beside the ringer receiver — the same
shape as step 937. The broadcast is re-read rather
than trusted as the state, so a missed or reordered
broadcast cannot leave a stale word standing.
Reading `wifiState` needs `ACCESS_WIFI_STATE`, a
normal install-time permission with no runtime
prompt, so it joins the manifest beside
`ACCESS_NETWORK_STATE`; *changing* the radio is
never done — no `CHANGE_WIFI_STATE`, no
`setWifiEnabled`. No SSID, scan result or connection
info is ever read (and no location permission is
asked), so nothing about nearby networks is
collected: the radio state alone. A refused read or
registration leaves whatever the last read gave (or
unknown) standing. Cold start creates nothing heavy:
one read, one receiver.

The pure model classifies the platform's answer: 0
DISABLING, 1 DISABLED, 2 ENABLING, 3 ENABLED, and
null for a refused read, the platform's own UNKNOWN
(4) or any unrecognised value UNKNOWN, never guessed
at, never alarmed on, and not ENABLED. The
constants and `WIFI_STATE_CHANGED_ACTION` were
confirmed in the android-34 jar via javap
(DISABLING 0, DISABLED 1, ENABLING 2, ENABLED 3,
UNKNOWN 4).

The flat status line always names the state beside
Ringer: `Wi-Fi: enabled`, `enabling`, `disabled`,
`disabling`, or `unknown`.

The in-world loop line speaks only while the radio
is not enabled (`— WIFI DISABLED`, `— WIFI
DISABLING`, `— WIFI ENABLING`), after the ringer
word. Enabled and unknown say nothing — the same
rule the network, battery, thermal, power-save,
storage, device-idle, airplane-mode, data-saver,
background-restricted, standby, screen, lock, DND
and ringer lines follow.

Nothing is gated on the state: login is never
refused by this word (the step-923 connectivity
gate keeps its own honest answer), the circuit is
never torn down, and the shell never toggles the
radio. Reporting only, honestly: whether Wi-Fi is
on is the wearer's call, and claiming a response
the shell does not make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 992, 12 checks (10449 total): the
doc, the four reads' classification, an unread /
platform-unknown / unrecognised read reading unknown
and not enabled, warning only while not enabled,
the flat word, the loop line speaking only while
not enabled (each state on its own word), the
initial read at create after the ringer register and
before the first render (with the UNKNOWN-until-read
pin), the state-changed broadcast and resume
re-reading with the receiver unregistered on
destroy, both status lines carrying the state, the
read-only manifest permission / pure model / no
radio-toggling or SSID-scan ask, and a disabled
radio warning on its own word. The step-923
adjacency pin moved with the new register (the Wi-Fi
register now stands between the ringer register and
the first render) and was updated, and section 992
is chained at the end of section 991. Targeted
compile of the pure model + section 992 ran 12/12
PASS. Whole verify.sh remains owed from steps
931–937 (box memory pressure) — do not claim it.

## First Quest run

At the login form, the flat status reads
`Wi-Fi: enabled` beside the Ringer word — the
expected word with the radio on. Turn Wi-Fi off in
Horizon settings: the word should follow
(`disabled`, with the in-world loop line gaining
its Wi-Fi word), pass through `enabling` when
restored, and clear to `enabled`, via the broadcast
or the resume re-read. Confirm Horizon OS exposes
the read at all — unknown forever, or a word that
never moves, is the platform's answer, and whether
Horizon OS gates the read behind more than
ACCESS_WIFI_STATE is part of what this run learns.

## Landing

Remote c9ce849dcaab3f8ce669be4c9250fffb507cbfa7,
tree 61b45a1bb822e968d3e0a8d5f0fb05895afa3b64
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately after patch.
Local ac63c942. UNVERIFIED-ON-DEVICE.
