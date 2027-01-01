package br.com.sf.geocoder.controller

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import java.time.Duration

@ExtendWith(SpringExtension::class)
@AutoConfigureWebTestClient
@SpringBootTest(
	webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
	properties = ["geocoder.sample-data.enabled=false"],
)
class SolverHistorySolutionsTest {
	@Autowired
	lateinit var client: WebTestClient

	@Test
	fun `there is no solution for a problem that does not exist`() {
		solutions(999_999_999L).expectStatus().isNotFound
	}

	@Test
	fun `the solution is answered once the problem has been solved`() {
		val point = Coordinate(1.0, 1.0)
		val id =
			client
				.post()
				.uri("/api/problems")
				.bodyValue(GeocoderProblem(0L, "history", listOf(point)))
				.exchange()
				.expectStatus()
				.isCreated
				.expectBody<GeocoderProblem>()
				.returnResult()
				.responseBody!!
				.id
		try {
			solutions(id).expectStatus().isNotFound

			client
				.post()
				.uri("/api/solver/$id/solve/GeoMedianSolver")
				.exchange()
				.expectStatus()
				.isOk
			val deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos()
			while (solutions(id).returnResult(String::class.java).status.value() != 200 && System.nanoTime() < deadline) {
				Thread.sleep(100)
			}

			solutions(id)
				.expectStatus()
				.isOk
				.expectBody<Coordinate>()
				.consumeWith { assertEquals(point, it.responseBody) }
		} finally {
			client.delete().uri("/api/problems/$id").exchange()
		}
	}

	private fun solutions(problemId: Long) = client.get().uri("/api/solver-history/$problemId/solutions").exchange()
}
