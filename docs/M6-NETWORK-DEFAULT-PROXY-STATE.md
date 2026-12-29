# M6 step 982 — network default-proxy state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 981 read whether the device has any network at
all. Surveying on from there, whether a default proxy
is configured was still unread: nothing read
`defaultProxy` (surveyed case-insensitively by grep
across app, tools and docs — property-style reads hide
from getX patterns; step 971 read the active network's
LinkProperties `httpProxy`, a different surface). It
matters beside the all-networks word: a default proxy
is where proxy-aware traffic is steered, so its
presence explains routing a plain direct connection
would not show.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkDefaultProxyState.kt`). The
activity reads ConnectivityManager once at create
(after the all-networks read, before the first render)
and re-reads on resume beside it:
`defaultProxy != null`. Only presence is kept — never
the ProxyInfo object, its host, port, or exclusions;
the object is reduced to a boolean at the read site
and never kept. `getDefaultProxy` arrived in API 23
(confirmed in android-34's `api-versions.xml`,
`since="23"`), below minSdk 29, so no guard is needed
and no callback or receiver is registered. No
connectivity service or a refused read classifies
unknown. Reading rides the `ACCESS_NETWORK_STATE`
permission step 923 already declared, so the manifest
is untouched. The method is confirmed via javap in
android-34 (`ProxyInfo getDefaultProxy()`). A refused
read leaves the last state (or unknown) standing.

The pure model classifies presence alone: true is
PRESENT, false ABSENT, and null UNKNOWN — never read
as absent, never alarmed on.

Neither state earns an in-world note: a configured
proxy is an ordinary network setup and none is the
ordinary direct route, and unknown must not guess.
The flat status always names the state beside network
all: `Network default proxy: present`, `absent`, or
`unknown`.

Nothing is gated: no login refused, no traffic routed
through or around a proxy, no network behaviour
changed. Reporting only. Shell-owned, no SEAM
divergence, no wire change.

## Verification

Harness section 1036, 12 checks (10977 total): the
doc, classification present / absent, unread reading
unknown and not absent, neither state noted, the flat
word, the loop line, the initial read at create after
the all-networks read and before the first render,
the resume re-read with no receiver, both status
lines, the pure model / platform read, present and
absent both silent in-world, and each state on its
own flat word. The step-923 adjacency pin moved with
the new read (steps 925-982) and section 1036 is
chained at the end of section 1035. Targeted compile
of the pure model + section 1036 ran 12/12 PASS; the
activity read shape was compile-checked against
android.jar. Whole verify.sh remains owed from step
931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network default proxy: absent` beside the
all-networks word on an ordinary direct connection,
silent in-world. On a network with a configured
default proxy the word should follow to `present`,
still silent. Confirm Horizon OS reports it at all —
unknown forever is the platform's answer.

## Landing

Landed remote e669826713bb69e1c2179990b977d75c64788775
(tree cea9243b verified local=remote).
