package br.com.sf.geocoder.core.evaluation

import br.com.sf.geocoder.core.domain.model.Coordinate
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_RADIUS_METERS = 6_371_008.8

/** Great-circle distance (haversine) between two coordinates, in meters. */
fun distanceMeters(
	a: Coordinate,
	b: Coordinate,
): Double {
	val dLat = Math.toRadians(b.lat - a.lat)
	val dLng = Math.toRadians(b.lng - a.lng)
	val h = sin(dLat / 2) * sin(dLat / 2) + cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLng / 2) * sin(dLng / 2)
	return 2 * EARTH_RADIUS_METERS * asin(sqrt(h.coerceIn(0.0, 1.0)))
}
