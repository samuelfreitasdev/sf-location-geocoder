package br.com.sf.geocoder.solver.markov

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.SuggestedCoordinate
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Estimates the "true" delivery coordinate from a history of noisy coordinates using a
 * Bayesian model sampled with random-walk Metropolis-Hastings.
 *
 * Model (in a local metric plane, meters):
 *  - mu = (x, y) is the unknown true location, flat prior;
 *  - sigma is the GPS/geocoding noise, log-uniform prior in [MIN_SIGMA, MAX_SIGMA];
 *  - each observation comes from a scale mixture of two isotropic Gaussians centered on mu:
 *    `(1 - OUTLIER_WEIGHT) * N(mu, sigma^2 I) + OUTLIER_WEIGHT * N(mu, W^2 I)`, where W is fixed to the overall
 *    spread of the data.
 *    The wide component gives heavy tails, so a few wrong geocodings (e.g. the neighbouring street)
 *    do not drag the estimate away from the dense cluster.
 *
 * Several independent chains start from dispersed points; the step size is tuned during burn-in only,
 * then frozen, so the retained draws are a valid Markov chain. Convergence is checked with the
 * Gelman-Rubin R-hat statistic across chains.
 */
class MetropolisHastings(
	private val burnIn: Int = 1_000,
	private val draws: Int = 3_000,
	private val chains: Int = 4,
	seed: Long? = null,
) {
	private val random: Random = if (seed != null) Random(seed) else Random()

	fun solve(points: List<Coordinate>): SuggestedCoordinate = solveDetailed(points).toSuggestedCoordinate()

	fun solveDetailed(points: List<Coordinate>): Result {
		val valid = points.filter { it.lat.isFinite() && it.lng.isFinite() }
		if (valid.isEmpty()) return Result(0.0, 0.0, 0.0, 0.0, Double.NaN, 0.0)
		if (valid.size < MIN_POINTS_FOR_MCMC) {
			val lat = valid.map { it.lat }.average()
			val lng = valid.map { it.lng }.average()
			return Result(lat, lng, if (valid.size == 1) 1.0 else 0.5, 0.0, Double.NaN, 0.0)
		}

		val projection = Projection.around(valid)
		val xs = DoubleArray(valid.size) { projection.x(valid[it]) }
		val ys = DoubleArray(valid.size) { projection.y(valid[it]) }

		val scale = initialScale(xs, ys)
		// Fixed scale of the outlier component: the overall (non robust) spread of the data, so that
		// far-away points are explained as outliers instead of inflating sigma
		val wide = max(overallSpread(xs, ys), MIN_OUTLIER_SCALE)
		val chainResults = List(chains) { runChain(xs, ys, scale, wide) }

		val pooledX = chainResults.flatMap { it.x.asIterable() }
		val pooledY = chainResults.flatMap { it.y.asIterable() }
		val meanX = pooledX.average()
		val meanY = pooledY.average()

		val rHat =
			maxOf(
				gelmanRubin(chainResults.map { it.x }),
				gelmanRubin(chainResults.map { it.y }),
				gelmanRubin(chainResults.map { it.logSigma }),
			)

		// 95% credible radius: 95th percentile of the distance between a draw and the posterior mean
		val distances = DoubleArray(pooledX.size) { hypot(pooledX[it] - meanX, pooledY[it] - meanY) }
		distances.sort()
		val radius95 = distances[((distances.size - 1) * 0.95).toInt()]

		val inlierShare = chainResults.map { it.inlierShare }.average()
		val converged = rHat < R_HAT_THRESHOLD

		return Result(
			lat = projection.lat(meanY),
			lng = projection.lng(meanX),
			confidence = if (converged) inlierShare else 0.0,
			radius95Meters = radius95,
			rHat = rHat,
			inlierShare = inlierShare,
		)
	}

	private fun runChain(
		xs: DoubleArray,
		ys: DoubleArray,
		scale: Double,
		wide: Double,
	): ChainDraws {
		val start = random.nextInt(xs.size)
		var x = xs[start]
		var y = ys[start]
		var logSigma = ln(scale) + random.nextGaussian() * 0.5
		logSigma = logSigma.coerceIn(LOG_MIN_SIGMA, LOG_MAX_SIGMA)
		var logPost = logPosterior(xs, ys, wide, x, y, logSigma)

		// Metropolis-within-Gibbs: location (x, y) and log-sigma are updated as two blocks, each with its own
		// step size, tuned only during burn-in so the retained draws come from a fixed kernel.
		var muStep = scale
		var sigmaStep = 0.5
		var muAccepted = 0
		var sigmaAccepted = 0
		val outX = DoubleArray(draws)
		val outY = DoubleArray(draws)
		val outLogSigma = DoubleArray(draws)
		var inlierSum = 0.0
		var inlierCount = 0

		val total = burnIn + draws
		for (iter in 0 until total) {
			val cx = x + random.nextGaussian() * muStep
			val cy = y + random.nextGaussian() * muStep
			val muCandidate = logPosterior(xs, ys, wide, cx, cy, logSigma)
			// symmetric proposal => ratio of posteriors; compare in log space to avoid underflow
			if (ln(random.nextDouble()) < muCandidate - logPost) {
				x = cx
				y = cy
				logPost = muCandidate
				muAccepted++
			}

			val cl = logSigma + random.nextGaussian() * sigmaStep
			if (cl in LOG_MIN_SIGMA..LOG_MAX_SIGMA) {
				val sigmaCandidate = logPosterior(xs, ys, wide, x, y, cl)
				if (ln(random.nextDouble()) < sigmaCandidate - logPost) {
					logSigma = cl
					logPost = sigmaCandidate
					sigmaAccepted++
				}
			}

			if (iter < burnIn) {
				if ((iter + 1) % ADAPT_EVERY == 0) {
					muStep = (muStep * exp(muAccepted.toDouble() / ADAPT_EVERY - TARGET_ACCEPTANCE)).coerceIn(1e-4, 1e5)
					sigmaStep = (sigmaStep * exp(sigmaAccepted.toDouble() / ADAPT_EVERY - TARGET_ACCEPTANCE)).coerceIn(1e-3, 5.0)
					muAccepted = 0
					sigmaAccepted = 0
				}
			} else {
				val d = iter - burnIn
				outX[d] = x
				outY[d] = y
				outLogSigma[d] = logSigma
				if (d % INLIER_EVERY == 0) {
					inlierSum += inlierResponsibility(xs, ys, wide, x, y, logSigma)
					inlierCount++
				}
			}
		}
		return ChainDraws(outX, outY, outLogSigma, inlierSum / inlierCount)
	}

	private fun logPosterior(
		xs: DoubleArray,
		ys: DoubleArray,
		wide: Double,
		x: Double,
		y: Double,
		logSigma: Double,
	): Double {
		val sigma = exp(logSigma)
		val inv2s = 1.0 / (2 * sigma * sigma)
		val inv2w = 1.0 / (2 * wide * wide)
		val normNarrow = 1.0 / (2 * PI * sigma * sigma)
		val normWide = 1.0 / (2 * PI * wide * wide)
		var sum = 0.0
		for (i in xs.indices) {
			val dx = xs[i] - x
			val dy = ys[i] - y
			val d2 = dx * dx + dy * dy
			val density =
				(1 - OUTLIER_WEIGHT) * normNarrow * exp(-d2 * inv2s) +
					OUTLIER_WEIGHT * normWide * exp(-d2 * inv2w)
			// the wide component keeps density > 0 for any realistic distance; guard anyway
			sum += ln(max(density, Double.MIN_VALUE))
		}
		// log-uniform prior on sigma is flat in log sigma; flat prior on mu => no extra terms
		return sum
	}

	/** Average posterior probability that an observation belongs to the narrow (inlier) component. */
	private fun inlierResponsibility(
		xs: DoubleArray,
		ys: DoubleArray,
		wide: Double,
		x: Double,
		y: Double,
		logSigma: Double,
	): Double {
		val sigma = exp(logSigma)
		var sum = 0.0
		for (i in xs.indices) {
			val dx = xs[i] - x
			val dy = ys[i] - y
			val d2 = dx * dx + dy * dy
			val narrow = (1 - OUTLIER_WEIGHT) / (sigma * sigma) * exp(-d2 / (2 * sigma * sigma))
			val broad = OUTLIER_WEIGHT / (wide * wide) * exp(-d2 / (2 * wide * wide))
			sum += if (narrow + broad > 0) narrow / (narrow + broad) else 0.0
		}
		return sum / xs.size
	}

	/** Robust spread: median distance to the coordinate-wise median, floored to keep sigma identifiable. */
	private fun initialScale(
		xs: DoubleArray,
		ys: DoubleArray,
	): Double {
		val mx = median(xs)
		val my = median(ys)
		val dist = DoubleArray(xs.size) { hypot(xs[it] - mx, ys[it] - my) }
		return max(median(dist), 1.0)
	}

	private fun overallSpread(
		xs: DoubleArray,
		ys: DoubleArray,
	): Double {
		val mx = xs.average()
		val my = ys.average()
		return sqrt((xs.sumOf { (it - mx) * (it - mx) } + ys.sumOf { (it - my) * (it - my) }) / (2.0 * xs.size))
	}

	private fun gelmanRubin(chains: List<DoubleArray>): Double {
		val m = chains.size
		val n = chains[0].size
		if (m < 2) return Double.NaN
		val means = chains.map { it.average() }
		val grand = means.average()
		val w =
			chains.indices
				.map { c ->
					val mean = means[c]
					chains[c].sumOf { (it - mean) * (it - mean) } / (n - 1)
				}.average()
		val b = n * means.sumOf { (it - grand) * (it - grand) } / (m - 1)
		if (w == 0.0) return 1.0
		val varPlus = (n - 1.0) / n * w + b / n
		return sqrt(varPlus / w)
	}

	private fun median(values: DoubleArray): Double {
		val s = values.sortedArray()
		return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
	}

	private fun hypot(
		a: Double,
		b: Double,
	) = sqrt(a * a + b * b)

	private class ChainDraws(
		val x: DoubleArray,
		val y: DoubleArray,
		val logSigma: DoubleArray,
		val inlierShare: Double,
	)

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
	 * @property confidence in [0, 1]: share of observations explained by the tight cluster; 0 if the chains did not converge.
	 * @property radius95Meters radius around the estimate that contains 95% of the posterior mass.
	 * @property rHat Gelman-Rubin statistic (close to 1.0 = converged; NaN when MCMC was not needed).
	 */
	data class Result(
		val lat: Double,
		val lng: Double,
		val confidence: Double,
		val radius95Meters: Double,
		val rHat: Double,
		val inlierShare: Double,
	) {
		fun toSuggestedCoordinate() = SuggestedCoordinate(lat = lat, lng = lng, confidence = confidence)
	}

	companion object {
		private const val MIN_POINTS_FOR_MCMC = 3
		private const val OUTLIER_WEIGHT = 0.2
		private const val MIN_OUTLIER_SCALE = 20.0
		private val LOG_MIN_SIGMA = ln(0.5)
		private val LOG_MAX_SIGMA = ln(50_000.0)
		private const val TARGET_ACCEPTANCE = 0.3
		private const val ADAPT_EVERY = 50
		private const val INLIER_EVERY = 20
		private const val R_HAT_THRESHOLD = 1.1
	}
}
