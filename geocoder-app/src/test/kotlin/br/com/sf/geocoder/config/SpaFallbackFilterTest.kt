package br.com.sf.geocoder.config

import br.com.sf.geocoder.config.rest.SpaFallbackFilter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.mock.http.server.reactive.MockServerHttpRequest
import org.springframework.mock.web.server.MockServerWebExchange
import org.springframework.web.server.WebFilterChain
import reactor.core.publisher.Mono

class SpaFallbackFilterTest {
	private fun forwardedPath(
		path: String,
		method: String = "GET",
		accept: MediaType? = MediaType.TEXT_HTML,
	): String {
		val builder =
			MockServerHttpRequest.method(
				org.springframework.http.HttpMethod
					.valueOf(method),
				path,
			)
		val request = if (accept != null) builder.header(HttpHeaders.ACCEPT, accept.toString()).build() else builder.build()
		var seen = ""
		val chain =
			WebFilterChain { exchange ->
				seen = exchange.request.path.value()
				Mono.empty()
			}
		SpaFallbackFilter().filter(MockServerWebExchange.from(request), chain).block()
		return seen
	}

	@Test
	fun `client routes get the index page`() {
		assertEquals("/index.html", forwardedPath("/solve/18"))
		assertEquals("/index.html", forwardedPath("/problem/new"))
		assertEquals("/index.html", forwardedPath("/does/not/exist"))
	}

	@Test
	fun `the root, the index and assets are left alone`() {
		assertEquals("/", forwardedPath("/"))
		assertEquals("/index.html", forwardedPath("/index.html"))
		assertEquals("/assets/index-abc.js", forwardedPath("/assets/index-abc.js"))
		assertEquals("/favicon.ico", forwardedPath("/favicon.ico"))
	}

	@Test
	fun `backend endpoints are left alone`() {
		listOf("/api/problems/1", "/ws/solution-state/1", "/actuator/health", "/v3/api-docs", "/swagger-ui/index.html").forEach {
			assertEquals(it, forwardedPath(it))
		}
	}

	@Test
	fun `only html navigations through GET are rewritten`() {
		assertEquals("/solve/18", forwardedPath("/solve/18", accept = MediaType.APPLICATION_JSON))
		assertEquals("/solve/18", forwardedPath("/solve/18", method = "POST"))
		assertEquals("/solve/18", forwardedPath("/solve/18", accept = null))
	}
}
