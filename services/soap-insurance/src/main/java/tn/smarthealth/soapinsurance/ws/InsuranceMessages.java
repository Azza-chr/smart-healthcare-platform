package tn.smarthealth.soapinsurance.ws;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** JAXB classes matching insurance.xsd (same element names, same order). */
public final class InsuranceMessages {

    private InsuranceMessages() {
    }

    // ---------- verifierDroitsCNAM ----------
    @XmlRootElement(name = "verifierDroitsCNAMRequest")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class VerifierDroitsCNAMRequest {
        public String patientId;
        public String typePrestation;
    }

    @XmlRootElement(name = "verifierDroitsCNAMResponse")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class VerifierDroitsCNAMResponse {
        public boolean droitsOuverts;
        public String statutDroits;
        public int tauxRemboursement;
        public BigDecimal plafondAnnuel;
        @XmlJavaTypeAdapter(LocalDateAdapter.class)
        public LocalDate dateFinDroits;
        public String motif;
    }

    // ---------- emettreFeuilleDeSoins ----------
    @XmlRootElement(name = "emettreFeuilleDeSoinsRequest")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class EmettreFeuilleDeSoinsRequest {
        public String patientId;
        public String acteCode;
        public String medecin;
        @XmlJavaTypeAdapter(LocalDateAdapter.class)
        public LocalDate dateSoin;
    }

    @XmlRootElement(name = "emettreFeuilleDeSoinsResponse")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class EmettreFeuilleDeSoinsResponse {
        public FeuilleSoinsXml feuille;
    }

    // ---------- consulterHistorique ----------
    @XmlRootElement(name = "consulterHistoriqueRequest")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class ConsulterHistoriqueRequest {
        public String patientId;
        @XmlJavaTypeAdapter(LocalDateAdapter.class)
        public LocalDate dateDebut;
        @XmlJavaTypeAdapter(LocalDateAdapter.class)
        public LocalDate dateFin;
    }

    @XmlRootElement(name = "consulterHistoriqueResponse")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class ConsulterHistoriqueResponse {
        public List<FeuilleSoinsXml> feuille = new ArrayList<>();
    }

    // ---------- comparerGaranties ----------
    @XmlRootElement(name = "comparerGarantiesRequest")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class ComparerGarantiesRequest {
        public String patientIdA;
        public String patientIdB;
    }

    @XmlRootElement(name = "comparerGarantiesResponse")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class ComparerGarantiesResponse {
        public String patientIdA;
        public String patientIdB;
        public List<ComparaisonXml> comparaison = new ArrayList<>();
    }

    // ---------- shared types ----------
    @XmlType(name = "FeuilleSoins")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class FeuilleSoinsXml {
        public String numero;
        public String patientId;
        public String acteCode;
        @XmlJavaTypeAdapter(LocalDateAdapter.class)
        public LocalDate dateSoin;
        public String medecin;
        public BigDecimal montant;
        public int tauxApplique;
        public BigDecimal montantRembourse;
        public String statut;
        public String signature;
    }

    @XmlType(name = "Comparaison")
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class ComparaisonXml {
        public String typePrestation;
        public int tauxA;
        public BigDecimal plafondA;
        public int tauxB;
        public BigDecimal plafondB;
        public int ecartTaux;
        public BigDecimal ecartPlafond;
    }
}