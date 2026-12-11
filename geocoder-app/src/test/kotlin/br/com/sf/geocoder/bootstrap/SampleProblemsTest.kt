package br.com.sf.geocoder.bootstrap

import br.com.sf.geocoder.core.domain.model.Coordinate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.cos
import kotlin.math.hypot

class SampleProblemsTest {
	private fun metersBetween(
		a: Coordinate,
		b: Coordinate,
	): Double {
		val dy = (a.lat - b.lat) * 111_132.0
		val dx = (a.lng - b.lng) * 111_320.0 * cos(Math.toRadians(a.lat))
		return hypot(dx, dy)
	}

	@Test
	fun `synthetic examples have unique names that fit the database column`() {
		val problems = SampleProblems.synthetic()
		assertTrue(problems.size >= 12)
		assertEquals(problems.size, problems.map { it.name }.toSet().size)
		problems.forEach {
			assertTrue(it.name.length <= 100, "${it.name} has ${it.name.length} chars")
			assertTrue(it.name.startsWith(SampleProblems.SYNTHETIC_PREFIX))
			assertTrue(it.points.isNotEmpty())
			assertTrue(it.points.all { p -> p.lat.isFinite() && p.lng.isFinite() })
		}
	}

	@Test
	fun `synthetic examples cover Fortaleza, Sao Paulo, New York and England`() {
		val names = SampleProblems.synthetic().map { it.name }
		listOf("Fortaleza", "São Paulo", "Nova York", "Inglaterra").forEach { region ->
			assertTrue(names.count { region in it } >= 3, "expected at least 3 examples for $region")
		}
	}

	@Test
	fun `synthetic examples are deterministic`() {
		val a = SampleProblems.synthetic()
		val b = SampleProblems.synthetic()
		assertEquals(a.map { it.name }, b.map { it.name })
		assertEquals(a.map { p -> p.points.map { it.lat to it.lng } }, b.map { p -> p.points.map { it.lat to it.lng } })
	}

	@Test
	fun `the true location is written in the name and the cluster is centered on it`() {
		val problem = SampleProblems.synthetic().first { "Cluster único" in it.name }
		val (lat, lng) =
			problem.name
				.substringAfter("verdade ")
				.split(',')
				.map { it.toDouble() }
		val mean = Coordinate(problem.points.map { it.lat }.average(), problem.points.map { it.lng }.average())
		assertTrue(metersBetween(mean, Coordinate(lat, lng)) < 5.0)
	}

	@Test
	fun `the outlier scenario has far away wrong points`() {
		val problem = SampleProblems.synthetic().first { "Outliers" in it.name }
		val (lat, lng) =
			problem.name
				.substringAfter("verdade ")
				.split(',')
				.map { it.toDouble() }
		val truth = Coordinate(lat, lng)
		assertEquals(6, problem.points.count { metersBetween(it, truth) > 700.0 })
	}

	@Test
	fun `real data is grouped by description and anonymized`() {
		val csv =
			"""
			#,ID,DESCRIPTION,ARRIVALLATITUDE,ARRIVALLONGITUDE
			1,1,MARIA DA SILVA,-3.7,-38.6
			2,2,MARIA DA SILVA,-3.71,-38.61
			3,3,JOAO PEREIRA LTDA,-3.8,-38.5
			4,4,JOAO PEREIRA LTDA,not-a-number,-38.5
			""".trimIndent()

		val problems = SampleProblems.real(csv)

		assertEquals(listOf(2, 1), problems.map { it.points.size })
		assertEquals("[Real] Fortaleza · cliente 01 · 2 pts", problems[0].name)
		problems.forEach { assertFalse("SILVA" in it.name || "PEREIRA" in it.name) }
	}

	@Test
	fun `real data with an empty file yields nothing`() {
		assertTrue(SampleProblems.real("").isEmpty())
	}
}
