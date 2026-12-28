# M6 step 933 — app standby bucket state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 921–932 claimed the system contracts around the
session — memory trim, becoming-noisy, connectivity,
volume stream, battery, thermal, power-save, storage,
device idle, airplane mode, data saver, background
restriction. Step 932's read is binary: restricted or
not. The bucket behind it was still unclaimed — nothing
read `UsageStatsManager.getAppStandbyBucket` (surveyed
by grep: `appStandbyBucket` stood only as a negative
pin in the step-932 harness and a docs mention). The
bucket is the granularity the binary hides: exempted,
active, working set, frequent, rare, restricted and
never say how hard the platform defers this app's jobs,
alarms and network access while it is not in the
foreground, so a deferral met after leaving for Horizon
settings carries its degree, not just a yes/no at the
far end. It is distinct from every neighbour: background
restriction (932) is the restricted verdict alone, data
saver (931) is a network policy, doze (929) is the
device sleeping, power-save (927) is a battery policy;
this one grades this app alone and can stand at rare
while all of them read clear.

## Decision

Surface, never gate (pure half in
`quest/power/AppStandbyBucketState.kt`, beside the
background-restricted model whose verdict it grades).
The activity reads
`(getSystemService(USAGE_STATS_SERVICE) as
UsageStatsManager).appStandbyBucket` once at create
(after the background-restricted read, before the first
render) and refreshes it on resume beside that read —
there is no broadcast for the bucket changing; it moves
in settings and with use, and returning re-reads, the
same shape as steps 928/932. Reading this app's own
bucket needs no permission (it is API 28; minSdk is 29;
`PACKAGE_USAGE_STATS` is for other apps' usage), so the
manifest does not change. A refused read leaves whatever
the last read gave (or unknown) standing. Cold start
creates nothing: one read, no receiver.

The pure model classifies the platform's answer: 5
EXEMPTED, 10 ACTIVE, 20 WORKING_SET, 30 FREQUENT, 40
RARE, 45 RESTRICTED, 50 NEVER, and null for a refused
read — or any value this build does not know — UNKNOWN,
never guessed at, never alarmed on, and not ACTIVE.
10/20/30/40/45 are the public `STANDBY_BUCKET_*`
constants confirmed in the android-34 jar via javap,
alongside `getAppStandbyBucket()` itself; 5 and 50 are
platform values the read can return without a public
constant in that jar.

The flat status line always names the state beside
background: `Standby: active`, `working set`,
`frequent`, `rare`, `restricted`, `never`, `exempted`,
or `unknown`.

The in-world loop line speaks only at restricted
(`— STANDBY RESTRICTED`) and never (`— STANDBY NEVER`),
after the background-restricted word. Every milder
bucket and unknown say nothing — the same rule the
network, battery, thermal, power-save, storage,
device-idle, airplane-mode, data-saver and
background-restricted lines follow.

Nothing is gated on the state: login is never refused
(foreground is not what the bucket defers), the circuit
is never torn down, and the shell never asks to be
moved up a bucket — no settings intent, no exemption
request. Reporting only, honestly: the bucket is the
wearer's/platform's call, and claiming a response the
shell does not make would be worse than none.

Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 987, 12 checks (10391 total): the doc,
every bucket value's classification, an unread/other
read reading unknown and not active, warning only
restricted/never, the flat word, the loop line speaking
only restricted/never, the initial read at create after
the background-restricted read and before the first
render (with the UNKNOWN-until-read pin), the resume
refresh beside the background refresh, both status
lines carrying the state, no manifest/activity
permission / pure model / settings-intent ask,
restricted/never warning on their own words, and rare
named yet silent (granularity beyond step 932's
binary). The step-923 adjacency pin moved with the new
read (the standby read now stands between the
background-restricted read and the first render) and
was updated; the step-932 harness's negative
`appStandbyBucket` pin was removed, and section 987 is
chained at the end of section 986. Whole verify.sh was
attempted this run (also owed from steps 931–932) and
OOM-killed in harness compile under box memory
pressure (exit 137), as steps 931–932's attempts were;
targeted compile of the pure model + section 987 ran
12/12 PASS, and the javap confirmation above stands.
Whole-verify remains owed — do not claim it.

## First Quest run

At the login form, the flat status reads
`Standby: active` (or `working set`) beside the
background word — the expected word for a normally-used
app. Restrict the app's background use in Horizon
settings (if Horizon OS exposes the toggle) and return:
the word should read `restricted` on resume and
in-world the loop line gains `STANDBY RESTRICTED`;
lifting the restriction and returning clears both.
Confirm Horizon OS exposes the read at all — unknown
forever, or a word that never moves, is the platform's
answer, and whether Horizon OS grades VR apps into
standby buckets is part of what this run learns.

## Landing

Remote 73b0bf1b9a02d5995f27affe41bb47d6ef5cef0b,
tree 3c8881f2202f0480c5a306c1439ed03129c4b24a
verified local=remote, gate OK, 422 standing,
patch 200, head re-read separately.
