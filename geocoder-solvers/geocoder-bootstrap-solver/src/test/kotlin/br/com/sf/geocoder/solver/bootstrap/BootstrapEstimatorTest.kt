package br.com.sf.geocoder.solver.bootstrap

import br.com.sf.geocoder.core.domain.model.Coordinate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random
import kotlin.math.cos
import kotlin.math.hypot

class BootstrapEstimatorTest {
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

	private val truth = Coordinate(lat0, lng0)

	@Test
	fun `estimate is close to the true center of a single cluster`() {
		val error = metersBetween(BootstrapEstimator(seed = 1).solve(cluster(60, 5.0, 7)).coordinate, truth)
		assertTrue(error < 5.0, "error=$error")
	}

	@Test
	fun `far outliers do not drag the estimate`() {
		val points = cluster(30, 4.0, 3) + List(5) { Coordinate(lat0 - 0.1 - it * 0.005, lng0 + 0.05) }
		val result = BootstrapEstimator(seed = 1).solve(points).coordinate
		val plainMean = Coordinate(points.map { it.lat }.average(), points.map { it.lng }.average())
		val error = metersBetween(result, truth)
		assertTrue(error < 6.0, "error=$error")
		assertTrue(metersBetween(plainMean, truth) > 500.0)
	}

	@Test
	fun `picks the denser of two clusters`() {
		val dense = cluster(40, 3.0, 1)
		val sparse = cluster(10, 3.0, 2, lat0 + 0.002, lng0 + 0.002)
		val error = metersBetween(BootstrapEstimator(seed = 1).solve(dense + sparse).coordinate, truth)
		assertTrue(error < 6.0, "error=$error")
	}

	@Test
	fun `is reproducible with a seed`() {
		val points = cluster(25, 5.0, 5)
		val a = BootstrapEstimator(seed = 9).solve(points).coordinate
		val b = BootstrapEstimator(seed = 9).solve(points).coordinate
		assertEquals(a.lat, b.lat)
		assertEquals(a.lng, b.lng)
	}

	@Test
	fun `without a seed stays close to the truth on every run`() {
		val points = cluster(60, 5.0, 7)
		repeat(5) {
			val error = metersBetween(BootstrapEstimator().solve(points).coordinate, truth)
			assertTrue(error < 5.0, "error=$error")
		}
	}

	@Test
	fun `reports a radius that grows with the noise`() {
		val tight = BootstrapEstimator(seed = 1).solve(cluster(40, 2.0, 3)).radius95Meters!!
		val loose = BootstrapEstimator(seed = 1).solve(cluster(40, 20.0, 3)).radius95Meters!!
		assertTrue(tight > 0.0 && loose > tight, "tight=$tight loose=$loose")
	}

	@Test
	fun `degenerate inputs`() {
		val solve = { points: List<Coordinate> -> BootstrapEstimator(seed = 1).solve(points).coordinate }
		assertEquals(0.0, solve(emptyList()).confidence)
		assertEquals(lat0, solve(listOf(Coordinate(lat0, lng0))).lat)
		val identical = solve(List(10) { Coordinate(lat0, lng0) })
		assertTrue(identical.lat.isFinite() && identical.lng.isFinite())
		assertTrue(metersBetween(identical, truth) < 1.0)
		assertEquals(lat0, solve(listOf(Coordinate(Double.NaN, 0.0), Coordinate(lat0, lng0))).lat)
	}
}
