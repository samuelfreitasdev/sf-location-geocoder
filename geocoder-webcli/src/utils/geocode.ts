import type { Coordinate } from '../api'

export type AddressResult = Coordinate & { label: string; country?: string }

type NominatimItem = {
	lat: string
	lon: string
	display_name: string
	address?: { country?: string }
}

const ENDPOINT = 'https://nominatim.openstreetmap.org/search'

/**
 * Worldwide address search on OpenStreetMap's Nominatim, labels in [language]. No country filter on purpose: the
 * problems can be anywhere. Called from the browser, so only the typed text leaves the app.
 */
export async function searchAddress(query: string, language: string, signal?: AbortSignal): Promise<AddressResult[]> {
	const q = query.trim()
	if (q.length < 3) return []
	const params = new URLSearchParams({
		q,
		format: 'jsonv2',
		addressdetails: '1',
		limit: '6',
		'accept-language': language,
	})
	const response = await fetch(`${ENDPOINT}?${params}`, { signal, headers: { Accept: 'application/json' } })
	if (!response.ok) throw new Error(`Nominatim answered ${response.status}`)
	const items = (await response.json()) as NominatimItem[]
	return items
		.map((item) => ({
			lat: Number(item.lat),
			lng: Number(item.lon),
			label: item.display_name,
			country: item.address?.country,
		}))
		.filter((item) => Number.isFinite(item.lat) && Number.isFinite(item.lng))
}
