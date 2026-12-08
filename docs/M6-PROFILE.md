# M6, step 46 — the resident profile view (Dec 6, 2026)

Landed Dec 6, 2026 (remote
197750f9c2bde69939789e57b2a2d48096372dcc). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The flat viewer has a profile view: a resident's about text,
born-on date, partner, and profile link. VR had none of that —
the wearer could chat with someone (steps 1–4), see them on
the radar (steps 27–28), or open their thread from the friends
list (step 39), but never learn who they are. This step closes
the gap: the dataserver's profile for the thread's peer, read
on a panel one tap past the conversation.

## What landed

- The pure-Kotlin `VrProfile` model
  (`app/linkpoint/quest/xr/VrProfile.kt`): one `ProfileEntry`
  per resident — the avatar id, the about text, the born-on
  date, the partner id, the profile URL, the profile image id
  — built by `profileEntryOf` from the trunk's
  `Incoming.AvatarProperties`, nothing invented: a blank about
  stays blank, a zero partner stays zero, and the image id is
  kept for the picture chunk, never drawn. The cache is this
  login's, keyed by avatar id: `markLoading` (a fresh request
  — or a retry, which clears the old failure, so a retry is
  never stuck on a stale error), `markFailed`, `withEntry`
  (which clears loading and failed alike). The display name is
  NOT on the entry: names resolve live through the region
  connect's display-name cache (the friends list's discipline),
  so a name resolving while the view is open renames the panel
  at once, and an unresolved resident reads "Resident", never a
  UUID. `profileAboutLines` wraps the about text
  (`wrapDialogMessage` — the dialog view's wrapper, so the two
  views wrap alike) and caps it at `PROFILE_ABOUT_MAX_LINES`
  (4) lines, the last shown line ending with "..." when the
  text runs longer, so the cut reads as a cut.
- The region connect's `requestProfile` + `onProfile`
  listener (`RegionConnect`): a reliable
  `AvatarPropertiesRequest` (Low 169) carrying our agent +
  session ids and the avatar id — the trunk's
  `Messages.avatarPropertiesRequest` — answered by the
  trunk's `Incoming.AvatarProperties` decode (Low 171), which
  the connect delivers to the listener; a missing listener
  drops the reply without affecting the connection. The builder
  and the decode were already in the vendored trunk, so the
  shell carries no profile wire of its own — no SEAM entry is
  owed. `requestProfile` returns false — and sends nothing —
  when not CONNECTED or with no circuit.
- The profile view (`VrProfilePanel.kt`): NAME / BORN /
  PARTNER / ABOUT (wrapped, up to four lines) / URL — one line
  each in the log's area, the offer detail's shape (step 9), so
  the detail views can never drift. A blank field reads "-" —
  never a blank row, and never an invented value: a blank
  born-on is no date, a zero partner id is no partner (the
  PARTNER row reads "-" either way), a blank URL is no link.
  The partner's name resolves through the display-name cache
  the same way the peer's does. While the first request is in
  flight the view reads "LOADING..."; a failed first request
  reads "COULD NOT LOAD" — and a cached profile stays on show
  while its refresh is in flight or after one that went
  nowhere (step 85, docs/M6-PROFILE-REFRESH.md). BACK is the
  only action.
- The IM thread view's PROFILE button (`VrChatPanel.kt` +
  `VrImPanel.kt`): `renderChatPanelPixels` gains a
  `showProfileButton` parameter (default false) that draws
  "PROFILE" in the IMS button's top-right rect — the thread
  view passes true, the chat view and the group session view
  leave it false. The thread view is the only caller with a
  peer to profile, and its IMS rect is free because the thread
  view hides IMS.
- The activity wiring (`QuestVrActivity.kt`): the volatile
  `profiles` cache (the region scope writes it, the loop
  thread reads it); the `profileOpen` sub-view of the IM
  thread view (the pixels branch runs before the IM branch,
  the click branch runs before the IM branch — `imOpen` stays
  true while it is up); `openProfile` opening the view at once
  (a cached profile re-asks on reopen — step 85,
  docs/M6-PROFILE-REFRESH.md, the old record staying on show
  while the refresh is in flight; a failed profile retries on
  reopen, or from the view's RETRY button when it has no
  record — step 93, docs/M6-PROFILE-RETRY.md — or from the
  view's REFRESH button when it has a record and is a peer's
  — step 94, docs/M6-PROFILE-MANUAL-REFRESH.md; a request with
  nowhere to go marks the profile
  failed and says "NOT CONNECTED" on the view's status
  line). The PROFILE rect is checked before
  `ChatPanelLayout.itemAt` in the thread branch — `itemAt`
  would read the rect as IMS, which the thread view ignores —
  so the profile opens instead. The `onProfile` listener merges
  the reply into the cache and asks for the partner's name when
  it has none yet (the lookup dedups). A fresh login clears the
  cache and closes the view; `closeChatPanel` closes it with
  the chat panel.

## What is NOT here

- The profile picture: landed as M6 step 96
  (docs/M6-PROFILE-PICTURE.md) — the entry's image id
  fetches over GetTexture through the trunk's
  `TextureFetcher` (the baked-texture shape) and draws in
  the panel's top-right square, the field rows narrowing to
  its left edge; "LOADING" while the fetch runs, "NO
  PICTURE" for a zero id or a failed fetch.
- The first-life picture and about: landed as M6 step 97
  (docs/M6-PROFILE-FIRST-LIFE.md) — the 1ST LIFE toggle in
  the title row flips the panel to the first-life tab, the
  box carrying the first-life picture and the ABOUT block
  the first-life about text, the edit halves hiding while
  it shows.
- Editing our own profile's about text: landed as M6 step
  86 (docs/M6-OWN-PROFILE-EDIT.md) — EDIT ABOUT on our own
  profile sends the AvatarPropertiesUpdate (Low 174) with
  the whole record back, only the about new. Editing the
  profile URL landed as step 87
  (docs/M6-OWN-PROFILE-URL.md), the first-life text as
  step 98 (docs/M6-OWN-PROFILE-FIRST-LIFE.md) — EDIT 1ST
  LIFE full width in the edit band on our own first-life
  tab, the same update with only the first-life about new —
  and the publish flags as step 99
  (docs/M6-OWN-PROFILE-PUBLISH-FLAGS.md) — PUBLISH and
  MATURE toggles flanking BACK on our own profile, one tap
  flipping one flag bit through the same update. Editing
  the first-life picture from VR is still a later chunk.
- Profiles from anywhere but a thread: the radar and the
  friends list both open threads, so the profile is one tap
  past any of them — no second entry point was added.
- Exit VR closes the profile view: landed as M6 step 113
  (docs/M6-PROFILE-EXIT-VR.md) — the teardown mirrors the
  profile-close block, closing the view and clearing its
  whole arm family (pay, lure, friend-request, own-about,
  own-URL, own-first-life) plus the two picture pickers,
  so a standing draft can never fire later by surprise on
  re-entry. A payment already sent is untouched — its
  confirmation still lands on the flat status line.

## Verification

Host-verified by ProbeHarness section 100 (18 checks, harness
1603 total). Still owed: first run on a Quest.
