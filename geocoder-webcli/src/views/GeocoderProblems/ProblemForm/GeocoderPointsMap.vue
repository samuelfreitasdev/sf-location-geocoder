<script setup lang="ts">
import 'leaflet/dist/leaflet.css'
import * as L from 'leaflet'
import { LMap, LMarker, LPolygon, LPopup, LTileLayer } from '@vue-leaflet/vue-leaflet'
import { computed, ref, toRef, watchEffect } from 'vue'
import type { Coordinate } from '../../../api'
import { convexHull } from '../../../utils/geo'
import { useMapResize } from '../../../utils/useMapResize'

const props = defineProps<{
	points: Coordinate[]
}>()

const emit = defineEmits<{
	(e: 'addPoint', val: Coordinate): void
	(e: 'removePoint', val: Coordinate): void

	(e: 'update:selectedPoint', val: Coordinate | null | undefined): void
	(e: 'markerClick', val: L.LeafletMouseEvent): void
}>()

const points = computed(() => props.points)

const selectedPoint = toRef<Coordinate | null | undefined>(points.value?.length > 0 ? points.value[0] : null)
const componentPoint = computed<Coordinate | null | undefined>({
	get: () => selectedPoint.value,
	set: (val) => emit('update:selectedPoint', val),
})

const routerMap = ref<typeof LMap | null>(null)

function flyTo(point: Coordinate) {
	routerMap.value?.leafletObject?.flyTo([point.lat, point.lng], 17)
}

defineExpose({ flyTo })

const center = ref<L.PointExpression>([0, 0])
const zoom = ref(3)
const minZoom = 2
const maxZoom = 22
const mapOptions = { attributionControl: false }

const layerUrl = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png'
const layerOptions = { maxNativeZoom: 19, maxZoom: 22, attribution: '© OpenStreetMap' }

const host = ref<HTMLElement | null>(null)
useMapResize(
	host,
	() => routerMap.value?.leafletObject,
	() => fitAll()
)

const hull = computed(() => convexHull(points.value))

function addPoint($event: L.LeafletMouseEvent) {
	const point: Coordinate = { lat: $event.latlng.lat, lng: $event.latlng.lng }
	emit('addPoint', point)
}

function removePoint(point: Coordinate) {
	emit('removePoint', point)
}

function markerClickHandler(e: L.LeafletMouseEvent) {
	if (!componentPoint.value) {
		const attribution = JSON.parse(e.target.options.attribution)
		componentPoint.value = points.value?.find(
			(p) => p.lat.toFixed(4) === attribution.lat.toFixed(4) && p.lng.toFixed(4) === attribution.lng.toFixed(4)
		)
		emit('markerClick', e)
	}
}

function isHighlighted(point: Coordinate) {
	return point === componentPoint.value
}

function pointKey(point: Coordinate): string {
	return `(${point.lat.toFixed(4)}, ${point.lng.toFixed(4)})`
}

function fitAll() {
	const _points = points.value.concat(componentPoint?.value ? [componentPoint?.value] : [])
	const bounds: L.LatLngBounds = L.featureGroup(_points.map((e) => new L.Marker([e.lat, e.lng]))).getBounds()

	if (bounds.isValid()) {
		const tmp = [
			[bounds.getSouthWest().lat, bounds.getSouthWest().lng],
			[bounds.getNorthEast().lat, bounds.getNorthEast().lng],
		]
		routerMap.value?.leafletObject?.fitBounds(tmp)
		if (componentPoint?.value) {
			center.value = [componentPoint.value.lat, componentPoint.value.lng]
		}
	}
}

watchEffect(fitAll)
</script>

<template>
	<div ref="host" class="h-full w-full">
		<l-map
			ref="routerMap"
			v-model:zoom="zoom"
			:min-zoom="minZoom"
			:max-zoom="maxZoom"
			:center="center"
			:use-global-leaflet="false"
			:options="mapOptions"
			@click="addPoint"
		>
			<l-tile-layer :url="layerUrl" :options="layerOptions" />
			<l-marker
				v-for="point in points || []"
				:key="pointKey(point)"
				:name="pointKey(point)"
				:lat-lng="point"
				:draggable="false"
				:attribution="`{ &quot;locationId&quot;: ${pointKey(point)} }`"
				@click="markerClickHandler"
			>
				<l-popup v-if="!isHighlighted(point)" :key="pointKey(point)">
					<div>
						<span>{{ pointKey(point) }}</span>
						<button class="align-middle ml-1 btn btn-xs btn-circle" @click="removePoint(point)">
							<v-icon name="md-deleteoutline" />
						</button>
					</div>
				</l-popup>
			</l-marker>
			<l-polygon :lat-lngs="hull" :weight="1.5" :fill-opacity="0.08" dash-array="4 4"></l-polygon>
		</l-map>
	</div>
</template>
