package tn.smarthealth.orchestrator.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.orchestrator.model.Intervention;

public interface InterventionRepository extends JpaRepository<Intervention, String> {
    Optional<Intervention> findByExecutionId(UUID executionId);
}