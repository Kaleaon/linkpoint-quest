# M6 step 525 — search / event panel secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–524 redacted the login,
capture, keyboard, conversation,
stored-log, script-dialog, friendship,
teleport, inventory-offer, group
notice / invite, group / classified,
membership, title, group-search,
profile, search, notes, notecard,
inventory, landmark, teleport-history,
saved-account, radar, mute-list,
object-inspect, pay, transactions,
objects, parcel, estate, media, wear,
outfit, animation, gesture, worn-mesh,
attachment-texture, render-plan,
xr / scene-draw, native-bridge facts /
session, build-config / friends,
group / inventory panel, chat / IM
panel, settings / capture panel and
object interaction / coarse-nearby
types. This step surveyed the search /
event panel row types named next. The
panel states were redacted at steps
508 / 510, and the people / group
search rows beside them, but the
classified, event and place rows and
details still printed their names
whole — the event row and detail the
grid's date string too, the detail its
host's name. Beside them, the two
search-teleport targets (event and
place) printed their region handle and
local position, the destination the
wearer is about to travel to. Judged
public and left alone, on the standing
precedents: the search / reply words
and area-search query / hit (redacted
earlier), the people / group rows
(redacted earlier), the teleport fetch
words (id and timestamp only), row
index / filter tap words, the enums,
and the non-data panel classes.
Shell-owned files only, so no SEAM
entry is owed; no vendored trunk type
is touched (the directory results stand
redacted in their shell rows).

## Change

- Seven new overrides:
  `ClassifiedSearchRow` its listing
  name redacted; `EventSearchRow` its
  event name and date redacted;
  `EventSearchDetail` its name, date
  and host redacted; `PlaceSearchRow`
  and `PlaceSearchDetail` their place
  name redacted; `EventTeleportTarget`
  and `PlaceTeleportTarget` their
  region handle and local position
  redacted.
- Ids, price, expiration, dwell,
  maturity word and flags stay. The
  fields themselves are untouched, so
  the search, detail and teleport paths
  read the same values.

## Verification

Harness section 579, 8 checks: every
word hides its values and stands
redacted with ids / price / dwell /
flags while the values still reach
their fields; a list of the types hides
every name, date, host and handle; all
seven overrides stand in source. No
check claims a search ran on a headset.

## Landing

Step landed Dec 19, 2026: remote
beee1dbcda3f45569270a1ff2291852b157adc91,
tree d22449276cd0d5dd7ec32280e70f1133f3182398
verified local = remote, sync gate OK,
standing 422 on ref-create, patch_ref
200, head re-read separately. Verify:
first fixed verify.sh run passed
section 579 with one unrelated timing
flake (connect failed re-enter); second
harness all PASS + Android compile
passed, native exit 127 (NDK gone).
