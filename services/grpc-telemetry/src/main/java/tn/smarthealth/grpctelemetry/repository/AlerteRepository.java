package tn.smarthealth.grpctelemetry.repository;

import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.grpctelemetry.model.Alerte;

public interface AlerteRepository extends JpaRepository<Alerte, Long> {

    boolean existsByPatientIdAndTypeAndCreeLeAfter(String patientId, String type, LocalDateTime since);
}