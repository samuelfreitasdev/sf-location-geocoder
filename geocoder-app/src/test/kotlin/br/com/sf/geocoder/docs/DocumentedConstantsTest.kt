package br.com.sf.geocoder.docs

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.io.File

/**
 * The solver documents quote numbers from the code. Each entry ties one declaration in the source to the sentence that
 * quotes it: changing the number in the code fails this test until the documents (both languages) are updated.
 */
class DocumentedConstantsTest {
	private class Fact(
		val solver: String,
		val inCode: String,
		val inEnglish: String,
		val inPortuguese: String,
	)

	private val facts =
		listOf(
			Fact("gmm", "var weight = 0.8", "`0.8`", "`0,8`"),
			Fact("gmm", "MIN_SIGMA = 0.5", "0.5 m", "0,5 m"),
			Fact("gmm", "maxIterations: Int = 200", "200 times", "200 vezes"),
			Fact("ransac", "iterations: Int = 200", "200", "200"),
			Fact("ransac", "DEFAULT_SEED = 42L", "42", "42"),
			Fact("ransac", "REFINE_STEPS = 5", "5 times", "5 vezes"),
			Fact("dbscan", "minPts: Int = 4", "4 neighbours", "4 vizinhos"),
			Fact("dbscan", "1.5 * median(kDistances)", "1.5 × median", "1,5 × mediana"),
			Fact("geomedian", "maxIterations: Int = 200", "200 times", "200 vezes"),
			Fact("kde", "maxIterations: Int = 100", "100 times", "100 vezes"),
			Fact("kde", "val limit = 4 * h", "4 × h", "4 × h"),
			Fact("markov", "chains: Int = 4", "4 chains", "4 cadeias"),
			Fact("markov", "burnIn: Int = 1_000", "1000", "1000"),
			Fact("markov", "draws: Int = 3_000", "3000", "3000"),
			Fact("markov", "OUTLIER_WEIGHT = 0.2", "0.2 ×", "0,2 ×"),
			Fact("markov", "R_HAT_THRESHOLD = 1.1", "1.1", "1,1"),
			Fact("bootstrap", "resamples: Int = 200", "200 times", "200 vezes"),
			Fact("pso", "particles: Int = 30", "30 particles", "30 partículas"),
			Fact("pso", "iterations: Int = 120", "120 times", "120 vezes"),
			Fact("pso", "INERTIA = 0.72", "0.72", "0,72"),
			Fact("pso", "PULL = 1.49", "1.49", "1,49"),
			Fact("annealing", "restarts: Int = 4", "4 times", "4 vezes"),
			Fact("annealing", "iterations: Int = 1500", "1499", "1499"),
			Fact("annealing", "FIRST_TEMPERATURE = 2.0", "T    = 2 ×", "T     = 2 ×"),
			Fact("annealing", "LAST_TEMPERATURE = 0.001", "0.001", "0,001"),
		)

	@TestFactory
	fun `numbers quoted by the solver documents match the code`(): List<DynamicTest> =
		facts.map { fact ->
			DynamicTest.dynamicTest("${fact.solver}: ${fact.inCode}") {
				val module = File("../geocoder-solvers/geocoder-${fact.solver}-solver")
				val code = File(module, "src/main").walk().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
				assertTrue(fact.inCode in code) { "`${fact.inCode}` changed in the code: update both documents and this test" }
				assertTrue(fact.inEnglish in File(module, "README.md").readText()) { "README.md: '${fact.inEnglish}'" }
				assertTrue(fact.inPortuguese in File(module, "README.pt-BR.md").readText()) { "README.pt-BR.md: '${fact.inPortuguese}'" }
			}
		}
}
