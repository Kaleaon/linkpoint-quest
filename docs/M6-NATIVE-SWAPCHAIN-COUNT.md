# M6 step 558 — native swapchain view count

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

The native int/long survey (steps
555-557) closed the flag/bitmask
fields, but the swapchain create
parser (`parseNativeSwapchains`,
`NativeXrSwapchain.kt`) still matched
its view count against the field count
in Int arithmetic: `raw.size != 4 + 4 *
viewCount`. That multiplication wraps.
A count of 2^30 (1073741824) made the
expected size 4 again, so a bare
4-field array passed as over a billion
views — straight into an `ArrayList`
sized by that count and per-view reads
past the end of the array. A parser
that promises "never throws" would
crash (or try to allocate for a
billion views) on wire no honest
native side sent. It was the only
variable count feeding a size match in
the shell; the frame parser's view
count is pinned to exactly 2.

## The change

Shell-owned only (the one parser
file); no trunk file touched, no SEAM
entry owed. The size match is Long
arithmetic now (`raw.size.toLong() !=
4L + 4L * viewCount`), so a wrapping
count refuses on the existing
malformed path — loader-missing facts,
no views, the count named in the
reason. Ordinary counts pass
bit-for-bit; zero and one view still
parse; negative, unparsable, and
ordinary size-mismatched counts refuse
exactly as before; non-CREATED facts
are unchanged.

## Verification

Harness section 612, 8 checks: ordinary
two views bit-for-bit; wrapping count
2^30 refused with no crash; wrapping
count 2^30+1 refused; Int.MAX_VALUE
refused; zero/one boundaries exact;
negative and unparsable counts refused;
ordinary size mismatch still refused;
non-CREATED facts unchanged. 7194
checks total.

## Still owed

First run on a Quest. Next: the next
M6 survey. HOME/reload and Asset
Blacklist only if Joe wants them; DRM
preparation not taken.

## Landing

Remote 1c283815f2c97af0311b0a96508d8039272496d9 (tree
d0e054fedde4d4ec6c05a8d10c90efa5dd5c706b, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 612, 8 checks, 7194 total; fixed verify.sh
harness PASS (612 included, no FAIL) + Android compile
passed, native exit 127 (NDK gone, standing).
