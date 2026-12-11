package br.com.sf.geocoder.core.evaluation

import br.com.sf.geocoder.core.domain.model.Coordinate
import kotlin.math.cos
import kotlin.math.sqrt

/** Kinds of input a solver can face; each one favours different algorithms. */
enum class ProblemCategory {
	/** Too few observations for statistics to help. */
	FEW_POINTS,

	/** Two (or more) separated groups of points, such as a place with two entrances. */
	MULTIMODAL,

	/** A tight cluster plus observations far away from it. */
	OUTLIERS,

	/** Points spread along one direction, such as a campus or a long street. */
	ELONGATED,

	/** A single wide cloud, typically from poor GPS precision. */
	NOISY,

	/** A single tight cluster. */
	CLEAN,
}

/**
 * Classifies a set of observations from their shape alone, without knowing the true location. Works on a local
 * plane in meters, so it behaves the same anywhere on Earth. Thresholds are deliberately simple and documented.
 */
object ProblemClassifier {
	const val FEW_POINTS_MAX = 5
	private const val OUTLIER_MAD_FACTOR = 6.0
	private const val OUTLIER_FLOOR_METERS = 40.0
	private const val NEARBY_RADIUS_METERS = 300.0
	private const val OUTLIER_SHARE_MIN = 0.05
	private const val MULTIMODAL_SEPARATION = 4.0
	private const val MULTIMODAL_MIN_SHARE = 0.15
	private const val MULTIMODAL_MIN_GAP_METERS = 25.0
	private const val ELONGATION_RATIO = 2.5
	private const val NOISY_SIGMA_METERS = 15.0

	private data class Point(
		val x: Double,
		val y: Double,
	)

	fun classify(points: List<Coordinate>): ProblemCategory {
		if (points.size <= FEW_POINTS_MAX) return ProblemCategory.FEW_POINTS
		val plane = toPlane(points)

		val median = Point(median(plane.map { it.x }), median(plane.map { it.y }))
		val distances = plane.map { dist(it, median) }
		val medianDistance = median(distances)
		val mad = median(distances.map { kotlin.math.abs(it - medianDistance) })
		val limit = maxOf(medianDistance + OUTLIER_MAD_FACTOR * mad, OUTLIER_FLOOR_METERS)
		val core = plane.filterIndexed { i, _ -> distances[i] <= limit }
		val outlierShare = 1.0 - core.size.toDouble() / plane.size

		// groups of a few hundred meters (two entrances) must not be mistaken for outliers, so look for them within a wider radius
		val nearby = plane.filterIndexed { i, _ -> distances[i] <= maxOf(limit, NEARBY_RADIUS_METERS) }
		if (nearby.size >= FEW_POINTS_MAX && isMultimodal(nearby)) return ProblemCategory.MULTIMODAL
		if (outlierShare >= OUTLIER_SHARE_MIN) return ProblemCategory.OUTLIERS

		val (major, minor) = principalSigmas(core.ifEmpty { plane })
		if (minor > 0.0 && major / minor >= ELONGATION_RATIO && major > NOISY_SIGMA_METERS / 2) return ProblemCategory.ELONGATED
		if (sqrt(major * minor) >= NOISY_SIGMA_METERS) return ProblemCategory.NOISY
		return ProblemCategory.CLEAN
	}

	private fun toPlane(points: List<Coordinate>): List<Point> {
		val lat0 = points.map { it.lat }.average()
		val lng0 = points.map { it.lng }.average()
		val metersPerDegLat = 111_132.0
		val metersPerDegLng = 111_320.0 * cos(Math.toRadians(lat0))
		return points.map { Point((it.lng - lng0) * metersPerDegLng, (it.lat - lat0) * metersPerDegLat) }
	}

	private fun dist(
		a: Point,
		b: Point,
	) = sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y))

	private fun median(values: List<Double>): Double {
		val sorted = values.sorted()
		val mid = sorted.size / 2
		return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
	}

	/** Two-means split: multimodal when the centers are far apart relative to the spread inside each group. */
	private fun isMultimodal(points: List<Point>): Boolean {
		val first = points.minBy { it.x + it.y }
		val second = points.maxBy { dist(it, first) }
		var c1 = first
		var c2 = second
		var g1 = emptyList<Point>()
		var g2 = emptyList<Point>()
		repeat(20) {
			val (a, b) = points.partition { dist(it, c1) <= dist(it, c2) }
			if (a.isEmpty() || b.isEmpty()) return false
			g1 = a
			g2 = b
			c1 = Point(a.map { it.x }.average(), a.map { it.y }.average())
			c2 = Point(b.map { it.x }.average(), b.map { it.y }.average())
		}
		val share = minOf(g1.size, g2.size).toDouble() / points.size
		val gap = dist(c1, c2)
		val within = (rms(g1, c1) + rms(g2, c2)) / 2
		return share >= MULTIMODAL_MIN_SHARE && gap >= MULTIMODAL_MIN_GAP_METERS && gap >= MULTIMODAL_SEPARATION * within
	}

	private fun rms(
		points: List<Point>,
		center: Point,
	) = sqrt(points.sumOf { (dist(it, center)).let { d -> d * d } } / points.size)

	/** Standard deviations along the two principal axes (major first). */
	private fun principalSigmas(points: List<Point>): Pair<Double, Double> {
		val mx = points.map { it.x }.average()
		val my = points.map { it.y }.average()
		val n = points.size.toDouble()
		val sxx = points.sumOf { (it.x - mx) * (it.x - mx) } / n
		val syy = points.sumOf { (it.y - my) * (it.y - my) } / n
		val sxy = points.sumOf { (it.x - mx) * (it.y - my) } / n
		val trace = sxx + syy
		val det = sxx * syy - sxy * sxy
		val disc = sqrt(maxOf(0.0, trace * trace / 4 - det))
		val l1 = trace / 2 + disc
		val l2 = maxOf(0.0, trace / 2 - disc)
		return sqrt(l1) to sqrt(l2)
	}
}
