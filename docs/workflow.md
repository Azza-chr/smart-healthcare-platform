# Alert workflow (orchestrator)

This document describes the workflow run by the `orchestrator` service when a critical alert is
raised for a patient. It is based on the behaviour observed during the manual and end-to-end tests.

## Overview

The orchestrator chains four services, one protocol per step:

| # | Step | Protocol | Service | Purpose |
|---|---|---|---|---|
| 1 | `ALERTE` | gRPC | telemetry (9090) | receive the critical alert |
| 2 | `ASSURANCE` | SOAP | insurance (8082) | check the patient's coverage |
| 3 | `URGENCE` | REST | appointments (8081) | book an emergency slot, create an ambulance reference |
| 4 | `FICHE` | GraphQL | dashboard (8083) | create the intervention sheet for the doctor |

The orchestrator calls the services directly on their ports, not through the Gateway, so no JWT is
needed. Every run and every step is stored in `orchestrator_db` (tables `workflow_executions` and
`workflow_steps`).

```mermaid
sequenceDiagram
    participant T as Telemetry (gRPC)
    participant O as Orchestrator
    participant S as Insurance (SOAP)
    participant R as Appointments (REST)
    participant G as Dashboard (GraphQL)

    T->>O: Critical alert (stream)
    O->>O: Duplicate check, journal opened
    O->>S: Check coverage (timeout 3 s)
    S-->>O: Rights open / expired / unknown patient
    O->>R: Book emergency slot (3 attempts)
    R-->>O: Appointment + ambulance AMB-xxxx
    O->>G: Create intervention sheet
    G-->>O: Sheet number
    O->>O: Journal closed (TERMINE / DEGRADE / ECHEC)
```

## Trigger

- **Automatic:** at startup the orchestrator subscribes to the alert stream of the telemetry
  service. If the service is not reachable, it logs `Abonnement perdu` and retries every 5 seconds.
- **Manual:** `POST /workflows` with `{alertId, patientId, type, level, message}`.
- Only alerts of level `CRITIQUE` start a workflow (`orchestrator.trigger-level`).
- Alerts coming from the telemetry service use the id `ALT-<id>`. This id is the idempotency key.

## Statuses

**Workflow:** `EN_COURS`, `TERMINE`, `DEGRADE`, `ECHEC`.
**Step:** `OK`, `DEGRADE`, `ECHEC`, `IGNORE`.

## Failure rules

| Case | Behaviour | Final status |
|---|---|---|
| Normal | 4 steps `OK`, ambulance reference, sheet created | `TERMINE` |
| Rights expired | the insurance answer is valid, step stays `OK` ("Droits non ouverts"); the emergency continues and the sheet notes pending billing | `TERMINE` |
| SOAP down | 3 s timeout, step `DEGRADE`, sheet says insurance to check, emergency continues | `DEGRADE` |
| REST down | 3 attempts 1 s apart on connection failure, step `ECHEC`, no ambulance, sheet says manual intervention required | `DEGRADE` |
| REST answers 409 (no emergency slot) | not retried, step `ECHEC`, no ambulance, sheet created | `DEGRADE` |
| Duplicate | alert already processed, or a workflow already running for this patient: ignored (HTTP 409 on the manual trigger) | none |
| Unknown patient | SOAP fault `PATIENT_INCONNU` stops the workflow, REST and GraphQL steps are `IGNORE` | `ECHEC` |

A workflow left in `EN_COURS` by a stop of the service is marked `ECHEC` at the next start.

## Configuration

| Property | Value |
|---|---|
| `orchestrator.soap-timeout-ms` | 3000 |
| `orchestrator.rest-timeout-ms` | 5000 |
| `orchestrator.graphql-timeout-ms` | 5000 |
| `orchestrator.rest-attempts` | 3 |
| `orchestrator.retry-delay-ms` | 1000 |
| `orchestrator.trigger-level` | `CRITIQUE` |

## Observed results

Tests run on 2026-12-01 against the local stack (Docker database, REST, SOAP, GraphQL, gRPC and
orchestrator all started from IntelliJ).

| Case | Input | Result |
|---|---|---|
| Rights expired | `T61`, patient P004 | HTTP 201, `TERMINE`, 4 steps `OK`, SOAP detail "Droits non ouverts", ambulance created (964 ms) |
| SOAP stopped | `T62B`, patient P001 | `DEGRADE`, SOAP `DEGRADE` in 3 ms (connection refused), GraphQL sheet created |
| REST stopped | `T63B`, patient P001 | `DEGRADE`, REST `ECHEC` "(3 tentatives)", 2017 ms (two 1 s pauses), `ambulance: null`, sheet created |
| Duplicate | `T61` sent twice | HTTP 409 |
| Unknown patient | `T65`, patient P999 | HTTP 201, `ECHEC`, SOAP `ECHEC`, REST and GraphQL `IGNORE` (49 ms) |
| Emergency slots exhausted | `T62B` | REST HTTP 409 "No emergency slot available for Cardiologie", workflow `DEGRADE` |
| End to end | simulator, profile `tachycardia`, P001, 20 s | 1 alert raised, workflow `ALT-8` `TERMINE`, 4 steps `OK`, no second workflow (368 ms) |

The first end-to-end run (`ALT-7`) ended `DEGRADE` in 2111 ms because the REST service was still
stopped from the previous test. After restarting REST, the second run (`ALT-8`) was `TERMINE`.

## Duplicate protection

Two mechanisms prevent several workflows for the same incident:

1. The telemetry service sends at most one alert per patient and alert type every 60 seconds.
2. The orchestrator ignores an `alertId` it has already processed, and ignores any alert for a
   patient who already has a workflow `EN_COURS`.

## Limits and notes

- The seed contains 6 emergency slots in total. Each successful workflow uses one. When none is
  left, the REST service answers 409 and the workflow ends `DEGRADE`.
- The insurance step is not blocking: an insurance failure never delays the emergency.
- The journal is available through `GET /workflows` and `GET /workflows/{id}` (the id is the
  workflow UUID, not the `alertId`).