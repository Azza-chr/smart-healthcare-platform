package tn.smarthealth.soapinsurance.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.soapinsurance.model.Couverture;

public interface CouvertureRepository extends JpaRepository<Couverture, Integer> {
    Optional<Couverture> findByPatientIdAndTypePrestation(String patientId, String typePrestation);

    List<Couverture> findByPatientId(String patientId);
}