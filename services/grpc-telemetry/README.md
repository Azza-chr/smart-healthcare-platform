# grpc-telemetry

Telemetry and emergency alerts (gRPC). Receives a stream of sensor readings, applies the detection
rules stored in the database and pushes alerts to subscribers (the orchestrator).

- **gRPC port:** 9090
- **Health:** `GET http://localhost:8084/actuator/health` (HTTP port 8084)
- **Database:** `telemetry_db` (tables `capteurs`, `seuils`, `mesures`, `alertes`)
- **Contract:** `contracts/grpc/telemetry.proto` (copy in `src/main/proto/`, keep both identical)

## Run (development)

1. Start the database from the repository root: `docker compose up -d`
2. Run `GrpcTelemetryApplication` in IntelliJ with the environment variable `DB_PASSWORD`.
3. Start the simulator (see `services/iot-simulator/README.md`) to send readings.

## Environment variables and properties

| Name | Default | Meaning |
|---|---|---|
| `DB_USER` | `admin` | database user |
| `DB_PASSWORD` | none (required) | database password |
| `telemetry.alert-cooldown-seconds` | `60` | minimum delay between two identical alerts (same patient, same type) |

## RPC methods

| Method | Direction | Role |
|---|---|---|
| `StreamVitals(stream VitalSample) returns (StreamSummary)` | sensor to server | stores each reading, applies the rules, returns the number of readings and alerts at the end |
| `SubscribeAlerts(SubscribeRequest) returns (stream Alert)` | server to subscriber | the call stays open and every new alert is pushed |

## Detection rules

The rules are read from the `seuils` table on every reading, so they can be changed without
recompiling.

| Alert | Condition | Consecutive readings | Level |
|---|---|---|---|
| TACHYCARDIE | heart rate above 150 | 3 | CRITIQUE |
| BRADYCARDIE | heart rate below 40 | 3 | CRITIQUE |
| DETRESSE_RESPIRATOIRE | SpO2 below 90 | 2 | CRITIQUE |
| FIEVRE | temperature above 39.5 | 3 | MOYEN |
| CHUTE | fall detected | 1 | CRITIQUE |

A normal reading resets the count, so an isolated spike raises nothing. A value of 0 in a proto3 field
is read as "no reading", so senders must always send every field.

## Errors (StreamVitals)

| gRPC status | Cause |
|---|---|
| `NOT_FOUND` | unknown sensor id |
| `INVALID_ARGUMENT` | the sensor belongs to another patient |
| `FAILED_PRECONDITION` | the sensor is inactive |

Each alert gets the identifier `ALT-<row id>`, which the orchestrator can use for idempotence.

## Known limits

- Reading counts are kept in memory: they are lost on restart and shared between sessions of the same patient.
- An alert is delivered live only to subscribers connected at that moment; it is always stored in `alertes`.