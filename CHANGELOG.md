# Changelog

## 0.0.1

- Added: The Scala client of the content REST API `/api/content/v1` for Scala 3 (3.3 LTS) and 2.13, generated from the
  kernel's core contract (OpenAPI 3.1, schema da5fb4df49c5): a case class with circe codecs for every schema, open
  enums that keep a value a newer installation sends, and a method for every operation, each with a `WithMeta`
  variant that gives the headers of the answer.
- Added: Requests on sttp client 4 with any backend (plain calls on the JDK HTTP client, Futures, cats-effect, ZIO):
  base URL, language, image aliases, bearer token or API key, user agent, timeout; `Either[ExponentialError, A]` with
  the RFC 9457 problem details of the API, `Retry-After`, and 304 for `ifNoneMatch`.
- Added: `content.field[A]` reads a field of a content as a type of the contract.
- Added: CI validates the contract, checks that the generated client is current, runs the tests on Scala 3.3 and 2.13
  with Java 11, 17 and 21, builds the jars and checks REUSE; the Contract workflow regenerates the client from the
  kernel's current contract and opens a pull request; the Release workflow publishes a tag to GitHub releases and to
  Maven Central.
