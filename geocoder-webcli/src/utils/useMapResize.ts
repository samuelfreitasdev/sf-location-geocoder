import { onBeforeUnmount, onMounted, type Ref } from 'vue'

/**
 * Leaflet caches the container size. When the layout changes (collapsing the comparison, rotating the phone,
 * resizing the window) the tiles end up stretched or misplaced until the map is told to measure itself again.
 */
export function useMapResize(
	host: Ref<HTMLElement | null>,
	map: () => { invalidateSize: () => void } | undefined,
	refit?: () => void
) {
	let first = true
	let observer: ResizeObserver | null = null
	let frame = 0
	onMounted(() => {
		if (!host.value) return
		observer = new ResizeObserver(() => {
			cancelAnimationFrame(frame)
			frame = requestAnimationFrame(() => {
				map()?.invalidateSize()
				// the first measurement is the real size: frame the points again with it
				if (first) refit?.()
				first = false
			})
		})
		observer.observe(host.value)
	})
	onBeforeUnmount(() => {
		observer?.disconnect()
		cancelAnimationFrame(frame)
	})
}
