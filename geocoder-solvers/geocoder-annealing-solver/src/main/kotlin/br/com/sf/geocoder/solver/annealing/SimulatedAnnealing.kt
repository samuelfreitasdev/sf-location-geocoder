package br.com.sf.geocoder.solver.annealing

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.SuggestedCoordinate
import java.util.Random
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow

/**
 * Estimates the delivery coordinate with simulated annealing over a robust loss: a random walk that accepts
 * worse positions while the temperature is high, so it can leave local minima, with steps and temperature
 * shrinking over time. Several restarts guard against a bad start.
 * Stochastic: results differ slightly between runs unless a seed is given.
 */
class SimulatedAnnealing(
	private val restarts: Int = 4,
	private val iterations: Int = 1500,
	seed: Long? = null,
) {
	private val random = seed?.let { Random(it) } ?: Random()

	fun solve(points: List<Coordinate>): SuggestedCoordinate {
		val valid = points.filter { it.lat.isFinite() && it.lng.isFinite() }
		if (valid.isEmpty()) return SuggestedCoordinate(0.0, 0.0, 0.0)
		if (valid.size == 1) return SuggestedCoordinate(valid[0].lat, valid[0].lng, 1.0)

		val projection = Projection.around(valid)
		val xs = DoubleArray(valid.size) { projection.x(valid[it]) }
		val ys = DoubleArray(valid.size) { projection.y(valid[it]) }
		val loss = RobustLoss(xs, ys)

		val (x, y) = minimize(xs, ys, loss)
		return SuggestedCoordinate(projection.lat(y), projection.lng(x), loss.confidence(x, y))
	}

	private fun minimize(
		xs: DoubleArray,
		ys: DoubleArray,
		loss: RobustLoss,
	): Pair<Double, Double> {
		val firstStep = max(loss.scale, (xs.max() - xs.min() + ys.max() - ys.min()) / 4)
		val lastStep = loss.scale / 50
		var bestX = loss.medianX
		var bestY = loss.medianY
		var best = loss.at(bestX, bestY)

		repeat(restarts) { run ->
			val j = random.nextInt(xs.size)
			var x = if (run == 0) loss.medianX else xs[j]
			var y = if (run == 0) loss.medianY else ys[j]
			var value = loss.at(x, y)
			for (k in 0 until iterations) {
				// geometric cooling of both the temperature and the step size
				val progress = k.toDouble() / iterations
				val temperature = FIRST_TEMPERATURE * (LAST_TEMPERATURE / FIRST_TEMPERATURE).pow(progress)
				val step = firstStep * (lastStep / firstStep).pow(progress)
				val nx = x + random.nextGaussian() * step
				val ny = y + random.nextGaussian() * step
				val next = loss.at(nx, ny)
				if (next <= value || random.nextDouble() < exp((value - next) / temperature)) {
					x = nx
					y = ny
					value = next
					if (value < best) {
						best = value
						bestX = x
						bestY = y
					}
				}
			}
		}
		return bestX to bestY
	}

	companion object {
		private const val FIRST_TEMPERATURE = 2.0
		private const val LAST_TEMPERATURE = 0.001
	}
}
