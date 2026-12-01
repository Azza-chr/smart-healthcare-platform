package tn.smarthealth.orchestrator.workflow;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import tn.smarthealth.orchestrator.client.AppointmentClient;
import tn.smarthealth.orchestrator.client.AppointmentClient.EmergencyBooking;
import tn.smarthealth.orchestrator.client.DashboardClient;
import tn.smarthealth.orchestrator.client.InsuranceClient;
import tn.smarthealth.orchestrator.client.InsuranceClient.InsuranceResult;
import tn.smarthealth.orchestrator.client.PatientUnknownException;
import tn.smarthealth.orchestrator.client.RemoteCallException;
import tn.smarthealth.orchestrator.model.Intervention;
import tn.smarthealth.orchestrator.model.WorkflowExecution;
import tn.smarthealth.orchestrator.model.WorkflowStep;
import tn.smarthealth.orchestrator.repository.InterventionRepository;
import tn.smarthealth.orchestrator.repository.WorkflowExecutionRepository;
import tn.smarthealth.orchestrator.repository.WorkflowStepRepository;

@Service
public class WorkflowService {

    private static final Logger log = LoggerFactory.getLogger(WorkflowService.class);

    private final WorkflowExecutionRepository executions;
    private final WorkflowStepRepository steps;
    private final InterventionRepository interventions;
    private final InsuranceClient insurance;
    private final AppointmentClient appointments;
    private final DashboardClient dashboard;

    public WorkflowService(WorkflowExecutionRepository executions, WorkflowStepRepository steps,
                           InterventionRepository interventions, InsuranceClient insurance,
                           AppointmentClient appointments, DashboardClient dashboard) {
        this.executions = executions;
        this.steps = steps;
        this.interventions = interventions;
        this.insurance = insurance;
        this.appointments = appointments;
        this.dashboard = dashboard;
    }

    /** Runs the whole workflow. Empty when the alert is a duplicate (idempotence, scenario 6.4). */
    public Optional<WorkflowExecution> run(AlertInfo alert) {
        WorkflowExecution execution = claim(alert);
        if (execution == null) {
            log.warn("Alerte {} (patient {}) ignorée : déjà traitée ou workflow déjà en cours",
                    alert.alertId(), alert.patientId());
            return Optional.empty();
        }
        try {
            return Optional.of(execute(execution, alert));
        } catch (RuntimeException e) {
            log.error("Workflow {} interrompu par une erreur inattendue", execution.getId(), e);
            step(execution.getId(), 99, "ERREUR", "INTERNE", "ECHEC", e.toString(), null);
            return Optional.of(finish(execution, "ECHEC", false));
        }
    }

