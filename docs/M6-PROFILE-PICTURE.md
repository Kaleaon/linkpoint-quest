# M6, step 96 — the profile picture (Dec 7, 2026)

Landed Dec 7, 2026 (remote
7575b2a397fd60d56679cb068ffb1fd124f565ba). Still
UNVERIFIED-ON-DEVICE: nothing here has run on a Quest.

The profile step (step 46, docs/M6-PROFILE.md) kept the
image id for this chunk and said so plainly: the panel was
text, and fetching the picture was a later chunk. VR could
read a resident's about text, born-on date, partner and
URL, but never see their face — the one thing a profile is
for in any other viewer. This step closes the gap: the
picture fetches over the region's GetTexture capability and
draws in the profile view's top-right square.

## What landed

- The pure-Kotlin `VrProfilePictures` model
  (`app/linkpoint/quest/xr/VrProfilePicture.kt`): the
  decoded pictures this login, keyed by the picture's asset
  id (the entry's `imageId`) — an immutable value, so one
  volatile write swaps the whole cache (the profiles
  discipline). `pictureFor` / `hasFailed` / `withPicture`
  (which clears a failure, so a retried fetch that answers
  clears the old one) / `markFailed` / `clearFailed` (a
  profile re-ask, so a failed picture retries on reopen
  instead of reading "NO PICTURE" for the rest of the
  login). A fresh login starts empty.
- `profilePictureVisible` — the box shows exactly while a
  record stands. A zero image id is a resident with no
  picture: the box still draws (reading "NO PICTURE"), so
  the layout never shifts between a resident with a picture
  and one without — but no fetch ever goes out for it.
- `profileFieldMaxChars` — how many characters fit on the
  field rows (NAME / BORN / PARTNER, and the ABOUT label —
  the rows whose y-range the box overlaps): 64 while the
  box shows, 77 without it, at the default panel size. The
  ABOUT lines and the URL sit below the box and keep their
  full width — this count is the field rows' only, never
  theirs.
- `blitTextureData` — the decoded level-0 RGBA8 blitted
  into the panel buffer, nearest-neighbour and scaled to
  the box. The texture's level 0 is bottom-row-first (v = 0
  at the bottom) while the panel buffer is top-row-first, so
  the rows flip. A fully opaque source pixel replaces the
  panel pixel; a fully transparent one leaves it alone; a
  partly transparent one blends src-over, so a picture with
  an alpha channel never punches a hole in the panel. A
  non-positive box, an empty texture, or a level-0 buffer
  shorter than the image is a programming error and throws;
  a box partly outside the panel clips, never writes out of
  bounds.
- The picture box (`ProfilePanelLayout.pictureBox`): the
  top-right square, 152×152 px at the default panel size (x
  824..976, y 20..172), its right edge the rows' right edge
  (within a pixel — the rows' 0.9062 width truncates a pixel
  short at 1024 wide), its bottom 4 px clear of the ABOUT area (which starts at y
  176) — so the field rows narrow to its left edge while it
  shows, and the ABOUT lines and the URL keep their full
  width below it. The fractions are exact (824/1024, 20/512,
  152/1024, 152/512), so the pixel rect is the same at any
  panel size the layout scales to. It draws whenever a
  record stands — the picture when it decoded, "LOADING"
  while the fetch is in flight, "NO PICTURE" when the
  resident has none or the fetch failed — and never while
  the profile itself is loading or failed. The outline is
  the panel's box border; the picture blits inside it.
- The panel renderer (`VrProfilePanel.kt`): the field rows
  draw capped at `profileFieldMaxChars` now, and the box
  draws after the field rows, so it covers any text that
  would run under it — the rows are capped at its left edge
  already, so nothing is lost. `ProfilePanelState` gains
  `picture` (the decoded `TextureData`, or null while it has
  not landed) and `pictureFailed`, so a picture landing (or
  failing) re-renders the panel the same frame through the
  activity's pixels cache key.
- The activity wiring (`QuestVrActivity.kt`): the volatile
  `profilePictures` cache (the profiles discipline); the
  fetch tick in the profile pixels provider — the entry's
  image id requests once through the region connect's
  texture fetcher (the fetcher dedups, so a frame's tick is
  a map lookup once started) and peeks each frame, so the
  picture lands on the panel the frame it decodes. A failed
  fetch marks the picture failed, so the box reads "NO
  PICTURE" instead of retrying every frame. `refreshProfile`
  clears the failure for the entry's current image id, so a
  re-ask (reopen, RETRY, REFRESH, or after an own edit)
  retries the picture; a re-baked picture is a new id, and
  the old failure never applied to it. The fresh-login block
  clears the picture cache with the profile cache, so a new
  account never reads the old one's pictures.

## What is NOT here

- The first-life picture (`flImageId`): stock viewers show
  it on a separate tab, and this box is the profile
  picture. Showing it is a later chunk — M6 step 97,
  docs/M6-PROFILE-FIRST-LIFE.md, which puts it on the
  same box behind the 1ST LIFE toggle.
- A GPU upload of the picture: the panel is a 2D rasterized
  RGBA8 buffer, not a Filament texture, so the decoded
  pixels blit straight into it — no `GpuTextures` upload
  rides this step.
- No trunk file changed, so no SEAM entry is owed. The
  fetch is the trunk's `TextureFetcher` over GetTexture —
  the baked-texture path (M3, docs/M3-BAKED-TEXTURES.md),
  the same shape with a different capability — and the
  picture is the full-resolution decode, never the
  predictive preview mip: the box is 152 px, and the
  fetcher's 512 px cap already bounds the decode.

## Verification

Host-verified by ProbeHarness section 150 (16 checks,
harness 2180 total): the box geometry (152×152 at
1024×512, right edge the rows' right edge, bottom clear of
the ABOUT area and the URL row); the visibility rule; the
cache (empty, record + clear-failure, mark + clear without
dropping the picture); the narrowed field count (64 with
the box, 77 without); the blit (row flip, nearest-neighbour
scale, src-over blend, transparent leave-alone, the
refusals); the fetch (READY over GetTexture — the URL
carries `texture_id=<id>`, `Accept: image/x-j2c`, decoded
`TextureData` with real width / height / mip levels — and
the 404 failure kept); and the render (the picture blits
into the box, the outline draws with a record and no box
shows while the profile loads, picture / LOADING / NO
PICTURE are three different boxes, and a 200-character name
ends its text before the box). Still owed: first run on a
Quest.
