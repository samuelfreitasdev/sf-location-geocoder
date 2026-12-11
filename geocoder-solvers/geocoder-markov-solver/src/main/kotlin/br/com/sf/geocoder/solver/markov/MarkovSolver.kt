package br.com.sf.geocoder.solver.markov

import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.domain.model.SolverMetrics
import br.com.sf.geocoder.core.solver.SolverConfig
import br.com.sf.geocoder.core.solver.spi.Solver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class MarkovSolver : Solver() {
	override val name: String = NAME

	override fun solveFlow(
		initialSolution: GeocoderSolution,
		config: SolverConfig,
	): Flow<GeocoderSolution> =
		flow {
			val points = initialSolution.problem.points
			val result = MetropolisHastings().solveDetailed(points)
			val coordinate = result.toSuggestedCoordinate()
			emit(
				GeocoderSolution(
					initialSolution.problem,
					coordinate,
					SolverMetrics.of(coordinate, points.size, radius95Meters = result.radius95Meters),
				),
			)
		}.flowOn(Dispatchers.Default)

	companion object {
		const val NAME = "MarkovSolver"
	}
}
