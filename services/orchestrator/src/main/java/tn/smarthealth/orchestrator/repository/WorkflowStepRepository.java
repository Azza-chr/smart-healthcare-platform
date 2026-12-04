package tn.smarthealth.orchestrator.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.orchestrator.model.WorkflowStep;

import java.util.List;
import java.util.UUID;

public interface WorkflowStepRepository extends JpaRepository<WorkflowStep, Long> {
    List<WorkflowStep> findByExecutionIdOrderByOrdre(UUID executionId);
}
