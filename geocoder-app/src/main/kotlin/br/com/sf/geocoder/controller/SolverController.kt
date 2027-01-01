package br.com.sf.geocoder.controller

import br.com.sf.geocoder.core.domain.model.GeocoderSolutionRequest
import br.com.sf.geocoder.core.domain.model.SolverStatus
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderProblemPort
import br.com.sf.geocoder.core.solver.SolverService
import io.github.oshai.kotlinlogging.KLogging
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/solver")
class SolverController(
	private val solverService: SolverService,
	private val problemPort: GeocoderProblemPort,
) : KLogging() {
	@GetMapping("/solver-names", produces = [MediaType.APPLICATION_JSON_VALUE])
	fun solverNames() = solverService.solverNames().sorted()

	@PostMapping("/{id}/solve/{solverName}", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun solve(
		@PathVariable id: Long,
		@PathVariable solverName: String,
	): ResponseEntity<SolverStatus> {
		// checked before storing the request: one that no solver can take would stay ENQUEUED forever
		if (solverName !in solverService.solverNames()) {
			throw ResponseStatusException(HttpStatus.NOT_FOUND, "No solver $solverName was found")
		}
		problemPort.getById(id) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No problem $id was found")

		val uuid = solverService.enqueueSolverRequest(id, solverName)
		logger.info { "Solver request enqueued with id: $uuid" }
		return ResponseEntity.ok(solverService.showStatus(id))
	}

	@PostMapping("/{id}/terminate", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun terminate(
		@PathVariable id: Long,
	): ResponseEntity<SolverStatus> {
		solverService.currentSolutionRequest(id)?.also { it.solverKey?.also { key -> solverService.terminate(key) } }
		return ResponseEntity.ok(solverService.showStatus(id))
	}

	@PostMapping("/{id}/clean", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun clear(
		@PathVariable id: Long,
	): ResponseEntity<SolverStatus> {
		solverService.currentSolutionRequest(id)?.also { it.solverKey?.also { key -> solverService.clear(key) } }
		return ResponseEntity.ok(solverService.showStatus(id))
	}

	@GetMapping("/{id}/solution", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun solutionState(
		@PathVariable id: Long,
// 		@Parameter(hidden = true) session: WebSession
	): ResponseEntity<GeocoderSolutionRequest> =
		solverService
			.currentSolutionRequest(id)
			?.let { ResponseEntity.ok(it) }
			?: ResponseEntity.notFound().build()
}
