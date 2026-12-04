package tn.smarthealth.grpctelemetry.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.grpctelemetry.model.Capteur;

public interface CapteurRepository extends JpaRepository<Capteur, String> { }
