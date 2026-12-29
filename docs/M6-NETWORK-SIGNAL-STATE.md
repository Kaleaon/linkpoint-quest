# M6 step 967 — network signal-strength state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 965–966 claimed the active network's estimated
first-hop downstream and upstream bandwidths. The radio
strength behind them was still unread: nothing called
`getSignalStrength` (surveyed by grep across app, tools
and docs; no hits). Bandwidth estimates can look adequate
while the wearer stands at the edge of coverage, where
the link drops and renegotiates; a weak signal names
that fragility directly. Distinct from downstream /
upstream (965/966, estimates) and network congested
(949, an observed condition).

## Decision

Surface, never gate (pure half in
`quest/network/NetworkSignalState.kt`). The activity
reads ConnectivityManager once at create (after the
network-upstream read, before the first render) and
re-reads on resume beside it: `activeNetwork`, then
`getNetworkCapabilities`, then `signalStrength`. No
active network or no capabilities classify unknown.
No receiver: `CONNECTIVITY_ACTION` is deprecated and
is not a signal signal. Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method and
its `SIGNAL_STRENGTH_UNSPECIFIED` sentinel are confirmed
via javap in android-34. A refused read leaves the last
state (or unknown) standing.

The pure model classifies against the shell's own weak
line (`NETWORK_SIGNAL_WEAK_DBM` = -75 dBm, not a
platform constant): a plausible reading below it is
WEAK, at or above it NOT_WEAK, and null, the
unspecified sentinel (Integer.MIN_VALUE), any
non-negative figure and any figure below -150 dBm are
UNKNOWN — never read as weak, never alarmed on.

The figure is never shown as a number. An adequate
reading is ordinary and silent in-world. A plainly weak
reading warns (`— NETWORK WEAK SIGNAL`, after the
network-upstream word), predicate IsWarning. The flat
status always names the state beside network upstream:
`Network signal: weak signal`, `signal ok`, or
`unknown`.

Nothing is gated: no login refused, no send throttled,
no reroute asked for, no network settings changed.
Reporting only. Shell-owned, no SEAM divergence, no
wire change.

## Verification

Harness section 1021, 12 checks (10797 total): the doc,
classification at and below the weak line, unread /
sentinel / implausible figures reading unknown and not
weak, warning only while weak, the flat word, the loop
line, the initial read at create after the
network-upstream read and before the first render, the
resume re-read with no receiver, both status lines, the
pure model / no network-changing ask, adequate never
reading as a fault, and each state on its own word. The
step-923 adjacency pin moved with the new read (steps
925-967) and section 1021 is chained at the end of
section 1020. Targeted compile of the pure model +
section 1021 ran 12/12 PASS; the activity read shape was
compile-checked against android.jar. Whole verify.sh
remains owed from step 931 (box memory pressure) — do
not claim it.

## First Quest run

At the login form the flat status reads
`Network signal: signal ok` beside the network-upstream
word — expected near the access point. At coverage's
edge the word should follow (`weak signal`, with the
in-world NETWORK WEAK SIGNAL warning) and clear back
nearer in. Confirm Horizon OS reports a usable figure
at all — unknown forever is the platform's answer.

## Landing

Landed remote 96339ed9c8717965b683f4b74a796f16c91d48bc (local b98ea58a), tree 2dabf96d verified local=remote, gate OK, patch 200. UNVERIFIED-ON-DEVICE.
