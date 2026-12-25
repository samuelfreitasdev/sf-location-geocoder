package br.com.sf.geocoder.solver.fake

import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.solver.SolverConfig
import br.com.sf.geocoder.core.solver.spi.Solver
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Emits one solution and then keeps running until it is cancelled, to test cancelling a running solver. */
class SlowSolver : Solver() {
	override val name: String = "SlowSolver"

	override fun solveFlow(
		initialSolution: GeocoderSolution,
		config: SolverConfig,
	): Flow<GeocoderSolution> =
		flow {
			emit(GeocoderSolution(initialSolution.problem, initialSolution.problem.points.first()))
			awaitCancellation()
		}
}
