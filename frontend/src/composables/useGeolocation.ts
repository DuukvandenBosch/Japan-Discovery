import { ref } from 'vue'

export interface Coordinates {
  lat: number
  lng: number
}

/** Asks for the visitor's position only when they press a button, never on page load. */
export function useGeolocation() {
  const position = ref<Coordinates | null>(null)
  const locating = ref(false)
  const error = ref('')

  function locate(): Promise<Coordinates | null> {
    error.value = ''
    if (!('geolocation' in navigator)) {
      error.value = "Your browser can't share your location."
      return Promise.resolve(null)
    }
    locating.value = true
    return new Promise((resolve) => {
      navigator.geolocation.getCurrentPosition(
        (result) => {
          position.value = { lat: result.coords.latitude, lng: result.coords.longitude }
          locating.value = false
          resolve(position.value)
        },
        (failure) => {
          error.value =
            failure.code === failure.PERMISSION_DENIED
              ? 'Location access was blocked. Allow it in your browser to see places near you.'
              : "Couldn't find your location. Try again in a moment."
          locating.value = false
          resolve(null)
        },
        { enableHighAccuracy: false, timeout: 10_000, maximumAge: 300_000 }
      )
    })
  }

  return { position, locating, error, locate }
}
