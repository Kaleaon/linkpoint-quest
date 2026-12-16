# M6 step 419 — media seek from a reported position

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## Survey

Steps 417/418 named the next piece: seek
once a decoder reports position. The
audit found the reporting genuinely
reachable source-only for exactly one
decoder kind: the VIDEO decoder is a
MediaPlayer, which knows
`currentPosition` / `duration`. A WEB
page reports no position this shell can
claim (an HTML5 video inside the page
is the page's own, behind no surface
here), so WEB faces keep no seek —
recorded, not faked. Parcel video rides
the same MediaPlayer but has no
controls panel; its reports land on a
key with no object impl and refuse.

## What landed

- `session/MediaControls.kt` gains the
  pure position model:
  `MediaDecoderPosition` (URL-pinned),
  `mediaDecoderPosition` sanitize
  (blank URL / negative position refuse;
  non-positive duration is unknown, not
  zero-length; position clamps to a
  known duration), `mediaSeekTarget`
  (relative move clamped to zero and a
  known duration; zero/NaN delta
  refuses), the `0:42/1:30` label, and
  the seek status line naming the target
  ordered, never a landing. The generic
  SEEK status word is SEEKING now, not
  SEEKED — the decoder confirms by
  reporting the new position.
- `ViewerSession.reportMediaPosition`
  accepts a report only for the standing
  VIDEO impl on the reported URL while
  PLAYING or PAUSED; a WEB face, a
  replaced decoder, a stopped/loading
  impl and a disconnected session refuse
  whole. `seekMediaBy` seeks relative to
  the standing reported position only —
  no position, no seek — through
  `controlMedia`'s SEEK, so
  `perms_control` gates it exactly like
  PLAY/PAUSE/STOP and the live decoder
  takes the Seek command step 409
  already wired. The standing position
  moves only on the decoder's next
  report, never on the order. STOP, an
  accepted/failed navigation, a decoder
  failure, world clear and disconnect
  retire the standing position; a row
  never shows a position reported for
  another URL.
- `AndroidMediaDecoderSource` reports
  the MediaPlayer position on delivered
  frames, on seek-complete and on pause
  (the settled position the seek buttons
  read while no frames move it). A
  player refusing the read reports
  nothing, never a guessed zero.
- The controls panel gains -10/+10
  slots (seven buttons now; the label
  span narrowed) drawn and hit-tested
  only while a reported position stands
  on the row, with the position/duration
  in the row label. Ten seconds a tap
  is this shell's choice, like the
  volume step. MINI rows seek too — only
  STOP is mini-gated (step 417's
  reading stands).

## Recorded choices and gaps

- No scrub bar / absolute seek: a
  relative step is what a laser tap can
  honestly aim; a draggable bar is a
  later chunk if Joe wants one.
- A live stream (unknown duration)
  seeks forward past the reported
  position unclamped; MediaPlayer
  answers for what it can do, and the
  next report is the truth either way.
- Two seek taps inside one frame
  interval order the same target (the
  standing position has not moved yet);
  seek-complete reporting narrows that
  window but does not close it.
- Completion without loop keeps the
  last position standing; seek back from
  the end orders the target and the
  paused/ended player answers on device
  — a device check, not claimed here.
- WEB media, parcel media and audio-only
  media have no seek surface; HOME /
  reload and Asset Blacklist remain
  Joe's calls, unbuilt.

Harness section 473
(`tools/ProbeHarnessMediaSeek.kt`), 10
checks: sanitize, target clamping,
label/status, session end-to-end
(report -> row -> seek -> decoder Seek
command, position moving only on the
next report), no-position/WEB/stale-URL
refusals, perms refusal, stop retiring
the position, panel slots, platform /
activity pins. No check claims a
MediaPlayer ran.

## Next

First Quest run (media draw/touch/drag/
type/ENTER + controls panel + link
click + seek on a real media prim) or
the next M6 parity piece; HOME/reload
and Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
1ec25b7a3d361ead219223d5cad595d85deac9e5,
tree 8ce01724c8561553a919e1dbd8f0617970532143
verified local = remote, sync gate OK,
patch_ref 200, head re-read separately.
The push helper's buffered blob upload
of QuestVrActivity.kt was repeatedly
dropped by the egress proxy
(RemoteDisconnected); the same blob
went up chunked (sha verified), then
tree/commit via the Git Database API
with the gate re-checked. Verify: one
run, exit 0, "M2 verify OK", section
473 all PASS, 5627 total.
UNVERIFIED-ON-DEVICE.
