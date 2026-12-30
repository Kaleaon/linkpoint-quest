# M6 step 1036 — Input device virtual state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1035 named `InputDevice.isVirtual` next, with the
input-device external word landed. It is unclaimed
(surveyed by grep across the seed — no InputDevice isVirtual hits in the
shell). Verified in `api-versions.xml` and by `javap` against
android-34: `android/view/InputDevice` `isVirtual()Z` dates to
API 16, below minSdk 29, so no guard is needed. The honest shape
enumerates `InputDevice.getDeviceIds()` and, only if that
enumeration is non-empty, asks `getDevice(firstId)` whether it is
virtual — a device the platform itself just named, never
invented. It is its own word: whether an enumerated input device
answers the virtual question is something the external
word (step 1035) does not say. Like that word, the platform answer
is boolean: both true (the device is virtual) and false (it is
physical) are legitimate reported answers, because reported means the
call answered at all. The virtual value itself is
never stored or shown; the device and the id are likewise never
stored or shown — only whether the call answered, and then only
the flat word, survives the read.

## Decision

Surface, never gate (pure half in
`quest/input/InputDeviceVirtualState.kt`). The activity reads
once at create (after the input-device external read,
before the first render) and re-reads on resume beside it:
enumerate device ids and, only on a non-empty enumeration, read
the first device's `isVirtual()`, checked only for having
answered and discarded. No listener or receiver is registered. An
answered call (either boolean) classifies reported; a refused
read, a null device, or an empty enumeration classifies UNKNOWN —
never absent, because no answer named is not an empty answer.
Reading needs no permission, so the manifest is untouched.

No state earns an in-world note: every answer is an ordinary
platform answer. Flat word only, like the external word.
The flat status always names the state beside it:
`Input device virtual: reported` or `unknown`.

Nothing is gated: no login refused, no input behaviour changed.
Reporting only. Shell-owned, no SEAM divergence, no wire change.

## Verification

Harness section 1090, 12 checks (11625 total): the doc,
classification reported, the other named answers (false and null
reading unknown), unread never reading reported, no state noted,
the flat word, the loop line always empty, the initial read at
create after the external read and before the first
render, the resume re-read with no listener, both status lines,
the pure model / platform read, and each state on its own flat
word. The step-923 adjacency pin moved with the new read (steps
925-1036) and section 1090 is chained at the end of section 1089.
Targeted compile of the pure model + section 1090 ran 12/12 PASS;
the activity read shape was compile-checked against android.jar.
Whole verify.sh remains owed from step 931 (box memory pressure)
— do not claim it.

## First Quest run

At the login form the flat status reads
`Input device virtual: unknown` (or the platform's answer)
beside the external word, silent in-world either way.
Confirm what Horizon OS reports — unknown forever is the
platform's answer, named as read and never corrected into the
answer we expected.

## Landing

Local e6056892 landed remote
eefebf1ca769baa89cc3b4530160041aba270163, tree ca92b2d4 verified,
patch 200, head re-read. UNVERIFIED-ON-DEVICE.
