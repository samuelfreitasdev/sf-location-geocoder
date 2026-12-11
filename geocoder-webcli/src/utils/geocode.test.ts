import { afterEach, describe, expect, it, vi } from 'vitest'
import { searchAddress } from './geocode'

afterEach(() => vi.unstubAllGlobals())

describe('searchAddress', () => {
	it('does not call the service for short queries', async () => {
		const fetchMock = vi.fn()
		vi.stubGlobal('fetch', fetchMock)
		expect(await searchAddress('ab', 'en')).toEqual([])
		expect(fetchMock).not.toHaveBeenCalled()
	})

	it('searches worldwide in the requested language and maps the results', async () => {
		const fetchMock = vi.fn().mockResolvedValue({
			ok: true,
			json: async () => [
				{
					lat: '40.758',
					lon: '-73.9855',
					display_name: 'Times Square, New York',
					address: { country: 'United States' },
				},
				{ lat: 'x', lon: '1', display_name: 'broken' },
			],
		})
		vi.stubGlobal('fetch', fetchMock)

		const results = await searchAddress('  Times Square ', 'pt')

		expect(results).toEqual([
			{ lat: 40.758, lng: -73.9855, label: 'Times Square, New York', country: 'United States' },
		])
		const url = new URL(fetchMock.mock.calls[0][0] as string)
		expect(url.searchParams.get('q')).toBe('Times Square')
		expect(url.searchParams.get('accept-language')).toBe('pt')
		expect(url.searchParams.has('countrycodes')).toBe(false)
	})

	it('fails loudly when the service answers with an error', async () => {
		vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 429 }))
		await expect(searchAddress('Paris', 'en')).rejects.toThrow('429')
	})
})
