package br.com.sf.geocoder.solver.pso

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.SuggestedCoordinate
import java.util.Random
import kotlin.math.max

/**
 * Estimates the delivery coordinate with particle swarm optimization of a robust loss: particles start on
 * observations and move under inertia, attraction to their own best position and to the swarm's best.
 * Stochastic: results differ slightly between runs unless a seed is given.
 */
class ParticleSwarm(
	private val particles: Int = 30,
	private val iterations: Int = 120,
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
		val px = DoubleArray(particles)
		val py = DoubleArray(particles)
		val vx = DoubleArray(particles)
		val vy = DoubleArray(particles)
		for (i in 0 until particles) {
			// the first particle starts on the coordinate-wise median, the others on random observations
			val j = random.nextInt(xs.size)
			px[i] = if (i == 0) loss.medianX else xs[j] + random.nextGaussian() * loss.scale
			py[i] = if (i == 0) loss.medianY else ys[j] + random.nextGaussian() * loss.scale
		}
		val bestX = px.copyOf()
		val bestY = py.copyOf()
		val best = DoubleArray(particles) { loss.at(px[it], py[it]) }
		var global = best.indices.minBy { best[it] }
		var gx = bestX[global]
		var gy = bestY[global]
		var gv = best[global]

		val maxSpeed = max(loss.scale, (xs.max() - xs.min() + ys.max() - ys.min()) / 10)
		repeat(iterations) {
			for (i in 0 until particles) {
				vx[i] = velocity(vx[i], px[i], bestX[i], gx, maxSpeed)
				vy[i] = velocity(vy[i], py[i], bestY[i], gy, maxSpeed)
				px[i] += vx[i]
				py[i] += vy[i]
				val value = loss.at(px[i], py[i])
				if (value < best[i]) {
					best[i] = value
					bestX[i] = px[i]
					bestY[i] = py[i]
					if (value < gv) {
						gv = value
						gx = px[i]
						gy = py[i]
					}
				}
			}
		}
		return gx to gy
	}

	private fun velocity(
		current: Double,
		position: Double,
		own: Double,
		swarm: Double,
		maxSpeed: Double,
	) = (
		INERTIA * current +
			PULL * random.nextDouble() * (own - position) +
			PULL * random.nextDouble() * (swarm - position)
	).coerceIn(-maxSpeed, maxSpeed)

	companion object {
		private const val INERTIA = 0.72
		private const val PULL = 1.49
	}
}
