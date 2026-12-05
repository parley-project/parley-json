# parley-json

Parley's own implementation of the [parley-json-api](../parley-json-api) JSON API.

Like the API, this module is **expected to be replaced by the JDK's JEP 540 (Simple JSON API)** when that is
available; see the API's README. Code that uses only the API will not notice the change.

## Use

Put it on the run-time class path next to the API (`parley-json-api` is brought in as a dependency). The API
finds it with `ServiceLoader` (`META-INF/services/us.bringardner.parley.json.spi.JsonProvider`).

## What it does

1. A strict RFC 8259 parser. Whitespace is space, tab, line feed and carriage return only. No comments, no
   trailing commas, no leading zeros or plus signs, no `NaN` or `Infinity`.
2. Duplicate member names are a parse error. Members keep the order they were written in.
3. Nesting beyond 512 levels and numbers longer than 1000 characters are errors (changeable with `JsonLimits`).
   A text nested beyond what the stack allows is a `JsonParseException`, not a `StackOverflowError`.
4. Numbers keep their exact text. `toInt` and `toLong` succeed when the value is exactly representable
   (`123.0` is a valid int, `345.6` is not); `toDouble` fails beyond the range of a double.
5. Strings accept every escape in the RFC. A lone surrogate escape is accepted, and written back as an escape.
6. Parse errors give position, line and column. Read errors give the path (`$.list[2].x`) and the position the
   value had in the text.
7. Writing is compact (`toString`) or indented (`Json.toDisplayString`). Control characters are escaped; other
   characters are written as they are.

## Build

`mvn clean install` (Java 11). The conformance tests (accept and refuse cases, limits, error positions) are in
`TestConformance`.