    private WorkflowExecution execute(WorkflowExecution execution, AlertInfo alert) {
        UUID id = execution.getId();
        String patient = alert.patientId();
        boolean degraded = false;
        List<String> notes = new ArrayList<>();

        step(id, 1, "ALERTE", "GRPC", "OK", alert.type() + " " + alert.level() + " : " + alert.message(), 0);

        // 2. Insurance (SOAP). A technical failure never stops the emergency.
        long t = System.nanoTime();
        try {
            InsuranceResult rights = insurance.check(patient);
            if (rights.open()) {
                step(id, 2, "ASSURANCE", "SOAP", "OK", "Droits ouverts, remboursement " + rights.rate() + " %", ms(t));
                notes.add("Assurance : droits ouverts (" + rights.rate() + " %).");
            } else {
                step(id, 2, "ASSURANCE", "SOAP", "OK", "Droits non ouverts : " + rights.reason(), ms(t));
                notes.add("Facturation en attente de régularisation (" + rights.reason() + ").");
            }
        } catch (PatientUnknownException e) {
            step(id, 2, "ASSURANCE", "SOAP", "ECHEC", e.getMessage(), ms(t));
            step(id, 3, "URGENCE", "REST", "IGNORE", "Patient inconnu : étape non exécutée", 0);
            step(id, 4, "FICHE", "GRAPHQL", "IGNORE", "Patient inconnu : étape non exécutée", 0);
            return finish(execution, "ECHEC", false);
        } catch (RemoteCallException e) {
            degraded = true;
            step(id, 2, "ASSURANCE", "SOAP", "DEGRADE", e.getMessage(), ms(t));
            notes.add("Assurance à vérifier (service d'assurance indisponible).");
        }

        // 3. Emergency slot (REST), then the ambulance reference
        t = System.nanoTime();
        try {
            EmergencyBooking booking = appointments.bookEmergency(patient, "Alerte " + alert.type());
            String ambulance = dispatchAmbulance(id, patient);
            step(id, 3, "URGENCE", "REST", "OK", "Rendez-vous " + booking.id() + " avec "
                    + booking.doctor() + ", ambulance " + ambulance, ms(t));
            notes.add("Urgence : rendez-vous n°" + booking.id() + " avec " + booking.doctor()
                    + ", ambulance " + ambulance + ".");
        } catch (RemoteCallException e) {
            degraded = true;
            step(id, 3, "URGENCE", "REST", "ECHEC", e.getMessage(), ms(t));
            notes.add("INTERVENTION MANUELLE REQUISE : réservation d'urgence impossible.");
        }

        // 4. Intervention sheet (GraphQL)
        String summary = "Alerte " + alert.type() + " (" + alert.level() + ") patient " + patient
                + " : " + alert.message() + ". " + String.join(" ", notes);
        if (summary.length() > 450) {
            summary = summary.substring(0, 450);
        }
        t = System.nanoTime();
        try {
            String sheetId = dashboard.createSheet(patient, alert.alertId(), summary);
            step(id, 4, "FICHE", "GRAPHQL", "OK", "Fiche d'intervention n°" + sheetId, ms(t));
        } catch (RemoteCallException e) {
            degraded = true;
            step(id, 4, "FICHE", "GRAPHQL", "ECHEC", e.getMessage(), ms(t));
        }

        return finish(execution, degraded ? "DEGRADE" : "TERMINE", degraded);
    }

    /** One execution per alert, and one at a time per patient. */
    private synchronized WorkflowExecution claim(AlertInfo alert) {
        if (executions.existsByAlerteId(alert.alertId())
                || executions.existsByPatientIdAndStatut(alert.patientId(), "EN_COURS")) {
            return null;
        }
        try {
            return executions.saveAndFlush(new WorkflowExecution(alert.alertId(), alert.patientId(), alert.type()));
        } catch (DataIntegrityViolationException e) {
            return null;   // the unique index on alerte_id caught a duplicate
        }
    }

    private String dispatchAmbulance(UUID executionId, String patientId) {
        String reference;
        do {
            reference = "AMB-%04d".formatted(ThreadLocalRandom.current().nextInt(10000));
        } while (interventions.existsById(reference));
        interventions.save(new Intervention(reference, executionId, patientId));
        return reference;
    }

    private WorkflowExecution finish(WorkflowExecution execution, String status, boolean degraded) {
        execution.finish(status, degraded);
        WorkflowExecution saved = executions.save(execution);
        log.info("Workflow {} (alerte {}, patient {}) terminé : {}", saved.getId(), saved.getAlerteId(),
                saved.getPatientId(), status);
        return saved;
    }

    private void step(UUID executionId, int order, String name, String protocol, String status,
                      String detail, Integer durationMs) {
        steps.save(new WorkflowStep(executionId, order, name, protocol, status, detail, durationMs));
    }

    private static int ms(long startNanos) {
        return (int) ((System.nanoTime() - startNanos) / 1_000_000);
    }

    /** A workflow left EN_COURS by a stop of the service would block its patient for ever. */
    @EventListener(ApplicationReadyEvent.class)
    public void recoverInterrupted() {
        for (WorkflowExecution e : executions.findByStatut("EN_COURS")) {
            step(e.getId(), 99, "INTERRUPTION", "INTERNE", "ECHEC", "Orchestrateur arrêté pendant l'exécution", null);
            e.finish("ECHEC", false);
            executions.save(e);
        }
    }
}