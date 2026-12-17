package br.com.sf.geocoder.solver.bootstrap

import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.domain.model.SolverMetrics
import br.com.sf.geocoder.core.solver.SolverConfig
import br.com.sf.geocoder.core.solver.spi.Solver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class BootstrapSolver : Solver() {
	override val name: String = NAME

	override fun solveFlow(
		initialSolution: GeocoderSolution,
		config: SolverConfig,
	): Flow<GeocoderSolution> =
		flow {
			val points = initialSolution.problem.points
			val result = BootstrapEstimator().solve(points)
			emit(
				GeocoderSolution(
					initialSolution.problem,
					result.coordinate,
					SolverMetrics.of(result.coordinate, points.size, radius95Meters = result.radius95Meters),
				),
			)
		}.flowOn(Dispatchers.Default)

	companion object {
		const val NAME = "BootstrapSolver"
	}
}
