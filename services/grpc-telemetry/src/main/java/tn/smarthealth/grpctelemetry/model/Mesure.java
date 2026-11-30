package tn.smarthealth.grpctelemetry.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "mesures")
public class Mesure {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String capteurId;
    private String patientId;
    private LocalDateTime mesureLe;
    private Integer frequenceCardiaque;
    private Integer spo2;
    private BigDecimal temperature;
    private boolean chute;

    protected Mesure() {
    }

    public Mesure(String capteurId, String patientId, LocalDateTime mesureLe,
                  Integer frequenceCardiaque, Integer spo2, BigDecimal temperature, boolean chute) {
        this.capteurId = capteurId;
        this.patientId = patientId;
        this.mesureLe = mesureLe;
        this.frequenceCardiaque = frequenceCardiaque;
        this.spo2 = spo2;
        this.temperature = temperature;
        this.chute = chute;
    }

    public Long getId() { return id; }
    public String getCapteurId() { return capteurId; }
    public String getPatientId() { return patientId; }
    public LocalDateTime getMesureLe() { return mesureLe; }
    public Integer getFrequenceCardiaque() { return frequenceCardiaque; }
    public Integer getSpo2() { return spo2; }
    public BigDecimal getTemperature() { return temperature; }
    public boolean isChute() { return chute; }
}