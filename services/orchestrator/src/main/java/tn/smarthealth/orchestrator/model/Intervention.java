package tn.smarthealth.orchestrator.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "interventions")
public class Intervention {
    @Id
    private String reference;
    private UUID executionId;
    private String patientId;
    private String statut;
    private LocalDateTime creeLe;

    protected Intervention() {
    }

    public Intervention(String reference, UUID executionId, String patientId) {
        this.reference = reference;
        this.executionId = executionId;
        this.patientId = patientId;
        this.statut = "DECLENCHEE";
        this.creeLe = LocalDateTime.now();
    }

    public String getReference() { return reference; }
    public UUID getExecutionId() { return executionId; }
    public String getPatientId() { return patientId; }
    public String getStatut() { return statut; }
    public LocalDateTime getCreeLe() { return creeLe; }
}