package br.com.sf.geocoder.core.solver

import br.com.sf.geocoder.core.domain.messages.SolutionRequestCommand
import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.domain.model.SolverStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Duration
import java.util.UUID

class SolverManagerTest {
	private lateinit var solverManager: SolverManager
	private lateinit var uuid: UUID
	private val solverName = "FakeSolver"

	private lateinit var problem: GeocoderProblem
	private lateinit var solution: GeocoderSolution

	@BeforeEach
	fun setUp() {
		solverManager = SolverManager(Duration.ofSeconds(2))
		uuid = UUID.randomUUID()

		problem =
			GeocoderProblem(
				1,
				"Problem",
				listOf(
					Coordinate(1.0, 1.0),
					Coordinate(2.0, 2.0),
				),
			)
		solution = GeocoderSolution(problem, Coordinate(1.5, 1.5))
	}

	@Test
	fun `test solve when solver key is blacklisted`() =
		runTest {
			solverManager.cancelSolver(uuid, SolverStatus.ENQUEUED, false)

			val resultFlow = solverManager.solve(uuid, solution, solverName)
			val result = resultFlow.first()

			assertEquals(
				result.solutionRequest.status,
				SolverStatus.TERMINATED,
				"Should return SolverStatus as TERMINATED when solver key is blacklisted",
			)
		}

	@Test
	fun `test solve when solver key already exists`() =
		runTest {
			solverManager.solve(uuid, solution, solverName)

			val result = solverManager.solve(uuid, solution, solverName).firstOrNull()
			assertNull(result, "Should return empty flow when solver key already exists")
		}

	@Test
	fun `a finished run is forgotten`() =
		runTest {
			solverManager.solve(uuid, solution, solverName).toList()

			val again = solverManager.solve(uuid, solution, solverName).toList()
			assertEquals(SolverStatus.TERMINATED, again.lastOrNull()?.solutionRequest?.status)
		}

	@Test
	fun `test cancelSolver before solve`() =
		runTest {
			solverManager.cancelSolver(uuid, SolverStatus.ENQUEUED, false)

			val resultFlow = solverManager.solve(uuid, solution, solverName)
			val result = resultFlow.first()

			assertEquals(
				result.solutionRequest.status,
				SolverStatus.TERMINATED,
				"Should return SolverStatus as TERMINATED when cancelSolver is called before solve",
			)
		}

	@Test
	fun `solutions emitted by a solver carry the execution time`() =
		runTest {
			val commands = solverManager.solve(uuid, solution, solverName).toList()

			assertEquals(SolverStatus.TERMINATED, commands.last().solutionRequest.status)
			commands.forEach {
				assertNotNull(
					it.solutionRequest.solution.metrics
						?.durationMs,
				)
			}
		}

	@Test
	fun `a cancellation before the start is used up by the first solve only`() =
		runTest {
			solverManager.cancelSolver(uuid, SolverStatus.ENQUEUED, false)

			val first = solverManager.solve(uuid, solution, solverName).toList()
			assertEquals(listOf(SolverStatus.TERMINATED), first.map { it.solutionRequest.status })

			val second = solverManager.solve(uuid, solution, solverName).toList()
			assertEquals(SolverStatus.RUNNING, second.first().solutionRequest.status)
			assertEquals(SolverStatus.TERMINATED, second.last().solutionRequest.status)
		}

	@Test
	fun `cancelling a running solver does not blacklist its key`() =
		runTest {
			val running = solverManager.solve(uuid, solution, "SlowSolver")
			assertEquals(SolverStatus.RUNNING, running.first().solutionRequest.status)

			solverManager.cancelSolver(uuid, SolverStatus.RUNNING, false)

			val again = solverManager.solve(uuid, solution, solverName).toList()
			assertEquals(SolverStatus.RUNNING, again.first().solutionRequest.status)
		}

	@Test
	fun `cancelling a running solver ends it with TERMINATED and carries the clear flag`() =
		runTest {
			suspend fun cancelWhileCollecting(clear: Boolean): SolutionRequestCommand {
				val key = UUID.randomUUID()
				val started = CompletableDeferred<Unit>()
				val collected =
					async {
						solverManager
							.solve(key, solution, "SlowSolver")
							.onEach { started.complete(Unit) }
							.toList()
					}
				started.await()
				solverManager.cancelSolver(key, SolverStatus.RUNNING, clear)
				return collected.await().last()
			}

			val cleared = cancelWhileCollecting(clear = true)
			val kept = cancelWhileCollecting(clear = false)

			assertEquals(SolverStatus.TERMINATED, cleared.solutionRequest.status)
			assertTrue(cleared.clear)
			assertEquals(SolverStatus.TERMINATED, kept.solutionRequest.status)
			assertFalse(kept.clear)
		}

	@Test
	fun `a run that fails ends as NOT_SOLVED`() =
		runTest {
			val commands = solverManager.solve(uuid, solution, "FailingSolver").toList()

			assertEquals(listOf(SolverStatus.NOT_SOLVED), commands.map { it.solutionRequest.status })
		}
}
