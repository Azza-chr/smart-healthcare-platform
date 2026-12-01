package tn.smarthealth.orchestrator.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "workflow_steps")
public class WorkflowStep {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private UUID executionId;
    private int ordre;
    private String etape;
    private String protocole;
    private String statut;
    private String detail;
    private Integer dureeMs;

    protected WorkflowStep() {
    }

    public WorkflowStep(UUID executionId, int ordre, String etape, String protocole,
                        String statut, String detail, Integer dureeMs) {
        this.executionId = executionId;
        this.ordre = ordre;
        this.etape = etape;
        this.protocole = protocole;
        this.statut = statut;
        // the column holds 300 characters: a long error message must not break the journal
        this.detail = detail != null && detail.length() > 300 ? detail.substring(0, 300) : detail;
        this.dureeMs = dureeMs;
    }

    public Long getId() { return id; }
    public UUID getExecutionId() { return executionId; }
    public int getOrdre() { return ordre; }
    public String getEtape() { return etape; }
    public String getProtocole() { return protocole; }
    public String getStatut() { return statut; }
    public String getDetail() { return detail; }
    public Integer getDureeMs() { return dureeMs; }
}