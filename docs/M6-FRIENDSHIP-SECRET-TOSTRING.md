# M6 step 504 — friendship secrets never ride a toString

UNVERIFIED-ON-DEVICE.

## Survey

Steps 490–503 redacted the login,
capture, keyboard, conversation,
stored-log and script-dialog types.
The friendship-offer types still
exposed their text: a
`FriendshipOfferEntry`
(`quest/xr/VrFriendshipOffer.kt`)
printed the offer's message, a
`FriendRequestSend` printed the
unsent request message, and a
`FriendPanelState`
(`quest/xr/VrFriendPanel.kt`) printed
a status line that can embed the
armed request message
(`friendRequestArmedLine`), the typed
list filter query, and the typed
message filter query. Any log, status
word or bug report interpolating one
of them — or the log holding the
entries — leaked private text
addressed to the wearer and text the
wearer had typed but not sent.

## What landed

- `FriendshipOfferEntry` overrides
  `toString` with the text standing
  `<redacted>`; session / sender ids,
  sender name, answer state and
  arrival time stay.
- `FriendRequestSend` overrides
  `toString` with the message standing
  `<redacted>`; recipient id and
  sender name stay.
- `FriendPanelState` overrides
  `toString` with the status and both
  filter queries standing
  `<redacted>` and the listed entries
  as a redacted count; the open entry
  stands redacted through its own
  override, mode / counts / pages /
  hover / error flag stay.
- The fields themselves are untouched,
  so the panel, the filters and the
  AcceptFriendship / DeclineFriendship
  and dialog-38 offer wire read the
  same values.
- Shell-owned files only, so no SEAM
  entry is owed.

## Verification

Harness section 558, 12 checks: all
three words hide their text and stand
redacted with ids / counts while the
values still reach their fields; the
log word and a list of the types hide
every text; all three overrides stand
in source. No check claims an offer
was answered on a headset.

## Landing

Step landed Dec 18, 2026: remote
PENDING.
UNVERIFIED-ON-DEVICE.
