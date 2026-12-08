# M6 step 133 — carry null-id people from VR

Dec 8, 2026 (remote 5d1f8ec2402c28a749bb4b01cb9ace2ff9a2dec8). The named later chunk from step 132
(docs/M6-GROUP-BLANK-NAMES.md): "The people decode
keeps its null-id skip still: the people search drops
null-id people (`if (aid != NULL_UUID)`). Carrying those
is the last of the four — a separate later chunk, needing
its own display label and its own un-sendable-action rule
the way this step's UNNAMED / NO GROUP ID pair works
here." The vendored `DirPeopleReply` decode dropped any
hit whose agent id was the zero UUID. The shell now
carries every hit the grid answers with, in the grid's
order: a person the grid answered without an id still
stands in the answer — and the friend-add flow refuses
to offer to them, naming "NO PERSON ID" on the friends
list, instead of sending a friendship offer to the zero
UUID.

One honesty note, because the groups step could point
at no base decode and this one can: linkpoint-base reads
`List(n) { PeopleHit(...) }` with no skip (base-seed
`Messages.kt`, checked Dec 8, 2026) — the carry is the
base's shape, and the skip was the trunk's divergence.
A blank-named person needs no carry: the people decode
never skipped on the name — first + last name read
verbatim, blank included — so a blank-named hit was
already carried, and its `fullName` reads as the first
name alone (the step-104 rule).

## How the carry works

The decode (`app/linkpoint/core/net/Messages.kt`) drops
its guard — the `if (aid != NULL_UUID)` around the
append — and carries every hit in the grid's order. The
trunk port is the same divergence class as the step-16
port (the android trunk's decode skips null-id hits, so
this file diverges from the trunk pin by that carry
until a trunk re-vendor brings it in); docs/SEAM.md
records the new blob
`34501a8373a1648310db11b075ad1db644983043`.

A carried hit with no id needs an offer rule, not a
name to draw under. The by-name friend-add flow never
lists hits — it takes the first hit whose full name
equals the typed name and offers at once — so there is
no row to label "UNNAMED", and the display label for a
null-id person is the refusal line itself. The
pure-Kotlin `exactPeopleMatch`
(`app/linkpoint/quest/xr/VrFriendAdd.kt`) now skips
null-id hits: the first hit with a real id wins, and a
name carried only by null-id hits matches nothing. The
pure-Kotlin `exactPeopleMatchHasNoId` says whether the
name matched only null-id hits, and the reply
(`FriendAddReply`) carries that flag across to the frame
tick, which names it "NO PERSON ID"
(`FRIEND_ADD_STATUS_NO_PERSON_ID`) instead of "NO
MATCH" — the place / group "NO PLACE ID" / "NO GROUP
ID" refusal idiom. A name the grid answered with nobody
behind it reads as answered-with-no-id, not as
unanswered, so the wearer stops retyping a name the
grid already gave.

The same hole is closed at the other resolution path.
`friendAddCachedId` ignores a zero-UUID entry in the
display-name cache: a name the cache carries under no
id is not a person, so the search decides instead. The
cache keys come from GetDisplayNames lookups of real
ids and cannot hold the zero UUID today — the guard
closes the class, not a live hole — but without it a
poisoned cache entry would offer straight to the zero
UUID, past the search path's skip. No resolution path
in the shell now offers to the zero UUID.

## What is NOT here

- Two null-id people sharing one name: both hits carry
  the name and neither matches, so the tick names "NO
  PERSON ID" either way — no mis-offer, only the shared
  refusal. Two blank-named people never collide: the
  match keys on the name, and a blank name never
  matches (the step-104 rule).
- A null-id hit's online flag still reads: the decode
  carries it, but nothing in the shell displays a people
  search's online state — the by-name flow offers or
  refuses on the name alone.
- First run on a Quest.

## Files

- `app/src/main/kotlin/app/linkpoint/core/net/Messages.kt`
- `app/src/main/kotlin/app/linkpoint/quest/xr/VrFriendAdd.kt`
- `app/src/main/kotlin/app/linkpoint/quest/QuestVrActivity.kt`
- `tools/ProbeHarness.kt`: section 187 (7 checks) + the
  section-158 decode check now pinning the carry + the
  feed Messages blob pin + the new imports.
- `docs/SEAM.md`: the Messages entry.
- `hidden_files/verify.sh`: the step-133 header note.

## Verification

Harness section 187 (7 checks, harness 2585 total): the
model (`exactPeopleMatch` skipping a null-id hit for
the first real-id hit with the name, returning null
when the only exact-name hit is null-id, never offering
however the null-id name is cased;
`exactPeopleMatchHasNoId` true only when every
exact-name hit is null-id; `friendAddCachedId`
ignoring a zero-UUID entry, and resolving the real id
beside one; the "NO PERSON ID" status line;
`FriendAddReply` defaulting `matchHasNoId` false and
carrying it when set); the wire (the section-158 decode
check now pinning the carry: three hits in, three hits
out, the zero-UUID "Ghost Resident" carried in the
middle). The Android compile + NDK compile + host
probes + M2 verify ride `verify.sh`, as usual. First
run on a Quest is still owed.

## Still owed

- First run on a Quest.
- The four directory decodes now all carry the grid's
  whole answer — places, events, groups, people.

## Next

Unlisted — the people search now carries the grid's
whole answer, named or not; the next genuinely workable
M6 piece is the next run's call.
