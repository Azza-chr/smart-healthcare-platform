package tn.smarthealth.graphqldashboard.repository;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.graphqldashboard.model.FicheIntervention;

public interface FicheInterventionRepository extends JpaRepository<FicheIntervention, Integer> {
    List<FicheIntervention> findAllByOrderByCreeLeDesc(Pageable pageable);
    List<FicheIntervention> findByPatientIdOrderByCreeLeDesc(String patientId, Pageable pageable);
}