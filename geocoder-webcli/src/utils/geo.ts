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
