package br.com.sf.geocoder.solver.kde

import br.com.sf.geocoder.core.domain.model.Coordinate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random
import kotlin.math.cos
import kotlin.math.hypot

class KernelDensityEstimatorTest {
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
		centerLat: Double = lat0,
		centerLng: Double = lng0,
	): List<Coordinate> {
		val r = Random(seed)
		return List(n) {
			Coordinate(
				centerLat + r.nextGaussian() * sigmaMeters / 111_132.0,
				centerLng + r.nextGaussian() * sigmaMeters / (111_320.0 * cos(Math.toRadians(centerLat))),
			)
		}
	}

	@Test
	fun `estimate is close to the true center of a single cluster`() {
		val result = KernelDensityEstimator().solve(cluster(60, 5.0, 7))
		val error = metersBetween(result, Coordinate(lat0, lng0))
		// the KDE mode is a noisier estimator than the mean: require error within 1 sigma (5 m)
		assertTrue(error < 5.0, "error=$error")
	}

	@Test
	fun `far outliers do not drag the estimate`() {
		val points = cluster(30, 4.0, 3) + List(5) { Coordinate(lat0 - 0.1 - it * 0.005, lng0 + 0.05) }
		val result = KernelDensityEstimator().solve(points)
		val plainMean = Coordinate(points.map { it.lat }.average(), points.map { it.lng }.average())
		assertTrue(metersBetween(result, Coordinate(lat0, lng0)) < 5.0)
		assertTrue(metersBetween(plainMean, Coordinate(lat0, lng0)) > 500.0)
	}

	@Test
	fun `picks the denser of two clusters`() {
		val dense = cluster(40, 3.0, 1)
		val sparse = cluster(10, 3.0, 2, lat0 + 0.002, lng0 + 0.002)
		val result = KernelDensityEstimator().solve(dense + sparse)
		assertTrue(metersBetween(result, Coordinate(lat0, lng0)) < 5.0)
		assertTrue(result.confidence in 0.5..1.0)
	}

	@Test
	fun `is deterministic`() {
		val points = cluster(25, 5.0, 5)
		val a = KernelDensityEstimator().solve(points)
		val b = KernelDensityEstimator().solve(points)
		assertEquals(a.lat, b.lat)
		assertEquals(a.lng, b.lng)
	}

	@Test
	fun `explicit bandwidth is respected`() {
		val detailed = KernelDensityEstimator(bandwidthMeters = 7.0).solveDetailed(cluster(20, 5.0, 4))
		assertEquals(7.0, detailed.bandwidthMeters)
	}

	@Test
	fun `degenerate inputs`() {
		assertEquals(0.0, KernelDensityEstimator().solve(emptyList()).confidence)
		val single = KernelDensityEstimator().solve(listOf(Coordinate(lat0, lng0)))
		assertEquals(lat0, single.lat)
		val identical = KernelDensityEstimator().solve(List(10) { Coordinate(lat0, lng0) })
		assertTrue(identical.lat.isFinite() && identical.lng.isFinite())
		assertTrue(metersBetween(identical, Coordinate(lat0, lng0)) < 1.0)
		val nan = KernelDensityEstimator().solve(listOf(Coordinate(Double.NaN, 0.0), Coordinate(lat0, lng0)))
		assertEquals(lat0, nan.lat)
	}
}
