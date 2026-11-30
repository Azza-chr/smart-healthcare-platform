package tn.smarthealth.grpctelemetry.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.grpctelemetry.model.Seuil;

public interface SeuilRepository extends JpaRepository<Seuil, Integer> { }