package br.com.sf.geocoder.adapters.database

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.domain.model.GeocoderSolutionRequest
import br.com.sf.geocoder.core.domain.model.SolverMetrics
import br.com.sf.geocoder.core.domain.model.SolverSolution
import br.com.sf.geocoder.core.domain.model.SolverStatus
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderSolutionPort
import br.com.sf.geocoder.core.serialization.Serde
import br.com.sf.geocoder.core.serialization.fromJson
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.reactive.asFlow
import kotlinx.coroutines.reactive.awaitFirstOrNull
import kotlinx.coroutines.reactive.awaitSingle
import org.jooq.DSLContext
import org.jooq.JSON
import org.jooq.Record3
import org.jooq.generated.tables.records.GeocoderProblemRecord
import org.jooq.generated.tables.records.GeocoderSolutionRecord
import org.jooq.generated.tables.records.GeocoderSolverRequestRecord
import org.jooq.generated.tables.references.GEOCODER_PROBLEM
import org.jooq.generated.tables.references.GEOCODER_SOLUTION
import org.jooq.generated.tables.references.GEOCODER_SOLUTION_REQUEST
import org.jooq.generated.tables.references.GEOCODER_SOLVER_REQUEST
import org.jooq.generated.tables.references.GEOCODER_SOLVER_SOLUTION
import org.jooq.kotlin.coroutines.transactionCoroutine
import java.time.Instant
import java.util.UUID

