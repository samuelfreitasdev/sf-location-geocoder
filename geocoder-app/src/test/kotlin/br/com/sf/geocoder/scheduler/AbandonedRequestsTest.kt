package br.com.sf.geocoder.scheduler

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.GeocoderRequest
import br.com.sf.geocoder.core.domain.model.SolverStatus
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderProblemPort
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderRequestPort
import kotlinx.coroutines.reactive.awaitSingle
import kotlinx.coroutines.runBlocking
import org.jooq.DSLContext
import org.jooq.generated.tables.references.GEOCODER_SOLVER_REQUEST
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.time.Duration
import java.time.Instant
import java.util.UUID

@SpringBootTest(properties = ["geocoder.sample-data.enabled=false"])
class AbandonedRequestsTest {
	@Autowired
	lateinit var problems: GeocoderProblemPort

	@Autowired
	lateinit var requests: GeocoderRequestPort

	@Autowired
	lateinit var dsl: DSLContext

	@Test
	fun `old requests that never finished are closed`() =
		runBlocking {
			val problem = problems.create(GeocoderProblem(0, "Abandoned", listOf(Coordinate(1.0, 1.0))))
			try {
				val oldEnqueued = request(problem.id, SolverStatus.ENQUEUED, age = Duration.ofHours(1))
				val oldRunning = request(problem.id, SolverStatus.RUNNING, age = Duration.ofHours(1))
				val newEnqueued = request(problem.id, SolverStatus.ENQUEUED, age = Duration.ZERO)

				requests.refreshSolverRequests(Duration.ofMinutes(5))

				assertEquals(SolverStatus.NOT_SOLVED, requests.currentSolverRequest(oldEnqueued)?.status)
				assertEquals(SolverStatus.TERMINATED, requests.currentSolverRequest(oldRunning)?.status)
				assertEquals(SolverStatus.ENQUEUED, requests.currentSolverRequest(newEnqueued)?.status)
			} finally {
				problems.deleteById(problem.id)
			}
		}

	private suspend fun request(
		problemId: Long,
		status: SolverStatus,
		age: Duration,
	): UUID {
		val key = UUID.randomUUID()
		requests.createRequest(GeocoderRequest(key, problemId, "GmmSolver", status))
		dsl
			.update(GEOCODER_SOLVER_REQUEST)
			.set(GEOCODER_SOLVER_REQUEST.UPDATED_AT, Instant.now() - age)
			.where(GEOCODER_SOLVER_REQUEST.REQUEST_KEY.eq(key))
			.awaitSingle()
		return key
	}
}
