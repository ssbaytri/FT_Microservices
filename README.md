# 🛰️ Information Services — Spring Cloud Edition

> *"One URL, five services."* — a small country-intelligence API: country facts
> and COVID-19 statistics, fetched live from two third-party APIs, merged into a
> single response, discovered through **Eureka**, and exposed behind **one API
> Gateway** on port **80** — built entirely on **Spring Boot 4 / Spring Cloud**.

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Java](https://img.shields.io/badge/Java-25-orange?logo=openjdk)](https://openjdk.org/)
[![GraalVM](https://img.shields.io/badge/Runtime-GraalVM%20Community%2025-blue)](https://www.graalvm.org/)
[![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2026.0.0-6DB33F?logo=spring&logoColor=white)](https://spring.io/projects/spring-cloud)
[![Eureka](https://img.shields.io/badge/Discovery-Eureka-orange)](https://github.com/Netflix/eureka)
[![Docker Compose](https://img.shields.io/badge/Orchestration-Docker%20Compose-2496ED?logo=docker&logoColor=white)](https://docs.docker.com/compose/)
[![Maven](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven)](https://maven.apache.org/)
[![License](https://img.shields.io/badge/license-Educational-lightgrey)]()

---

## 📖 About

This repository is the **42 School "Microservices: Spring Cloud"** subject
(ex00, *So many services*): five independently buildable Spring Boot
applications that together behave like one API.

A single request travels the whole suite:

```
user ──► :80  Gateway ──► Aggregator ──┬──► Countries ──► restcountries.com
                                       └──► Covid     ──► covid-api.com
```

…and comes back as one JSON document:

```json
{
  "country": { "name": "France", "capital": "Paris", "population": 69081996, "area": 551695.0, "areaCode": "+33" },
  "covid":   { "country": "France", "iso": "FRA", "date": "2023-03-09",
               "confirmed": 39866718, "deaths": 166176, "recovered": 0,
               "active": 39700542, "fatalityRate": 0.0042 }
}
```

Every service lives behind **Eureka**; the Aggregator and Gateway talk to other
services **by name only** — no host or port is ever hardcoded in application
code. Ports for internal services are assigned randomly on each start.

| What the subject wants | What this repo demonstrates |
|---|---|
| Service discovery | Netflix Eureka + Spring Cloud LoadBalancer (`lb://`, `@LoadBalanced RestClient`) |
| Single entry point | Spring Cloud Gateway, port 80, route table in YAML |
| Third-party integration | restcountries.com **v5** (Bearer auth) + covid-api.com (open) |
| Aggregation | A dedicated service merging two upstream responses |
| Dockerized suite | One container per service, Docker Compose, GraalVM JDK runtime images |

## 🗂️ Repository structure

```
FT_Microservices/
├── README.md                     # this file — overview & design decisions
└── InformationServices/
    ├── docker-compose.yml        # orchestrates all five services
    ├── README.md                 # run instructions + third-party API documentation
    ├── ServiceDiscoveryApplication/   # Eureka server
    ├── ApiGatewayApplication/         # single public entry point (:80)
    ├── AggregatorApplication/         # merges Countries + Covid by Eureka name
    ├── CountriesApplication/          # restcountries.com client (+ .env, git-ignored)
    └── CovidApplication/              # covid-api.com client
```

Each `*Application/` folder is a **complete, independently buildable** Maven
project with its own `pom.xml`, `Dockerfile`, and Spring Boot main class. None
of them has a database.

## ✨ Services at a glance

| Service | Role | Port |
|---|---|---|
| `ServiceDiscoveryApplication` | Eureka service registry | **8761** |
| `ApiGatewayApplication` | Public API Gateway (route table only, no business logic) | **80** |
| `AggregatorApplication` | Calls Countries + Covid and merges their JSON | random (`server.port: 0`) |
| `CountriesApplication` | Country data: name, capital, population, area, calling code | random |
| `CovidApplication` | COVID-19 statistics for a country name or ISO code | random |

## 🏗️ Architecture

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

**One request, step by step** (`GET /information-management/countries/france`):

1. The **Gateway** matches the path `/information-management/**` and forwards it
   to `lb://AGGREGATORAPPLICATION`.
2. Spring Cloud LoadBalancer asks Eureka for a live `AGGREGATORAPPLICATION`
   instance (host + its random port) and picks one.
3. The **Aggregator** calls `http://COUNTRIESAPPLICATION/...` and
   `http://COVIDAPPLICATION/...` through a `@LoadBalanced RestClient` — again
   resolved through Eureka, again by name.
4. **Countries** queries restcountries.com v5; **Covid** resolves the name to an
   ISO code from its cached region list and queries covid-api.com.
5. Responses flow back up the chain and are merged into one document.

Only two ports are published on the host: **80** (Gateway) and **8761**
(Eureka). Everything else is private inside the Compose network.

## 🔧 Tech stack

| Layer | Technology | Notes |
|---|---|---|
| Language / runtime | Java 25 | GraalVM Community (Docker runtime images) |
| Framework | Spring Boot 4.2.x | Spring Web MVC for all services |
| Release train | Spring Cloud 2026.0.0 | Eureka, LoadBalancer, Gateway |
| Discovery | Netflix Eureka | Standalone registry, clients self-register |
| Routing | Spring Cloud Gateway **Server Web MVC** | Replaces Netflix Zuul (removed from Spring Cloud) |
| HTTP client | `RestClient` | `@LoadBalanced` for intra-suite calls |
| External APIs | restcountries.com v5, covid-api.com | Country facts + COVID statistics |
| Containerization | Docker, Docker Compose | Multi-stage Maven → GraalVM JDK builds |
| Build | Maven | Each service is its own project |

## 🚪 Entry points

| Path | Description |
|---|---|
| `GET /information-management/countries/{country-name}` | The public endpoint (port 80) |
| `http://localhost:8761` | Eureka dashboard — registry status, instances, ports |

Internal endpoints (private to the Docker network):

| Service | Endpoint |
|---|---|
| Countries | `GET /countries-management/countries/{country-name}` |
| Covid | `GET /covid-management/countries/{country-name}` |
| Aggregator | `GET /information-management/countries/{country-name}` |

Detailed third-party API documentation, request/response shapes and run
instructions live in
**[InformationServices/README.md](InformationServices/README.md)** — this file
stays at the "what's different and why" level.

## 🧠 Key design decisions

A few choices worth calling out, because they weren't obvious going in:

- **Zuul is not an option, so the Gateway is Spring Cloud Gateway — and
  specifically the *Server Web MVC* flavor.** Netflix Zuul was removed from the
  Spring Cloud release train and cannot run on Spring Boot 3 or 4. The
  replacement also changed artifact names and property prefixes in the new
  release train: routes for the MVC gateway live under
  `spring.cloud.gateway.server.webmvc.routes`. The gateway application is
  *configuration only* — one route, no controllers — because its whole job is
  generic proxying; writing request handlers would just reimplement the
  framework.
- **Ports are random *on purpose*, not as a convenience.** `server.port: 0`
  lets the container runtime assign any free port, and Eureka registers the
  *actual* port, not zero. Downstream services never need to know it, because
  every intra-suite call goes through Eureka service names. This is what makes
  "access services only by their names" a structural property of the code, not
  a convention somebody might violate later.
- **The Aggregator and Gateway resolve names at request time, not at startup.**
  A `@LoadBalanced RestClient.Builder` (Aggregator) and `lb://` route URIs
  (Gateway) both go through the LoadBalancer/Eureka lookup on every request, so
  restarting a service on a different random port does not require restarting
  its consumers. The only places a literal host appears are `application.yaml`
  (Eureka URL) and `docker-compose.yml` (the override for that URL inside the
  network).
- **No database — and no `data.sql`.** The generic project rules ask for a
  `data.sql`, but this exercise explicitly forbids any application having its
  own database. The only persistent-looking data — the covid region list — is
  cached in memory and discarded on restart, by design.
- **Country-name matching is strict, and it is strict on both APIs for the same
  reason.** restcountries v5's `q` is a *substring* search (`q=ger` matches
  several countries), so `CountriesApplication` prefers the result whose
  `names.common` equals the request exactly, falling back to the first match.
  `CovidApplication` accepts only an ISO code or an exact name from
  covid-api.com's own `/regions` list — no alias map, no fuzzy matching. One
  documented consequence: a name that exists upstream but uses a different
  spelling (`United States` vs covid-api's `US`) returns `404`, rather than
  silently inventing a translation that is not in either API's data.
- **The covid region list is loaded once, lazily, and kept in memory.**
  Reference data that effectively never changes does not deserve a network call
  per request; a first-request load guarded by a `synchronized` block keeps the
  extra API traffic to one call per application lifetime, and a failed load is
  simply retried on the next request instead of preventing startup.
- **Aggregation is sequential, deliberately.** Two upstream calls, one after
  the other, keep the Aggregator easy to reason about and the error mapping
  obvious: a `404` from either upstream means "country not found"; anything
  else is a `502` bad gateway. Parallelizing with `CompletableFuture` would
  only matter if these upstreams were slow, and would add complexity for a
  handful of milliseconds.
- **The runtime images are GraalVM, but nothing is AOT-compiled.** The subject
  asks for GraalVM as the Java runtime, not for `native-image`. Multi-stage
  Docker builds therefore compile with Maven in a build stage and run the
  resulting JAR on `ghcr.io/graalvm/jdk-community` — native-image would be a
  substantial, risky change for a Spring Cloud stack with no benefit here.
- **Eureka's startup window is documented, not patched over.** Registry refresh
  is periodic (30 s), the server caches responses (30 s) and LoadBalancer
  caches instances (~35 s), so for up to a minute after `docker compose up` a
  request can legitimately find "no instances" even though every container is
  running. Adding retries or health-check choreography would hide the symptom
  but would not change the fact that Eureka is eventually consistent; the
  behavior is explained in the run instructions instead.

## 🚀 Getting started

### Prerequisites
- Docker Engine + Compose plugin
- A free restcountries.com API key (v5 requires Bearer auth)

### Configure the token
```bash
# InformationServices/CountriesApplication/.env  (git-ignored, never committed)
RESTCOUNTRIES_TOKEN=rc_live_your_token_here
```

### Run the suite
```bash
cd InformationServices
docker compose up --build -d
docker compose ps
```

The first run builds five Maven projects and pulls the GraalVM base image, so
it takes a few minutes. Images are cached afterwards.

### Verify
1. Eureka dashboard: <http://localhost:8761> — expect `COUNTRIESAPPLICATION`,
   `COVIDAPPLICATION`, `AGGREGATORAPPLICATION`, `APIGATEWAYAPPLICATION`.
2. **Wait ~1 minute** for discovery to settle (see the design note above).
3. Call the public API:

```bash
curl http://localhost/information-management/countries/france
```

### Stop
```bash
docker compose down
```

## 🧪 Testing the API

```bash
# aggregated data by country name
curl http://localhost/information-management/countries/france

# also works by ISO code
curl http://localhost/information-management/countries/usa

# unknown country -> 404
curl -i http://localhost/information-management/countries/atlantis

# logs for a single service
docker compose logs --tail=200 aggregator
```

## 📝 Notes / known simplifications

Documented deliberately, not discovered accidentally:

- **covid-api.com data is frozen** at its last update (March 2023). That is a
  property of the third-party API, not a bug in this suite.
- **restcountries.com v5 requires a token** and a free tier (1,000
  requests/month as of this writing). An invalid or missing token surfaces as
  a `401` upstream; `CountriesApplication` needs a valid
  `RESTCOUNTRIES_TOKEN` in its `.env`.
- **Spelling differences between the two APIs are not papered over.** A name
  that exists in restcountries but not verbatim in covid-api's region list
  returns `404` for the covid portion rather than being silently aliased.
- **No circuit breaker / retry layer.** Resilience4j is not part of this
  exercise; upstream failures are surfaced as `502`/`404` instead of being
  hidden behind fallbacks.
- **Only the Gateway is meant to be public.** Internal services do not publish
  host ports; reaching them directly is only useful for debugging.

## 📚 Subject reference

Built against *Microservices: Spring Cloud — Exercise 00: So many services*
(42 School). The one intentional substitution is **Spring Cloud Gateway for
Netflix Zuul**, because Zuul no longer exists in the Spring Cloud release train;
everything else follows the subject's architecture: Eureka discovery, random
internal ports, name-only inter-service calls, one entry point on port 80, and
no application database.

See **[InformationServices/README.md](InformationServices/README.md)** for the
complete Docker runbook and the third-party API documentation (endpoints,
authentication, response fields used).

---

*Built as part of the 42 curriculum. Spring Boot 4.2, Spring Cloud 2026.0,
Java 25 on GraalVM — five services, one URL.*
