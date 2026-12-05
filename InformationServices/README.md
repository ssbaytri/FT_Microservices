# InformationServices — Spring Cloud Microservices

A suite of five Spring Boot microservices that combine country information and
COVID-19 statistics behind a single API Gateway.

```
                      ┌───────────────────────┐
   user ────────────► │  ApiGatewayApplication │  :80 (public)
                      └───────────┬───────────┘
                                  │  lb://AGGREGATORAPPLICATION
                      ┌───────────▼───────────┐
                      │ AggregatorApplication │  random port
                      └──────┬─────────┬──────┘
             lb://COUNTRIES │         │ lb://COVIDAPPLICATION
                      ┌─────▼─────┐ ┌─▼─────────┐
                      │ Countries │ │   Covid   │  random ports
                      │Application│ │Application│
                      └─────┬─────┘ └─────┬─────┘
                            │             │
                 restcountries.com   covid-api.com

   All services register with ─► ServiceDiscoveryApplication (Eureka, :8761)
```

| Service | Role | Port |
|---|---|---|
| `ServiceDiscoveryApplication` | Eureka service registry | **8761** (standard) |
| `ApiGatewayApplication` | Single public entry point (Spring Cloud Gateway) | **80** |
| `CountriesApplication` | Country data from restcountries.com | random (`server.port: 0`) |
| `CovidApplication` | COVID-19 statistics from covid-api.com | random (`server.port: 0`) |
| `AggregatorApplication` | Merges data from Countries + Covid | random (`server.port: 0`) |

No service has a database: `CountriesApplication` and `CovidApplication` call
the third-party APIs directly, and `CovidApplication` keeps the region list in
an in-memory cache. `AggregatorApplication` reaches the other services **only by
their Eureka names** — no host or port is ever hardcoded.

## Tech stack

- Java **25** (Oracle GraalVM), Maven
- Spring Boot **4.2.x**
- Spring Cloud **2026.0.0** (Eureka, LoadBalancer, Gateway)
- Spring Cloud Gateway **Server Web MVC** (the subject's Netflix Zuul was removed
  from Spring Cloud and does not work with Spring Boot 3/4)
- Docker + Docker Compose

## Prerequisites

- Docker Engine with the Compose plugin (`docker compose version`)
- A free API key for [restcountries.com](https://restcountries.com) (the v5 API
  requires a Bearer token)
- Port **80** and port **8761** free on the host

## Configuration

`CountriesApplication` needs a restcountries.com token. It is never committed:
the service reads it from the `RESTCOUNTRIES_TOKEN` environment variable, and
Compose injects it from `CountriesApplication/.env` (already git-ignored).

Create the file `CountriesApplication/.env`:

```bash
RESTCOUNTRIES_TOKEN=rc_live_your_token_here
```

Get a key by signing up at <https://restcountries.com>. The free tier is
sufficient for this project.

## Running the whole infrastructure

From the `InformationServices` directory:

```bash
# build all images and start everything in the background
docker compose up --build -d

# check that all five containers are running
docker compose ps
```

The first run builds five Maven projects and pulls the GraalVM base image, so
it can take several minutes. Images are cached afterwards.

### Verifying

1. **Eureka dashboard** — <http://localhost:8761> — all four clients should be
   registered:
   `COUNTRIESAPPLICATION`, `COVIDAPPLICATION`, `AGGREGATORAPPLICATION`,
   `APIGATEWAYAPPLICATION`.

2. **Public API through the Gateway (port 80):**

   ```bash
   # aggregated information for a country
   curl http://localhost/information-management/countries/france

   # by ISO code or exact name from covid-api's /regions list
   curl http://localhost/information-management/countries/usa

   # unknown country -> 404
   curl -i http://localhost/information-management/countries/atlantis
   ```

   Example response:

   ```json
   {
     "country": {
       "name": "France",
       "capital": "Paris",
       "population": 69081996,
       "area": 551695.0,
       "areaCode": "+33"
     },
     "covid": {
       "country": "France",
       "iso": "FRA",
       "date": "2023-03-09",
       "confirmed": 39866718,
       "deaths": 166176,
       "recovered": 0,
       "active": 39700542,
       "fatalityRate": 0.0042
     }
   }
   ```

> **Startup delay.** Eureka is eventually consistent: clients refresh the
> registry every 30 s and the LoadBalancer caches instances for ~35 s.
> Right after `docker compose up` it can take **30–90 seconds** before all
> services resolve each other. Requests made inside that window may fail even
> though every container is "up" — simply retry once registration settles.

### Viewing logs

```bash
docker compose logs -f            # everything
docker compose logs -f aggregator # one service
docker compose logs --tail=200 api-gateway
```

### Stopping

```bash
docker compose down          # stop and remove containers
docker compose down --rmi local   # also remove the built images
```

## Public endpoint

The Gateway exposes exactly one route:

| Public URI | Forwarded to |
|---|---|
| `GET /information-management/countries/{country-name}` | `lb://AGGREGATORAPPLICATION` |

Internal service endpoints (reachable only inside the Docker network):

