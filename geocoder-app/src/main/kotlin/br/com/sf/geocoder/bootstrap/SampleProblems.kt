package br.com.sf.geocoder.bootstrap

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.evaluation.EvaluationCase
import java.util.Locale
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Example problems for local testing and demos.
 *
 * Synthetic ones have a known true location, written in the problem name ("truth lat,lng"), so the estimate of each
 * solver can be checked against the truth. All of them are deterministic (fixed seeds).
 *
 * The first examples use bell-curve (Gaussian) noise. Real GPS noise is rarely that well behaved, so the later ones add
 * heavy tails (rare, very large errors), systematic bias (the whole cloud pulled to one side) and several modes
 * (reflections off buildings), plus more examples of the kinds that had only one or two. See docs/evaluation.md.
 */
object SampleProblems {
	private const val METERS_PER_DEG_LAT = 111_132.0
	private const val METERS_PER_DEG_LNG_AT_EQUATOR = 111_320.0

	private val FORTALEZA = Coordinate(-3.7373, -38.6169)
	private val SAO_PAULO = Coordinate(-23.5614, -46.6559)
	private val USP = Coordinate(-23.5599, -46.7316)
	private val MANHATTAN = Coordinate(40.7484, -73.9857)
	private val COLUMBIA = Coordinate(40.8075, -73.9626)
	private val LONDON = Coordinate(51.5074, -0.1278)
	private val MANCHESTER = Coordinate(53.4808, -2.2426)

	/** Prefix of every example, so they are easy to spot (and to delete) in the problem list. */
	const val SYNTHETIC_PREFIX = "[Sample]"
	const val REAL_PREFIX = "[Real]"

