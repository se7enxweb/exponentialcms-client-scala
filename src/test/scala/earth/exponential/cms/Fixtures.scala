// SPDX-License-Identifier: MIT OR LGPL-2.1-or-later OR GPL-2.0-or-later
package earth.exponential.cms

import scala.io.Source

object Fixtures {
  def read(name: String): String = {
    val source = Source.fromResource(s"fixtures/$name", getClass.getClassLoader)("UTF-8")
    try source.mkString
    finally source.close()
  }

  /** A file of schema/, the contract the client is generated from (sbt runs the tests in the project directory). */
  def readSchema(name: String): String = {
    val source = Source.fromFile(s"schema/$name")("UTF-8")
    try source.mkString
    finally source.close()
  }
}
