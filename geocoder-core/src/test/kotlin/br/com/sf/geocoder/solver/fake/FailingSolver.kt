package br.com.sf.geocoder.solver.fake

import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.solver.SolverConfig
import br.com.sf.geocoder.core.solver.spi.Solver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FailingSolver : Solver() {
	override val name: String = "FailingSolver"

	override fun solveFlow(
		initialSolution: GeocoderSolution,
		config: SolverConfig,
	): Flow<GeocoderSolution> = flow { error("This solver always fails") }
}
