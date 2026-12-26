package org.scalatra.util

import org.scalatra.test.scalatest.ScalatraFunSuite

import scala.annotation.nowarn

class MapQueryStringSpec extends ScalatraFunSuite {

  test("parses pairs separated by &") {
    MapQueryString.parseUrlEncoded("a=1&b=2") should equal(Map("a" -> List("1"), "b" -> List("2")))
  }

  test("an empty string gives no parameters") {
    MapQueryString.parseUrlEncoded("") should equal(Map.empty)
  }

  test("a name without = gets an empty value") {
    MapQueryString.parseUrlEncoded("k&j=") should equal(Map("k" -> List(""), "j" -> List("")))
  }

  test("empty pairs are skipped") {
    MapQueryString.parseUrlEncoded("&a=1&&") should equal(Map("a" -> List("1")))
  }

  test("name and value are split at the first =") {
    MapQueryString.parseUrlEncoded("a=b=c") should equal(Map("a" -> List("b=c")))
  }

  test("repeated names keep their values in order, a repeated identical value once") {
    MapQueryString.parseUrlEncoded("a=2&b=x&a=1&a=2") should equal(Map("a" -> List("2", "1"), "b" -> List("x")))
  }

  test("; is not a separator") {
    MapQueryString.parseUrlEncoded("a=1;b=2") should equal(Map("a" -> List("1;b=2")))
  }

  test("a pair without a name gets an empty name") {
    MapQueryString.parseUrlEncoded("=1&=") should equal(Map("" -> List("1", "")))
  }

  test("malformed percent escapes stay as they are") {
    MapQueryString.parseUrlEncoded("a=%zz&b=%") should equal(Map("a" -> List("%zz"), "b" -> List("%")))
  }

  test("names and values are decoded, + is a space") {
    MapQueryString.parseUrlEncoded("a%20b=c+d%26e") should equal(Map("a b" -> List("c d&e")))
  }

  test("the deprecated parseString keeps its old results") {
    @nowarn("cat=deprecation")
    def old(s: String) = MapQueryString.parseString(s)
    old("k") should equal(Map("k" -> List()))
    old("a=b=c") should equal(Map("a" -> List("b", "c")))
  }
}
