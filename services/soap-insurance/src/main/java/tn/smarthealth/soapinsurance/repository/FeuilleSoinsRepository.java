package tn.smarthealth.soapinsurance.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.soapinsurance.model.FeuilleSoins;

public interface FeuilleSoinsRepository extends JpaRepository<FeuilleSoins, String> {
    List<FeuilleSoins> findByPatientIdOrderByDateSoinDescNumeroDesc(String patientId);

    long countByNumeroStartingWith(String prefix);
}