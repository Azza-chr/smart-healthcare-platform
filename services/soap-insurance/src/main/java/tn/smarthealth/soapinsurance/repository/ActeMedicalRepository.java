package tn.smarthealth.soapinsurance.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.soapinsurance.model.ActeMedical;

public interface ActeMedicalRepository extends JpaRepository<ActeMedical, String> {
}