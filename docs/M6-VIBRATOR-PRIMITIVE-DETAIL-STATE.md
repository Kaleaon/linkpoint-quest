# M6 step 1012 — Vibrator primitive detail state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1011 named the remaining Vibrator
per-item getters next.
`Vibrator.arePrimitivesSupported` is
unclaimed (surveyed case-insensitively by
grep across the seed, excluding .git — no
hits). Verified with javap against
android-34 and in `api-versions.xml`:
`arePrimitivesSupported([I)[Z` dates to
API 30, above minSdk 29, so the shell
guards the read with `SDK_INT >= 30` and a
platform below that reads unknown. It is
its own word: where step 1008's
`areAllPrimitivesSupported` collapses the
answer to one boolean, this answers per
primitive, so it can distinguish all, some,
or none of the probed set — the partial
case the collapsed word hides. The probed
set is the same five API 30 primitives
(click, tick, quick rise, slow rise, quick
fall); the API 31 additions (thud, spin,
low tick) are not probed. Raw
per-primitive answers and counts are never
stored or shown; only the classified word
is. Nothing is ever vibrated.

## Decision

Surface, never gate (pure half in
`quest/haptics/VibratorPrimitiveDetailState.kt`).
The activity reads once at create (after
the UI contrast read, before the first
render) and re-reads on resume beside it:
`arePrimitivesSupported(...)` on the
vibrator service (class-based
`getSystemService(Vibrator::class.java)`),
guarded to API 30+. No listener or
receiver is registered. An all-true array
classifies all, all-false none, mixed
some; a refused read, a missing service, a
platform below API 30, an empty answer, or
an answer whose length does not match the
probed set classifies UNKNOWN — never
none, because no answer named is not the
none answer, and a partial array is never
classified as if it covered the whole set.
Reading needs no permission (VIBRATE gates
vibrating, not asking), so the manifest is
untouched.

No state earns an in-world note: every
answer is an ordinary platform answer. Flat
word only, like the vibrator primitives
word. The flat status always names the
state beside it: `Vibrator primitive
detail: all`, `some`, `none`, or `unknown`.

Nothing is gated: no login refused, no
haptics behaviour changed. Reporting only.
Shell-owned, no SEAM divergence, no wire
change.

## Verification

Harness section 1066, 12 checks (11337
total): the doc, classification all / the
other named answers, unread / empty /
partial reading unknown, no state noted,
the flat word, the loop line always empty,
the initial read at create after the UI
contrast read and before the first render,
the resume re-read with no listener, both
status lines, the pure model / platform
read, and each state on its own flat word.
The step-923 adjacency pin moved with the
new read (steps 925-1012) and section 1066
is chained at the end of section 1065.
Targeted compile of the pure model +
section 1066 ran 12/12 PASS; the activity
read shape was compile-checked against
android.jar. Whole verify.sh remains owed
from step 931 (box memory pressure) — do
not claim it.

## First Quest run

At the login form the flat status reads
`Vibrator primitive detail: unknown` (or
the platform's answer) beside the UI
contrast word, silent in-world either way.
Confirm what Horizon OS reports — unknown
forever is the platform's answer, named as
read and never corrected into the answer
we expected.

## Landing

Local 614c8d09 landed remote
761968ea43efee537166e2ffeb5bbf4250a1995a,
tree 2f7fceed verified, patch 200, head
re-read. UNVERIFIED-ON-DEVICE.