| Service | Endpoint |
|---|---|
| Countries | `GET /countries-management/countries/{country-name}` |
| Covid | `GET /covid-management/countries/{country-name}` |
| Aggregator | `GET /information-management/countries/{country-name}` |

## Third-party APIs used

### restcountries.com — v5

Used by `CountriesApplication`.

| | |
|---|---|
| Base URL | `https://api.restcountries.com` |
| Endpoint | `GET /countries/v5/names.common?q={name}` |
| Auth | `Authorization: Bearer <RESTCOUNTRIES_TOKEN>` |
| Docs | <https://restcountries.com/docs/countries> |

The `q` parameter is a **substring search**, so it can match several countries
(`q=ger` matches Germany and others). `CountriesApplication` therefore prefers
the result whose `names.common` equals the requested name (case-insensitive)
and falls back to the first hit.

Response fields consumed (the full payload is much larger and is ignored):

| Field | Used as |
|---|---|
| `data.objects[].names.common` | `name` |
| `data.objects[].capitals[0].name` | `capital` |
| `data.objects[].population` | `population` |
| `data.objects[].area.kilometers` | `area` |
| `data.objects[].calling_codes[0]` | `areaCode` (prefixed with `+`) |

Example request:

```bash
curl "https://api.restcountries.com/countries/v5/names.common?q=morocco" \
  -H "Authorization: Bearer $RESTCOUNTRIES_TOKEN"
```

Notes:

- v5 replaced the old open `/v3.1` API and requires an API key.
- Free tier: 1,000 requests/month (as of this writing).
- Invalid or missing token → `401`; `CountriesApplication` then fails requests.

### covid-api.com

Used by `CovidApplication`. No authentication required.

| | |
|---|---|
| Base URL | `https://covid-api.com/api` |
| Docs | <https://covid-api.com> |

**1. Region list** — resolves a country name to an ISO code:

```bash
curl https://covid-api.com/api/regions
```

```json
{ "data": [ { "iso": "FRA", "name": "France" }, { "iso": "USA", "name": "US" } ] }
```

The list is fetched **once per application lifetime** and cached in two
in-memory maps (`name → iso`, `iso → name`). Country lookup is strict:

1. a valid ISO code from the list (`USA`, `fra`), or
2. an exact, case-insensitive `name` from the list (`France`, `france`).

There is intentionally no alias handling, so a name that exists in
restcountries.com but not in this list (e.g. `United States`; covid-api calls it
`US`) returns `404`.

**2. Total report for a country:**

```bash
curl "https://covid-api.com/api/reports/total?iso=USA"
```

```json
{
  "data": {
    "date": "2023-03-09",
    "confirmed": 103802702,
    "deaths": 1123836,
    "recovered": 0,
    "active": 102678866,
    "fatality_rate": 0.0108
  }
}
```

| Field | Used as |
|---|---|
| `data.date` | `date` |
| `data.confirmed` | `confirmed` |
| `data.deaths` | `deaths` |
| `data.recovered` | `recovered` |
| `data.active` | `active` |
| `data.fatality_rate` | `fatalityRate` |

> The dataset is a historical snapshot (last update March 2023), which is
> expected — the API no longer publishes fresh data.

## Docker details

- One container per service, all on the same Compose network. Containers
  resolve each other by service name (`service-discovery`, `countries`, ...).
- Clients reach Eureka via
  `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://service-discovery:8761/eureka`
  (set per service in `docker-compose.yml`), because inside a container
  `localhost` is the container itself.
- Each application is built in a multi-stage Dockerfile: a Maven build stage,
  then a runtime stage on the **GraalVM Community JDK 25** image.
- Only the Gateway (80) and Eureka (8761) publish host ports; the other
  services stay private, by design.

## Troubleshooting

| Symptom | Cause / fix |
|---|---|
| `401` from Countries / "Country not found" for valid countries | `RESTCOUNTRIES_TOKEN` missing or invalid in `CountriesApplication/.env`; restart `countries` after fixing |
| Requests fail for ~1 minute after startup | Eureka propagation + LoadBalancer cache; wait and retry |
| `502 Upstream service unavailable` | Countries or Covid cannot reach its third-party API (rate limit, outage) |
| `404 Country not found` | Name not found upstream, or not an exact name/ISO code in covid-api's region list |
| `Bind for 0.0.0.0:80 failed` | Something else uses port 80 on the host |
| Containers up but dashboard empty | Check `docker compose logs service-discovery`; clients retry registration every 30 s |

## Project layout

```
InformationServices/
├── ApiGatewayApplication/       # port 80, routes to lb://AGGREGATORAPPLICATION
├── AggregatorApplication/       # merges Countries + Covid via Eureka names
├── CountriesApplication/        # restcountries.com client (+ .env, git-ignored)
├── CovidApplication/            # covid-api.com client
├── ServiceDiscoveryApplication/ # Eureka server
├── docker-compose.yml
└── README.md
```

Each application is an independent Maven project with its own `pom.xml` and
`Dockerfile`. None of them has a database (the subject forbids it for this
exercise).
