package tn.smarthealth.orchestrator.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.orchestrator.model.WorkflowExecution;

public interface WorkflowExecutionRepository extends JpaRepository<WorkflowExecution, UUID> {
    boolean existsByAlerteId(String alerteId);
    boolean existsByPatientIdAndStatut(String patientId, String statut);
    List<WorkflowExecution> findByStatut(String statut);
    List<WorkflowExecution> findTop50ByOrderByDemarreLeDesc();
}