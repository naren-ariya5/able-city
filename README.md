# ♿ Able City — Wheelchair-Friendly City Navigation

A web-based navigation system that provides **wheelchair-friendly routes** by
analyzing **slope, steps, and pathway surface conditions** — not just distance.
Built with **Spring Boot, JWT authentication**, and a routing engine that scores
every path segment for accessibility. Designed for **PostgreSQL + PostGIS** in
production, with a **React** frontend on the roadmap.

> **The core idea:** the *shortest* route and the *accessible* route are often
> different. A 200 m shortcut with 12 steps is useless to a wheelchair user;
> a 550 m step-free route via the park is the correct answer. Able City's
> router knows the difference.

## ✨ Features (MVP)

- **JWT auth** — register/login, BCrypt-hashed passwords, stateless Spring Security
- **Accessible places API** — list places with step-free entrance / accessible toilet flags
- **Accessibility-weighted routing** — Dijkstra where segment cost =
  `distance × slope penalty × surface penalty`, steps without a ramp are
  excluded in wheelchair mode, slopes > 12% are excluded as unsafe
- **Accessibility score (0–100)** for every route, with per-segment explanations
  ("12 steps, ramp available", "Steep slope 7%", "Step-free")
- **Seeded sample city** (8 places, 12 path segments around Salem) so it runs instantly
- **Zero-setup frontend** — HTML/CSS/JS served by Spring Boot, no build step
- **Unit tests** for the routing algorithm and JWT/password handling

## 🏗️ Architecture

```
Browser (static HTML/CSS/JS, later React)
        │  REST + JWT (Authorization: Bearer ...)
        ▼
Spring Boot service
  ├── controller/   AuthController · PlaceController · RouteController
  ├── security/     JwtService · JwtAuthFilter · SecurityConfig (stateless)
  ├── service/      AccessibilityRouter  ← pure Java Dijkstra, no framework deps
  ├── model/        UserAccount · Place (graph node) · RouteEdge (graph edge)
  └── repository/   Spring Data JPA
        │
        ▼
H2 (embedded, default)  →  PostgreSQL + PostGIS (production)
```

The MVP is one service, but packages are split by concern so it can become
microservices without a rewrite: **auth-service** (`security` + users),
**place-service** (places + spatial queries), **routing-service**
(`AccessibilityRouter` + graph). The router is deliberately framework-free,
which is what makes that extraction (and unit testing) easy.

### Routing cost model (wheelchair mode)

| Factor | Rule |
|---|---|
| Steps, no ramp | Segment **excluded** (impassable) |
| Slope > 12% | Segment **excluded** (unsafe) |
| Slope | cost × (1 + slope% / 10) — an 8% slope costs 1.8× |
| Surface | smooth 1.0× · rough 1.4× · cobble 1.8× · gravel 2.5× |
| Steps with ramp | +30 m equivalent (ramp effort/detour) |

Walking mode uses plain distance (+ small per-step effort), so you can compare
both answers for the same start/destination.

## 🚀 How to run

Requirements: **Java 17+** and **Maven** (or use your IDE's Maven support).

```bash
mvn spring-boot:run
# then open http://localhost:8080
```

No database setup needed — embedded H2 with seeded sample data.
Run tests with `mvn test`.

### Try it

1. Open http://localhost:8080, register any username/password (e.g. `naren` / `password123`).
2. From **Central Station** to **Public Library** with wheelchair mode **on**
   → route goes via Central Park (550 m, step-free, high score).
3. Turn wheelchair mode **off** → direct 200 m route with 12 steps (low score).

Or via API:

```bash
# Register (returns a JWT)
curl -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"naren","password":"password123"}'

# List accessible places
curl localhost:8080/api/places?accessibleOnly=true -H 'Authorization: Bearer <TOKEN>'

# Calculate a wheelchair-friendly route (place ids from /api/places)
curl -X POST localhost:8080/api/routes -H 'Content-Type: application/json' \
  -H 'Authorization: Bearer <TOKEN>' \
  -d '{"fromPlaceId":1,"toPlaceId":4,"wheelchairMode":true}'
```

## 📡 API

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | — | Create account, returns JWT |
| POST | `/api/auth/login` | — | Login, returns JWT |
| GET | `/api/places?accessibleOnly=true` | JWT | List places (optionally step-free only) |
| POST | `/api/routes` | JWT | `{fromPlaceId, toPlaceId, wheelchairMode}` → path, legs, distance, accessibility score |

## 🗄️ Production database: PostgreSQL + PostGIS

The MVP uses H2 so anyone can run it. For production, switch the datasource
in `application.properties` (template included) to PostgreSQL and enable PostGIS:

```sql
CREATE EXTENSION postgis;
-- places.location becomes GEOMETRY(Point, 4326); route_edges get a LineString.
-- Then spatial queries run in the DB, e.g. nearest accessible place:
SELECT name, ST_Distance(location, ST_MakePoint(78.1460, 11.6643)::geography) AS metres
FROM places WHERE accessible_entrance ORDER BY metres LIMIT 5;
```

## 🛣️ Roadmap

- [ ] PostgreSQL + PostGIS with real map data (OpenStreetMap import)
- [ ] React frontend with interactive map (Leaflet) instead of static pages
- [ ] Split into auth / place / routing microservices behind an API gateway
- [ ] User-reported accessibility updates (broken ramp, construction) with moderation
- [ ] Personal profiles: max slope tolerance, surface preferences, powered vs manual chair
- [ ] Turn-by-turn directions and live re-routing

## 🎤 Interview talking points

- **Why Dijkstra, not A\*?** Edge weights here are accessibility costs, not
  geometry; a geographic heuristic can overestimate when a "short" segment is
  heavily penalized, breaking A\*'s optimality guarantee. Dijkstra is correct
  for any non-negative weights. (A\* with an admissible heuristic is a future
  optimization once the graph is city-scale.)
- **Why is the router framework-free?** Testability and microservice extraction:
  the algorithm is pure Java over lists, so unit tests need no Spring context
  and the routing-service split is a package move, not a rewrite.
- **JWT + stateless security:** BCrypt for password storage, HS256-signed
  tokens, no server sessions — scales horizontally; trade-off is token
  revocation, handled later with short expiry + refresh tokens.
- **H2 vs PostGIS:** H2 for zero-setup demo/CI; PostGIS in production because
  "nearest accessible entrance" and radius searches are spatial queries that
  belong in the database with a GiST index, not in application loops.
- **Data model:** places are graph nodes, path segments are edges carrying
  slope/steps/surface/ramp attributes — the accessibility metadata lives on
  the edge, because that's where barriers actually are.

## 👥 Team & My Role

Able City was built as a **team project**.

**My role — Team Lead & Full-Stack Developer (Naren Ariya):**

- Overall architecture and task planning for the team
- Spring Boot backend REST APIs
- JWT authentication and security
- Accessibility route-scoring logic (Dijkstra with slope/steps/surface penalties)
- Database design (places, path segments, accessibility attributes)
- Integrating the frontend with the backend APIs

Other team responsibilities included UI/UX design, data collection and
mapping of accessible places/paths, and testing & documentation.

## 👤 Author

**Naren Ariya** — B.E. ECE graduate, aspiring SDE (Java / Python full-stack).
GitHub: [@naren-ariya5](https://github.com/naren-ariya5)