class GeocoderSolutionJooqAdapter(
	private val serde: Serde,
	private val dsl: DSLContext,
) : GeocoderSolutionPort {
	override suspend fun currentSolution(problemId: Long): Coordinate =
		dsl
			.select(GEOCODER_SOLUTION.SUGGESTEDCOORDINATE)
			.from(GEOCODER_SOLUTION)
			.where(GEOCODER_SOLUTION.GEOCODER_PROBLEM_ID.eq(problemId))
			.limit(1)
			.awaitFirstOrNull()
			?.let { sol ->
				serde.fromJson(sol.get(GEOCODER_SOLUTION.SUGGESTEDCOORDINATE)?.data().orEmpty())
			} ?: Coordinate.EMPTY

	override suspend fun currentSolutionRequest(problemId: Long): GeocoderSolutionRequest? =
		currentSolutionRequestQuery(dsl, problemId)
			.awaitFirstOrNull()
			?.let(::convertRecordToSolutionRequest)

	private fun currentSolutionRequestQuery(
		dsl: DSLContext,
		problemId: Long,
	) = dsl
		.select(GEOCODER_PROBLEM, GEOCODER_SOLUTION, GEOCODER_SOLVER_REQUEST)
		.from(GEOCODER_PROBLEM)
		.leftJoin(GEOCODER_SOLUTION)
		.on(GEOCODER_SOLUTION.GEOCODER_PROBLEM_ID.eq(GEOCODER_PROBLEM.ID))
		.leftJoin(GEOCODER_SOLVER_REQUEST)
		.on(GEOCODER_SOLVER_REQUEST.PROBLEM_ID.eq(GEOCODER_PROBLEM.ID))
		.where(GEOCODER_PROBLEM.ID.eq(problemId))
		.orderBy(GEOCODER_SOLVER_REQUEST.UPDATED_AT.desc())
		.limit(1)

	private fun convertRecordToSolutionRequest(
		record: Record3<GeocoderProblemRecord, GeocoderSolutionRecord, GeocoderSolverRequestRecord>,
	): GeocoderSolutionRequest {
		val (problem, solution, solverRequest) = record

		val geocoderProblem =
			GeocoderProblem(
				problem.id!!,
				problem.name,
				serde.fromJson(problem.points.data()),
			)
		val suggestedCoordinate =
			solution
				.get(GEOCODER_SOLUTION.SUGGESTEDCOORDINATE)
				?.let { serde.fromJson(it.data()) }
				?: Coordinate.EMPTY

		val metrics =
			solution
				.get(GEOCODER_SOLUTION.METRICS)
				?.let { serde.fromJson<SolverMetrics>(it.data()) }

		val status =
			solverRequest
				.get(GEOCODER_SOLVER_REQUEST.STATUS)
				?.let(SolverStatus::valueOf)
				?: SolverStatus.NOT_SOLVED

		val requestKey = solverRequest.get(GEOCODER_SOLVER_REQUEST.REQUEST_KEY)

		return GeocoderSolutionRequest(
			GeocoderSolution(geocoderProblem, suggestedCoordinate, metrics),
			status,
			requestKey,
		)
	}

	override suspend fun upsertSolution(
		problemId: Long,
		solverStatus: SolverStatus,
		coordinate: Coordinate,
		clear: Boolean,
		uuid: UUID,
		metrics: SolverMetrics?,
	): GeocoderSolutionRequest {
		val now = Instant.now()
		val jsonCoordinate = JSON.json(serde.toJson(if (clear) Coordinate.EMPTY else coordinate))
		val jsonMetrics = if (clear || metrics == null) null else JSON.json(serde.toJson(metrics))

		return dsl.transactionCoroutine { trx ->
			// Lock the problem row first. Deleting a problem locks it and then cascades to its requests, so taking the
			// locks in the same order here keeps a delete issued while a solver is storing its result from deadlocking.
			trx
				.dsl()
				.select(GEOCODER_PROBLEM.ID)
				.from(GEOCODER_PROBLEM)
				.where(GEOCODER_PROBLEM.ID.eq(problemId))
				.forShare()
				.awaitFirstOrNull()
				?: throw IllegalStateException("Problem $problemId no longer exists")

			trx
				.dsl()
				.update(GEOCODER_SOLVER_REQUEST)
				.set(GEOCODER_SOLVER_REQUEST.STATUS, if (clear) SolverStatus.NOT_SOLVED.name else solverStatus.name)
				.set(GEOCODER_SOLVER_REQUEST.UPDATED_AT, now)
				.where(GEOCODER_SOLVER_REQUEST.REQUEST_KEY.eq(uuid))
				.awaitSingle()

			val (numSolutions) =
				dsl
					.selectCount()
					.from(GEOCODER_SOLUTION)
					.where(GEOCODER_SOLUTION.GEOCODER_PROBLEM_ID.eq(problemId))
					.awaitSingle()

			if (numSolutions == 0) {
				trx
					.dsl()
					.insertInto(GEOCODER_SOLUTION)
					.set(GEOCODER_SOLUTION.GEOCODER_PROBLEM_ID, problemId)
					.set(GEOCODER_SOLUTION.SUGGESTEDCOORDINATE, jsonCoordinate)
					.set(GEOCODER_SOLUTION.METRICS, jsonMetrics)
					.set(GEOCODER_SOLUTION.CREATED_AT, now)
					.set(GEOCODER_SOLUTION.UPDATED_AT, now)
					.awaitSingle()
			} else {
				trx
					.dsl()
					.update(GEOCODER_SOLUTION)
					.set(GEOCODER_SOLUTION.SUGGESTEDCOORDINATE, jsonCoordinate)
					.set(GEOCODER_SOLUTION.METRICS, jsonMetrics)
					.set(GEOCODER_SOLUTION.UPDATED_AT, now)
					.where(GEOCODER_SOLUTION.GEOCODER_PROBLEM_ID.eq(problemId))
					.awaitSingle()
			}

			upsertSolverSolution(trx.dsl(), problemId, uuid, solverStatus, coordinate, jsonMetrics, clear, now)

			if (!clear) {
				trx
					.dsl()
					.insertInto(GEOCODER_SOLUTION_REQUEST)
					.set(GEOCODER_SOLUTION_REQUEST.REQUEST_KEY, uuid)
					.set(GEOCODER_SOLUTION_REQUEST.PROBLEM_ID, problemId)
					.set(GEOCODER_SOLUTION_REQUEST.STATUS, solverStatus.name)
					.set(GEOCODER_SOLUTION_REQUEST.RESULT, jsonCoordinate)
					.set(GEOCODER_SOLUTION_REQUEST.CREATED_AT, now)
					.set(GEOCODER_SOLUTION_REQUEST.UPDATED_AT, now)
					.awaitSingle()
			}

			currentSolutionRequestQuery(trx.dsl(), problemId)
				.awaitSingle()
				.let(::convertRecordToSolutionRequest)
		}
	}

	override suspend fun solutionsBySolver(problemId: Long): List<SolverSolution> =
		dsl
			.selectFrom(GEOCODER_SOLVER_SOLUTION)
			.where(GEOCODER_SOLVER_SOLUTION.PROBLEM_ID.eq(problemId))
			.orderBy(GEOCODER_SOLVER_SOLUTION.SOLVER)
			.asFlow()
			.map { row ->
				SolverSolution(
					problemId = row.problemId,
					solver = row.solver,
					status = SolverStatus.valueOf(row.status),
					coordinate = serde.fromJson<Coordinate>(row.coordinate.data()),
					metrics = row.metrics?.let { serde.fromJson<SolverMetrics>(it.data()) },
					updatedAt = row.updatedAt,
				)
			}.toList()

	/**
	 * Keeps the latest result of each solver, so solvers can be compared. A run that ended without any coordinate
	 * (e.g. cancelled while enqueued) leaves the previous result untouched; clearing removes the solver's row.
	 */
	private suspend fun upsertSolverSolution(
		dsl: DSLContext,
		problemId: Long,
		uuid: UUID,
		status: SolverStatus,
		coordinate: Coordinate,
		jsonMetrics: JSON?,
		clear: Boolean,
		now: Instant,
	) {
		val solver =
			dsl
				.select(GEOCODER_SOLVER_REQUEST.SOLVER)
				.from(GEOCODER_SOLVER_REQUEST)
				.where(GEOCODER_SOLVER_REQUEST.REQUEST_KEY.eq(uuid))
				.awaitFirstOrNull()
				?.value1()
				?: return

		if (clear) {
			dsl
				.deleteFrom(GEOCODER_SOLVER_SOLUTION)
				.where(GEOCODER_SOLVER_SOLUTION.PROBLEM_ID.eq(problemId))
				.and(GEOCODER_SOLVER_SOLUTION.SOLVER.eq(solver))
				.awaitSingle()
			return
		}
		if (coordinate == Coordinate.EMPTY) return

		val jsonCoordinate = JSON.json(serde.toJson(coordinate))
		dsl
			.insertInto(GEOCODER_SOLVER_SOLUTION)
			.set(GEOCODER_SOLVER_SOLUTION.PROBLEM_ID, problemId)
			.set(GEOCODER_SOLVER_SOLUTION.SOLVER, solver)
			.set(GEOCODER_SOLVER_SOLUTION.REQUEST_KEY, uuid)
			.set(GEOCODER_SOLVER_SOLUTION.STATUS, status.name)
			.set(GEOCODER_SOLVER_SOLUTION.COORDINATE, jsonCoordinate)
			.set(GEOCODER_SOLVER_SOLUTION.METRICS, jsonMetrics)
			.set(GEOCODER_SOLVER_SOLUTION.CREATED_AT, now)
			.set(GEOCODER_SOLVER_SOLUTION.UPDATED_AT, now)
			.onConflict(GEOCODER_SOLVER_SOLUTION.PROBLEM_ID, GEOCODER_SOLVER_SOLUTION.SOLVER)
			.doUpdate()
			.set(GEOCODER_SOLVER_SOLUTION.REQUEST_KEY, uuid)
			.set(GEOCODER_SOLVER_SOLUTION.STATUS, status.name)
			.set(GEOCODER_SOLVER_SOLUTION.COORDINATE, jsonCoordinate)
			.set(GEOCODER_SOLVER_SOLUTION.METRICS, jsonMetrics)
			.set(GEOCODER_SOLVER_SOLUTION.UPDATED_AT, now)
			.awaitSingle()
	}
}
