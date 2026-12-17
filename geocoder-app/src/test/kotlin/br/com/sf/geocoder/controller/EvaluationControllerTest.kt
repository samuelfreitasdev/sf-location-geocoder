package br.com.sf.geocoder.controller

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.evaluation.EvaluationReport
import br.com.sf.geocoder.core.evaluation.ProblemCategory
import br.com.sf.geocoder.core.evaluation.SolverRecommendation
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.returnResult
import org.testcontainers.containers.PostgreSQLContainer

@ExtendWith(SpringExtension::class)
@AutoConfigureWebTestClient
@SpringBootTest(
	webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
	properties = ["geocoder.sample-data.enabled=false"],
)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EvaluationControllerTest {
	companion object {
		private val postgres: PostgreSQLContainer<*> =
			PostgreSQLContainer<Nothing>("postgres:15-alpine")
				.apply {
					withDatabaseName("sf-location-geocoder")
					withUsername("postgres")
					withPassword("postgres")
				}

		@JvmStatic
		@BeforeAll
		fun beforeAll() {
			postgres.start()
		}

		@JvmStatic
		@AfterAll
		fun afterAll() {
			postgres.stop()
		}
	}

	@Autowired
	lateinit var webTestClient: WebTestClient

	@Test
	fun `evaluation scores every solver and is cached until refreshed`() {
		val report = report("/api/evaluation")
		assertTrue(report.overall.size >= 6, "every registered solver is evaluated")
		assertTrue(report.overall.all { it.failures == 0 })
		assertTrue(report.byCategory.any { it.category == ProblemCategory.OUTLIERS })

		// served from memory, then recomputed on demand
		assertEquals(report.results.size, report("/api/evaluation").results.size)
		assertEquals(report.results.size, report("/api/evaluation?refresh=true").results.size)
	}

	@Test
	fun `recommendation for a problem and 404 for an unknown one`() {
		val points = List(20) { Coordinate(-3.7373 + it * 0.000001, -38.6169 + (it % 3) * 0.000001) }
		val created =
			webTestClient
				.post()
				.uri("/api/problems")
				.bodyValue(GeocoderProblem(0L, "Recommendation", points))
				.exchange()
				.expectStatus()
				.isCreated
				.returnResult<GeocoderProblem>()
				.responseBody
				.blockFirst()!!

		val recommendation =
			webTestClient
				.get()
				.uri("/api/problems/${created.id}/recommendation")
				.exchange()
				.expectStatus()
				.isOk
				.returnResult<SolverRecommendation>()
				.responseBody
				.blockFirst()!!
		assertNotNull(recommendation.solver)
		assertNotNull(recommendation.category)

		webTestClient
			.get()
			.uri("/api/problems/999999/recommendation")
			.exchange()
			.expectStatus()
			.isNotFound
	}

	private fun report(uri: String): EvaluationReport =
		webTestClient
			.get()
			.uri(uri)
			.exchange()
			.expectStatus()
			.isOk
			.returnResult<EvaluationReport>()
			.responseBody
			.blockFirst()!!
}
