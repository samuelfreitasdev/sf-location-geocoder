package br.com.sf.geocoder.solver.geomedian

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.solver.SolverConfig
import br.com.sf.geocoder.core.solver.spi.Solver
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration

class GeoMedianSolverTest {
	private val problem =
		GeocoderProblem(
			1,
			"p",
			List(20) { Coordinate(-3.7373 + (it % 5) * 0.00001, -38.6169 + (it % 4) * 0.00001) },
		)

	@Test
	fun `is discoverable by name through the ServiceLoader`() {
		assertNotNull(Solver.getNamedSolvers()[GeoMedianSolver.NAME])
	}

	@Test
	fun `emits a coordinate with metrics`() =
		runBlocking {
			val result =
				GeoMedianSolver()
					.solve(GeocoderSolution(problem, Coordinate.EMPTY), SolverConfig(Duration.ofSeconds(5)))
					.toList()
			assertEquals(1, result.size)
			val metrics = result.single().metrics
			assertNotNull(metrics)
			assertEquals(20, metrics!!.totalPoints)
			assertTrue(metrics.confidence!! in 0.0..1.0)
			assertTrue(metrics.inliers!! in 1..20)
		}
}
