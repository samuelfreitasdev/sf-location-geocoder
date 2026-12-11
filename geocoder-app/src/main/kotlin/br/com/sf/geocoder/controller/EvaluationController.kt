package br.com.sf.geocoder.controller

import br.com.sf.geocoder.core.domain.ports.repo.GeocoderProblemPort
import br.com.sf.geocoder.core.evaluation.EvaluationReport
import br.com.sf.geocoder.core.evaluation.SolverRecommendation
import br.com.sf.geocoder.evaluation.EvaluationService
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api")
class EvaluationController(
	private val evaluation: EvaluationService,
	private val problems: GeocoderProblemPort,
) {
	/** Error of every solver on the examples with known truth, overall and per kind of problem. */
	@GetMapping("/evaluation", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun report(
		@RequestParam("refresh", defaultValue = "false") refresh: Boolean,
	): EvaluationReport = evaluation.report(refresh)

	/** Solver that did best, in the evaluation, on problems shaped like this one. */
	@GetMapping("/problems/{id}/recommendation", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun recommendation(
		@PathVariable id: Long,
	): ResponseEntity<SolverRecommendation> =
		problems
			.getById(id)
			?.let { ResponseEntity.ok(evaluation.recommender().recommend(it.points)) }
			?: ResponseEntity.notFound().build()
}
