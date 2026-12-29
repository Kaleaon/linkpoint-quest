# M6 step 1004 — location services state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1003 exhausted the CaptioningManager boolean
getters and named a next platform surface survey.
AccessibilityManager's remaining boolean getter,
`isHighContrastTextEnabled`, dates to API 36 —
above verify.sh's android-34 jar pin, so it waits
rather than breaking the whole verify.
`LocationManager.isLocationEnabled` is unclaimed
(surveyed case-insensitively by grep across app,
tools and docs — no hits). Verified with javap
against android-34 and in `api-versions.xml`:
`isLocationEnabled()Z` since API 28, below
minSdk 29, so the read needs no guard. It is its
own word: whether location services are enabled
for the wearer, which a viewer shell should be
able to name honestly beside the call captioning
word. The boolean is the whole surface: no
location, provider or fix is ever read.

## Decision

Surface, never gate (pure half in
`quest/location/LocationServicesState.kt`).
The activity reads once at create (after the
call captioning read, before the first render)
and re-reads on resume beside it:
`isLocationEnabled()` on the location service
(`Context.LOCATION_SERVICE`); no guard is needed
(API 28, below minSdk 29). No listener or
receiver is registered. True classifies ENABLED,
false DISABLED; a refused read or missing
service classifies UNKNOWN — never disabled.
Reading the boolean needs no permission, so the
manifest is untouched. No location, provider or
fix is ever read.

No state earns an in-world note: either answer is
an ordinary platform answer. Flat word only, like
the call captioning word. The flat
status always names the state beside it:
`Location services: enabled`, `disabled`, or
`unknown`.

Nothing is gated: no login refused, no location
behaviour changed. Reporting only. Shell-owned,
no SEAM divergence, no wire change.

## Verification

Harness section 1058, 12 checks (11241 total): the
doc, classification enabled / disabled, unread
reading unknown, no state noted, the flat word,
the loop line always empty, the initial read at
create after the call captioning read
and before the first render, the resume re-read
with no listener, both status lines, the pure
model / platform read, the
noted set, and each state on its own flat word.
The step-923 adjacency pin moved with the new read
(steps 925-1004) and section 1058 is chained at
the end of section 1057. Targeted compile of the
pure model + section 1058 ran 12/12 PASS; the
activity read shape was compile-checked against
android.jar. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Location services: unknown` (or the platform's
answer) beside the call captioning word, silent
in-world either way. Confirm Horizon
OS reports it at all — unknown forever is the
platform's answer.

## Landing

Local 8a29aa01 landed remote
2d305dc7a3698ba5aa2d386be4353cd58ab813dd,
tree 922a606c verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.

## Landing

Local f700e0b5 landed remote
42c6abdf16781e2aca652d001e828bc974bc6944,
tree 6b94ba89 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
