# Changelog

## 0.0.2

- Updated: The client is generated from the kernel's core contract `share/api/exponential-core.openapi.json`
  (schema `32822b8b68a6`, published by se7enxweb/exponential since `d867300022`, before `da5fb4df49c5`), the read API with the editorial, media and access feature sets. The scripts take
  `CONTRACT=core|extended` (default core).
- Added: The operations of the editorial, media and access feature sets: drafts, versions, diff, locks, locations,
  translations, approval, scheduling, preview tokens, uploads, image aliases and focal points, access checks.
- Updated: `GET /resolve` takes `urlAlias`; `path` is deprecated and still accepted.
- Updated: `Content` is one object schema instead of an `allOf`, every cacheable GET takes `If-None-Match`, and eztags
  fields carry `<field>_tags`.
- Added: `scripts/generate.py` generates every operation of the contract, GET, POST, PUT, PATCH and DELETE: a JSON request body is the case class of its schema (`Option` when optional; a request case class leaves out what is `None`), sent as `application/json`; a list parameter is a `List`, sent comma separated.
- Added: `client.resolve` sends the address as `urlAlias` and as the deprecated `path`, so that older kernels that require `path` still answer.
- Updated: `Content` is its own case class instead of an alias of `ContentBase`; `content.field` reads the fields of a `Content`.
- Updated: The generator reads the validation keywords, a `oneOf` of several shapes and a list of types (as `io.circe.Json`), an object of typed values (as a `Map`), and numbers an inline schema whose name is taken; a parameter enum another operation has with other values gets the operation's name.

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
