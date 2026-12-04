package tn.smarthealth.soapinsurance.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "couvertures")
public class Couverture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String patientId;
    private String typePrestation;
    private int tauxRemboursement;
    private BigDecimal plafondAnnuel;

    public Integer getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getTypePrestation() { return typePrestation; }
    public int getTauxRemboursement() { return tauxRemboursement; }
    public BigDecimal getPlafondAnnuel() { return plafondAnnuel; }
}