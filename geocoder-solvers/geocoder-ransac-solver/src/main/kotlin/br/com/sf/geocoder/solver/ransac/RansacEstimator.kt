package br.com.sf.geocoder.solver.ransac

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.SuggestedCoordinate
import java.util.Random
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Estimates the delivery coordinate with RANSAC: candidate centers are drawn from the observations,
 * each candidate is scored by its number of inliers (points within a distance threshold), and the
 * best consensus set is refined by re-centering on the mean of its inliers.
 *
 * The inlier threshold is automatic when not given: 3 sigma, where sigma comes from the median
 * distance to the coordinate-wise median (robust to heavy contamination).
 * The random generator is seeded (default [DEFAULT_SEED]) so results are reproducible.
 */
class RansacEstimator(
	private val thresholdMeters: Double? = null,
	private val iterations: Int = 200,
	seed: Long = DEFAULT_SEED,
) {
	private val random = Random(seed)

	fun solve(points: List<Coordinate>): SuggestedCoordinate {
		val valid = points.filter { it.lat.isFinite() && it.lng.isFinite() }
		if (valid.isEmpty()) return SuggestedCoordinate(0.0, 0.0, 0.0)
		if (valid.size == 1) return SuggestedCoordinate(valid[0].lat, valid[0].lng, 1.0)

		val projection = Projection.around(valid)
		val xs = DoubleArray(valid.size) { projection.x(valid[it]) }
		val ys = DoubleArray(valid.size) { projection.y(valid[it]) }
		val n = xs.size

		val t = thresholdMeters ?: autoThreshold(xs, ys)

		var bestX = xs[0]
		var bestY = ys[0]
		var bestCount = -1
		repeat(min(iterations, n * 2)) {
			val i = random.nextInt(n)
			val count = countInliers(xs, ys, xs[i], ys[i], t)
			if (count > bestCount) {
				bestCount = count
				bestX = xs[i]
				bestY = ys[i]
			}
		}

		// refinement: move the center to the mean of its inliers until the consensus set is stable
		repeat(REFINE_STEPS) {
			val inliers = xs.indices.filter { dist(xs[it] - bestX, ys[it] - bestY) <= t }
			if (inliers.isEmpty()) return@repeat
			bestX = inliers.map { xs[it] }.average()
			bestY = inliers.map { ys[it] }.average()
		}
		val finalCount = countInliers(xs, ys, bestX, bestY, t)
		return SuggestedCoordinate(projection.lat(bestY), projection.lng(bestX), finalCount.toDouble() / n)
	}

	private fun countInliers(
		xs: DoubleArray,
		ys: DoubleArray,
		cx: Double,
		cy: Double,
		t: Double,
	) = xs.indices.count { dist(xs[it] - cx, ys[it] - cy) <= t }

	private fun autoThreshold(
		xs: DoubleArray,
		ys: DoubleArray,
	): Double {
		val mx = median(xs)
		val my = median(ys)
		val d = DoubleArray(xs.size) { dist(xs[it] - mx, ys[it] - my) }
		// median of a 2D Rayleigh distance is sigma * sqrt(2 ln 2) ~= 1.177 sigma
		val sigma = median(d) / 1.177
		return max(MIN_THRESHOLD_METERS, 3 * sigma)
	}

	private fun median(values: DoubleArray): Double {
		val s = values.sortedArray()
		return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
	}

	private fun dist(
		a: Double,
		b: Double,
	) = sqrt(a * a + b * b)

	companion object {
		const val DEFAULT_SEED = 42L
		private const val MIN_THRESHOLD_METERS = 1.0
		private const val REFINE_STEPS = 5
	}
}
