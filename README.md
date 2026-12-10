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
| Places & maps | Google Places API (New) and Maps JavaScript API (from Phase 2), always via the backend |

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

## Project layout

```
backend/    Spring Boot API (com.wanderlist.*), Flyway migrations in src/main/resources/db/migration
frontend/   Vue SPA: api/ (HTTP), stores/, router/, layouts/, components/ui/ (design system), views/
docker-compose.yml   local PostgreSQL + PostGIS
.env.example         every configuration variable; copy to .env
```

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

## API (so far)

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| GET | `/api/v1/auth/session` | public | Who is signed in; also issues the CSRF cookie |
| POST | `/api/v1/auth/register` | public | Create an account and sign in |
| POST | `/api/v1/auth/login` | public | Sign in |
| POST | `/api/v1/auth/logout` | signed in | Sign out |
| GET | `/api/v1/system/health` | public | Liveness |

Errors use RFC 9457 problem responses. Validation errors carry an `errors` map of field name to
message.

## Roadmap

1. **Foundation** ✅: project setup, auth, database baseline, app shell with all sections.
2. **Places & bucket list**: Google Places search via the backend, place details, save to the
   bucket list, categories and tags, map, plus a minimal "mark as visited".
3. **Collections**: create and order collections, set visibility, share by link.
4. **Trip planning**: trips, day-by-day itinerary with unscheduled items, map, collaborators.
5. **Visits & journal**: visit history, private notes, photos, ratings; publish as a review.
6. **Community**: public profiles, collections, reviews, place suggestions.
7. **Budget & polish**: trip budget and expenses, performance, rate limiting, security review.

Tests and security checks are part of every phase, not only the last.

## Production notes

- Serve the SPA and the API from one origin (reverse proxy `/api` to Spring Boot).
- Set `SESSION_COOKIE_SECURE=true` and use HTTPS.
- Restrict Google API keys: the server key by API (and IP), the browser key by HTTP referrer.
- Login rate limiting is planned for Phase 7. Add it before any public launch.
