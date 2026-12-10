# Wanderlist

Discover places worth going to, keep them on a personal bucket list, organise them into
collections, plan trips, and remember what you did. Works anywhere in the world.

The **bucket list is the centre** of the product: discovery feeds it, collections organise it,
trips plan from it, and visits close the loop.

## Stack

| Part | Technology |
| --- | --- |
| Frontend | Vue 3, TypeScript, Vite, Vue Router, Pinia (session state), TanStack Query (server data) |
| Backend | Java 21, Spring Boot 4.2, Spring Security, Spring Data JPA, Flyway |
| Database | PostgreSQL 18 + PostGIS 3.7 |
| Places | Google Places API (New) when a server key is set, otherwise OpenStreetMap (Nominatim); always via the backend |
| Maps | Leaflet with CARTO Voyager tiles (OpenStreetMap data); optional CARTO key |

## Architecture decisions

- **Places are shared, relationships are personal.** A real-world place is stored once
  (unique on provider + external id). A user's bucket-list item points to it and holds their
  own status, notes, tags and priority. Bucket-list items may also exist without a place
  ("ride the shinkansen").
- **Private by default, enforced by the backend.** Every endpoint requires sign-in unless
  `SecurityConfig` explicitly lists it as public. Public views use separate response types that
  never include private fields. Private resources answer 404 to others.
- **Server-side sessions, not JWTs.** Sessions live in PostgreSQL (Spring Session JDBC) behind an
  HttpOnly, SameSite=Lax cookie, so logout really ends them. CSRF uses a readable `XSRF-TOKEN`
  cookie that axios echoes back in the `X-XSRF-TOKEN` header.
- **Same origin.** The SPA calls `/api/...`. Vite proxies it in development and a reverse proxy
  does so in production, so there is no CORS and the cookies just work.
- **External providers behind backend services.** API keys stay on the server, and provider data
  can be cached in line with the provider's terms. Google's terms allow storing place IDs
  permanently, while other place details are cached for a limited time.
- **No hardcoded content.** Places come from the provider or from users; empty states are honest.

## Features

- **Discover**: search any place worldwide, filter by category, "near me", popular places, and
  a map view. Place pages show photos, ratings, links, reviews and how many travellers saved it.
- **Bucket list**: save places or free-text ideas with status (want / planned / been there),
  priority, notes and tags; filter, search, sort, and see everything on a map.
- **Collections**: themed lists with a cover and manual order. Private, shared by link, or public.
- **Trips**: day-by-day itinerary with an "unscheduled" lane, times, notes and a route map per day;
  budget with estimated vs. actual expenses per category; invite other users as editors.
- **Journal**: log visits with notes, ratings and up to 12 photos each (private), then publish a
  visit as a public review.
- **Community**: public collections, recent reviews, place suggestions ("hidden gems") and public
  profiles at `/u/<handle>` (profiles are private until you make them public).

## Project layout

```
backend/    Spring Boot API: one package per feature (place, bucketlist, collection, trip,
            journal, community, auth, user); Flyway migrations in src/main/resources/db/migration
frontend/   Vue SPA: api/ (typed endpoints), components/ (ui, place, bucket, collection, trip,
            review, community, map), composables/, lib/, views/, router/, stores/
docker-compose.yml   local PostgreSQL + PostGIS
.env.example         configuration variables; copy to .env
```

## Configuration

| Variable | Default | Purpose |
| --- | --- | --- |
| `POSTGRES_HOST` / `_PORT` / `_DB` / `_USER` / `_PASSWORD` | localhost / 5432 / wanderlist / wanderlist / – | Database |
| `BACKEND_PORT` | 8080 | API port |
| `SESSION_COOKIE_SECURE` | false | Set to `true` behind HTTPS |
| `GOOGLE_MAPS_SERVER_API_KEY` | empty | Enables Google Places. Empty = OpenStreetMap |
| `NOMINATIM_URL` | https://nominatim.openstreetmap.org | OpenStreetMap search endpoint (self-host it for real traffic) |
| `PHOTOS_DIR` | ./data/photos | Where uploaded journal photos are stored |
| `VITE_CARTO_API_KEY` | empty | CARTO basemaps key added to map tile requests (visible in the browser; restrict it to your domains) |

The CARTO key is the only frontend key, and it's optional. `VITE_GOOGLE_MAPS_BROWSER_API_KEY` in `.env.example` is no longer used.

## Local development

Requirements: Java 21, Node 22+, Docker Desktop.

1. Copy the configuration and set a database password:

   ```powershell
   Copy-Item .env.example .env   # then fill in POSTGRES_PASSWORD
   ```

   If port 5432 is taken, set `POSTGRES_PORT` to a free port (e.g. 5433).

2. Start the database:

   ```powershell
   docker compose up -d postgres
   ```

3. Start the backend (reads `../.env`; Maven is downloaded on first run):

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

4. In another terminal, start the frontend:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

5. Open <http://localhost:5173>.

## Checks

```powershell
cd frontend
npm run type-check
npm run lint
npm run format:check
npm run test:run
npm run build

cd ..\backend
.\mvnw.cmd verify   # integration tests start a PostGIS container: Docker must be running
```

## API

All under `/api/v1`. Anything not listed as public requires a session; private resources answer
404 to anyone who may not see them.

| Area | Endpoints | Public reads |
| --- | --- | --- |
| Auth | `auth/session`, `auth/register`, `auth/login`, `auth/logout` | session |
| Places | `categories`, `places/search`, `places/nearby`, `places/popular`, `places/{id}`, `places/{id}/photo`, `places/{id}/reviews` | all |
| Bucket list | `bucket-list` (+ `stats`, `tags`, `{id}`), `bucket-list/{id}/visits` | – |
| Collections | `collections`, `collections/{id}` (+ `items`, `items/order`) | shared and public collections |
| Trips | `trips`, `trips/{id}` (+ `members`, `items`, `items/arrangement`, `expenses`) | – |
| Journal | `visits`, `visits/{id}/photos`, `photos/{id}`, `reviews` | photos attached to reviews |
| Community | `community/collections`, `community/reviews`, `community/suggestions`, `suggestions`, `users/{handle}`, `me/profile` | lists and public profiles |

Errors use RFC 9457 problem responses. Validation errors carry an `errors` map of field name to
message. Login, registration, place search and uploads are rate limited per IP.

## Production notes

- Serve the SPA and the API from one origin (reverse proxy `/api` to Spring Boot).
- Set `SESSION_COOKIE_SECURE=true` and use HTTPS.
- Restrict the Google server key by API and IP.
- The public Nominatim and CARTO tile services have usage limits: self-host Nominatim or use
  Google, and use a tile plan that fits your traffic.
- Back up `PHOTOS_DIR` together with the database.
- Rate limits are in memory per instance; use a shared store if you run several instances.
