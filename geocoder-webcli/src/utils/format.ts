const EMPTY = '—'

export function formatCoordinate(value: number | null | undefined): string {
	return value == null ? EMPTY : value.toFixed(6)
}

export function formatMeters(meters: number | null | undefined): string {
	if (meters == null || !Number.isFinite(meters)) return EMPTY
	if (meters >= 1000) return `${(meters / 1000).toFixed(2)} km`
	return `${meters.toFixed(meters < 10 ? 2 : 1)} m`
}

export function formatPercent(ratio: number | null | undefined): string {
	return ratio == null ? EMPTY : `${(ratio * 100).toFixed(0)}%`
}

export function formatDuration(ms: number | null | undefined): string {
	if (ms == null) return EMPTY
	return ms >= 1000 ? `${(ms / 1000).toFixed(2)} s` : `${ms} ms`
}
