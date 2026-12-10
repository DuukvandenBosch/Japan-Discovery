/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** CARTO basemaps key, sent with map tile requests. Optional; it is public in the browser. */
  readonly VITE_CARTO_API_KEY?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
