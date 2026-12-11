package br.com.sf.geocoder.core.evaluation

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.solver.SolverConfig
import br.com.sf.geocoder.core.solver.spi.Solver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Random

class EvaluationTest {
	private val center = Coordinate(-3.7373, -38.6169)

	private fun cloud(
		n: Int,
		sigmaMeters: Double,
		seed: Long,
		around: Coordinate = center,
	): List<Coordinate> {
		val random = Random(seed)
		return List(n) {
			Coordinate(
				around.lat + random.nextGaussian() * sigmaMeters / 111_132.0,
				around.lng + random.nextGaussian() * sigmaMeters / 111_320.0,
			)
		}
	}

	private class Fixed(
		override val name: String,
		private val answer: (GeocoderProblem) -> Coordinate,
	) : Solver() {
		override fun solveFlow(
			initialSolution: GeocoderSolution,
			config: SolverConfig,
		): Flow<GeocoderSolution> = flow { emit(GeocoderSolution(initialSolution.problem, answer(initialSolution.problem))) }
	}

	private fun case(
		name: String,
		points: List<Coordinate>,
	) = EvaluationCase(name, GeocoderProblem(1, name, points), center)

	@Test
	fun `distance between known points`() {
		assertEquals(0.0, distanceMeters(center, center), 1e-9)
		// one degree of latitude is about 111.2 km
		assertEquals(111_195.0, distanceMeters(Coordinate(0.0, 0.0), Coordinate(1.0, 0.0)), 50.0)
	}

	@Test
	fun `classifies the shape of the observations`() {
		assertEquals(ProblemCategory.FEW_POINTS, ProblemClassifier.classify(cloud(4, 5.0, 1)))
		assertEquals(ProblemCategory.CLEAN, ProblemClassifier.classify(cloud(40, 5.0, 2)))
		assertEquals(ProblemCategory.NOISY, ProblemClassifier.classify(cloud(50, 40.0, 3)))
		val far = Coordinate(center.lat + 0.05, center.lng + 0.05)
		assertEquals(ProblemCategory.OUTLIERS, ProblemClassifier.classify(cloud(30, 4.0, 4) + List(5) { far }))
		val second = Coordinate(center.lat, center.lng + 150.0 / 111_320.0)
		assertEquals(ProblemCategory.MULTIMODAL, ProblemClassifier.classify(cloud(30, 4.0, 5) + cloud(20, 4.0, 6, second)))
	}

	@Test
	fun `scores each solver by its error against the truth`() =
		runBlocking {
			val exact = Fixed("Exact") { center }
			val off = Fixed("Off") { Coordinate(center.lat + 0.001, center.lng) }
			val report = SolverEvaluator(listOf(exact, off)).evaluate(listOf(case("a", cloud(20, 5.0, 1)), case("b", cloud(3, 5.0, 2))))

			assertEquals(4, report.results.size)
			assertEquals("Exact", report.overall.first().solver)
			assertEquals(0.0, report.overall.first().meanErrorMeters!!, 1e-6)
			assertEquals(111.0, report.overall.last().worstErrorMeters!!, 1.0)
			assertEquals(setOf(ProblemCategory.CLEAN, ProblemCategory.FEW_POINTS), report.byCategory.map { it.category }.toSet())
			assertEquals("Exact", report.bestFor(ProblemCategory.CLEAN))
			assertNull(report.bestFor(ProblemCategory.OUTLIERS))
		}

	@Test
	fun `a solver that throws or returns nothing counts as a failure`() =
		runBlocking {
			val broken = Fixed("Broken") { error("boom") }
			val empty = Fixed("Empty") { Coordinate.EMPTY }
			val report = SolverEvaluator(listOf(broken, empty)).evaluate(listOf(case("a", cloud(20, 5.0, 1))))

			assertTrue(report.overall.all { it.failures == 1 && it.meanErrorMeters == null })
			assertNull(report.bestFor(ProblemCategory.CLEAN))
		}

	@Test
	fun `recommender chooses the best solver of the category and falls back otherwise`() =
		runBlocking {
			val good = Fixed("Good") { center }
			val bad = Fixed("Bad") { Coordinate(center.lat + 0.001, center.lng) }
			val report = SolverEvaluator(listOf(bad, good)).evaluate(listOf(case("a", cloud(20, 5.0, 1))))
			val recommender = SolverRecommender(report)

			val clean = recommender.recommend(cloud(30, 4.0, 9))
			assertEquals(ProblemCategory.CLEAN, clean.category)
			assertEquals("Good", clean.solver)
			assertEquals(1, clean.basedOnCases)
			assertNotNull(clean.expectedErrorMeters)

			// no evaluated case of this category: falls back to the best overall
			val few = recommender.recommend(cloud(3, 4.0, 9))
			assertEquals(ProblemCategory.FEW_POINTS, few.category)
			assertEquals("Good", few.solver)
			assertEquals(0, few.basedOnCases)
		}
}
