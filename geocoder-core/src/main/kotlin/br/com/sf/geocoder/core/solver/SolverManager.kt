package br.com.sf.geocoder.core.solver

import br.com.sf.geocoder.core.domain.messages.SolutionRequestCommand
import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.domain.model.GeocoderSolutionRequest
import br.com.sf.geocoder.core.domain.model.SolverMetrics
import br.com.sf.geocoder.core.domain.model.SolverStatus
import br.com.sf.geocoder.core.solver.spi.Solver
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import java.time.Duration
import java.util.UUID
import java.util.concurrent.CancellationException
import java.util.concurrent.ConcurrentHashMap

private val logger = KotlinLogging.logger {}

class SolverManager(
	timeLimit: Duration,
) {
	private class UserCancellationException(
		val clear: Boolean,
	) : CancellationException("User cancellation command.")

	private val supervisorJob = SupervisorJob()
	private val managerScope = CoroutineScope(supervisorJob + Dispatchers.Default)
	private val solverKeys = ConcurrentHashMap<UUID, Job>()
	private val blackListedKeys = ConcurrentHashMap.newKeySet<UUID>()
	private val solverConfig = SolverConfig(timeLimit)

	fun solve(
		solverKey: UUID,
		solution: GeocoderSolution,
		solverName: String,
	): Flow<SolutionRequestCommand> {
		if (blackListedKeys.remove(solverKey)) {
			val cmd = wrapCommand(GeocoderSolutionRequest(solution, SolverStatus.TERMINATED, solverKey))
			return flowOf(cmd)
		}

		if (solverKeys.containsKey(solverKey)) return emptyFlow()

		val channel = Channel<SolutionRequestCommand>()
		var bestSolution = solution
		val startNanos = System.nanoTime()

		solverKeys[solverKey] =
			Solver
				.getSolverByName(solverName)
				.solve(solution, solverConfig)
				.onEach { emitted ->
					val timed = emitted.withDuration(startNanos)
					bestSolution = timed
					logger.info { "onEach: $solverKey | ${bestSolution.suggestedCoordinate} ($solverName)" }
					channel.send(wrapCommand(GeocoderSolutionRequest(timed, SolverStatus.RUNNING, solverKey)))
				}.onCompletion { ex ->
					logger.info { "onEnd: $solverKey | ${bestSolution.suggestedCoordinate} ($solverName)" }
					if (!bestSolution.isEmpty()) bestSolution = bestSolution.withDuration(startNanos)
					val failed = ex != null && ex !is CancellationException
					val status = if (failed) SolverStatus.NOT_SOLVED else SolverStatus.TERMINATED
					val solRequest = GeocoderSolutionRequest(bestSolution, status, solverKey)
					val shouldClear = ex is UserCancellationException && ex.clear
					channel.send(wrapCommand(solRequest, shouldClear))
					// after the send, so solve() has already stored the job
					solverKeys.remove(solverKey)
					channel.close()
				}.catch { logger.error(it) { "onError: $solverKey ($solverName)" } }
				.launchIn(managerScope)

		return channel.receiveAsFlow()
	}

	suspend fun cancelSolver(
		solverKey: UUID,
		currentStatus: SolverStatus,
		clear: Boolean,
	) {
		if (currentStatus == SolverStatus.ENQUEUED) blackListedKeys.add(solverKey)
		solverKeys.remove(solverKey)?.let {
			it.cancel(UserCancellationException(clear))
			it.join()
		}
	}

	fun destroy() {
		supervisorJob.cancel()
	}

	private fun GeocoderSolution.withDuration(startNanos: Long) =
		copy(metrics = (metrics ?: SolverMetrics()).copy(durationMs = (System.nanoTime() - startNanos) / NANOS_PER_MILLI))

	private fun wrapCommand(
		solutionRequest: GeocoderSolutionRequest,
		clear: Boolean = false,
	) = SolutionRequestCommand(solutionRequest, clear)

	private companion object {
		const val NANOS_PER_MILLI = 1_000_000L
	}
}
