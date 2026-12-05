package org.scalatra.util

import java.nio.charset.StandardCharsets

import scala.annotation.nowarn

import collection.{SortedMap, immutable}

object MapQueryString {

  val DEFAULT_EXCLUSIONS =
    List("utm_source", "utm_medium", "utm_term", "utm_content", "utm_campaign", "sms_ss", "awesm")

  /** Parses `application/x-www-form-urlencoded` data the way the servlet container parses a POST body, following the
    * WHATWG URL Standard, e.g. `a=1&b=x+y&a=2` gives `a -> List("1", "2"), b -> List("x y")`.
    *
    *   - Pairs are separated by `&`; empty pairs (`a=1&&b=2`) are skipped.
    *   - A pair is split at its first `=`: `a=b=c` gives `a -> "b=c"`.
    *   - A name without `=` gets an empty value: `k` gives `k -> ""`.
    *   - Names and values are percent-decoded as UTF-8, `+` is a space.
    *   - Values keep their order. As in earlier Scalatra versions, a repeated identical value is kept once and a blank
    *     name or value is empty, so existing apps get the same parameters.
    *
    * @see
    *   [[https://url.spec.whatwg.org/#concept-urlencoded-parser WHATWG URL Standard: application/x-www-form-urlencoded parser]]
    */
  def parseUrlEncoded(data: String): Map[String, List[String]] = {
    val pairs = data.split('&').toList.filter(_.nonEmpty).map(nameAndValue)
    pairs
      .groupMap { case (name, _) => name } { case (_, value) => value }
      .map { case (name, values) => name -> values.distinct }
  }

  private def nameAndValue(pair: String): (String, String) = {
    val eq = pair.indexOf('=')
    if (eq < 0) (decode(pair), "")
    else (decode(pair.substring(0, eq)), decode(pair.substring(eq + 1)))
  }

  // A blank name or value stays empty, as in parseString.
  private def decode(s: String): String =
    if (s.trim.isEmpty) ""
    else UrlCodingUtils.urlDecode(s, StandardCharsets.UTF_8, plusIsSpace = true, skip = Set.empty[Int])

  /** The previous parser, kept unchanged because other projects call it directly. It gives a name without `=` no value
    * (`k` gives `k -> List()`), splits a value at every `=` (`a=b=c` gives `a -> List("b", "c")`) and also splits at
    * `;`. Scalatra itself uses [[parseUrlEncoded]].
    */
  @deprecated("Use parseUrlEncoded, which parses like the servlet container", "3.3.0")
  def parseString(rw: String): Map[String, List[String]] = {
    // this is probably an accident waiting to happen when people do actually mix stuff
    val semiColon = if (rw.indexOf(';') > -1) {
      rw.split(';').foldRight(Map[String, List[String]]()) { readQsPair }
    } else readQsPair(rw)
    val ampersand = if (rw.indexOf('&') > -1) {
      rw.split('&').foldRight(Map[String, List[String]]()) { readQsPair }
    } else {
      readQsPair(rw)
    }
    semiColon ++ ampersand
  }

  private def readQsPair(pair: String, current: Map[String, List[String]] = Map.empty): Map[String, List[String]] = {
    (pair.split('=').toList).map { source =>
      if (source != null && source.trim().nonEmpty) {
        UrlCodingUtils.urlDecode(source, StandardCharsets.UTF_8, plusIsSpace = true, skip = Set.empty[Int])
      } else {
        ""
      }
    } match {
      case item :: Nil  => current + (item -> List[String]())
      case item :: rest =>
        if (!current.contains(item)) current + (item -> rest) else current + (item -> (rest ::: current(item)).distinct)
      case _ => current
    }
  }

  @nowarn("cat=deprecation")
  def apply(rawValue: String): MapQueryString = new MapQueryString(parseString(rawValue).toSeq, rawValue)
}
case class MapQueryString(initialValues: Seq[(String, Seq[String])], rawValue: String) {

  val uriPart: String = {
    "?" + mkString()
  }

  val empty = Map.empty[String, List[String]]

  def value: Value = Map(initialValues*)

  def normalize: MapQueryString = copy(
    SortedMap((initialValues filter (k => !MapQueryString.DEFAULT_EXCLUSIONS.contains(k._1)))*).toSeq
  )

  private def mkString(values: Value = value) = values map { case (k, v) =>
    v.map(s => s"${UrlCodingUtils.queryPartEncode(k)}=${UrlCodingUtils.queryPartEncode(s)}").mkString("&")
  } mkString "&"

  type Value = immutable.Map[String, Seq[String]]
}