	fun synthetic(): List<GeocoderProblem> =
		listOf(
			// Fortaleza
			problem("Fortaleza · Single cluster · σ 5 m · 40 pts", FORTALEZA, gaussian(FORTALEZA, 40, 5.0, seed = 1)),
			problem(
				"Fortaleza · Outliers · 30 good + 6 wrong, km away",
				FORTALEZA,
				gaussian(FORTALEZA, 30, 4.0, seed = 3) + outliers(FORTALEZA, 6, minMeters = 800.0, maxMeters = 6_000.0, seed = 4),
			),
			problem("Fortaleza · High noise · σ 30 m · 50 pts", FORTALEZA, gaussian(FORTALEZA, 50, 30.0, seed = 7)),
			problem("Fortaleza · Identical points · 10 pts", FORTALEZA, List(10) { FORTALEZA }),
			// São Paulo
			problem(
				"São Paulo · Mall · σ 8 m + 15% outliers",
				SAO_PAULO,
				gaussian(SAO_PAULO, 34, 8.0, seed = 9) + outliers(SAO_PAULO, 6, minMeters = 300.0, maxMeters = 3_000.0, seed = 10),
			),
			problem("São Paulo · Elongated campus · 400 x 30 m · 60 pts", USP, elongated(USP, 60, 200.0, 15.0, seed = 8)),
			problem(
				"São Paulo · Two entrances · 60/40, 150 m apart",
				SAO_PAULO,
				gaussian(SAO_PAULO, 36, 5.0, seed = 12) + gaussian(offset(SAO_PAULO, 0.0, 150.0), 24, 5.0, seed = 13),
			),
			// New York
			problem("New York · Manhattan · building noise · σ 25 m · 60 pts", MANHATTAN, gaussian(MANHATTAN, 60, 25.0, seed = 14)),
			problem(
				"New York · Hudson River · 30 good + 5 on the other side",
				MANHATTAN,
				gaussian(MANHATTAN, 30, 6.0, seed = 15) + outliers(MANHATTAN, 5, minMeters = 2_500.0, maxMeters = 4_500.0, seed = 16),
			),
			problem("New York · Elongated campus · 300 x 40 m · 50 pts", COLUMBIA, elongated(COLUMBIA, 50, 150.0, 20.0, seed = 17)),
			problem("New York · Few points · 4 pts", MANHATTAN, gaussian(MANHATTAN, 4, 8.0, seed = 18)),
			// England
			problem("England · London · Single cluster · σ 6 m · 40 pts", LONDON, gaussian(LONDON, 40, 6.0, seed = 11)),
			problem(
				"England · London · Outliers · 28 good + 5 wrong",
				LONDON,
				gaussian(LONDON, 28, 5.0, seed = 19) + outliers(LONDON, 5, minMeters = 1_000.0, maxMeters = 8_000.0, seed = 20),
			),
			problem(
				"England · Manchester · Two entrances · 55/45, 90 m apart",
				MANCHESTER,
				gaussian(MANCHESTER, 33, 4.0, seed = 21) + gaussian(offset(MANCHESTER, 90.0, 0.0), 27, 4.0, seed = 22),
			),
			problem("England · Manchester · High noise · σ 20 m · 45 pts", MANCHESTER, gaussian(MANCHESTER, 45, 20.0, seed = 23)),
			// More examples of the kinds that had one or two: few points, elongated places, two entrances
			problem("Fortaleza · Few points · 3 pts", FORTALEZA, gaussian(FORTALEZA, 3, 6.0, seed = 24)),
			problem(
				"São Paulo · Few points · 4 good + 1 wrong, 600 m away",
				SAO_PAULO,
				gaussian(SAO_PAULO, 4, 5.0, seed = 25) + outliers(SAO_PAULO, 1, minMeters = 500.0, maxMeters = 700.0, seed = 26),
			),
			problem("England · London · Few points · 5 pts · σ 10 m", LONDON, gaussian(LONDON, 5, 10.0, seed = 27)),
			problem(
				"Fortaleza · Elongated avenue · 45° · 200 x 12 m · 60 pts",
				FORTALEZA,
				elongatedAt(FORTALEZA, 60, 200.0, 12.0, angleDegrees = 45.0, seed = 28),
			),
			problem(
				"New York · Elongated street · north-south · 250 x 15 m",
				MANHATTAN,
				elongatedAt(MANHATTAN, 70, 250.0, 15.0, angleDegrees = 90.0, seed = 29),
			),
			problem(
				"England · Manchester · Elongated · 110° · 120 x 15 m",
				MANCHESTER,
				elongatedAt(MANCHESTER, 40, 120.0, 15.0, angleDegrees = 110.0, seed = 30),
			),
			problem(
				"Fortaleza · Two entrances · 70/30, 200 m apart",
				FORTALEZA,
				gaussian(FORTALEZA, 42, 6.0, seed = 31) + gaussian(offset(FORTALEZA, 200.0, 0.0), 18, 6.0, seed = 32),
			),
			problem(
				"New York · Two entrances · 55/45, 120 m apart, diagonal",
				MANHATTAN,
				gaussian(MANHATTAN, 33, 5.0, seed = 33) + gaussian(offset(MANHATTAN, 85.0, 85.0), 27, 5.0, seed = 34),
			),
			// Heavy tails: most errors are small, a few are very large (Student's t, 3 degrees of freedom)
			problem("Fortaleza · Heavy tails · t3, scale 6 m · 50 pts", FORTALEZA, heavyTailed(FORTALEZA, 50, 6.0, seed = 35)),
			problem("São Paulo · Heavy tails · t3, scale 12 m · 60 pts", SAO_PAULO, heavyTailed(SAO_PAULO, 60, 12.0, seed = 36)),
			problem("England · London · Heavy tails · t3, scale 8 m · 40 pts", LONDON, heavyTailed(LONDON, 40, 8.0, seed = 37)),
			// Urban canyon: the true position plus reflections off buildings, which form wrong groups of points
			problem(
				"New York · Urban canyon · main group + 2 reflections",
				MANHATTAN,
				gaussian(MANHATTAN, 30, 5.0, seed = 38) +
					gaussian(offset(MANHATTAN, 28.0, 10.0), 12, 8.0, seed = 39) +
					gaussian(offset(MANHATTAN, -15.0, -32.0), 8, 8.0, seed = 40),
			),
			problem(
				"São Paulo · Urban canyon · 60% main + 40% reflection 30 m off",
				SAO_PAULO,
				gaussian(SAO_PAULO, 27, 5.0, seed = 41) + gaussian(offset(SAO_PAULO, 0.0, 30.0), 18, 6.0, seed = 42),
			),
			// Systematic bias: the whole cloud is displaced, so no solver can recover the truth from the points alone
			problem(
				"Fortaleza · Biased · whole cloud pulled 15 m east · σ 5 m",
				FORTALEZA,
				gaussian(offset(FORTALEZA, 15.0, 0.0), 40, 5.0, seed = 43),
			),
			problem(
				"England · Manchester · Biased · pulled 25 m NE · σ 8 m",
				MANCHESTER,
				gaussian(offset(MANCHESTER, 18.0, 18.0), 50, 8.0, seed = 44),
			),
		)

	private val TRUTH_PATTERN = Regex("""truth (-?\d+\.\d+),(-?\d+\.\d+)""")

	/** True location written in the name of a synthetic example, or null when the name carries none. */
	fun truthOf(name: String): Coordinate? =
		TRUTH_PATTERN.find(name)?.destructured?.let { (lat, lng) -> Coordinate(lat.toDouble(), lng.toDouble()) }

	/** Synthetic examples as evaluation cases: the points to solve and the truth to compare against. */
	fun evaluationCases(): List<EvaluationCase> =
		synthetic().mapNotNull { problem -> truthOf(problem.name)?.let { EvaluationCase(problem.name, problem, it) } }

