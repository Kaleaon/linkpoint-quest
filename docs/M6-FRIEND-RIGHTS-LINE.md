# M6 step 103 — a friends-rights line on the friends list itself

Dec 8, 2026 (remote f00b357b4ea3c3f68df116485591ea5e94066875). The named later chunk from step 88
(docs/M6-FRIEND-RIGHTS.md): the editor was the only place the
rights showed. Each friends-list row now reads the name with
"(online)" / "(offline)" and the rights we grant that friend
as words — "PYN (online) - SEE ONLINE, SEE ON MAP" — so the
wearer can read what a friend may do with them without opening
the editor.

## What the row shows

The rights are the ones we grant (`rightsGiven`) — what the
friend may do with us: SEE ONLINE / SEE ON MAP / MODIFY
OBJECTS, in bit order, through the step-88 `friendRightsWords`
("NONE" when the set grants nothing, an unnamed bit drawing no
word). The set the friend grants us (`rightsHas`) stays in the
editor's read-only "THEY GRANT US" line — the list is about
what our friends may do with us, not what we may do with
them, and one set per row is all the row has room for. A row
longer than the list area still clips to its prefix, the
existing rule — a long name with all three rights can lose
the tail of the words, never the name or the state.

The row follows the same truth as the editor: the record
follows the ChangeUserRights echo (Low 321), never the send,
so a GrantUserRights whose echo never arrives leaves the row
showing the old rights — the truth as far as the viewer
knows. The login reply seeds the row (the buddy list's
`buddy_rights_given`), and `withAcceptedFriend` seeds a new
friend at SEE ONLINE, the step-80 rule.

## What changed

- `VrFriends.kt`: `FriendRow` carries `rightsGiven`, taken
  from the entry by `listedFriends`; the file's "the list
  itself shows presence, not permissions" paragraph now says
  the opposite, and the `FriendEntry.rightsGiven` docstring
  no longer says "kept, not shown".
- `VrFriendListPanel.kt`: the row text gains " - " +
  `friendRightsWords(row.rightsGiven)` between the state and
  the pending-removal mark, so " (REMOVE?)" still reads last.
  No layout change, no hit-test change — the row is still one
  row, the tap still opens the thread (or arms/confirms the
  removal), and the activity needed no change: its rows already
  come from `listedFriends`.

No new wire, no trunk file changed, so no SEAM entry is owed.

## Verification

Harness section 157 (5 checks, 2240 total): `listedFriends`
carries each friend's granted set onto the row; the row
follows the ChangeUserRights echo for the granted rights; the
render draws the rights (0 / 1 / 7 all differ in pixels); an
unnamed bit draws no word (rights 8 renders exactly like
rights 0); the pending-removal mark still reads after the
rights. Verify: one run, exit 0, "M2 verify OK", first
complete pass.

## Still owed

- First run on a Quest.
- Adding friends from VR (needs the wire + the flat viewer's dialog shape).
- Friend request / offer flows naming the rights they ask for (the step-80 offer doc's later chunk).
- A manual refresh while our own profile is open (the edit band is full — the halves — so it stays a layout decision).
- The group mask on the object inspector (no free band left).

## Next

Unlisted — the friends list now answers presence and
permissions together; the next genuinely workable M6 piece is
the next run's call.
