# Smart Healthcare Platform

A healthcare platform made of independent services that use different protocols (REST, SOAP, GraphQL, gRPC), behind a secured API Gateway. When a patient's sensors report a critical heart rate, an orchestrator checks the insurance, books an emergency slot, creates an ambulance reference and opens an intervention sheet automatically.

## Quick start

You only need Git and Docker.

```bash
git clone https://github.com/Azza-chr/smart-healthcare-platform.git
cd smart-healthcare-platform
cp .env.example .env          # PowerShell: Copy-Item .env.example .env
docker compose up --build
```

The first build takes several minutes (Maven downloads). When all services are `healthy`, check the platform:

```bash
curl http://localhost:8080/api/health
```

Expected answer: `{"status":"UP","services":{"auth":"UP","graphql":"UP","orchestrator":"UP","rest":"UP","soap":"UP","telemetry":"UP"}}`

The values in `.env.example` are for development only. Change `POSTGRES_PASSWORD` and `JWT_SECRET` before any real deployment.

To stop: `docker compose down`. To reset all data: `docker compose down -v`.

## Services and URLs

| Service | Port | Protocol | Reached through |
|---|---|---|---|
| API Gateway | 8080 | HTTP | `http://localhost:8080` (only port published by default, plus PostgreSQL 5432) |
| Auth | 8086 | REST | `/auth/login` |
| Appointments | 8081 | REST | `/api/rest/...` |
| Insurance | 8082 | SOAP | `/api/soap/...` |
| Dashboard | 8083 | GraphQL | `/api/graphql` |
| Telemetry | 9090 | gRPC | IoT simulator (internal) |
| Orchestrator | 8085 | REST | `/api/orchestrator/workflows` |
| Adminer (dev tool) | 8088 | web | `docker compose --profile dev up -d` |

See [docs/architecture.md](docs/architecture.md) for the full architecture and [docs/workflow.md](docs/workflow.md) for the alert workflow.

## Demo accounts

All accounts use the password `demo1234`.

| Username | Role | Can access |
|---|---|---|
| `ahmed` | PATIENT (patient P001) | his own file in the REST service |
| `dr.khelifi` | MEDECIN | REST, GraphQL dashboard, SOAP, orchestrator journal |
| `admin` | ADMIN | everything, including the orchestrator journal |

Log in:

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"demo1234"}'
```

The answer contains a `token`. Send it as `Authorization: Bearer <token>` on every other request. Tokens last 1 hour.

## Trigger the alert workflow

With the platform running, start the IoT simulator under the `demo` profile. It simulates a tachycardia for patient P001 during 30 seconds:

```bash
docker compose run --rm iot-simulator tachycardia P001 30
```

The simulator prints how many samples it sent and how many alerts were raised. Then read the orchestrator journal (admin or doctor token required):

```bash
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/orchestrator/workflows
```

The newest workflow (`ALT-n`) should be `TERMINE`, and a new intervention sheet exists in the dashboard.

Only a limited number of emergency slots are seeded. If the REST step answers `409`, the slots are used up, and the workflow ends as `DEGRADE`. Reset the data with `docker compose down -v`, then start again.

## Security checks

| Request | Expected |
|---|---|
| Patient token on `/api/graphql` | 403 |
| No token on `/api/graphql` | 401 |
| Doctor token on `/api/graphql` | 200 |
| Admin token on `/api/orchestrator/workflows` | 200 |
| Patient token on `/api/orchestrator/workflows` | 403 |

## Repository layout

```
services/      one folder per service (auth-service, gateway, rest-appointments,
               soap-insurance, graphql-dashboard, grpc-telemetry, orchestrator,
               iot-simulator), each with its Dockerfile
contracts/     OpenAPI, WSDL/XSD, GraphQL schema, .proto
database/      PostgreSQL init scripts and seed data
docs/          architecture and workflow documentation
client-web/    React client
docker-compose.yml, .env.example
```

## Run a service from the IDE

Each service reads its database password and secrets from environment variables. Start PostgreSQL with `docker compose up -d postgres`, then set `DB_PASSWORD` for each service, and `JWT_SECRET` for the Auth service and the Gateway (same value in both). Datasources and service URLs default to `localhost`.

## Team workflow

Feature branches are merged into `develop` through pull requests with one review. `develop` is merged into `main` at the end.