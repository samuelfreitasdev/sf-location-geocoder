package br.com.sf.geocoder.evaluation

import br.com.sf.geocoder.bootstrap.SampleProblems
import br.com.sf.geocoder.core.evaluation.EvaluationCase
import br.com.sf.geocoder.core.evaluation.EvaluationReport
import br.com.sf.geocoder.core.evaluation.SolverEvaluator
import br.com.sf.geocoder.core.evaluation.SolverRecommender
import br.com.sf.geocoder.core.solver.spi.Solver
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.springframework.stereotype.Service

private val logger = KotlinLogging.logger {}

/**
 * Runs every registered solver on the synthetic examples (whose true location is known) and keeps the report in
 * memory: the solvers are deterministic enough that one run per process is representative, and a run takes seconds.
 */
@Service
class EvaluationService {
	private val mutex = Mutex()

	@Volatile
	private var cached: EvaluationReport? = null

	suspend fun report(refresh: Boolean = false): EvaluationReport =
		mutex.withLock {
			if (refresh) cached = null
			cached ?: compute().also { cached = it }
		}

	suspend fun recommender(): SolverRecommender = SolverRecommender(report())

	private suspend fun compute(): EvaluationReport {
		val cases: List<EvaluationCase> = SampleProblems.evaluationCases()
		val solvers = Solver.getNamedSolvers().values
		logger.info { "Evaluating ${solvers.size} solvers on ${cases.size} cases" }
		return SolverEvaluator(solvers).evaluate(cases)
	}
}
