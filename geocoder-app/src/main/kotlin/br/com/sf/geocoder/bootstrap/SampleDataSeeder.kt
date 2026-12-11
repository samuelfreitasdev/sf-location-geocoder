package br.com.sf.geocoder.bootstrap

import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.ports.repo.GeocoderProblemPort
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component

private val logger = KotlinLogging.logger {}

/**
 * Creates the example problems at startup, so there is always data to try the solvers on.
 *
 * Idempotent: a problem is only created when none with the same name exists, so restarting does not duplicate
 * anything (a deleted example comes back on the next start). Only active with the `dev` profile (bootRun) or `geocoder.sample-data.enabled=true`.
 */
@Component
@ConditionalOnProperty(prefix = "geocoder.sample-data", name = ["enabled"], havingValue = "true")
class SampleDataSeeder(
	private val problems: GeocoderProblemPort,
) : ApplicationRunner {
	// startup only, runs once before the app serves requests
	override fun run(args: ApplicationArguments) =
		runBlocking {
			seed()
			Unit
		}

	suspend fun seed(): Int {
		val samples = SampleProblems.synthetic() + realProblems()
		var created = 0
		for (sample in samples) {
			if (!exists(sample)) {
				problems.create(sample)
				created++
			}
		}
		logger.info { "Sample data: $created created, ${samples.size - created} already present" }
		return created
	}

	private suspend fun exists(problem: GeocoderProblem) =
		problems.findAll(problem.name, 0, EXISTING_LIMIT).toList().any {
			it.name == problem.name
		}

	private fun realProblems(): List<GeocoderProblem> {
		val resource = ClassPathResource(REAL_SAMPLES)
		if (!resource.exists()) return emptyList()
		return SampleProblems.real(resource.inputStream.bufferedReader().use { it.readText() })
	}

	private companion object {
		const val REAL_SAMPLES = "samples/locations.csv"
		const val EXISTING_LIMIT = 100
	}
}
