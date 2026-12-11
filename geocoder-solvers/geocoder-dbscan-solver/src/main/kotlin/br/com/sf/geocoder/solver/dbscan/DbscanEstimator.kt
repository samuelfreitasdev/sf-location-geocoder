package br.com.sf.geocoder.solver.dbscan

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.SuggestedCoordinate
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Estimates the delivery coordinate with DBSCAN density clustering in a local metric plane:
 * the largest cluster is taken as the "true" location and its centroid is the estimate; points
 * labelled as noise (isolated wrong geocodings) are ignored.
 *
 * `eps` is chosen automatically when not given: 1.5x the median distance to the `minPts`-th
 * nearest neighbour (k-distance heuristic), with a floor of [MIN_EPS_METERS].
 * Deterministic. Complexity O(n^2), fine for the history sizes this problem deals with.
 */
class DbscanEstimator(
	private val epsMeters: Double? = null,
	private val minPts: Int = 4,
) {
	fun solve(points: List<Coordinate>): SuggestedCoordinate {
		val valid = points.filter { it.lat.isFinite() && it.lng.isFinite() }
		if (valid.isEmpty()) return SuggestedCoordinate(0.0, 0.0, 0.0)
		if (valid.size == 1) return SuggestedCoordinate(valid[0].lat, valid[0].lng, 1.0)

		val projection = Projection.around(valid)
		val xs = DoubleArray(valid.size) { projection.x(valid[it]) }
		val ys = DoubleArray(valid.size) { projection.y(valid[it]) }
		val n = xs.size

		val eps = epsMeters ?: autoEps(xs, ys)
		val labels = cluster(xs, ys, eps)

		val best =
			labels
				.withIndex()
				.filter { it.value >= 0 }
				.groupBy({ it.value }, { it.index })
				.values
				.maxByOrNull { it.size }

		// no dense region at all: fall back to the coordinate-wise median
		if (best == null) {
			return SuggestedCoordinate(projection.lat(median(ys)), projection.lng(median(xs)), 0.0)
		}
		val cx = best.map { xs[it] }.average()
		val cy = best.map { ys[it] }.average()
		return SuggestedCoordinate(projection.lat(cy), projection.lng(cx), best.size.toDouble() / n)
	}

	/** Returns the cluster id per point, or -1 for noise. */
	private fun cluster(
		xs: DoubleArray,
		ys: DoubleArray,
		eps: Double,
	): IntArray {
		val n = xs.size
		val labels = IntArray(n) { UNVISITED }
		var next = 0
		for (i in 0 until n) {
			if (labels[i] != UNVISITED) continue
			val neighbours = regionQuery(xs, ys, i, eps)
			if (neighbours.size < minPts) {
				labels[i] = NOISE
				continue
			}
			val id = next++
			labels[i] = id
			val queue = ArrayDeque(neighbours)
			while (queue.isNotEmpty()) {
				val j = queue.removeFirst()
				if (labels[j] == NOISE) labels[j] = id
				if (labels[j] != UNVISITED) continue
				labels[j] = id
				val more = regionQuery(xs, ys, j, eps)
				if (more.size >= minPts) queue.addAll(more)
			}
		}
		return labels
	}

	private fun regionQuery(
		xs: DoubleArray,
		ys: DoubleArray,
		i: Int,
		eps: Double,
	): List<Int> = xs.indices.filter { dist(xs[it] - xs[i], ys[it] - ys[i]) <= eps }

	private fun autoEps(
		xs: DoubleArray,
		ys: DoubleArray,
	): Double {
		val k = minOf(minPts, xs.size - 1)
		val kDistances =
			DoubleArray(xs.size) { i ->
				val d = DoubleArray(xs.size) { j -> dist(xs[j] - xs[i], ys[j] - ys[i]) }
				d.sort()
				d[k] // d[0] is the point itself
			}
		return max(MIN_EPS_METERS, 1.5 * median(kDistances))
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
		private const val MIN_EPS_METERS = 1.0
		private const val UNVISITED = -2
		private const val NOISE = -1
	}
}
