// SPDX-License-Identifier: MIT OR LGPL-2.1-or-later OR GPL-2.0-or-later
package earth.exponential.cms

import scala.concurrent.duration._

/** The settings of a client.
  *
  * @param baseUrl
  *   the address of the content API, `https://www.example.com/api/content/v1`
  * @param language
  *   the translation every request reads unless it names its own (`lang`), `eng-GB`
  * @param imageAliases
  *   the image aliases every request lists unless it names its own, comma separated
  * @param token
  *   the bearer token: a personal API key `expk_...` or an OAuth2 access token; without one the requests run as the
  *   anonymous user. `toString` never shows it.
  * @param userAgent
  *   the User-Agent header
  * @param timeout
  *   how long a request may wait for its answer
  * @param headers
  *   more headers sent with every request
  */
final case class ExponentialConfig(
    baseUrl: String,
    language: Option[String] = None,
    imageAliases: Option[String] = None,
    token: Option[String] = None,
    userAgent: String = ExponentialConfig.DefaultUserAgent,
    timeout: FiniteDuration = 30.seconds,
    headers: Map[String, String] = Map.empty
) {
  override def toString: String =
    s"ExponentialConfig($baseUrl, language=$language, imageAliases=$imageAliases, token=${token.map(_ => "***")}, " +
      s"userAgent=$userAgent, timeout=$timeout, headers=${headers.keys.mkString("[", ",", "]")})"
}

object ExponentialConfig {
  val DefaultUserAgent: String = s"exponentialcms-client-scala/${Contract.ClientVersion}"
}
