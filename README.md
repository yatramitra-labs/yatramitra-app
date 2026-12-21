# YatraMitra: road trip planner for India

YatraMitra plans a road trip day by day: the drive, meal stops, fuel stops, night halts, hotels, the places worth
seeing at the destination, and a full budget. It knows six kinds of trips (students, kids, family, pilgrimage,
sightseeing, business) and plans each one differently. For example, students and kids get shorter driving days,
pilgrims get temple timings and pure veg food, and business travellers get work hours first.

## Architecture

```
                      ┌────────────────────┐
  Browser  ─────────► │  frontend (React)  │  port 5173 (dev)
                      └─────────┬──────────┘
          /api/places/*         │ /api/trips/*           /api/routes/*
     ┌──────────────────────────┼──────────────────────────────┐
     ▼                          ▼                              ▼
┌──────────────┐      ┌────────────────────────┐      ┌──────────────┐
│places-service│◄─────│  trip-planner-service  │─────►│ route-service│
│  port 8081   │ HTTP │       port 8083        │ HTTP │  port 8082   │
│ PostgreSQL / │      │ planning engine, budget│      │ road network │
│ H2 + Flyway  │      │   (no database)        │      │ (Dijkstra)   │
└──────────────┘      └────────────────────────┘      └──────────────┘
```

| Service | What it owns | Storage |
|---|---|---|
| `places-service` | 47 cities, ~160 sightseeing places and temples, plus sample hotels, restaurants and fuel stations | H2 in memory by default, PostgreSQL with profile `postgres`. Schema and data via Flyway |
| `route-service` | Road network (57 highway segments), shortest route with waypoint cities | JSON file loaded at startup. Optional OSRM provider |
| `trip-planner-service` | The planning engine: drive simulation, meals, fuel, night halts, sightseeing, budget | Stateless |
| `frontend` | React + Vite single-page app | Static files |

Tech: Java 21, Spring Boot 3.5, Spring Data JPA, Flyway, Micrometer (Prometheus), springdoc OpenAPI, React 18, Vite 5.

## Run locally (no Docker)

Prerequisites: JDK 21, Maven 3.9+, Node 20+.

Open four terminals:

```bash
# 1. places-service (in-memory H2 database, seeded automatically)
cd places-service && mvn spring-boot:run

# 2. route-service
cd route-service && mvn spring-boot:run

# 3. trip-planner-service
cd trip-planner-service && mvn spring-boot:run

# 4. frontend
cd frontend && npm install && npm run dev
```

Open http://localhost:5173. The Vite dev server forwards `/api/places`, `/api/routes` and `/api/trips` to the services.

Run the tests: `mvn test` in each service folder.

## API quick reference

Swagger UI is on every service at `/swagger-ui.html`.

```bash
# Cities (popular destinations first)
curl localhost:8081/api/places/cities

# Temples in Tirupati suitable for pilgrims
curl "localhost:8081/api/places?cities=TIR&kinds=TEMPLE&tourType=PILGRIM"

# Road route with waypoints
curl "localhost:8082/api/routes?from=MUM&to=HYD"

# Plan a trip
curl -X POST localhost:8083/api/trips/plan -H 'Content-Type: application/json' -d '{
  "tourType": "STUDENT", "fromCity": "MUM", "toCity": "HYD", "days": 3,
  "startDate": "2027-01-15", "startTime": "05:00",
  "vehicle": "SCHOOL_BUS", "ownVehicle": false, "adults": 40, "children": 0,
  "meals": ["BREAKFAST", "LUNCH", "SNACKS", "DINNER"],
  "vegOnly": false, "hotelTier": "BUDGET", "includeReturn": true
}'
```

Values: `tourType` STUDENT, KIDS, FAMILY, PILGRIM, TOURIST, BUSINESS · `vehicle` CAR, SUV, TEMPO_TRAVELLER, MINI_BUS,
SCHOOL_BUS · `hotelTier` BUDGET, STANDARD, PREMIUM.

Errors always come back as `application/problem+json` with a readable `detail`.

## Configuration (environment variables)

| Service | Variable | Default |
|---|---|---|
| all | `SERVER_PORT` | 8081 / 8082 / 8083 |
| all | `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` |
| places-service | `SPRING_PROFILES_ACTIVE=postgres`, `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | H2 in memory |
| route-service | `YATRAMITRA_ROUTE_OSRM_ENABLED`, `YATRAMITRA_ROUTE_OSRM_URL` | `false`, `http://localhost:5000` |
| trip-planner-service | `PLACES_SERVICE_URL`, `ROUTE_SERVICE_URL` | `http://localhost:8081`, `http://localhost:8082` |
| trip-planner-service | `PETROL_PRICE`, `DIESEL_PRICE` | 105, 92 |
| frontend (dev only) | `PLACES_SERVICE_URL`, `ROUTE_SERVICE_URL`, `TRIP_PLANNER_URL` | localhost ports |

Meal prices, rental minimums and the buffer percentage are in `trip-planner-service/src/main/resources/application.yml`.

## Health and metrics

Every service exposes:

- `/actuator/health/liveness` and `/actuator/health/readiness` (for probes)
- `/actuator/prometheus` (metrics)

`trip-planner-service` also publishes a business metric: `yatramitra_trip_plans_seconds_*` with tags `tour_type`
and `outcome` (success / error).

Failure behaviour: if `places-service` search is down, plans still work with generic stops and a warning. If a city
lookup or `route-service` fails, the planner answers 503 with a friendly message.

## How the planning engine works

The engine lives in `trip-planner-service/src/main/java/com/yatramitra/planner/engine` and is plain Java with no
Spring, so it is easy to unit test.

1. **Drive simulation.** The route is "driven" in steps. The next stop is whichever comes first: a meal time, a tea
   break, a fuel stop, a waypoint city, the daily driving limit, or the destination.
2. **Night halts.** When the daily limit (for example 7 hours for kids) is reached, the group stops in the last good
   town on the route, or pushes on to a town less than about an hour ahead.
3. **Destination.** Free time is filled with the best places for the tour type, respecting opening hours, visit
   duration and meal times. An evening aarti that opens at 17:30 is waited for.
4. **Return.** The return drive is placed at the end of the trip. If the requested days are too few, the planner adds
   days until the trip is safe and the must-see place fits, and says so in a warning.
5. **Budget.** Fuel or vehicle hire, tolls, food, hotels, entry tickets and a 10% buffer.

## About the data

- Sightseeing places and temples are real, but fees and timings are approximate.
- Hotels, restaurants and fuel stations are **sample data for practice** and are marked "Sample listing" in the UI.
- To use live data later, implement another `PlaceCatalog` (planner) or `RouteProvider` (route-service).
- Seed data lives in `places-service/src/main/resources/db/migration` and
  `route-service/src/main/resources/data/road-network.json`.

## Project layout

```
yatramitra/
├── places-service/         Spring Boot + JPA + Flyway
├── route-service/          Spring Boot, road graph
├── trip-planner-service/   Spring Boot, planning engine
└── frontend/               React + Vite
```

## Contributing
See [CONTRIBUTING.md](CONTRIBUTING.md) for branch, commit and PR rules.
