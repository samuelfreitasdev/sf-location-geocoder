package br.com.sf.geocoder.controller

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.GeocoderRequest
import br.com.sf.geocoder.core.domain.model.SolverStatus
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderProblemPort
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderRequestPort
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderSolutionPort
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.test.web.reactive.server.WebTestClient
import java.util.UUID

@AutoConfigureWebTestClient
@SpringBootTest(
	webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
	properties = ["geocoder.sample-data.enabled=false"],
)
class SolverCleanTest {
	@Autowired
	lateinit var webTestClient: WebTestClient

	@Autowired
	lateinit var problems: GeocoderProblemPort

	@Autowired
	lateinit var requests: GeocoderRequestPort

	@Autowired
	lateinit var solutions: GeocoderSolutionPort

	@Test
	fun `clean erases the result of every solver`() =
		runBlocking {
			val coordinate = Coordinate(1.0, 1.0)
			val problem = problems.create(GeocoderProblem(0, "Clean all", listOf(coordinate)))
			try {
				listOf("GmmSolver", "KdeSolver").forEach {
					val key = UUID.randomUUID()
					requests.createRequest(GeocoderRequest(key, problem.id, it, SolverStatus.ENQUEUED))
					solutions.upsertSolution(problem.id, SolverStatus.TERMINATED, coordinate, false, key)
				}

				webTestClient
					.post()
					.uri("/api/solver/${problem.id}/clean")
					.exchange()
					.expectStatus()
					.isOk

				// the results are erased through the queue, after the response
				withTimeout(10_000) {
					while (
						solutions.solutionsBySolver(problem.id).isNotEmpty() ||
						requests.requestsByProblemId(problem.id).toList().any { it.status != SolverStatus.NOT_SOLVED }
					) {
						delay(100)
					}
				}
			} finally {
				problems.deleteById(problem.id)
			}
		}
}
