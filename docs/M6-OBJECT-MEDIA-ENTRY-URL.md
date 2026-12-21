# M6 step 590 — object-media entry URLs refuse local and other schemes

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

Landed as remote `c78189488dade17ba2cf466fe7de8d10d451e96f`
(local `7ac95e51d14a655b6dd1c3aa55c48be0ea891b8a`,
tree `400222443c5d4f3cb07a8c457be811faca901e71`
verified local = remote).

## The gap

Step 589 left object-media entry URLs.
The entry (`home_url` / `current_url`
from the ObjectMedia capability) is
object-owner content and auto-play is on
by default. The trunk's plugin resolution
maps `file:` to WEB, so a
`file:///sdcard/...` entry reached a
JavaScript-enabled WebView's `loadUrl`
unchecked; `content:`, a bare path, and
`libvlc:` reached a decoder the same
way. Navigation away from the entry
already refuses non-http(s) (step 418);
the entry itself did not.

## The fix

Shared `objectMediaEntryUrlOrNull` in
`MediaPlaybackPlan.kt` gates the plan
and the manual PLAY in `MediaControls`.
It allows http/https through step 589's
parcel gate (non-empty host, dialable
port, no space / control / backslash)
plus the two self-contained forms step
418 left standing: a `data:` page (its
own opaque origin, no local access) and
`about:blank`. Everything else is
refused. In the plan a refused entry
reads like an oversize one — a standing
impl keeps its previous entry, a new
face gets no impl and counts refused —
and a manual PLAY on a refused entry
answers NO_URL, loading nothing.
Content forms stay bit-for-bit.

Shell-owned only; no trunk change,
so no SEAM entry is owed.

## Safe, left

- Trunk `Caps.fetch` reply parse:
  vendored, a SEAM divergence if taken;
  the step-588 shell filter is the check.
- Page subresource loads inside a
  standing http(s) page: the WebView's
  own same-origin/file-access defaults,
  a later survey's call.

## Verification

Harness section 644, 8 checks, 7450
total; `verify.sh` list updated (the
harness file joins the compile line).
Whole `verify.sh`: harness PASS,
Android compile passed, native 127
(NDK gone).
