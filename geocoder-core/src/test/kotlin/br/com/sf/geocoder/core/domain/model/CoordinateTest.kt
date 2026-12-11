package br.com.sf.geocoder.core.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CoordinateTest {
	@Test
	fun `coordinates with the same position are equal`() {
		assertEquals(Coordinate(-3.7, -38.6), Coordinate(-3.7, -38.6))
		assertEquals(Coordinate(-3.7, -38.6).hashCode(), Coordinate(-3.7, -38.6).hashCode())
		assertNotEquals(Coordinate(-3.7, -38.6), Coordinate(-3.7, -38.7))
	}

	@Test
	fun `suggested coordinate equals a plain coordinate at the same position regardless of confidence`() {
		val plain = Coordinate(1.0, 2.0)
		assertEquals(plain, SuggestedCoordinate(1.0, 2.0, 0.3))
		assertEquals(SuggestedCoordinate(1.0, 2.0, 0.3), plain)
		assertEquals(SuggestedCoordinate(1.0, 2.0, 0.3), SuggestedCoordinate(1.0, 2.0, 0.9))
	}

	@Test
	fun `solution is empty when the suggested coordinate is at the origin`() {
		val problem = GeocoderProblem(1, "p", listOf(Coordinate(1.0, 1.0)))
		assertTrue(GeocoderSolution(problem, Coordinate.EMPTY).isEmpty())
		assertTrue(GeocoderSolution(problem, SuggestedCoordinate(0.0, 0.0, 0.0)).isEmpty())
		assertTrue(GeocoderSolution(problem, Coordinate(0.0, 0.0)).isEmpty())
		assertFalse(GeocoderSolution(problem, Coordinate(1.0, 1.0)).isEmpty())
	}
}
