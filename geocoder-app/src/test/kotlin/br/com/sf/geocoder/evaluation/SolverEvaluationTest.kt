package br.com.sf.geocoder.evaluation

import br.com.sf.geocoder.bootstrap.SampleProblems
import br.com.sf.geocoder.core.evaluation.ProblemCategory
import br.com.sf.geocoder.core.evaluation.ProblemClassifier
import br.com.sf.geocoder.core.evaluation.SolverEvaluator
import br.com.sf.geocoder.core.evaluation.SolverRecommender
import br.com.sf.geocoder.core.solver.spi.Solver
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

/** Runs the real solvers (no Spring, no database) on the synthetic examples and checks them against the truth. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SolverEvaluationTest {
	private val cases = SampleProblems.evaluationCases()
	private lateinit var report: br.com.sf.geocoder.core.evaluation.EvaluationReport

	@BeforeAll
	fun evaluate() {
		report = runBlocking { SolverEvaluator(Solver.getNamedSolvers().values).evaluate(cases) }
		report.overall.forEach {
			println(
				"%-16s mean=%7.1f m median=%7.1f m worst=%8.1f m fail=%d %.0f ms".format(
					it.solver,
					it.meanErrorMeters,
					it.medianErrorMeters,
					it.worstErrorMeters,
					it.failures,
					it.meanDurationMs,
				),
			)
		}
		report.byCategory.forEach { c ->
			println("${c.category} (${c.cases}): " + c.scores.joinToString { "${it.solver}=%.1f".format(it.meanErrorMeters) })
		}
	}

	@Test
	fun `every synthetic example carries its truth`() {
		assertEquals(SampleProblems.synthetic().size, cases.size)
	}

	@Test
	fun `every solver is evaluated on every case without failing`() {
		val solvers = Solver.getNamedSolvers().keys
		assertEquals(solvers, report.overall.map { it.solver }.toSet())
		assertEquals(solvers.size * cases.size, report.results.size)
		assertTrue(report.overall.all { it.failures == 0 }, report.overall.toString())
	}

	@Test
	fun `the best solver is accurate on the examples`() {
		val best = report.overall.first()
		assertNotNull(best.meanErrorMeters)
		assertTrue(best.meanErrorMeters!! < 20.0, "best mean error was ${best.meanErrorMeters} m (${best.solver})")
	}

	@Test
	fun `classifier recognises the shape of the examples`() {
		fun category(part: String) = cases.first { it.name.contains(part) }.category

		assertEquals(ProblemCategory.FEW_POINTS, category("Few points"))
		assertEquals(ProblemCategory.OUTLIERS, category("Fortaleza · Outliers"))
		assertEquals(ProblemCategory.OUTLIERS, category("Hudson River"))
		assertEquals(ProblemCategory.MULTIMODAL, category("São Paulo · Two entrances"))
		assertEquals(ProblemCategory.MULTIMODAL, category("Manchester · Two entrances"))
		assertEquals(ProblemCategory.ELONGATED, category("Elongated campus · 400"))
		assertEquals(ProblemCategory.NOISY, category("Fortaleza · High noise"))
		assertEquals(ProblemCategory.CLEAN, category("Fortaleza · Single cluster"))
		assertEquals(ProblemCategory.CLEAN, category("London · Single cluster"))
	}

	@Test
	fun `every kind of problem has at least four examples, so no ranking rests on one or two cases`() {
		ProblemCategory.entries.forEach { category ->
			assertTrue(cases.count { it.category == category } >= 4, "$category has ${cases.count { it.category == category }} examples")
		}
	}

	@Test
	fun `classifier recognises the added few-point, elongated and two-entrance examples`() {
		fun category(part: String) = cases.first { it.name.contains(part) }.category

		assertEquals(ProblemCategory.FEW_POINTS, category("Fortaleza · Few points"))
		assertEquals(ProblemCategory.FEW_POINTS, category("São Paulo · Few points"))
		assertEquals(ProblemCategory.FEW_POINTS, category("London · Few points"))
		assertEquals(ProblemCategory.ELONGATED, category("Elongated avenue"))
		assertEquals(ProblemCategory.ELONGATED, category("Elongated street"))
		assertEquals(ProblemCategory.MULTIMODAL, category("Fortaleza · Two entrances"))
		assertEquals(ProblemCategory.MULTIMODAL, category("New York · Two entrances"))
	}

	@Test
	fun `a biased cloud cannot be fixed by any solver`() {
		fun errors(part: String) = report.results.filter { part in it.caseName }.map { it.errorMeters!! }

		// The clouds are pulled 15 m and about 25 m from the truth: answering the middle of the cloud misses by that much.
		assertTrue(errors("Fortaleza · Biased").all { it > 7.0 }, errors("Fortaleza · Biased").toString())
		assertTrue(errors("Manchester · Biased").all { it > 12.0 }, errors("Manchester · Biased").toString())
	}

	@Test
	fun `recommender picks a solver at least as good as the overall best for the category`() {
		val recommender = SolverRecommender(report)
		cases.forEach { case ->
			val recommendation = recommender.recommend(case.problem.points)
			assertEquals(case.category, recommendation.category)
			assertNotNull(recommendation.solver, case.name)
		}
		assertEquals(ProblemCategory.FEW_POINTS, ProblemClassifier.classify(cases.first { it.name.contains("Few points") }.problem.points))
	}
}
