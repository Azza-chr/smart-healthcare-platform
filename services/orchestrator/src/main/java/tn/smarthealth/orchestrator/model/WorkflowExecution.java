package tn.smarthealth.orchestrator.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "workflow_executions")
public class WorkflowExecution {
    @Id
    private UUID id;
    private String alerteId;
    private String patientId;
    private String typeAlerte;
    private String statut;
    private boolean modeDegrade;
    private LocalDateTime demarreLe;
    private LocalDateTime termineLe;

    protected WorkflowExecution() {
    }

    public WorkflowExecution(String alerteId, String patientId, String typeAlerte) {
        this.id = UUID.randomUUID();
        this.alerteId = alerteId;
        this.patientId = patientId;
        this.typeAlerte = typeAlerte;
        this.statut = "EN_COURS";
        this.demarreLe = LocalDateTime.now();
    }

    public void finish(String statut, boolean degraded) {
        this.statut = statut;
        this.modeDegrade = degraded;
        this.termineLe = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public String getAlerteId() { return alerteId; }
    public String getPatientId() { return patientId; }
    public String getTypeAlerte() { return typeAlerte; }
    public String getStatut() { return statut; }
    public boolean isModeDegrade() { return modeDegrade; }
    public LocalDateTime getDemarreLe() { return demarreLe; }
    public LocalDateTime getTermineLe() { return termineLe; }
}