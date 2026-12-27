// SPDX-License-Identifier: MIT OR LGPL-2.1-or-later OR GPL-2.0-or-later
package earth.exponential.cms

import earth.exponential.cms.models._
import io.circe.parser.decode
import io.circe.syntax._

class ModelsSuite extends munit.FunSuite {

  test("a content decodes with its location and dates") {
    val content = decode[Content](Fixtures.read("content.json")).fold(e => fail(e.getMessage), identity)
    assertEquals(content.id, 57L)
    assertEquals(content.classIdentifier, "article")
    assertEquals(content.languages, List("eng-GB", "ger-DE"))
    assertEquals(content.location.map(_.id), Some(59L))
    assertEquals(content.published.map(_.getYear), Some(2026))
  }

  test("the fields of a content read as types of the contract") {
    val content = decode[Content](Fixtures.read("content.json")).fold(e => fail(e.getMessage), identity)
    val image = content.field[Image]("image")
    assertEquals(image.flatMap(_.width), Some(800L))
    assertEquals(image.flatMap(_.focalPoint).map(_.x), Some(50L))
    assertEquals(image.map(_.variations.map(_.alias)), Some(List("large")))
    val intro = content.field[RichText]("intro")
    assertEquals(intro.flatMap(_.text), Some("Hi"))
    val tags = intro.toList.flatMap(_.customTags)
    assertEquals(tags.map(_.name), List("factbox"))
    assertEquals(tags.flatMap(_.attributes).map(_.value), List(Option("Facts")))
    assertEquals(tags.flatMap(_.children).map(_.name), List("note"))
    assertEquals(tags.flatMap(_.children).map(_.tag), List(Option.empty[String]))
    assertEquals(tags.flatMap(_.children).map(_.text), List(Option("Nested")))
    assertEquals(content.field[List[ContentReference]]("related").map(_.map(_.id)), Some(List(60L)))
    assertEquals(content.field[String]("title"), Some("Hello"))
    assertEquals(content.field[Image]("empty"), None)
    assertEquals(content.field[Image]("missing"), None)
    assert(content.fieldResult[Image]("title").isLeft)
    assertEquals(content.fieldResult[Image]("missing"), Right(None))
  }

  test("a page decodes with its links and cursor") {
    val page = decode[ContentPage](Fixtures.read("page.json")).fold(e => fail(e.getMessage), identity)
    assert(page.items.nonEmpty)
    assertEquals(page.items.head.id, 57L)
    assert(page.links.self.nonEmpty)
  }

  test("the version decodes") {
    val version = decode[Version](Fixtures.read("version.json")).fold(e => fail(e.getMessage), identity)
    assertEquals(version.api, 1L)
    assertEquals(version.graphql.enabled, true)
    assertEquals(version.openapi.version, "3.1.0")
    assertEquals(version.classes, 95L)
  }

  test("a value encodes to JSON that decodes to the same value") {
    val content = decode[Content](Fixtures.read("content.json")).fold(e => fail(e.getMessage), identity)
    assertEquals(content.asJson.as[Content], Right(content))
    val page = decode[ContentPage](Fixtures.read("page.json")).fold(e => fail(e.getMessage), identity)
    assertEquals(page.asJson.as[ContentPage], Right(page))
  }

  test("a required property that is missing fails to decode") {
    assert(decode[ImageFocalPoint]("""{"x": 1}""").isLeft)
    assert(decode[Location]("{}").isLeft)
  }

  test("an enum value a newer installation sends stays readable") {
    val known = decode[Problem]("""{"type":"about:blank","title":"Not found","status":404,"code":"not_found"}""")
    assertEquals(known.map(_.code), Right(ProblemCode.NotFound))
    val unknown = decode[Problem]("""{"type":"about:blank","title":"Gone","status":410,"code":"gone"}""")
    assertEquals(unknown.map(_.code), Right(ProblemCode.Unknown("gone")))
    assertEquals(unknown.map(_.code.value), Right("gone"))
    assertEquals(decode[EnhancedLink]("""{"type":null,"url":null,"label":null,"target":null,"suffix":null,"rel":null,"reference":null,"content":null}""").map(_.`type`), Right(None))
  }

  test("parameter enums carry the value the API reads") {
    assertEquals(Sort.Published.value, "PUBLISHED")
    assertEquals(Sort.ClassIdentifier.value, "CLASS_IDENTIFIER")
    assertEquals(Order.Desc.value, "DESC")
    assertEquals(Sort.fromValue("NAME"), Some(Sort.Name))
    assertEquals(Sort.fromValue("nope"), None)
  }
}
