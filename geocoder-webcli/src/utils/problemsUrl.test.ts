import { describe, expect, it } from 'vitest'
import { problemsUrl } from './problemsUrl'

describe('problemsUrl', () => {
	it('keeps a search term with & and # whole', () => {
		const url = new URL(problemsUrl('0', '10', 'A&B Mall #2'), 'http://localhost')

		expect(url.pathname).toBe('/api/problems')
		expect(url.searchParams.get('q')).toBe('A&B Mall #2')
		expect(url.searchParams.get('size')).toBe('10')
	})
})
