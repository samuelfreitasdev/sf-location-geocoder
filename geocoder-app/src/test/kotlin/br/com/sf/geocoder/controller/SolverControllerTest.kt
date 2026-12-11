package br.com.sf.geocoder.controller

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.GeocoderSolutionRequest
import br.com.sf.geocoder.core.domain.model.SolverStatus
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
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
import java.time.Duration
import java.util.Collections.singletonList

@ExtendWith(SpringExtension::class)
@AutoConfigureWebTestClient
@SpringBootTest(
	webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
	properties = ["geocoder.sample-data.enabled=false"],
)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SolverControllerTest {
	companion object {
		val postgres: PostgreSQLContainer<*> =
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

	val defaultProblem =
		GeocoderProblem(
			0L,
			"Teste",
			singletonList(
				Coordinate(1.0, 1.0),
			),
		)

	lateinit var problemCreated: GeocoderProblem

	@BeforeEach
	fun setUp() {
		problemCreated = `try to submit the problem`(defaultProblem)
	}

	@AfterEach
	fun teardown() {
		`delete the problem`(problemCreated)
	}

	@Test
	fun solverTest() {
		`request to start the solver for`(problemCreated)
		`wait for the solver to terminate`(problemCreated)
	}

	// The solver runs asynchronously. Deleting the problem in the teardown while it is still storing its
	// result races with the solver's own transaction, so wait for it to finish for real (no virtual time).
	private fun `wait for the solver to terminate`(problem: GeocoderProblem) {
		val deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos()
		while (System.nanoTime() < deadline) {
			if (`request the problem solution`(problem).status == SolverStatus.TERMINATED) return
			Thread.sleep(250)
		}
		throw AssertionError("The solver of problem ${problem.id} did not terminate in time")
	}

	private fun `try to submit the problem`(problem: GeocoderProblem): GeocoderProblem =
		webTestClient
			.post()
			.uri("/api/problems")
			.bodyValue(problem)
			.exchange()
			.expectStatus()
			.isCreated
			.returnResult<GeocoderProblem>()
			.responseBody
			.blockFirst()!!

	private fun `request the problem solution`(problem: GeocoderProblem): GeocoderSolutionRequest =
		webTestClient
			.get()
			.uri("/api/solver/${problem.id}/solution")
			.exchange()
			.expectStatus()
			.isOk
			.returnResult<GeocoderSolutionRequest>()
			.responseBody
			.blockFirst()!!

	private fun `delete the problem`(problem: GeocoderProblem) {
		// Deleting problem
		webTestClient
			.delete()
			.uri("/api/problems/${problem.id}")
			.exchange()
			.expectStatus()
			.isOk
	}

	private fun `request to start the solver for`(problem: GeocoderProblem) {
		webTestClient
			.mutate()
			.responseTimeout(Duration.ofMinutes(5))
			.build()
			.post()
			.uri("/api/solver/${problem.id}/solve/MarkovSolver")
			.exchange()
			.expectStatus()
			.isOk
	}
}
