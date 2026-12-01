# iot-simulator

Command-line program that plays a home sensor. It streams one reading per second to the gRPC
telemetry service, or listens to the alerts the service pushes.

## Build

```
cd services/iot-simulator
./mvnw clean package
```

## Usage

```
java -jar target/iot-simulator-0.0.1-SNAPSHOT.jar <profile> <patientId> [seconds]
java -jar target/iot-simulator-0.0.1-SNAPSHOT.jar listen
```

| Profile | What it sends | Expected alert |
|---|---|---|
| `normal` | normal vitals | none |
| `spike` | one reading at 160 bpm, then normal | none (anti false-positive rule) |
| `tachycardia` | heart rate between 155 and 164 | TACHYCARDIE |
| `respiratory` | SpO2 between 85 and 88 | DETRESSE_RESPIRATOIRE |
| `fall` | a fall at second 5 | CHUTE |
| `fever` | temperature 40.0 | FIEVRE |

The patient id must be one of P001 to P005: the sensor id sent is `CAP-<patientId>`.
The default duration is 30 seconds.

## Environment variables

| Variable | Default | Meaning |
|---|---|---|
| `TELEMETRY_HOST` | `localhost` | gRPC service host |
| `TELEMETRY_PORT` | `9090` | gRPC service port |