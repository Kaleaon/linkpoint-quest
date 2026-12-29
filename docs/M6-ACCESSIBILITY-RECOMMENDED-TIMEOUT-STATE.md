# M6 step 995 — accessibility recommended timeout state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 994 continued the `AccessibilityManager` surface
with `isAccessibilityButtonSupported` and named the
remaining getters, `getRecommendedTimeoutMillis`
first, as the next candidate. The recommended
timeout is unclaimed (surveyed case-insensitively by
grep across app, tools and docs — no hits). It is
its own word: whether the platform recommends a
longer timeout for controls than the shell's nominal
original, which a viewer shell should be able to
name honestly beside the accessibility button word.

## Decision

Surface, never gate (pure half in
`quest/accessibility/AccessibilityRecommendedTimeoutState.kt`).
The activity reads once at create (after the
accessibility button read, before the first render)
and re-reads on resume beside it:
`getRecommendedTimeoutMillis(3000, FLAG_CONTENT_CONTROLS)`
on the accessibility service, the nominal original
held as a pure constant. The method and the
`FLAG_CONTENT_CONTROLS` flag (value 4; icons 1, text
2) date to API 29 (confirmed in android-34's
`api-versions.xml`), equal to minSdk 29, so no
guard, and no listener or receiver is registered.
An answer equal to the original classifies
UNCHANGED; above it, EXTENDED; a refused read,
missing service, or implausible answer below the
original classifies UNKNOWN — never unchanged.
Reading needs no permission, so the manifest is
untouched, and which accessibility services run is
never read. The method is confirmed via javap in
android-34 (`int getRecommendedTimeoutMillis(int,
int)`). A refused read leaves the last state (or
unknown) standing. The figure itself is never shown
as a number.

The pure model classifies the answer whole: equal
is UNCHANGED, above is EXTENDED, null or below is
UNKNOWN.

No state earns an in-world note: extended and
unchanged are both ordinary platform answers.
Flat word only, like the accessibility button word.
The flat status always names the state beside the
accessibility button: `Recommended timeout: extended`,
`unchanged`, or `unknown`.

Nothing is gated: no login refused, no
accessibility behaviour changed. Reporting only.
Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1049, 12 checks (11133 total): the
doc, classification of extended / unchanged,
unread reading unknown (never unchanged, below the
original likewise), no state noted, the flat word,
the loop line always empty, the initial read at
create after the accessibility button read and
before the first render, the resume re-read with no
listener, both status lines, the pure model /
platform read, the noted set, and each state on its
own flat word. The step-923 adjacency pin moved
with the new read (steps 925-995) and section 1049
is chained at the end of section 1048. Targeted
compile of the pure model + section 1049 ran 12/12
PASS; the activity read shape was compile-checked
against android.jar. Whole verify.sh remains owed
from step 931 (box memory pressure) — do not claim
it.

## First Quest run

At the login form the flat status reads
`Recommended timeout: unchanged` (or the platform's
answer) beside the accessibility button word,
silent in-world either way. Confirm Horizon OS
reports it at all — unknown forever is the
platform's answer.

## Landing

Landed remote 00f0c6b6fb9bc4b0669854c6a95ec819a0c01a9e
(tree fc257d8f verified local=remote; ref patched
Dec 29 after the GitHub rate limit cleared).
