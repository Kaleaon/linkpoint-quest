# M6 step 1040 — Input device has-keys state

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 1039 named `InputDevice.hasKeys` next, with the
input-device lights-manager word landed. It is unclaimed
(surveyed by grep across the seed — no hasKeys hits in the
shell). Verified in `api-versions.xml` and by `javap` against
android-34: `android/view/InputDevice`
`hasKeys([I)[Z` / `public boolean[] hasKeys(int...);`
since 19, below minSdk 29, so no guard is needed. It takes
keycode varargs, so the survey must pick the honest keycode
to ask about: `KeyEvent.KEYCODE_BUTTON_A` (since API 9 in
api-versions.xml), the primary controller button a Quest
viewer cares about. The question is whether an enumerated
device answers for that button at all, not which answer it
gives — the answer itself is never kept. The honest shape
enumerates `InputDevice.getDeviceIds()` and, only if that
enumeration is non-empty, asks `getDevice(firstId)`
`hasKeys(KEYCODE_BUTTON_A)` — a device the platform itself
just named, never invented. It is its own word: whether an
enumerated input device answers the has-keys question is
something the lights-manager word (step 1039) does not say.
Like that word, the platform answer is an object: a non-null
answer array is a reported answer, while a null array is
unknown, never absent. The answer array itself is never
stored or shown; the device and the id are likewise never
stored or shown — only whether the call answered with an
array, and then only the flat word, survives the read.

## Decision

Surface, never gate (pure half in
`quest/input/InputDeviceHasKeysState.kt`). The activity
reads once at create (after the input-device lights-manager
read, before the first render) and re-reads on resume beside
it: enumerate device ids and, only on a non-empty
enumeration, read the first device's
`hasKeys(KeyEvent.KEYCODE_BUTTON_A)`, checked only for
being non-null and discarded. No listener or receiver is
registered. A non-null array classifies reported; a refused
read, a null device or array, or an empty enumeration
classifies UNKNOWN — never absent, because no array named
is not proof no keys exist. Reading needs no permission, so
the manifest is untouched.

No state earns an in-world note: every answer is an ordinary
platform answer. Flat word only, like the lights-manager
word. The flat status always names the state beside it:
`Input device has keys: reported` or `unknown`.

Nothing is gated: no login refused, no input behaviour
changed. Reporting only. Shell-owned, no SEAM divergence,
no wire change.

## Verification

Harness section 1094, 12 checks (11673 total): the doc,
classification reported, the other named answers (false and
null reading unknown), unread never reading reported, no
state noted, the flat word, the loop line always empty, the
initial read at create after the lights-manager read and
before the first render, the resume re-read with no
listener, both status lines, the pure model / platform read
(keycode pinned), and each state on its own flat word. The
step-923 adjacency pin moved with the new read (steps
925-1040) and section 1094 is chained at the end of section
1093. Targeted compile of the pure model + section 1094 ran
12/12 PASS; the activity read shape was compile-checked
against android.jar. Whole verify.sh remains owed from step
931 (box memory pressure) — do not claim it.

## First Quest run

At the login form the flat status reads
`Input device has keys: unknown` (or the platform's answer)
beside the lights-manager word, silent in-world either way.
Confirm what Horizon OS reports — unknown forever is the
platform's answer, named as read and never corrected into
the answer we expected.

## Landing

Local baaccdc5 landed remote
e534b0d063f5e9f904b8d748c91c4a0bf6189ec6, tree aa94cc4b verified,
patch 200, head re-read. UNVERIFIED-ON-DEVICE.
