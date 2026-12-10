<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { CATEGORY_HEX } from '@/lib/categories'
import type { MapMarker, MapView } from './types'

const props = withDefaults(
  defineProps<{
    markers: MapMarker[]
    selectedId?: string | null
    /** Fit the view to the markers whenever they change. */
    fit?: boolean
    center?: { lat: number; lng: number } | null
    /** Draw a line between markers in order (itineraries). */
    route?: boolean
    height?: string
  }>(),
  { selectedId: null, fit: true, center: null, route: false, height: '420px' }
)

const emit = defineEmits<{ select: [id: string]; moveend: [view: MapView] }>()

const container = ref<HTMLDivElement | null>(null)
let map: L.Map | null = null
let layer: L.LayerGroup | null = null
const markerById = new Map<string, L.Marker>()

const WORLD_VIEW: L.LatLngExpression = [25, 10]

const CARTO_KEY = import.meta.env.VITE_CARTO_API_KEY?.trim()
const TILE_URL =
  'https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png' +
  (CARTO_KEY ? `?api_key=${encodeURIComponent(CARTO_KEY)}` : '')

function escapeHtml(value: string): string {
  return value.replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`)
}

function icon(marker: MapMarker, selected: boolean): L.DivIcon {
  const color = CATEGORY_HEX[marker.categoryId ?? 0] ?? CATEGORY_HEX[0]
  const size = selected ? 40 : 30
  const label = marker.label ? `<span>${escapeHtml(marker.label)}</span>` : ''
  return L.divIcon({
    className: 'wl-pin-wrap',
    html: `<div class="wl-pin${selected ? ' wl-pin--selected' : ''}${marker.muted ? ' wl-pin--muted' : ''}" style="--pin:${color};width:${size}px;height:${size}px">${label}</div>`,
    iconSize: [size, size],
    iconAnchor: [size / 2, size]
  })
}

function render() {
  if (!map || !layer) return
  layer.clearLayers()
  markerById.clear()
  for (const m of props.markers) {
    const marker = L.marker([m.lat, m.lng], {
      icon: icon(m, m.id === props.selectedId),
      title: m.title,
      alt: m.title,
      keyboard: true,
      zIndexOffset: m.id === props.selectedId ? 1000 : 0
    })
    marker.on('click', () => emit('select', m.id))
    marker.bindTooltip(escapeHtml(m.title), { direction: 'top', offset: [0, -28] })
    marker.addTo(layer)
    markerById.set(m.id, marker)
  }
  if (props.route && props.markers.length > 1) {
    L.polyline(
      props.markers.map((m) => [m.lat, m.lng] as L.LatLngTuple),
      { color: '#0b1b33', weight: 3, opacity: 0.6, dashArray: '6 8' }
    ).addTo(layer)
  }
  if (props.fit) fitToMarkers()
}

function fitToMarkers() {
  if (!map) return
  if (props.markers.length === 1) {
    const only = props.markers[0]!
    map.setView([only.lat, only.lng], 14)
  } else if (props.markers.length > 1) {
    map.fitBounds(L.latLngBounds(props.markers.map((m) => [m.lat, m.lng] as L.LatLngTuple)), {
      padding: [48, 48],
      maxZoom: 15
    })
  }
}

function emitView() {
  if (!map) return
  const center = map.getCenter()
  const radius = Math.min(50_000, Math.round(center.distanceTo(map.getBounds().getNorthEast())))
  emit('moveend', { lat: center.lat, lng: center.lng, radius })
}

onMounted(() => {
  if (!container.value) return
  map = L.map(container.value, { zoomControl: true, scrollWheelZoom: true, worldCopyJump: true })
  L.tileLayer(TILE_URL, {
    maxZoom: 19,
    subdomains: 'abcd',
    attribution:
      '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors &copy; <a href="https://carto.com/attributions">CARTO</a>'
  }).addTo(map)
  layer = L.layerGroup().addTo(map)
  if (props.center) map.setView([props.center.lat, props.center.lng], 13)
  else map.setView(WORLD_VIEW, 2)
  map.on('moveend', emitView)
  render()
})

onBeforeUnmount(() => {
  map?.remove()
  map = null
})

watch(() => props.markers, render, { deep: true })

watch(
  () => props.selectedId,
  (id, previous) => {
    for (const key of [previous, id]) {
      if (!key) continue
      const marker = markerById.get(key)
      const data = props.markers.find((m) => m.id === key)
      if (marker && data) {
        marker.setIcon(icon(data, key === id))
        marker.setZIndexOffset(key === id ? 1000 : 0)
      }
    }
    const selected = id ? markerById.get(id) : undefined
    if (selected && map && !map.getBounds().contains(selected.getLatLng())) map.panTo(selected.getLatLng())
  }
)

watch(
  () => props.center,
  (center) => {
    if (center && map) map.setView([center.lat, center.lng], 14)
  }
)

defineExpose({ fitToMarkers })
</script>

<template>
  <div ref="container" class="map" :style="{ height }" role="region" aria-label="Map" />
</template>

<style scoped>
.map {
  width: 100%;
  border-radius: var(--radius-lg);
  overflow: hidden;
  background: #e8eef3;
  z-index: 0;
}
.map :deep(.wl-pin-wrap) {
  background: none;
  border: 0;
}
.map :deep(.wl-pin) {
  display: grid;
  place-items: center;
  border-radius: 50% 50% 50% 0;
  transform: rotate(-45deg);
  background: var(--pin);
  border: 3px solid #fff;
  box-shadow: 0 4px 10px rgb(11 27 51 / 0.35);
  transition: all 150ms ease;
}
.map :deep(.wl-pin span) {
  transform: rotate(45deg);
  color: #fff;
  font: 800 12px/1 var(--font-sans);
}
.map :deep(.wl-pin--muted) {
  background: #fff;
  border-color: var(--pin);
}
.map :deep(.wl-pin--muted span) {
  color: var(--pin);
}
.map :deep(.wl-pin--selected) {
  border-color: var(--color-sun);
  box-shadow: 0 0 0 4px rgb(255 194 61 / 0.45);
}
.map :deep(.leaflet-control-attribution) {
  font-size: 10px;
}
</style>
