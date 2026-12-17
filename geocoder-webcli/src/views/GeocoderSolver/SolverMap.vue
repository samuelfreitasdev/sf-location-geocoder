<script setup lang="ts">
import { t } from '../../i18n'
import 'leaflet/dist/leaflet.css'
import * as L from 'leaflet'
import {
	LCircle,
	LCircleMarker,
	LIcon,
	LMap,
	LMarker,
	LPolygon,
	LPopup,
	LTileLayer,
	LTooltip,
} from '@vue-leaflet/vue-leaflet'

import type { Coordinate, GeocoderProblem, GeocoderSolution } from '../../api'
import { computed, ref, watchEffect } from 'vue'
import { watchArray } from '@vueuse/core'
import type { ComparisonRow } from './useSolverComparison'
import { formatMeters, formatPercent } from '../../utils/format'
import { convexHull } from '../../utils/geo'
import { useMapResize } from '../../utils/useMapResize'

const props = defineProps<{
	solution: GeocoderSolution | null | undefined
	problem: GeocoderProblem | null
	rows?: ComparisonRow[]
	consensus?: Coordinate | null
}>()

const visibleRows = computed(() => (props.rows ?? []).filter((r) => r.visible))

const points = computed(() => props.problem?.points || [])

const result = computed<Coordinate | null>(() => {
	return props.solution?.suggestedCoordinate || null
})

// MAP OPTIONS
const routerMap = ref<typeof LMap | null>(null)

const center = ref<L.PointExpression>([0, 0])
const zoom = ref(3)
const minZoom = 1
const maxZoom = 22
const mapOptions = { attributionControl: false }

const layerUrl = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png'
// OSM tiles stop at 19; past that Leaflet upscales them instead of requesting missing ones
const layerOptions = { maxNativeZoom: 19, maxZoom: 22, attribution: '© OpenStreetMap' }

const host = ref<HTMLElement | null>(null)
useMapResize(
	host,
	() => routerMap.value?.leafletObject,
	() => fitMap()
)

const hull = computed(() => convexHull(points.value))

function pointKey(point: Coordinate): string {
	return `${point.lat.toFixed(4)}, ${point.lng.toFixed(4)}`
}

watchArray(points, () => {
	fitMap()
})

watchEffect(() => {
	fitMap()
})

// about 1 m: keeps the view from collapsing when every solver returns the same point
const MIN_FOCUS_PAD_DEGREES = 0.00001

/** Frames only the solver estimates: they usually agree within meters, hidden behind the observed points otherwise. */
function fitSolvers() {
	const visible = visibleRows.value
	if (visible.length === 0) return
	// plain arrays on purpose: like fitMap, a LatLngBounds from this Leaflet copy is rejected by the map's copy
	const lats = visible.map((r) => r.coordinate.lat)
	const lngs = visible.map((r) => r.coordinate.lng)
	const south = Math.min(...lats)
	const north = Math.max(...lats)
	const west = Math.min(...lngs)
	const east = Math.max(...lngs)
	const padLat = Math.max((north - south) * 0.5, MIN_FOCUS_PAD_DEGREES)
	const padLng = Math.max((east - west) * 0.5, MIN_FOCUS_PAD_DEGREES)
	routerMap.value?.leafletObject?.fitBounds(
		[
			[south - padLat, west - padLng],
			[north + padLat, east + padLng],
		],
		{ maxZoom: 19 }
	)
}

function flyTo(point: Coordinate) {
	routerMap.value?.leafletObject?.flyTo([point.lat, point.lng], 17)
}

defineExpose({ fitSolvers, flyTo })

function fitMap() {
	const bounds: L.LatLngBounds = L.featureGroup(points.value.map((e) => new L.Marker([e.lat, e.lng]))).getBounds()

	if (bounds.isValid()) {
		const tmp = [
			[bounds.getSouthWest().lat, bounds.getSouthWest().lng],
			[bounds.getNorthEast().lat, bounds.getNorthEast().lng],
		]
		routerMap.value?.leafletObject?.fitBounds(tmp)
	}
}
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
		>
			<l-tile-layer :url="layerUrl" :options="layerOptions" />
			<l-marker
				v-for="(point, index) in points || []"
				:key="pointKey(point)"
				:name="pointKey(point)"
				:lat-lng="point"
				:attribution="`{ &quot;locationIds&quot;: ${pointKey(point)} }`"
			>
				<l-icon icon-url="/point.svg" :icon-size="[40, 40]" :icon-anchor="[20, 38]" />
				<l-popup :key="pointKey(point)">
					<div>
						<span> {{ index }}: {{ pointKey(point) }} </span>
					</div>
				</l-popup>
			</l-marker>
			<l-polygon :lat-lngs="hull" :weight="1.5" :fill-opacity="0.08" dash-array="4 4"></l-polygon>
			<l-marker
				v-if="result"
				:key="pointKey(result)"
				:name="pointKey(result)"
				:lat-lng="result"
				:z-index-offset="1000"
				:attribution="`{ &quot;locationId&quot;: ${pointKey(result)} }`"
			>
				<l-icon icon-url="/result.svg" :icon-size="[40, 40]" :icon-anchor="[20, 40]" />
			</l-marker>
			<template v-for="row in visibleRows" :key="row.solver">
				<l-circle
					v-if="row.metrics?.radius95Meters"
					:lat-lng="row.coordinate"
					:radius="row.metrics.radius95Meters"
					:color="row.color"
					:weight="1"
					:fill-opacity="0.12"
				/>
				<l-circle-marker
					pane="popupPane"
					:lat-lng="row.coordinate"
					:radius="8"
					color="#111"
					:weight="1.5"
					:fill-color="row.color"
					:fill-opacity="1"
				>
					<l-tooltip>
						<strong>{{ row.solver }}</strong><br />
						{{ row.coordinate.lat.toFixed(6) }}, {{ row.coordinate.lng.toFixed(6) }}<br />
						{{ t('compare.deltaConsensus') }}: {{ formatMeters(row.distToConsensus) }}<br />
						{{ t('solver.confidence') }}: {{ formatPercent(row.metrics?.confidence) }}
					</l-tooltip>
				</l-circle-marker>
			</template>
			<l-circle-marker
				pane="popupPane"
				v-if="consensus && visibleRows.length > 1"
				:lat-lng="consensus"
				:radius="5"
				color="#111"
				:weight="2"
				fill-color="#fff"
				:fill-opacity="1"
			>
				<l-tooltip>{{ t('map.consensus') }}</l-tooltip>
			</l-circle-marker>
		</l-map>
	</div>
</template>
