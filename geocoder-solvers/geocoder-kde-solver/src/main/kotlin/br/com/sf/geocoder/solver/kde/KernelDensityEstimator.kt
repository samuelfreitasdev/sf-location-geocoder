package br.com.sf.geocoder.solver.kde

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.SuggestedCoordinate
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Estimates the "true" delivery coordinate as the global mode of a 2D Gaussian kernel density
 * estimate (KDE) built over the historical coordinates (in a local metric plane, meters).
 *
 * Steps:
 *  1. project points to meters around the centroid;
 *  2. bandwidth `h` from Silverman's rule using a robust spread (min of std-dev and IQR / 1.34),
 *     so outliers do not inflate the bandwidth;
 *  3. mean-shift ascent from every point converges to a local density mode;
 *  4. the mode with the highest density is the estimate.
 *
 * Deterministic: no random numbers are used.
 */
class KernelDensityEstimator(
	private val bandwidthMeters: Double? = null,
	private val maxIterations: Int = 100,
	private val toleranceMeters: Double = 0.01,
) {
	fun solve(points: List<Coordinate>): SuggestedCoordinate = solveDetailed(points).toSuggestedCoordinate()

	fun solveDetailed(points: List<Coordinate>): Result {
		val valid = points.filter { it.lat.isFinite() && it.lng.isFinite() }
		if (valid.isEmpty()) return Result(0.0, 0.0, 0.0, 0.0, 0.0)
		if (valid.size == 1) return Result(valid[0].lat, valid[0].lng, 1.0, 0.0, 0.0)

		val projection = Projection.around(valid)
		val xs = DoubleArray(valid.size) { projection.x(valid[it]) }
		val ys = DoubleArray(valid.size) { projection.y(valid[it]) }

		val h = bandwidthMeters ?: silvermanBandwidth(xs, ys)

		var bestX = 0.0
		var bestY = 0.0
		var bestDensity = Double.NEGATIVE_INFINITY
		for (i in xs.indices) {
			val (mx, my) = meanShift(xs, ys, xs[i], ys[i], h)
			val d = density(xs, ys, mx, my, h)
			if (d > bestDensity) {
				bestDensity = d
				bestX = mx
				bestY = my
			}
		}

		// confidence: share of observations within 4h (about 2 sigma, since h is about sigma / 2) of the mode
		val limit = 4 * h
		val inside = xs.indices.count { hypot(xs[it] - bestX, ys[it] - bestY) <= limit }
		return Result(
			lat = projection.lat(bestY),
			lng = projection.lng(bestX),
			confidence = inside.toDouble() / xs.size,
			bandwidthMeters = h,
			density = bestDensity,
		)
	}

	private fun meanShift(
		xs: DoubleArray,
		ys: DoubleArray,
		startX: Double,
		startY: Double,
		h: Double,
	): Pair<Double, Double> {
		var x = startX
		var y = startY
		repeat(maxIterations) {
			var sw = 0.0
			var sx = 0.0
			var sy = 0.0
			for (i in xs.indices) {
				val w = kernel(hypot(xs[i] - x, ys[i] - y) / h)
				sw += w
				sx += w * xs[i]
				sy += w * ys[i]
			}
			if (sw <= 0.0) return Pair(x, y)
			val nx = sx / sw
			val ny = sy / sw
			val moved = hypot(nx - x, ny - y)
			x = nx
			y = ny
			if (moved < toleranceMeters) return Pair(x, y)
		}
		return Pair(x, y)
	}

	private fun density(
		xs: DoubleArray,
		ys: DoubleArray,
		x: Double,
		y: Double,
		h: Double,
	): Double {
		var s = 0.0
		for (i in xs.indices) s += kernel(hypot(xs[i] - x, ys[i] - y) / h)
		return s / (xs.size * h * h * 2 * Math.PI)
	}

	private fun kernel(u: Double) = exp(-0.5 * u * u)

	/** Silverman's rule in 2D: h = sigma * n^(-1/6), with a robust sigma and a floor to avoid h = 0. */
	private fun silvermanBandwidth(
		xs: DoubleArray,
		ys: DoubleArray,
	): Double {
		val sigma = (robustSpread(xs) + robustSpread(ys)) / 2
		return max(MIN_BANDWIDTH, sigma * Math.pow(xs.size.toDouble(), -1.0 / 6.0))
	}

	private fun robustSpread(values: DoubleArray): Double {
		val mean = values.average()
		val std = sqrt(values.sumOf { (it - mean) * (it - mean) } / (values.size - 1))
		val s = values.sortedArray()
		val iqr = quantile(s, 0.75) - quantile(s, 0.25)
		val robust = iqr / 1.34
		return if (robust > 0.0) min(std, robust) else std
	}

	private fun quantile(
		sorted: DoubleArray,
		q: Double,
	): Double {
		val pos = (sorted.size - 1) * q
		val lo = pos.toInt()
		val hi = min(lo + 1, sorted.size - 1)
		return sorted[lo] + (pos - lo) * (sorted[hi] - sorted[lo])
	}

	private fun hypot(
		a: Double,
		b: Double,
	) = sqrt(a * a + b * b)

	/** Equirectangular projection around the data centroid; accurate to well under 1 m for areas of a few km. */
	private class Projection(
		private val lat0: Double,
		private val lng0: Double,
	) {
		private val mPerDegLat = 111_132.0
		private val mPerDegLng = 111_320.0 * cos(Math.toRadians(lat0))

		fun x(c: Coordinate) = (c.lng - lng0) * mPerDegLng

		fun y(c: Coordinate) = (c.lat - lat0) * mPerDegLat

		fun lng(x: Double) = lng0 + x / mPerDegLng

		fun lat(y: Double) = lat0 + y / mPerDegLat

		companion object {
			fun around(points: List<Coordinate>) = Projection(points.map { it.lat }.average(), points.map { it.lng }.average())
		}
	}

	/**
	 * @property confidence in [0, 1]: share of observations within 4 bandwidths of the mode.
	 * @property bandwidthMeters kernel bandwidth used.
	 * @property density KDE value at the mode (1/m^2).
	 */
	data class Result(
		val lat: Double,
		val lng: Double,
		val confidence: Double,
		val bandwidthMeters: Double,
		val density: Double,
	) {
		fun toSuggestedCoordinate() = SuggestedCoordinate(lat = lat, lng = lng, confidence = confidence)
	}

	companion object {
		private const val MIN_BANDWIDTH = 0.5
	}
}
