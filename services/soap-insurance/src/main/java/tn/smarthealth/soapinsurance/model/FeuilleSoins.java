package tn.smarthealth.soapinsurance.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "feuilles_soins")
public class FeuilleSoins {

    @Id
    private String numero;
    private String patientId;
    private String acteCode;
    private LocalDate dateSoin;
    private String medecin;
    private BigDecimal montant;
    private int tauxApplique;
    private BigDecimal montantRembourse;
    private String statut;
    private String signature;

    protected FeuilleSoins() {
    }

    public FeuilleSoins(String numero, String patientId, String acteCode, LocalDate dateSoin, String medecin,
                        BigDecimal montant, int tauxApplique, BigDecimal montantRembourse,
                        String statut, String signature) {
        this.numero = numero;
        this.patientId = patientId;
        this.acteCode = acteCode;
        this.dateSoin = dateSoin;
        this.medecin = medecin;
        this.montant = montant;
        this.tauxApplique = tauxApplique;
        this.montantRembourse = montantRembourse;
        this.statut = statut;
        this.signature = signature;
    }

    public String getNumero() { return numero; }
    public String getPatientId() { return patientId; }
    public String getActeCode() { return acteCode; }
    public LocalDate getDateSoin() { return dateSoin; }
    public String getMedecin() { return medecin; }
    public BigDecimal getMontant() { return montant; }
    public int getTauxApplique() { return tauxApplique; }
    public BigDecimal getMontantRembourse() { return montantRembourse; }
    public String getStatut() { return statut; }
    public String getSignature() { return signature; }
}