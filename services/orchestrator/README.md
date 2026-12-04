# orchestrator

Runs the home-alert workflow: receives a critical alert from the telemetry service (gRPC), checks
the insurance (SOAP), books an emergency slot and creates an ambulance reference (REST), then
creates the intervention sheet on the doctor's dashboard (GraphQL). Every run and every step is
kept in a journal.

- **Port:** 8085
- **Database:** `orchestrator_db` (owned by this service only)
- **Health:** `GET /actuator/health`
- **Journal:** `GET /workflows`, `GET /workflows/{id}`
- **Manual trigger:** `POST /workflows` with `{alertId, patientId, type, level, message}`

## Run (development)

1. Start the database from the repository root: `docker compose up -d`
2. Start the REST (8081), SOAP (8082), GraphQL (8083) and gRPC telemetry (9090) services.
3. In IntelliJ, run `OrchestratorApplication` with the environment variable `DB_PASSWORD`.

The service subscribes to the alert stream at startup and reconnects every 5 seconds if the
telemetry service is not reachable.

## Environment variables

| Variable | Default | Meaning |
|---|---|---|
| `DB_USER` | `admin` | database user |
| `DB_PASSWORD` | none (required) | database password |
| `SOAP_URL`, `REST_URL`, `GRAPHQL_URL` | `http://localhost:<port>` | service addresses |
| `TELEMETRY_HOST`, `TELEMETRY_PORT` | `localhost`, `9090` | gRPC telemetry address |

## Workflow and failure rules

| Case | Behaviour | Final status |
|---|---|---|
| Normal | 4 steps OK, ambulance reference `AMB-xxxx`, intervention sheet created | `TERMINE` |
| Rights expired | insurance answer is valid, the step stays OK; the emergency goes on and the sheet notes pending billing | `TERMINE` |
| SOAP down | 3 s timeout, step `DEGRADE`, sheet says insurance to check, emergency continues | `DEGRADE` |
| REST down or no slot | 3 attempts 1 s apart on connection failure (no retry after a read timeout or a 4xx), step `ECHEC`, no ambulance, sheet says manual intervention required | `DEGRADE` |
| Duplicate | alert already processed, or a workflow already running for this patient: ignored (HTTP 409 on the manual trigger) | none |
| Unknown patient | SOAP fault `PATIENT_INCONNU` stops the workflow, REST and GraphQL steps are `IGNORE` | `ECHEC` |

Only alerts of level `CRITIQUE` start a workflow. A workflow left running by a stop of the service
is marked `ECHEC` at the next start.

## Calls between services

The orchestrator calls the services directly on their ports, not through the Gateway, so no JWT
is needed for internal calls.