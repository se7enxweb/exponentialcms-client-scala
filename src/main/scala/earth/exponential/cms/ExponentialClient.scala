// SPDX-License-Identifier: MIT OR LGPL-2.1-or-later OR GPL-2.0-or-later
package earth.exponential.cms

import earth.exponential.cms.models.Problem
import io.circe.Decoder
import io.circe.parser.parse
import sttp.client4._
import sttp.model.{Header, Method, Uri}
import sttp.monad.MonadError
import sttp.shared.Identity

import scala.concurrent.{ExecutionContext, Future}

/** A client of the content API on an sttp backend: [[ExponentialClient.apply]] for plain calls on the JDK HTTP client,
  * [[ExponentialClient.future]] for Futures, or `new ExponentialClient(config, backend)` with any sttp 4 backend
  * (cats-effect, ZIO, a stub in tests).
  */
final class ExponentialClient[F[_]](val config: ExponentialConfig, val backend: Backend[F]) extends ExponentialApi[F] {

  protected def monad: MonadError[F] = backend.monad

  private val base: Uri = Uri.unsafeParse(config.baseUrl.stripSuffix("/"))

  protected def execute[A](
      operationId: String,
      method: String,
      path: List[String],
      query: List[(String, Option[String])],
      headers: List[(String, Option[String])],
      body: Option[io.circe.Json],
      decoder: Decoder[A]
  ): F[Either[ExponentialError, ApiResponse[A]]] = {
    val uri = query.foldLeft(base.addPath(path)) {
      case (u, (name, Some(value))) => u.addParam(name, value)
      case (u, _)                   => u
    }
    val extra = config.headers.toList.map { case (k, v) => Header(k, v) } ++
      headers.collect { case (name, Some(value)) => Header(name, value) }
    val withAuth = config.token.fold(basicRequest)(t => basicRequest.auth.bearer(t))
    // the JSON request body, sent as application/json
    val withBody = body.fold(withAuth)(json => withAuth.body(json.noSpaces).contentType("application/json"))
    val request = withBody
      .method(ExponentialClient.method(method), uri)
      .header("Accept", "application/json, application/problem+json")
      .header("User-Agent", config.userAgent)
      .headers(extra: _*)
      .readTimeout(config.timeout)
      .response(asStringAlways)
    // By name: a backend that throws instead of failing in F (the synchronous ones) is caught too
    monad.handleError(monad.map(request.send(backend))(response => ExponentialClient.interpret(response, decoder))) {
      case e: Exception => monad.unit(Left(ExponentialError.Transport(e)))
    }
  }

  /** The content at a URL alias of the site (`GET /resolve`): `resolve("/About-us")`. The address is sent as `urlAlias`
    * and as the deprecated `path`: current kernels take `urlAlias`, older ones require `path`.
    */
  def resolve(
      alias: String,
      lang: Option[String] = None,
      imageAliases: Option[String] = None
  ): F[Either[ExponentialError, earth.exponential.cms.models.Content]] =
    resolvePath(urlAlias = Some(alias), path = Some(alias), lang = lang, imageAliases = imageAliases)

  /** Closes the backend. */
  def close(): F[Unit] = backend.close()

  override def toString: String = s"ExponentialClient($config)"
}

object ExponentialClient {

  /** A client with plain calls on the JDK HTTP client. */
  def apply(config: ExponentialConfig): ExponentialClient[Identity] = new ExponentialClient(config, DefaultSyncBackend())

  /** A client with plain calls on the JDK HTTP client. */
  def apply(baseUrl: String): ExponentialClient[Identity] = apply(ExponentialConfig(baseUrl))

  /** A client whose calls give Futures. */
  def future(config: ExponentialConfig)(implicit ec: ExecutionContext): ExponentialClient[Future] =
    new ExponentialClient(config, DefaultFutureBackend())

  private[cms] def method(name: String): Method = name match {
    case "GET"    => Method.GET
    case "POST"   => Method.POST
    case "PUT"    => Method.PUT
    case "PATCH"  => Method.PATCH
    case "DELETE" => Method.DELETE
    case other    => throw new IllegalArgumentException(s"the method $other is not one of the contract")
  }

  private[cms] def interpret[A](response: Response[String], decoder: Decoder[A]): Either[ExponentialError, ApiResponse[A]] = {
    val code = response.code.code
    val meta = ResponseMeta.fromHeaders(code, response.headers.map(h => h.name -> h.value))
    if (code == 304) Left(ExponentialError.NotModified(meta))
    else if (code >= 200 && code < 300)
      parse(response.body).flatMap(decoder.decodeJson) match {
        case Right(value) => Right(ApiResponse(value, meta))
        case Left(error)  => Left(ExponentialError.Decode(code, error.getMessage, response.body, meta))
      }
    else {
      val problem = parse(response.body).toOption.flatMap(_.as[Problem].toOption)
      val retryAfter = meta.header("retry-after").flatMap(v => scala.util.Try(v.trim.toLong).toOption)
      Left(ExponentialError.Api(code, problem, retryAfter, meta))
    }
  }
}
