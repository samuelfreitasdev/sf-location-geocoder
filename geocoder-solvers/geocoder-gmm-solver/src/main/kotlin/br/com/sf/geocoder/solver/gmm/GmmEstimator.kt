package br.com.sf.geocoder.solver.gmm

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.SuggestedCoordinate
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Estimates the delivery coordinate by fitting, with the EM algorithm, a mixture of one isotropic
 * Gaussian (the true location with GPS/geocoding noise) and a uniform background (wrong geocodings
 * anywhere in the bounding box). It is the deterministic, fast counterpart of the Bayesian
 * model used by the Markov solver.
 *
 * Initialization is robust (coordinate-wise median, sigma from the median distance), so the fit
 * locks on the densest cluster. The estimate is the Gaussian mean; the confidence is the average
 * responsibility of the Gaussian component (share of observations explained by the cluster).
 */
class GmmEstimator(
	private val maxIterations: Int = 200,
	private val toleranceMeters: Double = 1e-4,
) {
	fun solve(points: List<Coordinate>): SuggestedCoordinate {
		val valid = points.filter { it.lat.isFinite() && it.lng.isFinite() }
		if (valid.isEmpty()) return SuggestedCoordinate(0.0, 0.0, 0.0)
		if (valid.size == 1) return SuggestedCoordinate(valid[0].lat, valid[0].lng, 1.0)

		val projection = Projection.around(valid)
		val xs = DoubleArray(valid.size) { projection.x(valid[it]) }
		val ys = DoubleArray(valid.size) { projection.y(valid[it]) }
		val n = xs.size

		val bboxArea = (xs.max() - xs.min()) * (ys.max() - ys.min())
		val uniform = 1.0 / max(bboxArea, MIN_AREA_M2)

		var mx = median(xs)
		var my = median(ys)
		val d0 = DoubleArray(n) { sqrt((xs[it] - mx) * (xs[it] - mx) + (ys[it] - my) * (ys[it] - my)) }
		// median of a 2D Rayleigh distance is sigma * sqrt(2 ln 2)
		var sigma2 = max(MIN_SIGMA * MIN_SIGMA, median(d0).let { it * it } / (2 * ln(2.0)))
		var weight = 0.8
		val resp = DoubleArray(n)

		for (iteration in 0 until maxIterations) {
			var sr = 0.0
			var sx = 0.0
			var sy = 0.0
			for (i in 0 until n) {
				val d2 = (xs[i] - mx) * (xs[i] - mx) + (ys[i] - my) * (ys[i] - my)
				val g = weight * exp(-d2 / (2 * sigma2)) / (2 * PI * sigma2)
				resp[i] = g / (g + (1 - weight) * uniform)
				sr += resp[i]
				sx += resp[i] * xs[i]
				sy += resp[i] * ys[i]
			}
			if (sr < 1e-9) break
			val nx = sx / sr
			val ny = sy / sr
			var sd = 0.0
			for (i in 0 until n) sd += resp[i] * ((xs[i] - nx) * (xs[i] - nx) + (ys[i] - ny) * (ys[i] - ny))
			val moved = sqrt((nx - mx) * (nx - mx) + (ny - my) * (ny - my))
			mx = nx
			my = ny
			sigma2 = max(MIN_SIGMA * MIN_SIGMA, sd / (2 * sr))
			weight = min(0.99, max(0.01, sr / n))
			if (moved < toleranceMeters) break
		}

		return SuggestedCoordinate(projection.lat(my), projection.lng(mx), resp.average())
	}

	private fun median(values: DoubleArray): Double {
		val s = values.sortedArray()
		return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
	}

	companion object {
		private const val MIN_SIGMA = 0.5
		private const val MIN_AREA_M2 = 1_000_000.0
	}
}
