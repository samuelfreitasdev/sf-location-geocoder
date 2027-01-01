package br.com.sf.geocoder.bootstrap

import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.GeocoderSummary
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderProblemPort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SampleDataSeederTest {
	private class InMemoryProblems : GeocoderProblemPort {
		val stored = mutableListOf<GeocoderProblem>()

		override fun findAll(
			query: String,
			offset: Int,
			limit: Int,
		): Flow<GeocoderSummary> =
			stored
				.filter { it.name.startsWith(query.trim(), ignoreCase = true) }
				.drop(offset)
				.take(limit)
				.map { GeocoderSummary(it.id, it.name, it.points.size, 0, 0, 0, 0, 0) }
				.asFlow()

		override suspend fun count(query: String) = stored.count { it.name.startsWith(query.trim(), ignoreCase = true) }.toLong()

		override suspend fun getById(problemId: Long) = stored.firstOrNull { it.id == problemId }

		override suspend fun create(problem: GeocoderProblem): GeocoderProblem {
			val created = problem.copy(id = stored.size + 1L)
			stored.add(created)
			return created
		}

		override suspend fun deleteById(problemId: Long) {
			stored.removeAll { it.id == problemId }
		}

		override suspend fun update(
			id: Long,
			problem: GeocoderProblem,
		): Boolean {
			stored.replaceAll { if (it.id == id) problem.copy(id = id) else it }
			return stored.any { it.id == id }
		}
	}

	@Test
	fun `seeds the examples once and is idempotent`() =
		runTest {
			val problems = InMemoryProblems()
			val seeder = SampleDataSeeder(problems)

			val first = seeder.seed()
			assertTrue(first >= SampleProblems.synthetic().size)
			assertEquals(first, problems.stored.size)

			assertEquals(0, seeder.seed())
			assertEquals(first, problems.stored.size)
		}

	@Test
	fun `recreates only the example that was deleted`() =
		runTest {
			val problems = InMemoryProblems()
			val seeder = SampleDataSeeder(problems)
			val total = seeder.seed()

			problems.deleteById(problems.stored.first().id)

			assertEquals(1, seeder.seed())
			assertEquals(total, problems.stored.size)
		}
}
