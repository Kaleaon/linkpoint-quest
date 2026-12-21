# M6 step 589 — parcel stream URLs refuse local and non-http(s) forms

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `bdb0ccef8d2a28d9fe6640747aeab66a47018c59`
(local `de4a2f42a0e934c2fbe6e5f6c430b186f5e82c4a`,
tree `2a92f2b293452f31f1dc5dd4820137b8b9502891`
verified local = remote).

## The gap

Step 588 left media/parcel URLs as
user-facing content. The parcel's
`MusicURL` / `MediaURL` is parcel-owner
content, music is on by default, and the
plan handed the URL to
`MediaPlayer.setDataSource` unchecked:
a bare path (`/sdcard/Music/song.mp3`)
or a `file:` / `content:` URL opens a
local file on the headset, and any
other scheme reaches a player or
WebView only ever meant to dial the
network. Object-media navigation
already refuses non-http(s) (step 418);
the parcel surfaces did not.

## The fix

Shared `parcelStreamUrlOrNull` in
`VrParcelMusic.kt` gates every parcel
surface: the music plan, the audio
media rule (`playableParcelMedia`), the
parcel video rule (`parcelVideoMedia`),
and the MUSIC row's status line. It
requires http/https (any case), a
non-empty host (bracketed IPv6
included), a dialable port when one is
named, and no space, control or
backslash. Content forms stay
bit-for-bit: scheme/host case, userinfo
(stream auth), a fragment, no path, a
LAN/localhost stream the wearer chose
to hear. A refused URL reads as no
stream — the absent form every
consumer already handles — so the row
reads NO STREAM and nothing opens.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Object-media entry URLs: navigation
  is already http/https-only (step 418);
  the entry's initial URL is the next
  survey's call.
- Trunk `Caps.fetch` reply parse:
  vendored, a SEAM divergence if taken;
  the step-588 shell filter is the check.

## Verification

Harness section 643, 8 checks, 7442
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS,
Android compile passed, native 127
(NDK gone).
