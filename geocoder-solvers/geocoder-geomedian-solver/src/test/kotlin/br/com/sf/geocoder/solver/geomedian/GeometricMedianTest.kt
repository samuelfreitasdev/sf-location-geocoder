package br.com.sf.geocoder.solver.geomedian

import br.com.sf.geocoder.core.domain.model.Coordinate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random
import kotlin.math.cos
import kotlin.math.hypot

class GeometricMedianTest {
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
		val error = metersBetween(GeometricMedian().solve(cluster(60, 5.0, 7)), truth)
		assertTrue(error < 5.0, "error=$error")
	}

	@Test
	fun `far outliers do not drag the estimate`() {
		val points = cluster(30, 4.0, 3) + List(5) { Coordinate(lat0 - 0.1 - it * 0.005, lng0 + 0.05) }
		val result = GeometricMedian().solve(points)
		val plainMean = Coordinate(points.map { it.lat }.average(), points.map { it.lng }.average())
		val error = metersBetween(result, truth)
		assertTrue(error < 6.0, "error=$error")
		assertTrue(metersBetween(plainMean, truth) > 500.0)
	}

	@Test
	fun `picks the denser of two clusters`() {
		val dense = cluster(40, 3.0, 1)
		val sparse = cluster(10, 3.0, 2, lat0 + 0.002, lng0 + 0.002)
		val error = metersBetween(GeometricMedian().solve(dense + sparse), truth)
		assertTrue(error < 6.0, "error=$error")
	}

	@Test
	fun `is deterministic`() {
		val points = cluster(25, 5.0, 5)
		val a = GeometricMedian().solve(points)
		val b = GeometricMedian().solve(points)
		assertEquals(a.lat, b.lat)
		assertEquals(a.lng, b.lng)
	}

	@Test
	fun `degenerate inputs`() {
		assertEquals(0.0, GeometricMedian().solve(emptyList()).confidence)
		assertEquals(lat0, GeometricMedian().solve(listOf(Coordinate(lat0, lng0))).lat)
		val identical = GeometricMedian().solve(List(10) { Coordinate(lat0, lng0) })
		assertTrue(identical.lat.isFinite() && identical.lng.isFinite())
		assertTrue(metersBetween(identical, truth) < 1.0)
		assertEquals(lat0, GeometricMedian().solve(listOf(Coordinate(Double.NaN, 0.0), Coordinate(lat0, lng0))).lat)
	}
}
