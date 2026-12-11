package br.com.sf.geocoder.solver.markov

import br.com.sf.geocoder.core.domain.model.Coordinate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random
import kotlin.math.cos
import kotlin.math.hypot

class MetropolisHastingsTest {
	private val lat0 = -3.7373
	private val lng0 = -38.6169

	private fun metersBetween(
		a: Coordinate,
		b: Coordinate,
	): Double {
		val dy = (a.lat - b.lat) * 111_132.0
		val dx = (a.lng - b.lng) * 111_320.0 * cos(Math.toRadians(a.lat))
		return hypot(dx, dy)
	}

	private fun cluster(
		n: Int,
		sigmaMeters: Double,
		seed: Long,
	): List<Coordinate> {
		val r = Random(seed)
		return List(n) {
			Coordinate(
				lat0 + r.nextGaussian() * sigmaMeters / 111_132.0,
				lng0 + r.nextGaussian() * sigmaMeters / (111_320.0 * cos(Math.toRadians(lat0))),
			)
		}
	}

	@Test
	fun `estimate is finite and close to the true center for longitudes around -38`() {
		val result = MetropolisHastings(seed = 1).solve(cluster(40, 5.0, 7))
		assertTrue(result.lat.isFinite() && result.lng.isFinite())
		assertTrue(metersBetween(result, Coordinate(lat0, lng0)) < 3.0)
	}

	@Test
	fun `outliers do not drag the estimate away from the dense cluster`() {
		val points = cluster(30, 4.0, 3) + List(5) { Coordinate(lat0 - 0.1 - it * 0.005, lng0 + 0.05) }
		val result = MetropolisHastings(seed = 2).solve(points)
		val plainMean = Coordinate(points.map { it.lat }.average(), points.map { it.lng }.average())
		assertTrue(metersBetween(result, Coordinate(lat0, lng0)) < 5.0)
		assertTrue(metersBetween(plainMean, Coordinate(lat0, lng0)) > 500.0)
	}

	@Test
	fun `chains converge and expose a sensible uncertainty radius`() {
		val detailed = MetropolisHastings(seed = 3).solveDetailed(cluster(60, 5.0, 11))
		assertTrue(detailed.rHat < 1.1, "rHat=${detailed.rHat}")
		assertTrue(detailed.radius95Meters in 0.1..5.0, "radius=${detailed.radius95Meters}")
		assertTrue(detailed.confidence in 0.5..1.0)
	}

	@Test
	fun `same seed gives the same result`() {
		val points = cluster(20, 5.0, 5)
		val a = MetropolisHastings(seed = 9).solve(points)
		val b = MetropolisHastings(seed = 9).solve(points)
		assertEquals(a.lat, b.lat)
		assertEquals(a.lng, b.lng)
	}

	@Test
	fun `degenerate inputs`() {
		assertEquals(0.0, MetropolisHastings(seed = 1).solve(emptyList()).confidence)
		val single = MetropolisHastings(seed = 1).solve(listOf(Coordinate(lat0, lng0)))
		assertEquals(lat0, single.lat)
		val identical = MetropolisHastings(seed = 1).solve(List(10) { Coordinate(lat0, lng0) })
		assertTrue(identical.lat.isFinite())
		assertFalse(identical.lng.isNaN())
		assertTrue(metersBetween(identical, Coordinate(lat0, lng0)) < 1.0)
	}
}
