package tn.smarthealth.grpctelemetry.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "capteurs")
public class Capteur {
    @Id
    private String id;
    private String patientId;
    private String type;
    private boolean actif;

    protected Capteur() {
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getType() { return type; }
    public boolean isActif() { return actif; }
}