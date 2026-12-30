# M6 step 1017 — Vibrator id state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1016 named `Vibrator.getId` next
(seen in javap / api-versions.xml).
`Vibrator.getId` is unclaimed
(surveyed case-insensitively by grep
across the seed, excluding .git and
build/ — no haptics claim). Verified
with javap against android-34 and in
`api-versions.xml`: `getId()I` dates
to API 31, above minSdk 29, so the
shell guards the read with
`SDK_INT >= 31` and a platform below
that reads unknown. It answers the
vibrator's platform id as an int. It
is its own word: whether the platform
identifies this vibrator is something
no earlier vibrator word can say. The
raw id is an identifier, so it is
never stored or shown — only the flat
word survives the read. Nothing is
ever vibrated.

## Decision

Surface, never gate (pure half in
`quest/haptics/VibratorIdState.kt`).
The activity reads once at create
(after the vibrator resonant
frequency read, before the first
render) and re-reads on resume beside
it: `getId()` on the vibrator service
(class-based
`getSystemService(Vibrator::class.java)`),
guarded to API 31+. No listener or
receiver is registered. A
non-negative id (zero is the ordinary
default vibrator) classifies
reported; a refused read, a missing
service, a platform below API 31, or
a negative id (which names no
vibrator) classifies UNKNOWN — never
reported, because no answer named is
not a reported answer. Reading needs
no permission (VIBRATE gates
vibrating, not asking), so the
manifest is untouched.

No state earns an in-world note: every
answer is an ordinary platform answer.
Flat word only, like the vibrator
resonant frequency word. The flat
status always names the state beside
it: `Vibrator id: reported` or
`unknown`.

Nothing is gated: no login refused, no
haptics behaviour changed. Reporting
only. Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1071, 12 checks (11397
total): the doc, classification
reported, the other named answers
(negative reading unknown, zero
reading reported), unread reading
unknown, no state noted, the flat
word, the loop line always empty, the
initial read at create after the
vibrator resonant frequency read and
before the first render, the resume
re-read with no listener, both status
lines, the pure model / platform read,
and each state on its own flat word.
The step-923 adjacency pin moved with
the new read (steps 925-1017) and
section 1071 is chained at the end of
section 1070. Targeted compile of the
pure model + section 1071 ran 12/12
PASS; the activity read shape was
compile-checked against android.jar.
Whole verify.sh remains owed from step
931 (box memory pressure) — do not
claim it.

## First Quest run

At the login form the flat status reads
`Vibrator id: unknown` (or the
platform's answer) beside the vibrator
resonant frequency word, silent
in-world either way. Confirm what
Horizon OS reports — unknown forever is
the platform's answer, named as read
and never corrected into the answer we
expected.

## Landing

Local 87b7bb89 landed remote
7984a7a07bbfaf6b4c3669d3ff1a2195338623fd,
tree 6c972aa4 verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
