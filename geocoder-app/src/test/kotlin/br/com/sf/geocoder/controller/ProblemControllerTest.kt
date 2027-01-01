package br.com.sf.geocoder.controller

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.returnResult
import java.util.Collections.singletonList

@ExtendWith(SpringExtension::class)
@AutoConfigureWebTestClient
@SpringBootTest(
	webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
	properties = ["geocoder.sample-data.enabled=false"],
)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ProblemControllerTest {
	@Autowired
	lateinit var webTestClient: WebTestClient

	@Test
	fun create() {
		val problem = `given a problem`()

		val problemCreated = `try to submit the problem`(problem)
		`try to get the problem`(problemCreated)
		`try to delete the problem`(problemCreated)
	}

	@Test
	fun `update answers 404 for a problem that does not exist`() {
		webTestClient
			.put()
			.uri("/api/problems/999999/update")
			.bodyValue(`given a problem`())
			.exchange()
			.expectStatus()
			.isNotFound
	}

	@Test
	fun `update saves an existing problem`() {
		val created = `try to submit the problem`(`given a problem`())

		webTestClient
			.put()
			.uri("/api/problems/${created.id}/update")
			.bodyValue(GeocoderProblem(created.id, "Renamed", created.points))
			.exchange()
			.expectStatus()
			.isOk

		webTestClient
			.get()
			.uri("/api/problems/${created.id}")
			.exchange()
			.expectBody()
			.jsonPath("$.name")
			.isEqualTo("Renamed")

		`try to delete the problem`(created)
	}

	@Test
	fun `an invalid problem answers 400`() {
		val created = `try to submit the problem`(`given a problem`())
		listOf(
			GeocoderProblem(0, "x".repeat(101), created.points),
			GeocoderProblem(0, " ", created.points),
			GeocoderProblem(0, "No points", emptyList()),
			GeocoderProblem(0, "Latitude", listOf(Coordinate(90.5, 0.0))),
			GeocoderProblem(0, "Longitude", listOf(Coordinate(0.0, -180.5))),
		).forEach { invalid ->
			listOf(
				webTestClient.post().uri("/api/problems"),
				webTestClient.post().uri("/api/problems/${created.id}/copy"),
				webTestClient.put().uri("/api/problems/${created.id}/update"),
			).forEach {
				it
					.bodyValue(invalid)
					.exchange()
					.expectStatus()
					.isBadRequest
			}
		}
		`try to delete the problem`(created)
	}

	@Test
	fun `list rejects a negative page or a size below one`() {
		listOf("page=-1", "size=0", "size=-1").forEach { query ->
			webTestClient
				.get()
				.uri("/api/problems?$query")
				.exchange()
				.expectStatus()
				.isBadRequest
		}
	}

	@Test
	fun `list caps the page size and survives a huge page number`() {
		webTestClient
			.get()
			.uri("/api/problems?size=1000000")
			.exchange()
			.expectStatus()
			.isOk
			.expectBody()
			.jsonPath("$.size")
			.isEqualTo(100)

		webTestClient
			.get()
			.uri("/api/problems?page=${Int.MAX_VALUE}&size=100")
			.exchange()
			.expectStatus()
			.isOk
			.expectBody()
			.jsonPath("$.content")
			.isEmpty
	}

	@Test
	fun `copy answers 201 with the new problem`() {
		val source = `try to submit the problem`(`given a problem`())

		val copy =
			webTestClient
				.post()
				.uri("/api/problems/${source.id}/copy")
				.bodyValue(GeocoderProblem(source.id, "Copy", source.points))
				.exchange()
				.expectStatus()
				.isCreated
				.returnResult<GeocoderProblem>()
				.responseBody
				.blockFirst()!!

		assertNotEquals(source.id, copy.id)
		assertEquals("Copy", copy.name)
		`try to get the problem`(copy)
		`try to delete the problem`(copy)
		`try to delete the problem`(source)
	}

	@Test
	fun `copy answers 404 for a problem that does not exist`() {
		webTestClient
			.post()
			.uri("/api/problems/999999/copy")
			.bodyValue(`given a problem`())
			.exchange()
			.expectStatus()
			.isNotFound
	}

	private fun `given a problem`(): GeocoderProblem =
		GeocoderProblem(
			0L,
			"Teste",
			singletonList(
				Coordinate(1.0, 1.0),
			),
		)

	private fun `try to submit the problem`(problem: GeocoderProblem): GeocoderProblem {
		// Creating problem
		return webTestClient
			.post()
			.uri("/api/problems")
			.bodyValue(problem)
			.exchange()
			.expectStatus()
			.isCreated
			.returnResult<GeocoderProblem>()
			.responseBody
			.blockFirst()!!
	}

	private fun `try to get the problem`(problem: GeocoderProblem) {
		webTestClient
			.get()
			.uri("/api/problems/${problem.id}")
			.exchange()
			.expectStatus()
			.isOk
	}

	private fun `try to delete the problem`(problem: GeocoderProblem) {
		// Deleting problem
		webTestClient
			.delete()
			.uri("/api/problems/${problem.id}")
			.exchange()
			.expectStatus()
			.isOk
	}
}
