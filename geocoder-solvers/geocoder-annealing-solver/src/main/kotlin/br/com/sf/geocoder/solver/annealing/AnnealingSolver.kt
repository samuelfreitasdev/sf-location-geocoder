package br.com.sf.geocoder.solver.annealing

import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.domain.model.SolverMetrics
import br.com.sf.geocoder.core.solver.SolverConfig
import br.com.sf.geocoder.core.solver.spi.Solver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class AnnealingSolver : Solver() {
	override val name: String = NAME

	override fun solveFlow(
		initialSolution: GeocoderSolution,
		config: SolverConfig,
	): Flow<GeocoderSolution> =
		flow {
			val points = initialSolution.problem.points
			val coordinate = SimulatedAnnealing().solve(points)
			emit(GeocoderSolution(initialSolution.problem, coordinate, SolverMetrics.of(coordinate, points.size)))
		}.flowOn(Dispatchers.Default)

	companion object {
		const val NAME = "AnnealingSolver"
	}
}
