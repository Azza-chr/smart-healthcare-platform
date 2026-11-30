package tn.smarthealth.soapinsurance.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "assures")
public class Assure {

    @Id
    private String patientId;
    private String nom;
    private String prenom;
    private LocalDate dateNaissance;
    private String numCnam;
    private String regime;
    private String statutDroits;
    private LocalDate dateFinDroits;
    private int tauxBase;

    public String getPatientId() { return patientId; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public String getNumCnam() { return numCnam; }
    public String getRegime() { return regime; }
    public String getStatutDroits() { return statutDroits; }
    public LocalDate getDateFinDroits() { return dateFinDroits; }
    public int getTauxBase() { return tauxBase; }
}