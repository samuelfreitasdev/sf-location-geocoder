package br.com.sf.geocoder.controller

import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.GeocoderSummary
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderProblemPort
import kotlinx.coroutines.flow.toList
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/problems")
class ProblemController(
	val repo: GeocoderProblemPort,
) {
	private companion object {
		const val MAX_PAGE_SIZE = 100
		const val MAX_NAME_LENGTH = 100 // size of the name column
	}

	@GetMapping("", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun index(
		@RequestParam("page", defaultValue = "0") page: Int,
		@RequestParam("size", defaultValue = "25") size: Int,
		@RequestParam("q", defaultValue = "") q: String,
	): Page<GeocoderSummary> {
		if (page < 0 || size < 1) {
			throw ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be at least 0 and size at least 1")
		}
		val pageSize = size.coerceAtMost(MAX_PAGE_SIZE)
		// Long arithmetic: a huge page number must not overflow into a negative offset
		val offset = (page.toLong() * pageSize).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
		val count = repo.count(q)
		val problems = repo.findAll(q, offset, pageSize).toList()
		return PageImpl(problems, PageRequest.of(page, pageSize), count)
	}

	@GetMapping("/{id}", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun show(
		@PathVariable id: Long,
	): ResponseEntity<GeocoderProblem> =
		repo
			.getById(id)
			?.let { ResponseEntity.ok(it) } ?: ResponseEntity.notFound().build()

	@ResponseStatus(HttpStatus.CREATED)
	@PostMapping("", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun create(
		@RequestBody problem: GeocoderProblem,
	): ResponseEntity<GeocoderProblem> {
		validate(problem)
		return repo
			.create(problem)
			.let {
				return@let ResponseEntity(
					it,
					HttpStatus.CREATED,
				)
			}
	}

	@ResponseStatus(HttpStatus.CREATED)
	@PostMapping("/{id}/copy", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun copy(
		@PathVariable id: Long,
		@RequestBody problem: GeocoderProblem,
	): ResponseEntity<GeocoderProblem> {
		repo.getById(id) ?: return ResponseEntity.notFound().build()
		validate(problem)
		return ResponseEntity(repo.create(problem), HttpStatus.CREATED)
	}

	@PutMapping("/{id}/update", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun update(
		@PathVariable id: Long,
		@RequestBody problem: GeocoderProblem,
	): ResponseEntity<Void> {
		validate(problem)
		return if (repo.update(id, problem)) {
			ResponseEntity.ok().build()
		} else {
			ResponseEntity.notFound().build()
		}
	}

	@DeleteMapping("/{id}", produces = [MediaType.APPLICATION_JSON_VALUE])
	suspend fun remove(
		@PathVariable id: Long,
	): ResponseEntity<Void> =
		repo
			.deleteById(id)
			.let { ResponseEntity.ok().build() }

	private fun validate(problem: GeocoderProblem) {
		if (problem.name.isBlank() || problem.points.isEmpty()) {
			throw ResponseStatusException(HttpStatus.BAD_REQUEST, "name and points must not be empty")
		}
		// the column limit counts characters, not UTF-16 units
		if (problem.name.codePointCount(0, problem.name.length) > MAX_NAME_LENGTH) {
			throw ResponseStatusException(HttpStatus.BAD_REQUEST, "name must have at most $MAX_NAME_LENGTH characters")
		}
		if (problem.points.any { it.lat !in -90.0..90.0 || it.lng !in -180.0..180.0 }) {
			throw ResponseStatusException(HttpStatus.BAD_REQUEST, "lat must be within ±90 and lng within ±180")
		}
	}
}
