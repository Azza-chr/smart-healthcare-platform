package tn.smarthealth.grpctelemetry.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "alertes")
public class Alerte {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String patientId;
    private String type;
    private String niveau;
    private BigDecimal valeur;
    private String message;
    private LocalDateTime creeLe;
    private boolean traitee;

    protected Alerte() {
    }

    public Alerte(String patientId, String type, String niveau, BigDecimal valeur, String message) {
        this.patientId = patientId;
        this.type = type;
        this.niveau = niveau;
        this.valeur = valeur;
        this.message = message;
        this.creeLe = LocalDateTime.now();
        this.traitee = false;
    }

    public Long getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getType() { return type; }
    public String getNiveau() { return niveau; }
    public BigDecimal getValeur() { return valeur; }
    public String getMessage() { return message; }
    public LocalDateTime getCreeLe() { return creeLe; }
    public boolean isTraitee() { return traitee; }
}