package br.com.sf.geocoder.solver

import br.com.sf.geocoder.core.solver.spi.Solver
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * A solver module that forgets its `META-INF/services` file, or that the app does not depend on, simply never shows up
 * in `/api/solver/solver-names`. Nothing fails, so this test does: every module under `geocoder-solvers` must register
 * a solver, and the app must load it.
 */
class SolverRegistrationTest {
	private val solversDir = File("../geocoder-solvers")
	private val serviceFile = "src/main/resources/META-INF/services/${Solver::class.java.name}"

	private fun solverModules(): List<File> =
		solversDir
			.listFiles { f -> f.isDirectory && f.name.startsWith("geocoder-") && f.name.endsWith("-solver") }
			.orEmpty()
			.sortedBy { it.name }

	@Test
	fun `there are solver modules to check`() {
		assertTrue(solverModules().size >= 9, "Expected the solver modules under ${solversDir.absolutePath}")
	}

	@Test
	fun `every solver module registers its solver in META-INF services`() {
		val missing = solverModules().filterNot { File(it, serviceFile).isFile }.map { it.name }
		assertEquals(emptyList<String>(), missing, "Modules without a ServiceLoader registration file")
	}

	@Test
	fun `the app loads the solver of every solver module`() {
		val loaded =
			Solver
				.getNamedSolvers()
				.values
				.map { it::class.java.name }
				.toSet()
		val notLoaded =
			solverModules().flatMap { module ->
				File(module, serviceFile)
					.takeIf { it.isFile }
					?.readLines()
					?.map { it.substringBefore('#').trim() }
					?.filter { it.isNotEmpty() }
					.orEmpty()
					.filterNot { it in loaded }
					.map { "${module.name}: $it" }
			}
		assertEquals(emptyList<String>(), notLoaded, "Registered solvers the app does not load (missing dependency in geocoder-app?)")
	}

	@Test
	fun `solver names are unique`() {
		val names = Solver.getNamedSolvers().keys
		val classes = Solver.getNamedSolvers().values.map { it::class.java.name }
		assertEquals(classes.size, names.size, "Two solvers share a name, so one hides the other")
	}
}
