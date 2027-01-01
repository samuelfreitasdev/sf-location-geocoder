package br.com.sf.geocoder.core.solver

import br.com.sf.geocoder.core.domain.messages.CancelSolverCommand
import br.com.sf.geocoder.core.domain.messages.RequestSolverCommand
import br.com.sf.geocoder.core.domain.messages.SolutionRequestCommand
import br.com.sf.geocoder.core.domain.model.GeocoderRequest
import br.com.sf.geocoder.core.domain.model.GeocoderSolutionRequest
import br.com.sf.geocoder.core.domain.model.SolverStatus
import br.com.sf.geocoder.core.domain.ports.events.BroadcastPort
import br.com.sf.geocoder.core.domain.ports.events.SolverEventsPort
import br.com.sf.geocoder.core.domain.repository.SolverRepository
import br.com.sf.geocoder.core.solver.spi.Solver
import kotlinx.coroutines.flow.toList
import java.util.UUID

class SolverService(
	private val broadcastPort: BroadcastPort,
	private val solverEventsPort: SolverEventsPort,
	private val solverRepository: SolverRepository,
) {
	fun solverNames() = Solver.getNamedSolvers().keys

	suspend fun currentSolutionRequest(problemId: Long): GeocoderSolutionRequest? = solverRepository.currentSolutionRequest(problemId)

	suspend fun showStatus(problemId: Long): SolverStatus = solverRepository.currentSolverRequest(problemId)?.status ?: SolverStatus.NOT_SOLVED

	suspend fun update(
		solRequest: GeocoderSolutionRequest,
		clear: Boolean,
	): GeocoderSolutionRequest = solverRepository.addNewSolution(solRequest.solution, solRequest.solverKey!!, solRequest.status, clear)

	suspend fun enqueueSolverRequest(
		problemId: Long,
		solverName: String,
	): UUID? =
		solverRepository.enqueue(problemId, solverName)?.let { request ->
			solverRepository.currentSolutionRequest(problemId)?.let { solution ->
				solverEventsPort.enqueueRequestSolver(
					RequestSolverCommand(solution.solution, request.requestKey, solverName),
				)
			}
			request.requestKey
		}

	/** Stops every run of the problem that is not over yet. */
	suspend fun terminate(problemId: Long) = cancel(solverRepository.solverRequests(problemId).toList(), clear = false)

	/** Stops every run of the problem and erases the result of each solver. */
	suspend fun clear(problemId: Long) {
		val requests = solverRepository.solverRequests(problemId).toList()
		cancel(requests, clear = true)

		val solution = solverRepository.currentSolutionRequest(problemId)?.solution ?: return
		// the latest request of each solver: a running one erases its own result when it stops
		requests
			.associateBy { it.solver }
			.values
			.filter { it.status != SolverStatus.RUNNING }
			.forEach {
				solverEventsPort.enqueueSolutionRequest(
					SolutionRequestCommand(GeocoderSolutionRequest(solution, it.status, it.requestKey), true),
				)
			}
	}

	private suspend fun cancel(
		requests: List<GeocoderRequest>,
		clear: Boolean,
	) {
		requests
			.filter { it.status == SolverStatus.RUNNING || it.status == SolverStatus.ENQUEUED }
			.forEach { solverEventsPort.broadcastCancelSolver(CancelSolverCommand(it.requestKey, it.status, clear)) }
	}
}
