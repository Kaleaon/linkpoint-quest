# M6 step 488 — event queue failure word never carries the capability address

UNVERIFIED-ON-DEVICE.

## Survey

Step 487 closed the parcel audio
stream address in the device log.
Surveying the same class elsewhere —
an address or URL leaking into a
status word through exception text —
the vendored `EventQueue` in
`core/net/Caps.kt` surfaced the
caught exception's own message after
five consecutive failures
(`"The event queue keeps failing:
${e.message}"`), and the region
connect stands that string as its
`eventQueueError` session state.
That text can carry the
EventQueueGet capability address
itself: the HTTP layer
(`core/net/Http.kt`) parses the
address with `URI(url).toURL()` and
rethrows a parse failure as a
`MalformedURLException` holding the
parser's message, which names the
input it refused. A capability
address is a bearer secret —
whoever holds it can poll the
queue — so it is compare-only in
this shell, never surfaced. The
404 word beside it was already a
fixed line; the five-failure word
was the leak.

## What landed

- `core/net/Caps.kt` (vendored file,
  divergence recorded in
  docs/SEAM.md, blob pin moved):
  the pure `eventQueueFailureWord`
  builds the word from the failure
  count alone — the count stays for
  diagnosis, neither the address
  nor the exception text leaves the
  queue; no caller can surface them
  through it, as it takes neither.
  The five-failure report routes
  through it. Polling is unchanged:
  the address still reaches the
  POST, the threshold stays five,
  cancellation still rethrows.

## Verification

Harness section 542, 13 checks:
the pure word carries the count
and no address slot, counts clamp
at one, no error word in the file
interpolates exception text, the
report routes through the rule,
the threshold and the fixed 404
word stand, the address still
reaches the poll, cancellation
still rethrows, and the seam
records the divergence. No check
claims a queue polled.
