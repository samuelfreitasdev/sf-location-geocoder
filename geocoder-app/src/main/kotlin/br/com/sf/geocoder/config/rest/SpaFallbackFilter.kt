package br.com.sf.geocoder.config.rest

import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.server.ServerWebExchange
import org.springframework.web.server.WebFilter
import org.springframework.web.server.WebFilterChain
import reactor.core.publisher.Mono

/**
 * Serves the single page app for its client-side routes (`/solve/18`, `/problem/new`...), so that reloading the page
 * or opening a shared link does not end in a 404. Only browser navigations are rewritten: API, WebSocket, actuator,
 * Swagger and static assets keep their own handling (and their own 404).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class SpaFallbackFilter : WebFilter {
	override fun filter(
		exchange: ServerWebExchange,
		chain: WebFilterChain,
	): Mono<Void> = chain.filter(if (isSpaRoute(exchange)) exchange.mutate().request { it.path(INDEX) }.build() else exchange)

	private fun isSpaRoute(exchange: ServerWebExchange): Boolean {
		val request = exchange.request
		if (request.method != HttpMethod.GET) return false
		val path = request.path.pathWithinApplication().value()
		if (path == "/" || path == INDEX) return false
		if (BACKEND_PREFIXES.any { path == it || path.startsWith("$it/") }) return false
		if (path.substringAfterLast('/').contains('.')) return false // a file: let it 404 if missing
		return request.headers.accept.any { it.isCompatibleWith(MediaType.TEXT_HTML) }
	}

	private companion object {
		const val INDEX = "/index.html"
		val BACKEND_PREFIXES = listOf("/api", "/ws", "/actuator", "/v3", "/swagger-ui", "/webjars", "/hawtio", "/jolokia")
	}
}
