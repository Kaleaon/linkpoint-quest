# M6 step 1020 — Vibrator by id state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1019 named
`VibratorManager.getVibrator` next,
with an honesty check first: it
needs an id argument, and no id
may be invented or guessed. It is
unclaimed (surveyed
case-insensitively by grep across
the seed — only `getVibratorIds`
hits). Verified in
`api-versions.xml` and by `javap`
against android-34:
`android/os/VibratorManager` and
`getVibrator(I)Landroid/os/Vibrator;`
date to API 31, above minSdk 29,
so the shell guards the read with
`SDK_INT >= 31` and a platform
below that reads unknown. The
honest shape enumerates
`getVibratorIds()` (step 1018's
read) and, only if that
enumeration is non-empty, asks
for the first enumerated id — an
id the platform itself just
named. It is its own word:
whether the manager hands back
an object for an id it enumerated
is something neither the
enumeration word (step 1018) nor
the default word (step 1019)
says. The object, the id, and
the count are never stored or
shown, and nothing is ever
vibrated through it — only the
flat word survives the read.

## Decision

Surface, never gate (pure half in
`quest/haptics/VibratorByIdState.kt`).
The activity reads once at create
(after the default vibrator read,
before the first render) and
re-reads on resume beside it:
enumerate ids on the
vibrator-manager service
(class-based
`getSystemService(VibratorManager::class.java)`),
guarded to API 31+, and only on
a non-empty enumeration call
`getVibrator(firstId)`, compared
against null and discarded. No
listener or receiver is
registered. A handed-back object
classifies reported; a refused
read, a missing service, a null
answer, an empty enumeration, or
a platform below API 31
classifies UNKNOWN — never
absent, because no answer named
is not an empty answer. Reading
needs no permission (VIBRATE
gates vibrating, not asking), so
the manifest is untouched.

No state earns an in-world note:
every answer is an ordinary
platform answer. Flat word only,
like the default vibrator word.
The flat status always names the
state beside it:
`Vibrator by id: reported` or
`unknown`.

Nothing is gated: no login
refused, no haptics behaviour
changed. Reporting only.
Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1074, 12 checks
(11433 total): the doc,
classification reported, the
other named answers (false and
null reading unknown), unread
never reading reported, no state
noted, the flat word, the loop
line always empty, the initial
read at create after the default
vibrator read and before the
first render, the resume re-read
with no listener, both status
lines, the pure model / platform
read, and each state on its own
flat word. The step-923 adjacency
pin moved with the new read
(steps 925-1020) and section
1074 is chained at the end of
section 1073. Targeted compile
of the pure model + section 1074
ran 12/12 PASS; the activity
read shape was compile-checked
against android.jar. Whole
verify.sh remains owed from step
931 (box memory pressure) — do
not claim it.

## First Quest run

At the login form the flat status
reads `Vibrator by id: unknown`
(or the platform's answer)
beside the default vibrator word,
silent in-world either way.
Confirm what Horizon OS reports —
unknown forever is the platform's
answer, named as read and never
corrected into the answer we
expected.

## Landing

Local 28587906 landed remote
2e989109a5e23fe5b647db39deba4fa752df1fc3,
tree d7c9b43f verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
