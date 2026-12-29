# M6 step 986 — network background-data state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 985 read the preferred network type, naming
`getBackgroundDataSetting` as the next candidate.
Surveying it: nothing read it (surveyed
case-insensitively by grep across app, tools and
docs — named only in step 984's doc). It matters
beside the preference word: a disallowed
background-data setting explains stalled background
sync that a routing reading would not show.

## Decision

Surface, never gate (pure half in
`quest/network/NetworkBackgroundDataState.kt`). The
activity reads ConnectivityManager once at create
(after the preference read, before the first
render) and re-reads on resume beside it:
`cm.backgroundDataSetting`. The getter is
deprecated since API 15 (confirmed in android-34's
`api-versions.xml`, `since="3" deprecated="15"`)
but still present and answers a one-shot read,
like step 985's preference; the read site
suppresses the deprecation and no callback or
receiver is registered. No connectivity service or
a refused read classifies unknown — never
disallowed. Reading rides the
`ACCESS_NETWORK_STATE` permission step 923 already
declared, so the manifest is untouched. The method
is confirmed via javap in android-34
(`boolean getBackgroundDataSetting()`). A refused
read leaves the last state (or unknown) standing.

The pure model classifies the boolean whole: true
is ALLOWED, false is DISALLOWED, null is UNKNOWN.

Disallowed earns the in-world note
` — BACKGROUND DATA OFF`: it can starve background
work. Allowed is ordinary and silent; unknown must
not guess. The flat status always names the state
beside network preference: `Network background
data: allowed`, `disallowed`, or `unknown`.

Nothing is gated: no login refused, no network
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1040, 12 checks (11025 total): the
doc, classification of allowed / disallowed,
unread reading unknown (never disallowed), only
disallowed noted, the flat word, the loop line,
the initial read at create after the preference
read and before the first render, the resume
re-read with no receiver, both status lines, the
pure model / platform read, the noted set, and
each state on its own flat word. The step-923
adjacency pin moved with the new read (steps
925-986) and section 1040 is chained at the end of
section 1039. Targeted compile of the pure model
+ section 1040 ran 12/12 PASS; the activity read
shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box
memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Network background data: allowed` (or the
platform's setting) beside the preference word,
silent in-world while allowed. On a headset with
background data disallowed the in-world line
should carry `BACKGROUND DATA OFF`. Confirm
Horizon OS reports it at all — unknown forever is
the platform's answer.

## Landing

Landed remote d4321fe4622334c3f3a0de6b22f4123d98e92e26
(tree ee9e9095 verified local=remote).
