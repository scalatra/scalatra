package org.scalatra

import org.scalatra.test.scalatest.ScalatraWordSpec

class HeadSpec extends ScalatraWordSpec {
  addServlet(
    new ScalatraServlet {
      get("/") {
        response.addHeader("X-Powered-By", "caffeine")
        "poof -- watch me disappear"
      }
    },
    "/*"
  )

  addServlet(
    new ScalatraServlet {
      head("/ping") {
        response.addHeader("X-Route", "head-ping")
      }
      get("/users") {
        response.addHeader("X-Route", "get-users")
        "users"
      }
      get("/both") {
        response.addHeader("X-Route", "get-both")
        "both"
      }
      head("/both") {
        response.addHeader("X-Route", "head-both")
      }
      head("/passing") {
        pass()
      }
      get("/passing") {
        response.addHeader("X-Route", "get-passing")
        "passing"
      }
      post("/post-only") {
        "posted"
      }
    },
    "/explicit/*"
  )

  "A HEAD request" should {
    "return no body" in {
      head("/") {
        assert(response.body == "")
      }
    }
    "preserve headers" in {
      head("/") {
        assert(header("X-Powered-By") == "caffeine")
      }
    }
  }

  "A HEAD request to a servlet with explicit HEAD routes" should {
    "use the explicit HEAD route" in {
      head("/explicit/ping") {
        assert(status == 200)
        assert(header("X-Route") == "head-ping")
      }
    }
    "fall back to the GET route of a path without a HEAD route" in {
      head("/explicit/users") {
        assert(status == 200)
        assert(header("X-Route") == "get-users")
        assert(response.body == "")
      }
    }
    "prefer the HEAD route over the GET route of the same path" in {
      head("/explicit/both") {
        assert(status == 200)
        assert(header("X-Route") == "head-both")
      }
    }
    "fall back to the GET route when the HEAD route passes" in {
      head("/explicit/passing") {
        assert(status == 200)
        assert(header("X-Route") == "get-passing")
      }
    }
    "return 405 for a path with only a POST route" in {
      head("/explicit/post-only") {
        assert(status == 405)
      }
    }
    "return 404 for an unknown path" in {
      head("/explicit/unknown") {
        assert(status == 404)
      }
    }
  }

}
