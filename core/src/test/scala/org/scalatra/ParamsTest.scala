package org.scalatra

import java.util.NoSuchElementException

import org.scalatra.test.scalatest.ScalatraFunSuite

import scala.io.Codec

object ParamsTestServlet {
  val NoSuchElement = "No Such Element"
}

class ParamsTestServlet extends ScalatraServlet {
  import org.scalatra.ParamsTestServlet.*

  get("/multiParams/:key") {
    multiParams(params("key")).mkString("[", ",", "]")
  }

  get("/multiParams/:key") {
    multiParams(params("key")).mkString("[", ",", "]")
  }

  get("/params/:key") {
    try {
      params(params("key"))
    } catch {
      case _: NoSuchElementException => NoSuchElement
    }
  }

  post("/read-body") {
    "body: " + request.body
  }

  private def formParams =
    multiParams.toList.sortBy(_._1).map { case (k, v) => k + "=" + v.mkString("[", ",", "]") }.mkString(" ")

  post("/form") { formParams }
  put("/form") { formParams }
  patch("/form") { formParams }
}

class ParamsTest extends ScalatraFunSuite {
  addServlet(classOf[ParamsTestServlet], "/*")

  test("supports multiple parameters") {
    get("/multiParams/numbers", "numbers" -> "one", "numbers" -> "two", "numbers" -> "three") {
      body should equal("[one,two,three]")
    }
  }

  test("supports multiple parameters with ruby like syntax") {
    get(
      "/multiParams/numbers_ruby",
      "numbers_ruby[]" -> "one",
      "numbers_ruby[]" -> "two",
      "numbers_ruby[]" -> "three"
    ) {
      body should equal("[one,two,three]")
    }
  }

  test("unknown multiParam returns an empty seq") {
    get("/multiParams/oops") {
      status should equal(200)
      body should equal("[]")
    }
  }

  test("params returns first value when multiple values present") {
    get("/params/numbers", "numbers" -> "one", "numbers" -> "two", "numbers" -> "three") {
      body should equal("one")
    }
  }

  test("params on unknown key throws NoSuchElementException") {
    get("/params/oops") {
      body should equal(ParamsTestServlet.NoSuchElement)
    }
  }

  test("can read the body of a post") {
    post("/read-body", "hi".getBytes(Codec.UTF8.charSet)) {
      body should equal("body: hi")
    }
  }

  private val form = Map("Content-Type" -> "application/x-www-form-urlencoded")

  test("an empty form body gives no parameters") {
    val empty = Array.emptyByteArray
    post("/form", empty, form) { (status, body) should equal((200, "")) }
    put("/form", empty, form) { (status, body) should equal((200, "")) }
    patch("/form", empty, form) { (status, body) should equal((200, "")) }
  }

  test("a PATCH form body gives the same parameters as a PUT body") {
    for (b <- List("a=1", "k", "k=", "a=b=c", "x&a=1", "a=1&", "a=1&a=2", "a=1;b=2", "a%20b=c+d")) {
      val bytes  = b.getBytes(Codec.UTF8.charSet)
      val viaPut = put("/form", bytes, form) { body }
      patch("/form", bytes, form) {
        withClue(s"body [$b]: ") {
          (status, body) should equal((200, viaPut))
        }
      }
    }
  }

  test("a PATCH form body with a name without = and a value with = is parsed") {
    patch("/form", "k&a=b=c".getBytes(Codec.UTF8.charSet), form) {
      body should equal("a=[b=c] k=[]")
    }
  }
}
