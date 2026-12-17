// SPDX-License-Identifier: MIT OR LGPL-2.1-or-later OR GPL-2.0-or-later
// Lists the content below a location, page by page:
//   scala-cli run examples/children.sc -- https://www.example.com/api/content/v1 2 eng-GB
//> using scala 3.3.8
//> using dep earth.exponential::exponentialcms-client-scala:0.0.2

import earth.exponential.cms._
import earth.exponential.cms.models._

val Array(baseUrl, location, language) = args.take(3).padTo(3, "eng-GB")
val client = ExponentialClient(ExponentialConfig(baseUrl, language = Some(language), token = sys.env.get("EXPONENTIAL_API_KEY")))

def list(cursor: Option[String]): Unit =
  client.listChildren(location.toLong, limit = Some(25), cursor = cursor, sort = Some(Sort.Priority)) match {
    case Right(page) =>
      page.items.foreach { item =>
        println(s"${item.id} ${item.name} (${item.classIdentifier})")
        item.field[Image]("image").flatMap(_.url).foreach(url => println(s"  image $url"))
      }
      if (page.nextCursor.isDefined) list(page.nextCursor)
    case Left(error) =>
      System.err.println(error.getMessage)
      sys.exit(1)
  }

list(None)
