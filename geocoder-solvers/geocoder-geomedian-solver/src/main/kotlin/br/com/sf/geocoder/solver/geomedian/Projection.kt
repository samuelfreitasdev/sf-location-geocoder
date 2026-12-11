package br.com.sf.geocoder.solver.geomedian

import br.com.sf.geocoder.core.domain.model.Coordinate
import kotlin.math.cos

/** Equirectangular projection around the data centroid; accurate to well under 1 m for areas of a few km. */
internal class Projection(
	private val lat0: Double,
	private val lng0: Double,
) {
	private val mPerDegLat = 111_132.0
	private val mPerDegLng = 111_320.0 * cos(Math.toRadians(lat0))

	fun x(c: Coordinate) = (c.lng - lng0) * mPerDegLng

	fun y(c: Coordinate) = (c.lat - lat0) * mPerDegLat

	fun lng(x: Double) = lng0 + x / mPerDegLng

	fun lat(y: Double) = lat0 + y / mPerDegLat

	companion object {
		fun around(points: List<Coordinate>) = Projection(points.map { it.lat }.average(), points.map { it.lng }.average())
	}
}
