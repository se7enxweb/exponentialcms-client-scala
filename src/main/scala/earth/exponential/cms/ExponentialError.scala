// SPDX-License-Identifier: MIT OR LGPL-2.1-or-later OR GPL-2.0-or-later
package earth.exponential.cms

import earth.exponential.cms.models.{Problem, ProblemCode}

/** Why a request gave no value. It is an exception too, for code that would rather throw it. */
sealed abstract class ExponentialError(message: String, cause: Throwable = null)
    extends Exception(message, cause)
    with Product
    with Serializable {

  /** The HTTP status of the answer, when there was one. */
  def status: Option[Int] = None

  /** 404: the content is not there, or the user may not read it. */
  def isNotFound: Boolean = status.contains(404)

  /** 429: too many requests; see [[ExponentialError.Api.retryAfter]]. */
  def isRateLimited: Boolean = status.contains(429)

  /** 304: the value of the ETag sent as `ifNoneMatch` is still current. */
  def isNotModified: Boolean = false
}

object ExponentialError {

  /** The API answered with an error: its RFC 9457 problem details when it sent them, and Retry-After (seconds). */
  final case class Api(code: Int, problem: Option[Problem], retryAfter: Option[Long], meta: ResponseMeta)
      extends ExponentialError(
        s"HTTP $code" + problem.fold("")(p => s" ${p.code.value}: ${p.title}" + p.detail.fold("")(d => s" ($d)"))
      ) {
    override def status: Option[Int] = Some(code)

    /** The machine readable code of the problem (`not_found`, `rate_limited` ...). */
    def problemCode: Option[ProblemCode] = problem.map(_.code)
  }

  /** 304: what the client has is still current. */
  final case class NotModified(meta: ResponseMeta) extends ExponentialError("HTTP 304 not modified") {
    override def status: Option[Int] = Some(304)
    override def isNotModified: Boolean = true
  }

  /** The answer is not what the contract says. */
  final case class Decode(code: Int, reason: String, body: String, meta: ResponseMeta)
      extends ExponentialError(s"HTTP $code: the answer does not decode: $reason") {
    override def status: Option[Int] = Some(code)
  }

  /** No answer: the connection, TLS or the timeout failed. */
  final case class Transport(cause: Throwable)
      extends ExponentialError(s"transport: ${cause.getMessage}", cause)
}
