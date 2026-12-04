# Architecture

Smart Healthcare Platform is a set of independent services that each use a different communication protocol. A single API Gateway is the only entry point for clients. An orchestrator reacts to critical alerts by calling the other services in sequence.

## Overview

```
            Web client (React)  :3000
                     |
              API GATEWAY :8080          JWT check, roles, CORS
                     |
   +---------+-------+--------+----------+--------------+
   |         |       |        |          |              |
  Auth      REST    SOAP   GraphQL    Orchestrator    (gRPC health)
  :8086     :8081   :8082   :8083       :8085             :8084
  auth_db   appoint. insur.  dashboard  orchestrator_db
            _db      _db     _db

  IoT simulator --stream--> gRPC telemetry :9090 (telemetry_db)
  gRPC telemetry --critical alert (stream)--> Orchestrator
  Orchestrator --direct calls--> SOAP, REST, GraphQL (not through the Gateway)

                 PostgreSQL :5432 (one database per service)
```

## Services

| Service | Port | Protocol | Role | Database |
|---|---|---|---|---|
| API Gateway | 8080 | HTTP (Spring Cloud Gateway) | Single entry point, JWT validation, role-based access, CORS, aggregated health | none |
| Auth service | 8086 | REST | Login, JWT issuing (1 hour) | `auth_db` |
| Appointments | 8081 | REST | Patients, doctors, appointments, emergency slots | `appointments_db` |
| Insurance | 8082 | SOAP | Insurance rights check | `insurance_db` |
| Dashboard | 8083 | GraphQL | Alerts and intervention sheets | `dashboard_db` |
| Telemetry | 9090 (gRPC), 8084 (health) | gRPC | Receives sensor streams, detects critical readings, streams alerts | `telemetry_db` |
| Orchestrator | 8085 | REST + clients | Runs the alert workflow, keeps a journal | `orchestrator_db` |
| IoT simulator | none | gRPC client | Command-line tool that sends simulated sensor data | none |
| PostgreSQL | 5432 | SQL | One database per service | n/a |

Contracts for every protocol are in `contracts/`: `rest/openapi.yaml`, `soap/insurance.wsdl` and `insurance.xsd`, `graphql/schema.graphqls`, `grpc/telemetry.proto`.

## Gateway routes and access rules

| Path prefix | Target | Allowed roles |
|---|---|---|
| `/auth/login` | Auth service | public |
| `/api/health` | aggregated health of the 6 services | public |
| `/api/rest/` | Appointments | PATIENT, MEDECIN, INFIRMIER, ADMIN |
| `/api/graphql` | Dashboard | MEDECIN, INFIRMIER, ADMIN |
| `/api/soap/` | Insurance | MEDECIN, ADMIN |
| `/api/orchestrator/` | Orchestrator | MEDECIN, ADMIN |

Rules:
- A missing or invalid token gives `401`. A valid token with the wrong role gives `403`.
- A patient can only open his own file under `/api/rest/patients/{id}`.
- Any route not listed above is denied by default.
- The Gateway and the Auth service share the `JWT_SECRET` variable. The Gateway refuses to start without it.

## Alert workflow

1. The IoT simulator streams heart-rate readings to the gRPC telemetry service.
2. Telemetry detects 3 critical readings in a row and raises an alert on its alert stream.
3. The orchestrator, subscribed to that stream, starts a workflow (`ALT-n`):
    1. **SOAP**: check the patient's insurance rights.
    2. **REST**: book an emergency slot and create the ambulance reference.
    3. **GraphQL**: create the intervention sheet.
4. Every step is written to the orchestrator journal.

Final statuses:

| Status | Meaning |
|---|---|
| `TERMINE` | All steps succeeded |
| `DEGRADE` | A step failed but the workflow continued (for example SOAP down: the sheet says the insurance must be checked; REST down: the sheet says manual intervention is required) |
| `ECHEC` | The patient is unknown, so the REST and GraphQL steps are ignored |

A duplicate alert answers `409`. See [workflow.md](workflow.md) for the failure rules, the configuration and the test results.

## Design choices

- **One database per service.** Services never read each other's tables. They communicate only through their protocols.
- **The orchestrator calls services directly**, not through the Gateway. The Gateway protects traffic from outside the platform, not internal calls.
- **Configuration by environment variables.** Each datasource and each service URL has a local default and can be overridden (for example `SPRING_DATASOURCE_URL`, `REST_URL`, `TELEMETRY_HOST`). This is what lets the same code run in IntelliJ and in Docker.
- **Health everywhere.** Every service exposes `/actuator/health`, and the Gateway aggregates them in `/api/health` (`200` if all are up, `503` with the list otherwise).

## Deployment

`docker-compose.yml` builds one container per service from `services/<name>/Dockerfile` (multi-stage Maven build, Java 21 runtime, non-root user). Healthchecks and `depends_on` start everything in the right order. Only the Gateway is published on the host. The `dev` profile adds Adminer, and the `demo` profile adds the IoT simulator.