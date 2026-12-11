import type { Coordinate } from '../api'

const EARTH_RADIUS_METERS = 6371008.8

const toRad = (degrees: number) => (degrees * Math.PI) / 180

/** Great-circle distance in meters (haversine). */
export function metersBetween(a: Coordinate, b: Coordinate): number {
	const dLat = toRad(b.lat - a.lat)
	const dLng = toRad(b.lng - a.lng)
	const h = Math.sin(dLat / 2) ** 2 + Math.cos(toRad(a.lat)) * Math.cos(toRad(b.lat)) * Math.sin(dLng / 2) ** 2
	return 2 * EARTH_RADIUS_METERS * Math.asin(Math.min(1, Math.sqrt(h)))
}

export function median(values: number[]): number {
	const sorted = [...values].sort((x, y) => x - y)
	const mid = Math.floor(sorted.length / 2)
	return sorted.length % 2 === 1 ? sorted[mid] : (sorted[mid - 1] + sorted[mid]) / 2
}

/** Coordinate-wise median; robust to one solver disagreeing with the rest. */
export function medianCoordinate(coordinates: Coordinate[]): Coordinate | null {
	if (coordinates.length === 0) return null
	return { lat: median(coordinates.map((c) => c.lat)), lng: median(coordinates.map((c) => c.lng)) }
}

export function centroid(coordinates: Coordinate[]): Coordinate | null {
	if (coordinates.length === 0) return null
	const n = coordinates.length
	return {
		lat: coordinates.reduce((sum, c) => sum + c.lat, 0) / n,
		lng: coordinates.reduce((sum, c) => sum + c.lng, 0) / n,
	}
}

/** Convex hull (Andrew's monotone chain), so the outline of unordered points does not zigzag across the map. */
export function convexHull(points: Coordinate[]): Coordinate[] {
	const sorted = [...points].sort((a, b) => a.lng - b.lng || a.lat - b.lat)
	if (sorted.length < 3) return sorted
	const cross = (o: Coordinate, a: Coordinate, b: Coordinate) =>
		(a.lng - o.lng) * (b.lat - o.lat) - (a.lat - o.lat) * (b.lng - o.lng)
	const build = (input: Coordinate[]) => {
		const hull: Coordinate[] = []
		for (const p of input) {
			while (hull.length >= 2 && cross(hull[hull.length - 2], hull[hull.length - 1], p) <= 0) hull.pop()
			hull.push(p)
		}
		hull.pop()
		return hull
	}
	return [...build(sorted), ...build([...sorted].reverse())]
}
