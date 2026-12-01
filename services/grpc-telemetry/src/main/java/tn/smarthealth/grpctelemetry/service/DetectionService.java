package tn.smarthealth.grpctelemetry.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.smarthealth.grpctelemetry.grpc.Alert;
import tn.smarthealth.grpctelemetry.grpc.VitalSample;
import tn.smarthealth.grpctelemetry.model.Alerte;
import tn.smarthealth.grpctelemetry.model.Capteur;
import tn.smarthealth.grpctelemetry.model.Mesure;
import tn.smarthealth.grpctelemetry.model.Seuil;
import tn.smarthealth.grpctelemetry.repository.AlerteRepository;
import tn.smarthealth.grpctelemetry.repository.CapteurRepository;
import tn.smarthealth.grpctelemetry.repository.MesureRepository;
import tn.smarthealth.grpctelemetry.repository.SeuilRepository;

@Service
public class DetectionService {

    private static final Logger log = LoggerFactory.getLogger(DetectionService.class);

    private final CapteurRepository capteurs;
    private final SeuilRepository seuils;
    private final MesureRepository mesures;
    private final AlerteRepository alertes;
    private final AlertBroadcaster broadcaster;
    private final Duration cooldown;

    // Consecutive readings that broke a rule, per "patient:alertType". Lost on restart, which is fine.
    private final Map<String, Integer> streaks = new ConcurrentHashMap<>();

    public DetectionService(CapteurRepository capteurs, SeuilRepository seuils, MesureRepository mesures,
                            AlerteRepository alertes, AlertBroadcaster broadcaster,
                            @Value("${telemetry.alert-cooldown-seconds:60}") long cooldownSeconds) {
        this.capteurs = capteurs;
        this.seuils = seuils;
        this.mesures = mesures;
        this.alertes = alertes;
        this.broadcaster = broadcaster;
        this.cooldown = Duration.ofSeconds(cooldownSeconds);
    }

    /** Stores the reading, applies the rules from the seuils table, returns how many alerts were raised. */
    public int process(VitalSample sample) {
        Capteur capteur = capteurs.findById(sample.getSensorId())
                .orElseThrow(() -> new NoSuchElementException("Capteur inconnu : " + sample.getSensorId()));
        if (!capteur.isActif()) {
            throw new IllegalStateException("Capteur inactif : " + capteur.getId());
        }
        if (!capteur.getPatientId().equals(sample.getPatientId())) {
            throw new IllegalArgumentException("Le capteur " + capteur.getId() + " appartient à "
                    + capteur.getPatientId() + ", pas à " + sample.getPatientId());
        }

        // proto3 gives 0 to a field that was not sent: 0 is read as "no reading"
        Integer heartRate = sample.getHeartRate() > 0 ? sample.getHeartRate() : null;
        Integer spo2 = sample.getSpo2() > 0 ? sample.getSpo2() : null;
        BigDecimal temperature = sample.getTemperature() > 0
                ? BigDecimal.valueOf(sample.getTemperature()).setScale(1, RoundingMode.HALF_UP) : null;

        LocalDateTime measuredAt = sample.getTimestamp() > 0
                ? LocalDateTime.ofInstant(Instant.ofEpochMilli(sample.getTimestamp()), ZoneId.systemDefault())
                : LocalDateTime.now();
        mesures.save(new Mesure(capteur.getId(), sample.getPatientId(), measuredAt,
                heartRate, spo2, temperature, sample.getFallDetected()));

        int raised = 0;
        for (Seuil seuil : seuils.findAll()) {
            Double value = readingFor(seuil.getConstante(), heartRate, spo2, temperature, sample.getFallDetected());
            if (value == null) {
                continue;   // no reading for this quantity: the streak is left as it is
            }
            String key = sample.getPatientId() + ":" + seuil.getTypeAlerte();
            if (!broken(value, seuil)) {
                streaks.remove(key);   // a normal reading cuts the streak: isolated spikes raise nothing
                continue;
            }
            int streak = streaks.merge(key, 1, Integer::sum);
            if (streak >= seuil.getMesuresConsecutives()
                    && raise(sample.getPatientId(), seuil, value, streak)) {
                raised++;
            }
        }
        return raised;
    }

    private Double readingFor(String constante, Integer heartRate, Integer spo2,
                              BigDecimal temperature, boolean fall) {
        return switch (constante) {
            case "FC" -> heartRate == null ? null : heartRate.doubleValue();
            case "SPO2" -> spo2 == null ? null : spo2.doubleValue();
            case "TEMPERATURE" -> temperature == null ? null : temperature.doubleValue();
            case "CHUTE" -> fall ? 1.0 : 0.0;
            default -> {
                log.warn("Constante inconnue dans seuils : {}", constante);
                yield null;
            }
        };
    }

    private boolean broken(double value, Seuil seuil) {
        double limit = seuil.getValeur().doubleValue();
        return switch (seuil.getOperateur()) {
            case ">" -> value > limit;
            case "<" -> value < limit;
            case "=" -> Math.abs(value - limit) < 1e-9;
            default -> false;
        };
    }

    private boolean raise(String patientId, Seuil seuil, double value, int streak) {
        LocalDateTime now = LocalDateTime.now();
        if (alertes.existsByPatientIdAndTypeAndCreeLeAfter(patientId, seuil.getTypeAlerte(), now.minus(cooldown))) {
            return false;   // same alert raised less than a minute ago
        }
        String message = "%s : %s=%s (seuil %s %s, %d mesure(s) consécutive(s))".formatted(
                seuil.getTypeAlerte(), seuil.getConstante(), value, seuil.getOperateur(),
                seuil.getValeur(), streak);
        Alerte alerte = alertes.save(new Alerte(patientId, seuil.getTypeAlerte(), seuil.getNiveau(),
                BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP), message));
        log.warn("ALERTE {} patient {} : {}", alerte.getNiveau(), patientId, message);
        broadcaster.publish(Alert.newBuilder()
                .setAlertId("ALT-" + alerte.getId())
                .setPatientId(patientId)
                .setType(alerte.getType())
                .setLevel(alerte.getNiveau())
                .setValue(value)
                .setMessage(message)
                .setCreatedAt(alerte.getCreeLe().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                .build());
        return true;
    }
}