/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Google Maps JavaScript API key (browser-restricted). Used from Phase 2. */
  readonly VITE_GOOGLE_MAPS_BROWSER_API_KEY?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
