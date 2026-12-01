package tn.smarthealth.orchestrator.web;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tn.smarthealth.orchestrator.model.Intervention;
import tn.smarthealth.orchestrator.model.WorkflowExecution;
import tn.smarthealth.orchestrator.repository.InterventionRepository;
import tn.smarthealth.orchestrator.repository.WorkflowExecutionRepository;
import tn.smarthealth.orchestrator.repository.WorkflowStepRepository;
import tn.smarthealth.orchestrator.workflow.AlertInfo;
import tn.smarthealth.orchestrator.workflow.WorkflowService;

@RestController
public class WorkflowController {

    public record Summary(UUID id, String alerteId, String patientId, String typeAlerte, String statut,
                          boolean modeDegrade, LocalDateTime demarreLe, LocalDateTime termineLe, Long dureeMs) {
    }

    public record StepView(int ordre, String etape, String protocole, String statut, String detail, Integer dureeMs) {
    }

    public record Detail(Summary workflow, List<StepView> etapes, String ambulance) {
    }

    public record TriggerRequest(String alertId, String patientId, String type, String level, String message) {
    }

    private final WorkflowExecutionRepository executions;
    private final WorkflowStepRepository stepRepository;
    private final InterventionRepository interventions;
    private final WorkflowService workflows;

    public WorkflowController(WorkflowExecutionRepository executions, WorkflowStepRepository stepRepository,
                              InterventionRepository interventions, WorkflowService workflows) {
        this.executions = executions;
        this.stepRepository = stepRepository;
        this.interventions = interventions;
        this.workflows = workflows;
    }

    /** The journal: last 50 workflows, newest first. */
    @GetMapping("/workflows")
    public List<Summary> list() {
        return executions.findTop50ByOrderByDemarreLeDesc().stream().map(this::summary).toList();
    }

    @GetMapping("/workflows/{id}")
    public ResponseEntity<Object> get(@PathVariable UUID id) {
        return executions.findById(id)
                .<ResponseEntity<Object>>map(e -> ResponseEntity.ok(detail(e)))
                .orElseGet(() -> error(HttpStatus.NOT_FOUND, "Workflow inconnu : " + id));
    }

    /** Manual trigger, used for the error scenarios 6.4 and 6.5 and by the demo page. Runs synchronously. */
    @PostMapping("/workflows")
    public ResponseEntity<Object> trigger(@RequestBody TriggerRequest request) {
        if (blank(request.patientId()) || request.patientId().length() > 10) {
            return error(HttpStatus.BAD_REQUEST, "patientId est obligatoire (10 caractères au plus)");
        }
        String alertId = blank(request.alertId())
                ? "MANUAL-" + UUID.randomUUID().toString().substring(0, 8) : request.alertId();
        if (alertId.length() > 40) {
            return error(HttpStatus.BAD_REQUEST, "alertId est limité à 40 caractères");
        }
        String type = blank(request.type()) ? "MANUEL" : request.type();
        AlertInfo info = new AlertInfo(alertId, request.patientId(),
                type.length() > 30 ? type.substring(0, 30) : type,
                blank(request.level()) ? "CRITIQUE" : request.level(), request.message());
        return workflows.run(info)
                .<ResponseEntity<Object>>map(e -> ResponseEntity.status(HttpStatus.CREATED).body(detail(e)))
                .orElseGet(() -> error(HttpStatus.CONFLICT,
                        "Alerte déjà traitée ou workflow déjà en cours pour ce patient"));
    }

    private Detail detail(WorkflowExecution execution) {
        List<StepView> views = stepRepository.findByExecutionIdOrderByOrdre(execution.getId()).stream()
                .map(s -> new StepView(s.getOrdre(), s.getEtape(), s.getProtocole(), s.getStatut(),
                        s.getDetail(), s.getDureeMs()))
                .toList();
        String ambulance = interventions.findByExecutionId(execution.getId())
                .map(Intervention::getReference).orElse(null);
        return new Detail(summary(execution), views, ambulance);
    }

    private Summary summary(WorkflowExecution e) {
        Long duration = e.getTermineLe() == null ? null
                : Duration.between(e.getDemarreLe(), e.getTermineLe()).toMillis();
        return new Summary(e.getId(), e.getAlerteId(), e.getPatientId(), e.getTypeAlerte(), e.getStatut(),
                e.isModeDegrade(), e.getDemarreLe(), e.getTermineLe(), duration);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static ResponseEntity<Object> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of(
                "status", status.value(), "message", message, "timestamp", LocalDateTime.now().toString()));
    }
}