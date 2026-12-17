package br.com.sf.geocoder.solver.bootstrap

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.SuggestedCoordinate
import java.util.Random
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Estimates the delivery coordinate by bootstrap aggregation of the geometric median: the observations are
 * resampled with replacement many times, the geometric median of each resample is computed, and the estimate
 * is the coordinate-wise median of those. The spread of the resample estimates gives a 95% radius.
 * Stochastic: results differ slightly between runs unless a seed is given.
 */
class BootstrapEstimator(
	private val resamples: Int = 200,
	seed: Long? = null,
) {
	private val random = seed?.let { Random(it) } ?: Random()

	/** @property radius95Meters distance from the estimate that holds 95% of the resample estimates. */
	data class Result(
		val coordinate: SuggestedCoordinate,
		val radius95Meters: Double?,
	)

	fun solve(points: List<Coordinate>): Result {
		val valid = points.filter { it.lat.isFinite() && it.lng.isFinite() }
		if (valid.isEmpty()) return Result(SuggestedCoordinate(0.0, 0.0, 0.0), null)
		if (valid.size == 1) return Result(SuggestedCoordinate(valid[0].lat, valid[0].lng, 1.0), null)

		val projection = Projection.around(valid)
		val xs = DoubleArray(valid.size) { projection.x(valid[it]) }
		val ys = DoubleArray(valid.size) { projection.y(valid[it]) }
		val n = xs.size

		val estimatesX = DoubleArray(resamples)
		val estimatesY = DoubleArray(resamples)
		val sample = IntArray(n)
		repeat(resamples) { r ->
			for (i in 0 until n) sample[i] = random.nextInt(n)
			val (x, y) = geometricMedian(xs, ys, sample)
			estimatesX[r] = x
			estimatesY[r] = y
		}

		val x = median(estimatesX)
		val y = median(estimatesY)

		val spread = DoubleArray(resamples) { dist(estimatesX[it] - x, estimatesY[it] - y) }.also { it.sort() }
		val radius95 = spread[(ceil(0.95 * resamples).toInt() - 1).coerceIn(0, resamples - 1)]

		// confidence: share of observations within twice the median distance to the estimate
		val d = DoubleArray(n) { dist(xs[it] - x, ys[it] - y) }
		val limit = max(2 * median(d), MIN_LIMIT_METERS)
		val confidence = d.count { it <= limit }.toDouble() / n
		return Result(SuggestedCoordinate(projection.lat(y), projection.lng(x), confidence), radius95)
	}

	/** Weiszfeld's algorithm over the observations picked by [sample]. */
	private fun geometricMedian(
		xs: DoubleArray,
		ys: DoubleArray,
		sample: IntArray,
	): Pair<Double, Double> {
		var x = sample.sumOf { xs[it] } / sample.size
		var y = sample.sumOf { ys[it] } / sample.size
		for (iteration in 0 until MAX_ITERATIONS) {
			var sw = 0.0
			var sx = 0.0
			var sy = 0.0
			for (i in sample) {
				val w = 1.0 / max(dist(xs[i] - x, ys[i] - y), EPS)
				sw += w
				sx += w * xs[i]
				sy += w * ys[i]
			}
			val nx = sx / sw
			val ny = sy / sw
			val moved = dist(nx - x, ny - y)
			x = nx
			y = ny
			if (moved < TOLERANCE_METERS) break
		}
		return x to y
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
		private const val EPS = 1e-9
		private const val TOLERANCE_METERS = 1e-3
		private const val MAX_ITERATIONS = 100
		private const val MIN_LIMIT_METERS = 1.0
	}
}
