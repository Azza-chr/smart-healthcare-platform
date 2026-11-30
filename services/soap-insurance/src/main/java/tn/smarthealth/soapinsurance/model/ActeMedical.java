package tn.smarthealth.soapinsurance.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "actes_medicaux")
public class ActeMedical {

    @Id
    private String code;
    private String libelle;
    private String typePrestation;
    private BigDecimal tarif;

    public String getCode() { return code; }
    public String getLibelle() { return libelle; }
    public String getTypePrestation() { return typePrestation; }
    public BigDecimal getTarif() { return tarif; }
}