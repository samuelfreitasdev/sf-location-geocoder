package br.com.sf.geocoder.solver.annealing

import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Robust (Cauchy) loss over the observations, in metres: sum of ln(1 + (d / scale)^2).
 * Far points barely change it, so its minimum sits in the densest region.
 */
internal class RobustLoss(
	private val xs: DoubleArray,
	private val ys: DoubleArray,
) {
	val medianX = median(xs)
	val medianY = median(ys)

	/** Noise estimate from the median distance to the coordinate-wise median (Rayleigh: median = 1.177 sigma). */
	val scale = max(MIN_SCALE_METERS, median(DoubleArray(xs.size) { dist(xs[it] - medianX, ys[it] - medianY) }) / 1.177)

	fun at(
		x: Double,
		y: Double,
	): Double {
		var total = 0.0
		for (i in xs.indices) {
			val d = dist(xs[i] - x, ys[i] - y) / scale
			total += ln(1 + d * d)
		}
		return total
	}

	/** Share of observations within 3 sigma of the point. */
	fun confidence(
		x: Double,
		y: Double,
	) = xs.indices.count { dist(xs[it] - x, ys[it] - y) <= 3 * scale }.toDouble() / xs.size

	private fun median(values: DoubleArray): Double {
		val s = values.sortedArray()
		return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
	}

	private fun dist(
		a: Double,
		b: Double,
	) = sqrt(a * a + b * b)

	companion object {
		private const val MIN_SCALE_METERS = 1.0
	}
}
