# M6 step 971 — network HTTP-proxy state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 970 claimed private DNS off `LinkProperties`. Whether
the link carries an HTTP proxy was still unread: nothing
called `getHttpProxy` (surveyed by grep across app, tools
and docs; no hits). It matters beside steps 969–970 — a
proxy on the link can send login and caps HTTP through a
middlebox that refuses or rewrites it, while the DNS list
and private DNS both look fine.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkHttpProxyState.kt`). The activity
reads ConnectivityManager once at create (after the
private-DNS read, before the first render) and re-reads on
resume beside it: `activeNetwork`, then
`getLinkProperties`, then `httpProxy != null`. Only the
presence boolean is kept — the `ProxyInfo` host, port and
exclusion list are deliberately never read, shown or
logged. No active network or no link properties classify
unknown. No receiver. Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method is
confirmed via javap in android-34. A refused read leaves
the last state (or unknown) standing.

The pure model classifies the boolean alone: true is
PRESENT, false ABSENT, and null UNKNOWN — never read as
absent, never alarmed on.

Present warns in-world (`— NETWORK HTTP PROXY`, after the
private-DNS word), predicate IsWarning. Absent is ordinary
and silent. The flat status always names the state beside
network private dns: `Network http proxy: http proxy
present`, `no http proxy`, or `unknown`.

Nothing is gated: no login refused, no proxy settings
changed, no traffic routed around one. Reporting only.
Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1025, 12 checks (10845 total): the doc,
classification true / false, unread reading unknown and
not absent, warning only while present, the flat word, the
loop line, the initial read at create after the
private-DNS read and before the first render, the resume
re-read with no receiver, both status lines, the pure model /
presence-only read (host and port never read), absent never
reading as a fault, and each state on its own word. The
step-923 adjacency pin moved with the new read (steps
925-971) and section 1025 is chained at the end of section
1024. Targeted compile of the pure model + section 1025
ran 12/12 PASS; the activity read shape was
compile-checked against android.jar. Whole verify.sh
remains owed from step 931 (box memory pressure) — do not
claim it.

## First Quest run

At the login form the flat status reads
`Network http proxy: no http proxy` beside the
private-DNS word — ordinary on home Wi-Fi. With a proxy
set on the Wi-Fi network in system settings, the word
should follow to present with the in-world NETWORK HTTP
PROXY warning. Confirm Horizon OS reports it at all —
unknown forever is the platform's answer.

## Landing

Landed remote 19a8598406ef18f1a8046ac945328ce4aaa5ee38
(tree f3110fce verified local=remote).
