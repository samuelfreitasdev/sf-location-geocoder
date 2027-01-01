package br.com.sf.geocoder.controller

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody

@ExtendWith(SpringExtension::class)
@AutoConfigureWebTestClient
@SpringBootTest(
	webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
	properties = ["geocoder.sample-data.enabled=false"],
)
class SolveValidationTest {
	@Autowired
	lateinit var client: WebTestClient

	@Test
	fun `solving a problem that does not exist is not found`() {
		solve(999_999_999L, "KdeSolver").expectStatus().isNotFound
	}

	@Test
	fun `solving with an unknown solver is not found and stores no request`() {
		val id =
			client
				.post()
				.uri("/api/problems")
				.bodyValue(GeocoderProblem(0L, "validation", listOf(Coordinate(1.0, 1.0))))
				.exchange()
				.expectStatus()
				.isCreated
				.expectBody<GeocoderProblem>()
				.returnResult()
				.responseBody!!
				.id
		try {
			solve(id, "Nope").expectStatus().isNotFound

			client
				.get()
				.uri("/api/solver/$id/solution")
				.exchange()
				.expectBody()
				.jsonPath("$.status")
				.isEqualTo("NOT_SOLVED")
		} finally {
			client.delete().uri("/api/problems/$id").exchange()
		}
	}

	private fun solve(
		problemId: Long,
		solverName: String,
	) = client.post().uri("/api/solver/$problemId/solve/$solverName").exchange()
}
