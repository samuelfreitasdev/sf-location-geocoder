package br.com.sf.geocoder.controller

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.SolverSolution
import br.com.sf.geocoder.core.domain.model.SolverStatus
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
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
import org.springframework.test.web.reactive.server.expectBody
import org.springframework.test.web.reactive.server.returnResult
import org.testcontainers.containers.PostgreSQLContainer
import java.time.Duration

@ExtendWith(SpringExtension::class)
@AutoConfigureWebTestClient
@SpringBootTest(
	webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
	properties = ["geocoder.sample-data.enabled=false"],
)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SolverComparisonTest {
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

	private val truth = Coordinate(40.7484, -73.9857)
	private lateinit var problem: GeocoderProblem

	@BeforeEach
	fun setUp() {
		// a tight cluster around the truth plus a far outlier
		val points =
			(0 until 12).map { Coordinate(truth.lat + (it % 4 - 1.5) * 0.00002, truth.lng + (it / 4 - 1.0) * 0.00002) } +
				Coordinate(truth.lat + 0.02, truth.lng + 0.02)
		problem =
			webTestClient
				.post()
				.uri("/api/problems")
				.bodyValue(GeocoderProblem(0L, "Comparison", points))
				.exchange()
				.expectStatus()
				.isCreated
				.returnResult<GeocoderProblem>()
				.responseBody
				.blockFirst()!!
	}

	@AfterEach
	fun tearDown() {
		webTestClient
			.delete()
			.uri("/api/problems/${problem.id}")
			.exchange()
			.expectStatus()
			.isOk
	}

	private fun solve(solver: String) {
		webTestClient
			.mutate()
			.responseTimeout(Duration.ofMinutes(2))
			.build()
			.post()
			.uri("/api/solver/${problem.id}/solve/$solver")
			.exchange()
			.expectStatus()
			.isOk
	}

	private fun comparison(): List<SolverSolution> =
		webTestClient
			.get()
			.uri("/api/solver-history/${problem.id}/comparison")
			.exchange()
			.expectStatus()
			.isOk
			.expectBody<List<SolverSolution>>()
			.returnResult()
			.responseBody!!

	// the solvers run asynchronously: wait for real time, not the test scheduler's virtual one
	private fun awaitTerminated(vararg solvers: String): List<SolverSolution> {
		val deadline = System.nanoTime() + Duration.ofSeconds(90).toNanos()
		while (System.nanoTime() < deadline) {
			val rows = comparison()
			if (solvers.all { name -> rows.any { it.solver == name && it.status == SolverStatus.TERMINATED } }) return rows
			Thread.sleep(250)
		}
		throw AssertionError("Solvers ${solvers.toList()} did not terminate in time")
	}

	@Test
	fun `comparison is empty until a solver runs`() {
		assertTrue(comparison().isEmpty())
	}

	@Test
	fun `comparison keeps the latest result and metrics of each solver`() {
		solve("KdeSolver")
		solve("RansacSolver")

		val rows = awaitTerminated("KdeSolver", "RansacSolver").associateBy { it.solver }

		assertEquals(setOf("KdeSolver", "RansacSolver"), rows.keys)
		rows.values.forEach { row ->
			assertEquals(problem.id, row.problemId)
			assertTrue(kotlin.math.abs(row.coordinate.lat - truth.lat) < 0.0005, "${row.solver} lat ${row.coordinate.lat}")
			assertTrue(kotlin.math.abs(row.coordinate.lng - truth.lng) < 0.0005, "${row.solver} lng ${row.coordinate.lng}")
			val metrics = row.metrics!!
			assertEquals(13, metrics.totalPoints)
			assertNotNull(metrics.durationMs, "${row.solver} reports its duration")
		}
	}

	@Test
	fun `running a solver again replaces its row instead of adding one`() {
		solve("KdeSolver")
		awaitTerminated("KdeSolver")
		solve("KdeSolver")
		Thread.sleep(500)
		awaitTerminated("KdeSolver")

		assertEquals(1, comparison().count { it.solver == "KdeSolver" })
	}

	@Test
	fun `the problem list reports the point and run counts`() {
		solve("KdeSolver")
		awaitTerminated("KdeSolver")

		val summary =
			webTestClient
				.get()
				.uri("/api/problems?q=Comparison&size=50")
				.exchange()
				.expectStatus()
				.isOk
				.expectBody(String::class.java)
				.returnResult()
				.responseBody!!

		assertTrue(summary.contains("\"id\" : ${problem.id}"), summary)
		assertTrue(summary.contains("\"nLocations\" : 13"), summary)
		assertTrue(summary.contains("\"numSolverRequests\" : 1"), summary)
	}
}
