package br.com.sf.geocoder.core.solver

import br.com.sf.geocoder.core.domain.messages.CancelSolverCommand
import br.com.sf.geocoder.core.domain.messages.RequestSolverCommand
import br.com.sf.geocoder.core.domain.messages.SolutionCommand
import br.com.sf.geocoder.core.domain.messages.SolutionRequestCommand
import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.GeocoderRequest
import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.domain.model.GeocoderSolutionRequest
import br.com.sf.geocoder.core.domain.model.SolverMetrics
import br.com.sf.geocoder.core.domain.model.SolverSolution
import br.com.sf.geocoder.core.domain.model.SolverStatus
import br.com.sf.geocoder.core.domain.ports.events.BroadcastPort
import br.com.sf.geocoder.core.domain.ports.events.SolverEventsPort
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderProblemPort
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderRequestPort
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderSolutionPort
import br.com.sf.geocoder.core.domain.repository.SolverRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration
import java.util.UUID

class SolverServiceTest {
	private val finished = request("FinishedSolver", SolverStatus.TERMINATED)
	private val running = request("RunningSolver", SolverStatus.RUNNING)
	private val enqueued = request("EnqueuedSolver", SolverStatus.ENQUEUED)
	private val requests = listOf(finished, running, enqueued)

	private val events = RecordingEvents()
	private val service =
		SolverService(
			object : BroadcastPort {
				override fun broadcastSolution(command: SolutionCommand) = Unit
			},
			events,
			SolverRepository(NoProblems, OneSolution, Requests(requests)),
		)

	@Test
	fun `terminate cancels every run of the problem that is not over`() =
		runTest {
			service.terminate(PROBLEM_ID)

			assertEquals(listOf(running.requestKey, enqueued.requestKey), events.cancelled.map { it.solverKey })
			assertEquals(emptyList<SolutionRequestCommand>(), events.solutions)
		}

	@Test
	fun `clean cancels every run and clears the result of the solvers that are not running`() =
		runTest {
			service.clear(PROBLEM_ID)

			assertEquals(listOf(running.requestKey, enqueued.requestKey), events.cancelled.map { it.solverKey })
			assertEquals(listOf(true, true), events.cancelled.map { it.clear })
			// a running solver clears its own result when it stops
			assertEquals(
				listOf(finished.requestKey, enqueued.requestKey),
				events.solutions.map { it.solutionRequest.solverKey },
			)
			assertEquals(listOf(true, true), events.solutions.map { it.clear })
		}

	private fun request(
		solver: String,
		status: SolverStatus,
	) = GeocoderRequest(UUID.randomUUID(), PROBLEM_ID, solver, status)

	private class RecordingEvents : SolverEventsPort {
		val cancelled = mutableListOf<CancelSolverCommand>()
		val solutions = mutableListOf<SolutionRequestCommand>()

		override fun enqueueSolutionRequest(command: SolutionRequestCommand) {
			solutions.add(command)
		}

		override fun broadcastCancelSolver(command: CancelSolverCommand) {
			cancelled.add(command)
		}

		override fun enqueueRequestSolver(command: RequestSolverCommand) = Unit
	}

	private class Requests(
		private val requests: List<GeocoderRequest>,
	) : GeocoderRequestPort {
		override fun requestsByProblemId(problemId: Long) = requests.asFlow()

		override suspend fun currentSolverRequest(problemId: Long) = requests.last()

		override suspend fun currentSolverRequest(solverKey: UUID) = requests.find { it.requestKey == solverKey }

		override suspend fun refreshSolverRequests(timeout: Duration) = 0

		override suspend fun createRequest(request: GeocoderRequest) = request

		override fun requestsByProblemIdAndSolverName(
			problemId: Long,
			solverName: String,
		): Flow<GeocoderRequest> = emptyFlow()
	}

	private object OneSolution : GeocoderSolutionPort {
		override suspend fun currentSolutionRequest(problemId: Long) =
			GeocoderSolutionRequest(
				GeocoderSolution(GeocoderProblem(problemId), Coordinate(1.0, 1.0)),
				SolverStatus.TERMINATED,
			)

		override suspend fun currentSolution(problemId: Long) = Coordinate.EMPTY

		override suspend fun upsertSolution(
			problemId: Long,
			solverStatus: SolverStatus,
			coordinate: Coordinate,
			clear: Boolean,
			uuid: UUID,
			metrics: SolverMetrics?,
		) = GeocoderSolutionRequest.EMPTY

		override suspend fun solutionsBySolver(problemId: Long) = emptyList<SolverSolution>()
	}

	private object NoProblems : GeocoderProblemPort {
		override fun findAll(
			query: String,
			offset: Int,
			limit: Int,
		) = emptyFlow<Nothing>()

		override suspend fun count(query: String) = 0L

		override suspend fun getById(problemId: Long) = null

		override suspend fun create(problem: GeocoderProblem) = problem

		override suspend fun deleteById(problemId: Long) = Unit

		override suspend fun update(
			id: Long,
			problem: GeocoderProblem,
		) = false
	}

	private companion object {
		const val PROBLEM_ID = 1L
	}
}
