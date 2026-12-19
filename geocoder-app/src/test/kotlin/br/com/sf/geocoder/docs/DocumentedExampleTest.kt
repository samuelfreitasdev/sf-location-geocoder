package br.com.sf.geocoder.docs

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.SuggestedCoordinate
import br.com.sf.geocoder.solver.annealing.SimulatedAnnealing
import br.com.sf.geocoder.solver.bootstrap.BootstrapEstimator
import br.com.sf.geocoder.solver.dbscan.DbscanEstimator
import br.com.sf.geocoder.solver.geomedian.GeometricMedian
import br.com.sf.geocoder.solver.gmm.GmmEstimator
import br.com.sf.geocoder.solver.kde.KernelDensityEstimator
import br.com.sf.geocoder.solver.markov.MetropolisHastings
import br.com.sf.geocoder.solver.pso.ParticleSwarm
import br.com.sf.geocoder.solver.ransac.RansacEstimator
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.util.Locale
import kotlin.math.cos

/**
 * Keeps the solver documents honest: the answers of the shared example published in
 * `geocoder-solvers/FUNDAMENTALS*.md` must be what the solvers really return.
 */
class DocumentedExampleTest {
	private val solvers = File("../geocoder-solvers")
	private val lat0 = -8.0
	private val lng0 = -34.9
	private val metresPerLng = 111_320.0 * cos(Math.toRadians(lat0))

	private val points =
		listOf(0 to 0, 6 to 2, 2 to 7, 7 to 8, 4 to 4, 60 to 40)
			.map { (x, y) -> Coordinate(lat0 + y / 111_132.0, lng0 + x / metresPerLng) }

	private val answers: Map<String, () -> SuggestedCoordinate> =
		mapOf(
			"GmmSolver" to { GmmEstimator().solve(points) },
			"RansacSolver" to { RansacEstimator().solve(points) },
			"GeoMedianSolver" to { GeometricMedian().solve(points) },
			"DbscanSolver" to { DbscanEstimator().solve(points) },
			"KdeSolver" to { KernelDensityEstimator().solve(points) },
			"MarkovSolver" to { MetropolisHastings(seed = 1).solve(points) },
			"BootstrapSolver" to { BootstrapEstimator(seed = 1).solve(points).coordinate },
			"PsoSolver" to { ParticleSwarm(seed = 1).solve(points) },
			"AnnealingSolver" to { SimulatedAnnealing(seed = 1).solve(points) },
		)

	@Test
	fun `answers of the shared example are the ones written in the fundamentals pages`() {
		val rows =
			answers.map { (name, solve) ->
				val r = solve()
				val x = (r.lng - lng0) * metresPerLng
				val y = (r.lat - lat0) * 111_132.0
				"| `$name` | %.1f | %.1f | %.2f |".format(Locale.ROOT, x, y, r.confidence)
			}
		assertContainsAll("FUNDAMENTALS.md", rows)
		// Portuguese writes decimals with a comma
		assertContainsAll("FUNDAMENTALS.pt-BR.md", rows.map { it.replace('.', ',') })
	}

	private fun assertContainsAll(
		file: String,
		rows: List<String>,
	) {
		val text = File(solvers, file).readText()
		val missing = rows.filterNot { it in text }
		assertTrue(missing.isEmpty()) { "$file is out of date, expected rows:\n" + missing.joinToString("\n") }
	}
}
