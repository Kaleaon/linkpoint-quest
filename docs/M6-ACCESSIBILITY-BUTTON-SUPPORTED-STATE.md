# M6 step 994 — accessibility button supported state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 993 continued the `AccessibilityManager` surface
with `isTouchExplorationEnabled` and named the
remaining getters, `isAccessibilityButtonSupported`
first, as the next candidate. The accessibility
button is unclaimed (surveyed case-insensitively by
grep across app, tools and docs — no hits). It is
its own word: whether the platform reports an
accessibility button supported on this device,
which a viewer shell should be able to name
honestly beside the touch exploration word.

## Decision

Surface, never gate (pure half in
`quest/accessibility/AccessibilityButtonSupportedState.kt`).
The activity reads once at create (after the touch
exploration read, before the first render) and
re-reads on resume beside it:
`AccessibilityManager.isAccessibilityButtonSupported()`.
The method is static and dates to API 27 (confirmed
in android-34's `api-versions.xml`), below minSdk
29, so no guard, no service lookup, and no listener
or receiver is registered. A false from the
platform classifies UNSUPPORTED; a refused read
classifies UNKNOWN — never unsupported. Reading
needs no permission, so the manifest is untouched,
and which accessibility services run is never
read. The method is confirmed via javap in
android-34 (`static boolean
isAccessibilityButtonSupported()`). A refused read
leaves the last state (or unknown) standing.

The pure model classifies the answer whole: true
is SUPPORTED, false is UNSUPPORTED, null is UNKNOWN.

No state earns an in-world note: supported and
unsupported are both ordinary platform answers.
Flat word only, like the touch exploration word.
The flat status always names the state beside
touch exploration: `Accessibility button: supported`,
`unsupported`, or `unknown`.

Nothing is gated: no login refused, no
accessibility behaviour changed. Reporting only.
Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1048, 12 checks (11121 total): the
doc, classification of supported / unsupported,
unread reading unknown (never unsupported), no
state noted, the flat word, the loop line always
empty, the initial read at create after the touch
exploration read and before the first render, the
resume re-read with no listener, both status
lines, the pure model / platform read, the noted
set, and each state on its own flat word. The
step-923 adjacency pin moved with the new read
(steps 925-994) and section 1048 is chained at the
end of section 1047. Targeted compile of the pure
model + section 1048 ran 12/12 PASS; the activity
read shape was compile-checked against
android.jar. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Accessibility button: unsupported` (or the
platform's answer) beside the touch exploration
word, silent in-world either way. Confirm Horizon
OS reports it at all — unknown forever is the
platform's answer.

## Landing

Landed remote bf55412600ff30701bc39e5e5d88e5495bae9a73
(tree 874711ac verified local=remote).
