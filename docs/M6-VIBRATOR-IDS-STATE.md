# M6 step 1018 — Vibrator ids state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1017 named
`VibratorManager.getVibratorIds` next.
It is unclaimed (surveyed
case-insensitively by grep across the
seed, excluding .git and build/ — no
hits). Verified in `api-versions.xml`
against android-34:
`android/os/VibratorManager` and its
`getVibratorIds()[I` date to API 31,
above minSdk 29, so the shell guards
the read with `SDK_INT >= 31` and a
platform below that reads unknown. It
answers every vibrator id the platform
enumerates. It is its own word:
whether the platform enumerates none,
one, or several vibrators is something
the single-vibrator id word (step
1017) cannot say. The raw ids are
identifiers, so they are never stored
or shown, and the exact count beyond
one is never shown either — only the
flat bucket word survives the read.
Nothing is ever vibrated.

## Decision

Surface, never gate (pure half in
`quest/haptics/VibratorIdsState.kt`).
The activity reads once at create
(after the vibrator id read, before
the first render) and re-reads on
resume beside it: `getVibratorIds()`
on the vibrator-manager service
(class-based
`getSystemService(VibratorManager::class.java)`),
guarded to API 31+. No listener or
receiver is registered. An empty array
classifies none, one id single, more
than one multiple; a refused read, a
missing service, a platform below
API 31, or a malformed array (a
negative or repeated id, which names
no honest enumeration) classifies
UNKNOWN — never none, because no
answer named is not an empty answer.
Reading needs no permission (VIBRATE
gates vibrating, not asking), so the
manifest is untouched.

No state earns an in-world note: every
answer is an ordinary platform answer.
Flat word only, like the vibrator id
word. The flat status always names
the state beside it:
`Vibrator ids: single`, `none`,
`multiple`, or `unknown`.

Nothing is gated: no login refused, no
haptics behaviour changed. Reporting
only. Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1072, 12 checks (11409
total): the doc, classification
single, the other named answers (empty
reading none, several reading
multiple, a negative or repeated id
reading unknown), unread reading
unknown, no state noted, the flat
word, the loop line always empty, the
initial read at create after the
vibrator id read and before the first
render, the resume re-read with no
listener, both status lines, the pure
model / platform read, and each state
on its own flat word. The step-923
adjacency pin moved with the new read
(steps 925-1018) and section 1072 is
chained at the end of section 1071.
Targeted compile of the pure model +
section 1072 ran 12/12 PASS; the
activity read shape was
compile-checked against android.jar.
Whole verify.sh remains owed from step
931 (box memory pressure) — do not
claim it.

## First Quest run

At the login form the flat status reads
`Vibrator ids: unknown` (or the
platform's answer) beside the vibrator
id word, silent in-world either way.
Confirm what Horizon OS reports —
unknown forever is the platform's
answer, named as read and never
corrected into the answer we expected.

## Landing

Local b8536d30 landed remote
d21f586248f4bca98b5388cb590d8cc9c91560da,
tree c11a2ada verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
