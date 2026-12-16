# exponentialcms-client-scala

The Scala client of the [Exponential](https://github.com/se7enxweb/exponential) content REST API
(`/api/content/v1`), generated from the kernel's headless contract: the OpenAPI 3.1 document every installation serves
at `/api/openapi.json` and the kernel keeps as `share/api/exponential-core.openapi.json` (copied to `schema/`, with
its source commit and schema hash in `schema/SOURCE.json`).

For Scala 3 (3.3 LTS and later) and Scala 2.13, on [sttp client 4](https://sttp.softwaremill.com/) with
[circe](https://circe.github.io/circe/): a case class for every schema, `Either[ExponentialError, A]` everywhere with
the RFC 9457 problem details of the API, ETags for conditional requests, and any sttp backend: plain calls on the JDK
HTTP client, Futures, or cats-effect, ZIO and the rest.

Nothing in `ExponentialApi.scala`, `Contract.scala` and `models/` is written by hand: `scripts/generate.sh` generates
them from the contract, and CI fails when the committed code differs from what the contract generates. The Contract
workflow takes the kernel's current contract every day, validates it as OpenAPI 3.1, regenerates the client and opens
a pull request.

## Install

sbt:

```scala
libraryDependencies += "earth.exponential" %% "exponentialcms-client-scala" % "0.0.1"
```

Mill: `mvn"earth.exponential::exponentialcms-client-scala:0.0.1"`; scala-cli:
`//> using dep earth.exponential::exponentialcms-client-scala:0.0.1`.

Java 11 or later. CI tests Scala 3.3 and 2.13 on Java 11, 17 and 21.

## Use

```scala
import earth.exponential.cms._
import earth.exponential.cms.models._

val client = ExponentialClient(
  ExponentialConfig(
    "https://www.example.com/api/content/v1",
    language = Some("eng-GB"),
    token = sys.env.get("EXPONENTIAL_API_KEY")
  )
)

client.listChildren(2, limit = Some(10), sort = Some(Sort.Published)) match {
  case Right(page) =>
    page.items.foreach { item =>
      println(s"${item.id} ${item.name} (${item.classIdentifier})")
      item.field[Image]("image").flatMap(_.url).foreach(url => println(s"  image $url"))
    }
  case Left(error) => println(error.getMessage)
}

client.getContent(57) match {
  case Right(content)                   => println(content.name)
  case Left(error) if error.isNotFound  => println("not there, or not readable")
  case Left(error)                      => throw error
}
```

- Every operation of the contract is a method of the client: the required parameters, then the optional ones as named
  arguments with `None` as default (`limit`, `cursor`, `sort`, `order`, `lang`, `imageAliases`, `ifNoneMatch` ...).
  Enum parameters are types of their own (`Sort.Published`, `Order.Desc`). The `class` parameter of the API is
  `classIdentifier`, and the operation `getClass` is `getContentClass`, since Scala and Java have those names already.
- The `WithMeta` variant of each method gives `ApiResponse(value, meta)`; `meta` has `etag`, `schema`
  (`X-Exponential-Schema`), `cacheTags`, `requestId`, `rateLimitRemaining` and every header.
- `ExponentialConfig` keeps the base URL, the language and image aliases every request reads unless it names its own,
  the bearer token (a personal API key `expk_...` or an OAuth2 access token; without one the requests run as the
  anonymous user; `toString` never shows it), the user agent, the timeout (30 seconds) and more headers.
- An error is an `ExponentialError` (it is an exception too): `Api` with the `problem` (`code`, `title`, `detail`,
  `requestId`) and `retryAfter`, `NotModified` (304), `Decode` or `Transport`. `isNotFound`, `isRateLimited` and
  `isNotModified` answer the usual questions.
- The fields of a content are its JSON values keyed by the attribute identifier; `content.field[Image]("image")` (with
  `import earth.exponential.cms._`) reads one as a type of the contract (`RichText`, `List[ContentReference]` ...),
  and `fieldResult` says why one does not decode.
- Dates and times are `java.time.OffsetDateTime`; a value of an enum the client does not know yet, sent by a newer
  installation, is `Unknown("value")`.

### Effects

`ExponentialClient(config)` gives plain values on sttp's default synchronous backend (the JDK HTTP client).
`ExponentialClient.future(config)` gives `Future`s. Any other sttp 4 backend works the same way:

```scala
import sttp.client4.httpclient.cats.HttpClientCatsBackend

HttpClientCatsBackend.resource[IO]().use { backend =>
  val client = new ExponentialClient(config, backend)
  client.getVersion()   // IO[Either[ExponentialError, Version]]
}
```

### ETags

```scala
val first = client.getContentWithMeta(57)
val etag = first.toOption.flatMap(_.meta.etag)

client.getContent(57, ifNoneMatch = etag) match {
  case Right(fresh)                       => fresh
  case Left(error) if error.isNotModified => first.toOption.get.value
  case Left(error)                        => throw error
}
```

### Tests of your own

sttp's stub backend answers without a server:

```scala
import sttp.client4.testing.SyncBackendStub
import sttp.shared.Identity

val backend = SyncBackendStub.whenAnyRequest.thenRespondAdjust("""{"id": 57, ...}""")
val client = new ExponentialClient[Identity](ExponentialConfig("https://www.example.com/api/content/v1"), backend)
```

`examples/children.sc` lists the content below a location, page by page:

```sh
scala-cli run examples/children.sc -- https://www.example.com/api/content/v1 2 eng-GB
```

Every answer carries the server's schema hash; `meta.schemaMatches` compares it with `Contract.SchemaHash`, the hash
this client was generated from, to know when the client should be regenerated.

## Your own classes

This client covers the kernel's core contract: the operations and value types every installation has. A class's
content comes as `ContentBase` with its fields as JSON values. For case classes of your site's own classes, point the
generator at its document: `scripts/generate.sh` with `schema/exponential-core.openapi.json` replaced by
`https://www.example.com/api/openapi.json`.

## Other clients

The same contract, generated for other platforms. The contract itself is described in the
[headless guides](https://github.com/se7enxweb/exponential/tree/main/doc/eng-us/headless) and on
[eZpedia](https://ezpedia.exponential.earth/en/exp/headless).

- Go: [github.com/se7enxweb/exponentialcms-client-go](https://pkg.go.dev/github.com/se7enxweb/exponentialcms-client-go)
- TypeScript: [@exponentialcms/client-typescript](https://www.npmjs.com/package/@exponentialcms/client-typescript) on npm
- Python: [exponentialcms-client](https://pypi.org/project/exponentialcms-client/) on PyPI
- Rust: [exponentialcms-client](https://crates.io/crates/exponentialcms-client) on crates.io
- Kotlin and Java: [earth.exponential:exponentialcms-client](https://central.sonatype.com/artifact/earth.exponential/exponentialcms-client) on Maven Central
- .NET: [ExponentialCMS.Client](https://www.nuget.org/packages/ExponentialCMS.Client) on NuGet
- Ruby: [exponentialcms-client](https://rubygems.org/gems/exponentialcms-client) on RubyGems
- Elixir and Erlang: [exponentialcms_client](https://hex.pm/packages/exponentialcms_client) on Hex
- Dart and Flutter: [exponentialcms_client](https://pub.dev/packages/exponentialcms_client) on pub.dev
- PHP: [se7enxweb/exponentialcms-client-php](https://packagist.org/packages/se7enxweb/exponentialcms-client-php) on Packagist
- Swift and Objective-C: [exponentialcms-client-swift](https://swiftpackageindex.com/se7enxweb/exponentialcms-client-swift) for Swift Package Manager
- Lua: [exponentialcms-client-lua](https://github.com/se7enxweb/exponentialcms-client-lua), for OpenResty, plain Lua and Neovim

## Versions

The first version is 0.0.1 (`VERSION`). A version is a tag `v<version>` on `main`; a published version is never
changed or replaced. The supported Scala (3.3, 2.13) and Java (11) only move up in a new version.

## Licensing

MIT OR LGPL-2.1-or-later OR GPL-2.0-or-later, at your choice. See [LICENSING.md](LICENSING.md).
