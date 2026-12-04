package tn.smarthealth.soapinsurance.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.soapinsurance.model.Assure;

public interface AssureRepository extends JpaRepository<Assure, String> {
}