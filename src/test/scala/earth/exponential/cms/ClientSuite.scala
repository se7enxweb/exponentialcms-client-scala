// SPDX-License-Identifier: MIT OR LGPL-2.1-or-later OR GPL-2.0-or-later
package earth.exponential.cms

import earth.exponential.cms.models._
import sttp.client4.{GenericRequest, SyncBackend}
import sttp.client4.testing.{BackendStub, ResponseStub, SyncBackendStub}
import sttp.model.{Header, StatusCode}
import sttp.shared.Identity

import scala.concurrent.Await
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.duration._

class ClientSuite extends munit.FunSuite {

  private val base = "https://www.example.com/api/content/v1"

  private def sync(config: ExponentialConfig, backend: SyncBackend): ExponentialClient[Identity] =
    new ExponentialClient[Identity](config, backend)

  private def stub(code: StatusCode, body: String, headers: Header*)(seen: GenericRequest[_, _] => Unit) =
    SyncBackendStub.whenRequestMatchesPartial { case request =>
      seen(request)
      ResponseStub.adjust(body, code, headers.toList)
    }

  test("an operation sends GET to its path with the language, the token and the Accept header") {
    var request: Option[GenericRequest[_, _]] = None
    val backend = stub(StatusCode.Ok, Fixtures.read("content.json"), Header("ETag", "\"c57\""),
      Header("X-Exponential-Schema", Contract.SchemaHash), Header("X-Exponential-Cache-Tags", "c57, l59"))(r => request = Some(r))
    val client = sync(ExponentialConfig(base, language = Some("eng-GB"), token = Some("expk_secret")), backend)
    val answer = client.getContentWithMeta(57)
    val response = answer.fold(e => fail(e.getMessage), identity)
    assertEquals(response.value.name, "Hello")
    assertEquals(response.meta.etag, Some("\"c57\""))
    assertEquals(response.meta.cacheTags, List("c57", "l59"))
    assert(response.meta.schemaMatches)
    val sent = request.getOrElse(fail("no request"))
    assertEquals(sent.method.method, "GET")
    assertEquals(sent.uri.toString, s"$base/content/57?lang=eng-GB")
    assertEquals(sent.header("Authorization"), Some("Bearer expk_secret"))
    assertEquals(sent.header("Accept"), Some("application/json, application/problem+json"))
    assertEquals(sent.header("User-Agent"), Some(s"exponentialcms-client-scala/${Contract.ClientVersion}"))
  }

  test("optional parameters become the query; a call's own language wins over the client's") {
    var request: Option[GenericRequest[_, _]] = None
    val backend = stub(StatusCode.Ok, Fixtures.read("page.json"))(r => request = Some(r))
    val client = sync(ExponentialConfig(base, language = Some("eng-GB"), imageAliases = Some("large")), backend)
    val page = client.listChildren(2, lang = Some("ger-DE"), limit = Some(10), sort = Some(Sort.Published),
      order = Some(Order.Desc), classIdentifier = Some("article"))
    assert(page.isRight, page.toString)
    val uri = request.getOrElse(fail("no request")).uri
    assertEquals(uri.path.toList, List("api", "content", "v1", "locations", "2", "children"))
    assertEquals(uri.params.toMap, Map("lang" -> "ger-DE", "imageAliases" -> "large", "limit" -> "10",
      "sort" -> "PUBLISHED", "order" -> "DESC", "class" -> "article"))
    assertEquals(request.get.header("Authorization"), None)
  }

  test("path values are encoded") {
    var request: Option[GenericRequest[_, _]] = None
    val backend = stub(StatusCode.Ok, Fixtures.read("content.json"))(r => request = Some(r))
    sync(ExponentialConfig(base), backend).getContentByRemoteId("a b/c")
    assertEquals(request.get.uri.path.last, "a b/c")
    assert(request.get.uri.toString.endsWith("/content/remote/a%20b%2Fc"), request.get.uri.toString)
  }

  test("an error answer gives its problem details") {
    val problem = """{"type":"https://www.example.com/problems/not_found","title":"Not found","status":404,"code":"not_found","detail":"No content 99","requestId":"r-1"}"""
    val client = sync(ExponentialConfig(base), stub(StatusCode.NotFound, problem)(_ => ()))
    client.getContent(99) match {
      case Left(error: ExponentialError.Api) =>
        assert(error.isNotFound)
        assertEquals(error.problemCode, Some(ProblemCode.NotFound))
        assertEquals(error.problem.flatMap(_.requestId), Some("r-1"))
        assert(error.getMessage.contains("not_found"), error.getMessage)
      case other => fail(s"not an API error: $other")
    }
  }

  test("429 carries Retry-After") {
    val client = sync(ExponentialConfig(base),
      stub(StatusCode.TooManyRequests, "", Header("Retry-After", "30"))(_ => ()))
    client.search("hello") match {
      case Left(error: ExponentialError.Api) =>
        assert(error.isRateLimited)
        assertEquals(error.retryAfter, Some(30L))
        assertEquals(error.problem, None)
      case other => fail(s"not an API error: $other")
    }
  }

  test("an ETag that is still current gives NotModified") {
    var request: Option[GenericRequest[_, _]] = None
    val client = sync(ExponentialConfig(base), stub(StatusCode.NotModified, "")(r => request = Some(r)))
    val answer = client.getContent(57, ifNoneMatch = Some("\"c57\""))
    assertEquals(request.get.header("If-None-Match"), Some("\"c57\""))
    assert(answer.left.exists(_.isNotModified), answer.toString)
    // Operations the contract declares no If-None-Match for take it too, since they can answer 304
    client.listClasses(ifNoneMatch = Some("\"x\""))
    assertEquals(request.get.header("If-None-Match"), Some("\"x\""))
  }

  test("an answer that is not the contract gives Decode") {
    val client = sync(ExponentialConfig(base), stub(StatusCode.Ok, """{"api":"one"}""")(_ => ()))
    client.getVersion() match {
      case Left(error: ExponentialError.Decode) => assertEquals(error.body, """{"api":"one"}""")
      case other                                 => fail(s"not a decode error: $other")
    }
  }

  test("a connection that fails gives Transport") {
    val backend = SyncBackendStub.whenAnyRequest.thenThrow(new java.net.ConnectException("refused"))
    val answer = sync(ExponentialConfig(base), backend).getVersion()
    assert(answer.left.exists(_.isInstanceOf[ExponentialError.Transport]), answer.toString)
  }

  test("the client works on Futures") {
    val backend = BackendStub.asynchronousFuture.whenAnyRequest.thenRespondAdjust(Fixtures.read("version.json"))
    val answer = Await.result(new ExponentialClient(ExponentialConfig(base), backend).getVersion(), 10.seconds)
    assertEquals(answer.map(_.kernel), Right("6.0.15stable"))
  }

  test("toString never shows the token") {
    val config = ExponentialConfig(base, token = Some("expk_secret"))
    assert(!config.toString.contains("expk_secret"), config.toString)
    assert(!ExponentialClient(config).toString.contains("expk_secret"))
  }

  test("the contract names every operation the client has") {
    assertEquals(Contract.Operations.size, 10)
    assertEquals(Contract.SchemaHash.length, 12)
  }
}