	/**
	 * Real delivery coordinates from a CSV with a DESCRIPTION column (grouped: one problem per description) and
	 * ARRIVALLATITUDE / ARRIVALLONGITUDE columns. Names are replaced by "customer NN": the file carries personal data
	 * that must not show up in the application.
	 */
	fun real(csv: String): List<GeocoderProblem> {
		val lines =
			csv
				.lineSequence()
				.map { it.trim() }
				.filter { it.isNotEmpty() }
				.toList()
		if (lines.isEmpty()) return emptyList()
		val header =
			lines
				.first()
				.removePrefix("")
				.split(',')
				.map { it.trim() }
		val description = header.indexOf("DESCRIPTION")
		val lat = header.indexOf("ARRIVALLATITUDE")
		val lng = header.indexOf("ARRIVALLONGITUDE")
		require(description >= 0 && lat >= 0 && lng >= 0) { "Unexpected CSV header: $header" }

		val groups = linkedMapOf<String, MutableList<Coordinate>>()
		for (line in lines.drop(1)) {
			val cells = line.split(',').map { it.trim() }
			val latitude = cells.getOrNull(lat)?.toDoubleOrNull() ?: continue
			val longitude = cells.getOrNull(lng)?.toDoubleOrNull() ?: continue
			groups.getOrPut(cells.getOrElse(description) { "" }) { mutableListOf() }.add(Coordinate(latitude, longitude))
		}
		return groups.values.mapIndexed { index, points ->
			GeocoderProblem(0L, "$REAL_PREFIX Fortaleza · customer %02d · %d pts".format(Locale.ROOT, index + 1, points.size), points)
		}
	}

	private fun problem(
		title: String,
		truth: Coordinate,
		points: List<Coordinate>,
	) = GeocoderProblem(0L, "$SYNTHETIC_PREFIX $title · truth ${decimal(truth.lat)},${decimal(truth.lng)}", points)

	// Locale.ROOT: the name is parsed back as lat,lng, so the decimal separator must not depend on the machine locale
	private fun decimal(value: Double) = "%.4f".format(Locale.ROOT, value)

	/** Meters east / north of [origin]. */
	private fun offset(
		origin: Coordinate,
		eastMeters: Double,
		northMeters: Double,
	) = Coordinate(
		origin.lat + northMeters / METERS_PER_DEG_LAT,
		origin.lng + eastMeters / (METERS_PER_DEG_LNG_AT_EQUATOR * cos(Math.toRadians(origin.lat))),
	)

	private fun gaussian(
		center: Coordinate,
		n: Int,
		sigmaMeters: Double,
		seed: Long,
	): List<Coordinate> {
		val random = Random(seed)
		return List(n) { offset(center, random.nextGaussian() * sigmaMeters, random.nextGaussian() * sigmaMeters) }
	}

	private fun elongated(
		center: Coordinate,
		n: Int,
		sigmaEastMeters: Double,
		sigmaNorthMeters: Double,
		seed: Long,
	): List<Coordinate> {
		val random = Random(seed)
		return List(n) { offset(center, random.nextGaussian() * sigmaEastMeters, random.nextGaussian() * sigmaNorthMeters) }
	}

	/**
	 * Like [elongated], but along any direction: [angleDegrees] is measured counter-clockwise from east, so 0 is
	 * east-west and 90 is north-south. [sigmaAlongMeters] is the spread along the long direction and
	 * [sigmaAcrossMeters] the spread across it.
	 */
	private fun elongatedAt(
		center: Coordinate,
		n: Int,
		sigmaAlongMeters: Double,
		sigmaAcrossMeters: Double,
		angleDegrees: Double,
		seed: Long,
	): List<Coordinate> {
		val random = Random(seed)
		val angle = Math.toRadians(angleDegrees)
		return List(n) {
			val along = random.nextGaussian() * sigmaAlongMeters
			val across = random.nextGaussian() * sigmaAcrossMeters
			offset(center, along * cos(angle) - across * sin(angle), along * sin(angle) + across * cos(angle))
		}
	}

	/**
	 * Heavy-tailed noise: each axis follows Student's t distribution with [degreesOfFreedom] degrees of freedom,
	 * multiplied by [scaleMeters]. Most points land close to [center], but now and then one lands far away, much
	 * more often than the bell curve allows. A t variable is a bell-curve draw divided by the square root of the
	 * average of [degreesOfFreedom] squared bell-curve draws.
	 */
	private fun heavyTailed(
		center: Coordinate,
		n: Int,
		scaleMeters: Double,
		seed: Long,
		degreesOfFreedom: Int = 3,
	): List<Coordinate> {
		val random = Random(seed)

		fun studentT(): Double {
			val chiSquare = List(degreesOfFreedom) { random.nextGaussian().let { it * it } }.sum()
			return random.nextGaussian() / sqrt(chiSquare / degreesOfFreedom)
		}
		return List(n) { offset(center, studentT() * scaleMeters, studentT() * scaleMeters) }
	}

	private fun outliers(
		center: Coordinate,
		n: Int,
		minMeters: Double,
		maxMeters: Double,
		seed: Long,
	): List<Coordinate> {
		val random = Random(seed)
		return List(n) {
			val distance = minMeters + random.nextDouble() * (maxMeters - minMeters)
			val angle = random.nextDouble() * 2 * Math.PI
			offset(center, distance * cos(angle), distance * kotlin.math.sin(angle))
		}
	}
}
