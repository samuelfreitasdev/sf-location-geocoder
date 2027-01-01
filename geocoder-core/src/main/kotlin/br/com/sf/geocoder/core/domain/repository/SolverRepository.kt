package br.com.sf.geocoder.core.domain.repository

import br.com.sf.geocoder.core.domain.model.GeocoderRequest
import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.domain.model.GeocoderSolutionRequest
import br.com.sf.geocoder.core.domain.model.SolverStatus
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderProblemPort
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderRequestPort
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderSolutionPort
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class SolverRepository(
	private val vrpProblemPort: GeocoderProblemPort,
	private val vrpSolverSolutionPort: GeocoderSolutionPort,
	private val vrpSolverRequestPort: GeocoderRequestPort,
) {
	suspend fun enqueue(
		problemId: Long,
		solverName: String,
	): GeocoderRequest? =
		vrpSolverRequestPort.createRequest(
			GeocoderRequest(UUID.randomUUID(), problemId, solverName, SolverStatus.ENQUEUED),
		)

	fun solverRequests(problemId: Long): Flow<GeocoderRequest> = vrpSolverRequestPort.requestsByProblemId(problemId)

	suspend fun currentSolverRequest(problemId: Long): GeocoderRequest? = vrpSolverRequestPort.currentSolverRequest(problemId)

	suspend fun currentSolverRequest(requestKey: UUID): GeocoderRequest? = vrpSolverRequestPort.currentSolverRequest(requestKey)

	suspend fun currentSolutionRequest(problemId: Long): GeocoderSolutionRequest? = vrpSolverSolutionPort.currentSolutionRequest(problemId)

	suspend fun addNewSolution(
		sol: GeocoderSolution,
		uuid: UUID,
		solverStatus: SolverStatus,
		clear: Boolean,
	): GeocoderSolutionRequest =
		vrpSolverSolutionPort.upsertSolution(
			sol.problem.id,
			solverStatus,
			sol.suggestedCoordinate,
			clear,
			uuid,
			sol.metrics,
		)
}
