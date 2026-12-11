package br.com.sf.geocoder.core.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SolverMetricsTest {
	@Test
	fun `of derives inliers from confidence and keeps the optional radius`() {
		val metrics = SolverMetrics.of(SuggestedCoordinate(1.0, 2.0, 0.75), totalPoints = 20, radius95Meters = 3.5)
		assertEquals(0.75, metrics.confidence)
		assertEquals(15, metrics.inliers)
		assertEquals(20, metrics.totalPoints)
		assertEquals(3.5, metrics.radius95Meters)
		assertNull(metrics.durationMs)
	}
}
