import { describe, expect, it } from 'vitest'
import { centroid, convexHull, median, medianCoordinate, metersBetween } from './geo'

describe('geo', () => {
	it('measures great-circle distances', () => {
		expect(metersBetween({ lat: 0, lng: 0 }, { lat: 0, lng: 0 })).toBe(0)
		// one degree of latitude is about 111.2 km
		expect(metersBetween({ lat: 0, lng: 0 }, { lat: 1, lng: 0 })).toBeCloseTo(111195, -2)
		// Times Square to Columbia University, roughly 7.4 km
		expect(metersBetween({ lat: 40.758, lng: -73.9855 }, { lat: 40.8075, lng: -73.9626 })).toBeGreaterThan(5000)
	})

	it('takes the median of odd and even lists without mutating them', () => {
		const values = [5, 1, 3]
		expect(median(values)).toBe(3)
		expect(values).toEqual([5, 1, 3])
		expect(median([1, 2, 3, 4])).toBe(2.5)
	})

	it('takes the coordinate-wise median and ignores one outlier', () => {
		const cluster = [
			{ lat: 1, lng: 1 },
			{ lat: 1.1, lng: 1.1 },
			{ lat: 50, lng: 50 },
		]
		expect(medianCoordinate(cluster)).toEqual({ lat: 1.1, lng: 1.1 })
		expect(medianCoordinate([])).toBeNull()
	})

	it('averages points for the centroid', () => {
		expect(centroid([])).toBeNull()
		expect(
			centroid([
				{ lat: 0, lng: 0 },
				{ lat: 2, lng: 4 },
			])
		).toEqual({ lat: 1, lng: 2 })
	})

	it('builds the convex hull and drops interior points', () => {
		const square = [
			{ lat: 0, lng: 0 },
			{ lat: 0, lng: 2 },
			{ lat: 2, lng: 2 },
			{ lat: 2, lng: 0 },
		]
		const hull = convexHull([...square, { lat: 1, lng: 1 }, { lat: 0.5, lng: 1.5 }])
		expect(hull).toHaveLength(4)
		expect(hull).not.toContainEqual({ lat: 1, lng: 1 })
		square.forEach((corner) => expect(hull).toContainEqual(corner))
	})

	it('returns what it has when there are fewer than three points', () => {
		expect(convexHull([])).toEqual([])
		expect(convexHull([{ lat: 1, lng: 1 }])).toEqual([{ lat: 1, lng: 1 }])
	})
})
