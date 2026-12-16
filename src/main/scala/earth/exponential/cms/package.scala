// SPDX-License-Identifier: MIT OR LGPL-2.1-or-later OR GPL-2.0-or-later
package earth.exponential

import earth.exponential.cms.models.ContentBase
import io.circe.{Decoder, DecodingFailure}

/** The Scala client of the Exponential content REST API. Start with [[cms.ExponentialClient]]. */
package object cms {

  /** The fields of a content, read as types of the contract: `content.field[Image]("image")`. */
  implicit class ContentFields(private val content: ContentBase) extends AnyVal {

    /** The field as `A`; None when it is missing, null or not an `A`. */
    def field[A](identifier: String)(implicit decoder: Decoder[A]): Option[A] =
      fieldResult[A](identifier).toOption.flatten

    /** The field as `A`: Right(None) when it is missing or null, Left when it is not an `A`. */
    def fieldResult[A](identifier: String)(implicit decoder: Decoder[A]): Either[DecodingFailure, Option[A]] =
      content.fields(identifier) match {
        case None                       => Right(None)
        case Some(json) if json.isNull => Right(None)
        case Some(json)                 => json.as[A].map(Some(_))
      }

    /** The identifiers of the fields the content has. */
    def fieldIdentifiers: List[String] = content.fields.keys.toList
  }
}
