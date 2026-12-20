# M6 step 555 — native engine pointer numbers

UNVERIFIED-ON-DEVICE until a real Quest
runs it.

## The gap

Steps 552-554 hardened the native float
parsers; the remaining native parsers
read ints/longs only. Surveying those,
the swapchain/quad sizes already refuse
non-positive fields, but
`parseNativeFilamentEngine` and
`parseNativeFilamentEngineSwapchain`
(`NativeXrFilamentEngine.kt`) refused a
READY fact only for a missing or zero
pointer:

- A negative Engine or SwapChain pointer
  parsed into READY facts, pointer
  standing.
- Downstream did not save it: the
  activity builds the zero-copy session
  on READY facts and hands the pointer to
  `FilamentEngineFactory.wrapNativeEngine`
  / `SwapChain.wrap` — a wild address
  wrapped as a live Filament object.

The native side prints the pointer as an
unsigned decimal (`std::to_string` of the
`uint64_t` handle), so no honest native
side sends a negative value: it is a wire
value to refuse, not a pointer to wrap.
(A pointer past Long range already failed
to parse and refused the same way.)

## The change

Shell-owned only
(`NativeXrFilamentEngine.kt`); no trunk
file touched, no SEAM entry owed. Both
READY checks now refuse a pointer that
is missing or non-positive (`<= 0`) on
the existing malformed path — ERROR
facts, zero pointer, the same reason
wording. Ordinary positive pointers pass
through untouched, bit-for-bit; exactly
1 and Long.MAX_VALUE still parse;
non-READY facts are unchanged.

## Verification

Harness section 609, 8 checks: ordinary
Engine and SwapChain pointers
bit-for-bit; negative Engine pointer
refused; Engine pointer at the Long
floor refused; negative SwapChain
pointer refused; SwapChain pointer at
the Long floor refused; boundary exact
(1 and Long.MAX_VALUE parse, zero still
refused); a refused pointer never stands
as READY for the downstream wrap gate,
non-READY facts unchanged.
7170 checks total.

## Still owed

First run on a Quest. Next: the next M6
survey (native int/long fields — frame
wait display time/period, acquire image
indices, sample/face timestamps are the
remaining unbounded candidates).
HOME/reload and Asset Blacklist only if
Joe wants them; DRM preparation not
taken.

## Landing

Remote 091ecc5292e24b0b831adb27eb0349c00399a541 (tree
4a460d84fa1188e2e3131490aee7af69ffcbb7ae, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 609, 8 checks, 7170 total; fixed verify.sh
runs 1-2 each failed only the unrelated GetMesh-fallback
timing check (609 included, all passing), run 3 harness
PASS + Android compile passed, native exit 127
(NDK gone, standing).
