import { describe, expect, it } from 'vitest'
import { formatCoordinate, formatDuration, formatMeters, formatPercent } from './format'

describe('format', () => {
	it('shows a dash for missing values', () => {
		expect(formatCoordinate(null)).toBe('—')
		expect(formatMeters(undefined)).toBe('—')
		expect(formatMeters(Infinity)).toBe('—')
		expect(formatPercent(null)).toBe('—')
		expect(formatDuration(undefined)).toBe('—')
	})

	it('formats coordinates with six decimals and a dot', () => {
		expect(formatCoordinate(-3.7395318)).toBe('-3.739532')
	})

	it('switches meters to kilometers at 1000', () => {
		expect(formatMeters(3.456)).toBe('3.46 m')
		expect(formatMeters(42.31)).toBe('42.3 m')
		expect(formatMeters(1500)).toBe('1.50 km')
	})

	it('formats ratios as percentages and durations in ms or s', () => {
		expect(formatPercent(0.8123)).toBe('81%')
		expect(formatDuration(37)).toBe('37 ms')
		expect(formatDuration(1500)).toBe('1.50 s')
	})
})
