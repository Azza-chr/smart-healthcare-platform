package tn.smarthealth.grpctelemetry.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.grpctelemetry.model.Mesure;

public interface MesureRepository extends JpaRepository<Mesure, Long> { }