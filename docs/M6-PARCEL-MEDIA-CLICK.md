# M6 step 413 — parcel-page click delivery

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 412 stood the parcel page as one impl
under the synthetic `PARCEL_MEDIA_KEY`
(face index -1, `mediaTextureId` = the parcel
media id) and switched faces whose
TextureEntry texture is that id, but a click
on such a face decided nothing: the step-411
caller asks `clickMedia`, which looks up an
object-media entry the parcel screen prim
does not carry, and answers null. The parcel
impl is reachable from the grab hit without
new plumbing — the hit names the struck
object, face, and TE-transformed `st`, the
store holds the object's TextureEntry, and
the face's TE texture is the media id
exactly when `parcelMediaFaces` switches
that face. The step-411 delivery hook and
the Android source key on `MediaFaceKey`
alone, so a delivery under the synthetic key
reaches the parcel WebView with its guards
(standing WEB decoder, URL pinned, page
finished, not paused) unchanged. Nothing
needs faking; drag/scroll stays the next
slice, not this one.

## What landed

- `quest/session/ParcelMediaVideo.kt`:
  `decideParcelMediaClick` (pure) — non-null
  only for a live page behind the struck
  face: TE texture == the impl's media id,
  plugin WEB, state PLAYING, face switched
  (a real frame landed). LOADING (the
  placeholder still shows), PAUSED (step
  411's source drops clicks into a frozen
  page), STOPPED, FAILED, VIDEO (no page),
  and any non-parcel face answer null: the
  tap is not consumed and the inspector path
  stands. `stepParcelMediaImpl` now carries
  focus across snapshots while the switched
  frame stands (PLAYING, or PAUSED keeping
  it); loading / stopped / failed / a media
  move drop it.
- `ViewerSession.clickParcelMedia`: reads
  the struck face's TE texture from the
  store (avatars refused, as in the face
  scan), decides, counts delivered /
  focus-only apart from object media, keeps
  one focused media surface across both
  kinds, and forwards a delivered click
  through the step-411 `mediaClickDelivery`
  hook under `PARCEL_MEDIA_KEY` with the
  URL pinned and the same st → page-point
  mapping; forwarded deliveries count in
  `mediaClicksForwarded` with the object
  ones — one hook, one count of what
  reached a page.
- Activity: the grab asks the parcel
  decision only when object media decided
  nothing. Status reads PARCEL CLICK /
  PARCEL FOCUS, and a consumed tap's release
  opens no inspector, the step-411 rule.
  The script touch is still not suppressed,
  as recorded there.

## Unpinned choices, recorded

- Parcel media carries no MediaEntry, so
  there is no `perms_interact` to gate on
  and no `first_click_interact` to read;
  neither is invented. The shell mirrors the
  object rule's conservative half: the first
  click focuses the parcel page and only a
  click on the already-focused page
  delivers. Whether the official viewer
  makes parcel pages clickable at all is not
  pinned in the vendored code.
- A face carrying both an object-media
  entry and the parcel texture is the
  entry's: object media decides first, and
  its REFUSED_PERMS does not fall through
  to the parcel page.
- A paused parcel page takes no click and
  does not consume the tap, though its focus
  stands through the pause, so resuming and
  clicking delivers without re-focusing.

Known gaps: no drag/scroll into the page
(down+up only, step 411's shape), no
keyboard into a focused parcel field, frame
V orientation remains the standing device
check.

Harness section 467
(`tools/ProbeHarnessParcelMediaClick.kt`),
11 checks: pure focus-then-deliver, the
refusal set, session forwarding under the
synthetic key with the mapped point,
default-texture face, object-click
fallthrough, malformed hit, focus through
snapshot/pause/resume, stop and media-move
focus drop, one focused surface across
object and parcel media, activity pins,
URLs unlogged. No check claims a page
received a click.

## Next

First Quest run (offscreen WebView draw +
touch dispatch, ImageReader format, V
orientation, parcel video + page click on a
real screen prim) — or the next M6 parity
piece: drag/scroll into a focused page.
Asset Blacklist only if Joe wants.

## Landing

Step landed Dec 16, 2026: remote
11a07a8cd6fb3329fcc5fca511418ba1167de419,
tree 7ed97766bcb47bc20c38ab0789c27d8f186bb494
verified local = remote, sync gate OK, 422
ref-create standing, patch_ref 200, head
re-read separately. Verify: one run, exit 0,
"M2 verify OK", section 467 all PASS, 5562
total. UNVERIFIED-ON-DEVICE.
