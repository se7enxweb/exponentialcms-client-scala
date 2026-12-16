// SPDX-License-Identifier: MIT OR LGPL-2.1-or-later OR GPL-2.0-or-later
package earth.exponential.cms

/** A value of the API with the headers of its answer. */
final case class ApiResponse[A](value: A, meta: ResponseMeta)

/** The headers of an answer.
  *
  * @param etag
  *   the ETag, for `ifNoneMatch` on the next request
  * @param schema
  *   the server's schema hash (X-Exponential-Schema)
  * @param cacheTags
  *   X-Exponential-Cache-Tags, split
  * @param headers
  *   every header, the names in lower case
  */
final case class ResponseMeta(
    status: Int,
    etag: Option[String],
    schema: Option[String],
    cacheTags: List[String],
    requestId: Option[String],
    rateLimitRemaining: Option[Long],
    headers: Map[String, String]
) {

  /** Whether the server's schema is the one this client was generated from ([[Contract.SchemaHash]]). */
  def schemaMatches: Boolean = schema.forall(_ == Contract.SchemaHash)

  /** A header by its name, in any case. */
  def header(name: String): Option[String] = headers.get(name.toLowerCase)
}

object ResponseMeta {
  def fromHeaders(status: Int, headers: Seq[(String, String)]): ResponseMeta = {
    val map = headers.groupBy(_._1.toLowerCase).map { case (k, vs) => k -> vs.map(_._2).mkString(", ") }
    ResponseMeta(
      status = status,
      etag = map.get("etag"),
      schema = map.get("x-exponential-schema"),
      cacheTags = map.get("x-exponential-cache-tags").toList.flatMap(_.split("[,\\s]+").toList).filter(_.nonEmpty),
      requestId = map.get("x-request-id"),
      rateLimitRemaining = map.get("x-ratelimit-remaining").flatMap(v => scala.util.Try(v.trim.toLong).toOption),
      headers = map
    )
  }
}
