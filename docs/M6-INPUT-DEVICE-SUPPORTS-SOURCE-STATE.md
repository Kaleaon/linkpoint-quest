# M6 step 1037 — Input device supports source state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1036 named `InputDevice.supportsSource` next, with the
input-device virtual word landed. It is unclaimed
(surveyed by grep across the seed — no supportsSource hits in the
shell). Verified in `api-versions.xml` and by `javap` against
android-34: `android/view/InputDevice` `supportsSource(I)Z` dates to
API 21, below minSdk 29, so no guard is needed. The honest shape
enumerates `InputDevice.getDeviceIds()` and, only if that
enumeration is non-empty, asks `getDevice(firstId)` whether it is
supports `SOURCE_ANY` — a device the platform itself just named, never
invented. It is its own word: whether an enumerated input device
answers the supports-source question is something the virtual
word (step 1035) does not say. Like that word, the platform answer
is boolean: both true (it supports some source) and false (it supports
none) are legitimate reported answers, because reported means the
call answered at all. The supports-source value itself is
never stored or shown; the device and the id are likewise never
stored or shown — only whether the call answered, and then only
the flat word, survives the read.

## Decision

Surface, never gate (pure half in
`quest/input/InputDeviceSupportsSourceState.kt`). The activity reads
once at create (after the input-device virtual read,
before the first render) and re-reads on resume beside it:
enumerate device ids and, only on a non-empty enumeration, read
the first device's `supportsSource(SOURCE_ANY)`, checked only for having
answered and discarded. No listener or receiver is registered. An
answered call (either boolean) classifies reported; a refused
read, a null device, or an empty enumeration classifies UNKNOWN —
never absent, because no answer named is not an empty answer.
Reading needs no permission, so the manifest is untouched.

No state earns an in-world note: every answer is an ordinary
platform answer. Flat word only, like the virtual word.
The flat status always names the state beside it:
`Input device supports source: reported` or `unknown`.

Nothing is gated: no login refused, no input behaviour changed.
Reporting only. Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1091, 12 checks (11637 total): the doc,
classification reported, the other named answers (false and null
reading unknown), unread never reading reported, no state noted,
the flat word, the loop line always empty, the initial read at
create after the virtual read and before the first
render, the resume re-read with no listener, both status lines,
the pure model / platform read, and each state on its own flat
word. The step-923 adjacency pin moved with the new read (steps
925-1037) and section 1091 is chained at the end of section 1090.
Targeted compile of the pure model + section 1091 ran 12/12 PASS;
the activity read shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box memory pressure)
— do not claim it.

## First Quest run

At the login form the flat status reads
`Input device supports source: unknown` (or the platform's answer)
beside the virtual word, silent in-world either way.
Confirm what Horizon OS reports — unknown forever is the
platform's answer, named as read and never corrected into the
answer we expected.

## Landing

Local e6056892 landed remote
eefebf1ca769baa89cc3b4530160041aba270163, tree ca92b2d4 verified,
patch 200, head re-read. UNVERIFIED-ON-DEVICE.
