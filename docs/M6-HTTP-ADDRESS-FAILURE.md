# M6 step 489 — HTTP address parse failure never carries the address

UNVERIFIED-ON-DEVICE.

## Survey

Step 488 closed the event queue's
failure word, which surfaced the
caught exception's text. Surveying
where that text is born: the vendored
`UrlConnectionHttp.request` in
`core/net/Http.kt` parsed the address
with `URI(url).toURL()` and rethrew a
parse failure as a
`MalformedURLException` holding the
parser's own text, with the parser
failure kept as the cause. The parser
names the input it refused, so the
address rode both the failure text
and its cause chain — and every other
caller of the HTTP layer (caps fetch,
inventory, media, login) that ever
surfaces a failure, or prints its
chain, could put a capability address
into a status word or a log. A
capability address is a bearer
secret: whoever holds it can use it.
Step 488 guarded one caller; the leak
itself lives here.

## What landed

- `core/net/Http.kt` (vendored file,
  divergence recorded in
  docs/SEAM.md, blob pin moved): the
  pure `httpAddressFailureWord` is a
  fixed line taking no address and no
  parser text, so no caller can
  surface either through it. Both
  parse-failure arms (syntax and
  illegal-argument) throw it with no
  cause attached. Request behaviour
  is otherwise unchanged: a readable
  address still reaches the
  connection, the protocol gate still
  refuses non-http(s), and failures
  after parsing are untouched.

## Verification

Harness section 543, 13 checks: the
fixed word verbatim and address-free,
no failure in the file interpolates
parser text or attaches a cause, both
arms throw through the rule, the
address still reaches the parser and
the connection, the protocol gate
stands, and the seam records the
divergence. No check claims a request
ran.
