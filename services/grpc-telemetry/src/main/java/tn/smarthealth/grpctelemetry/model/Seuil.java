package tn.smarthealth.grpctelemetry.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "seuils")
public class Seuil {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String constante;          // FC, SPO2, TEMPERATURE, CHUTE
    private String operateur;          // >, <, =
    private BigDecimal valeur;
    private String niveau;             // MOYEN, CRITIQUE
    private int mesuresConsecutives;
    private String typeAlerte;

    protected Seuil() {
    }

    public Integer getId() { return id; }
    public String getConstante() { return constante; }
    public String getOperateur() { return operateur; }
    public BigDecimal getValeur() { return valeur; }
    public String getNiveau() { return niveau; }
    public int getMesuresConsecutives() { return mesuresConsecutives; }
    public String getTypeAlerte() { return typeAlerte; }
}