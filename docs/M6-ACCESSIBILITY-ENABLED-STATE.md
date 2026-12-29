# M6 step 992 — accessibility enabled state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 991 exhausted the remaining
ConnectivityManager getters except
`getConnectionOwnerUid`, passed over because it
needs socket addresses to interrogate, and named
a new surface as the next survey.
`AccessibilityManager` is unclaimed (surveyed
case-insensitively by grep across app, tools and
docs — no hits; only the media WebView's
View-level accessibility locks from steps
645-648 exist, a different surface). It is its
own surface: whether the platform reports
accessibility enabled for the wearer, which a
viewer shell should be able to name honestly
beside its other platform words.

## Decision

Surface, never gate (pure half in
`quest/accessibility/AccessibilityEnabledState.kt`).
The activity reads once at create (after the
network type-valid read, before the first render)
and re-reads on resume beside it:
`(getSystemService(Context.ACCESSIBILITY_SERVICE)
as? AccessibilityManager)?.isEnabled`. The class
and `isEnabled` date to API 4 (confirmed in
android-34's `api-versions.xml`), below minSdk
29, so no guard, and no listener or receiver is
registered. A false from the platform classifies
DISABLED; a refused read or a missing service
classifies UNKNOWN — never disabled. Reading
needs no permission, so the manifest is
untouched, and which accessibility services run
is never read. The method is confirmed via javap
in android-34 (`boolean isEnabled()`). A refused
read leaves the last state (or unknown) standing.

The pure model classifies the answer whole: true
is ENABLED, false is DISABLED, null is UNKNOWN.

No state earns an in-world note: enabled and
disabled are both ordinary wearer choices. Flat
word only, like the network type-valid word. The
flat status always names the state beside
network type valid: `Accessibility: enabled`,
`disabled`, or `unknown`.

Nothing is gated: no login refused, no
accessibility behaviour changed. Reporting only.
Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1046, 12 checks (11097 total): the
doc, classification of enabled / disabled, unread
reading unknown (never disabled), no state noted,
the flat word, the loop line always empty, the
initial read at create after the network
type-valid read and before the first render, the
resume re-read with no listener, both status
lines, the pure model / platform read, the noted
set, and each state on its own flat word. The
step-923 adjacency pin moved with the new read
(steps 925-992) and section 1046 is chained at the
end of section 1045. Targeted compile of the pure
model + section 1046 ran 12/12 PASS; the activity
read shape was compile-checked against
android.jar. Whole verify.sh remains owed from
step 931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Accessibility: disabled` (or the platform's
answer) beside the network type-valid word,
silent in-world either way. Confirm Horizon OS
reports it at all — unknown forever is the
platform's answer.

## Landing

Landed remote 162d0a66293b97fb22da1e06c74e20607d7de58f
(tree ea7c00d9 verified local=remote).
