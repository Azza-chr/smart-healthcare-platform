package tn.smarthealth.soapinsurance.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.Year;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.smarthealth.soapinsurance.exception.Faults.ActeInconnuException;
import tn.smarthealth.soapinsurance.exception.Faults.DroitsExpiresException;
import tn.smarthealth.soapinsurance.exception.Faults.PatientInconnuException;
import tn.smarthealth.soapinsurance.exception.Faults.PrestationInconnueException;
import tn.smarthealth.soapinsurance.exception.Faults.RequeteInvalideException;
import tn.smarthealth.soapinsurance.model.ActeMedical;
import tn.smarthealth.soapinsurance.model.Assure;
import tn.smarthealth.soapinsurance.model.Couverture;
import tn.smarthealth.soapinsurance.model.FeuilleSoins;
import tn.smarthealth.soapinsurance.repository.ActeMedicalRepository;
import tn.smarthealth.soapinsurance.repository.AssureRepository;
import tn.smarthealth.soapinsurance.repository.CouvertureRepository;
import tn.smarthealth.soapinsurance.repository.FeuilleSoinsRepository;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.ComparaisonXml;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.ComparerGarantiesResponse;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.ConsulterHistoriqueRequest;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.ConsulterHistoriqueResponse;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.EmettreFeuilleDeSoinsRequest;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.EmettreFeuilleDeSoinsResponse;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.FeuilleSoinsXml;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.VerifierDroitsCNAMResponse;

@Service
public class InsuranceService {

    private static final List<String> PRESTATIONS =
            List.of("CONSULTATION", "ANALYSES", "HOSPITALISATION", "TRANSPORT");

    private final AssureRepository assures;
    private final CouvertureRepository couvertures;
    private final ActeMedicalRepository actes;
    private final FeuilleSoinsRepository feuilles;

    public InsuranceService(AssureRepository assures, CouvertureRepository couvertures,
                            ActeMedicalRepository actes, FeuilleSoinsRepository feuilles) {
        this.assures = assures;
        this.couvertures = couvertures;
        this.actes = actes;
        this.feuilles = feuilles;
    }

    @Transactional(readOnly = true)
    public VerifierDroitsCNAMResponse verifierDroits(String patientId, String typePrestation) {
        Assure assure = findAssure(patientId);
        String prestation = checkPrestation(typePrestation);

        VerifierDroitsCNAMResponse r = new VerifierDroitsCNAMResponse();
        r.dateFinDroits = assure.getDateFinDroits();

        if (isExpired(assure)) {
            r.droitsOuverts = false;
            r.statutDroits = "EXPIRE";
            r.tauxRemboursement = 0;
            r.plafondAnnuel = BigDecimal.ZERO;
            r.motif = "Droits expirés le " + assure.getDateFinDroits();
            return r;
        }

        r.statutDroits = "ACTIF";
        Optional<Couverture> couverture =
                couvertures.findByPatientIdAndTypePrestation(assure.getPatientId(), prestation);
        if (couverture.isEmpty()) {
            r.droitsOuverts = false;
            r.tauxRemboursement = 0;
            r.plafondAnnuel = BigDecimal.ZERO;
            r.motif = "Prestation non couverte : " + prestation;
            return r;
        }
        r.droitsOuverts = true;
        r.tauxRemboursement = couverture.get().getTauxRemboursement();
        r.plafondAnnuel = couverture.get().getPlafondAnnuel();
        r.motif = "Droits ouverts";
        return r;
    }

    @Transactional
    public EmettreFeuilleDeSoinsResponse emettreFeuille(EmettreFeuilleDeSoinsRequest req) {
        if (req.medecin == null || req.medecin.isBlank()) {
            throw new RequeteInvalideException("Le champ medecin est obligatoire");
        }
        Assure assure = findAssure(req.patientId);
        String code = req.acteCode == null ? "" : req.acteCode.trim();
        ActeMedical acte = actes.findById(code).orElseThrow(() -> new ActeInconnuException(req.acteCode));
        if (isExpired(assure)) {
            throw new DroitsExpiresException(assure.getPatientId(), assure.getDateFinDroits());
        }

        int taux = couvertures.findByPatientIdAndTypePrestation(assure.getPatientId(), acte.getTypePrestation())
                .map(Couverture::getTauxRemboursement)
                .orElse(assure.getTauxBase());
        BigDecimal montant = acte.getTarif();
        BigDecimal rembourse = montant.multiply(BigDecimal.valueOf(taux))
                .divide(BigDecimal.valueOf(100), 3, RoundingMode.HALF_UP);

        String numero = nextNumero();
        String signature = sha256(numero + assure.getPatientId());
        LocalDate dateSoin = req.dateSoin != null ? req.dateSoin : LocalDate.now();

        FeuilleSoins saved = feuilles.save(new FeuilleSoins(numero, assure.getPatientId(), acte.getCode(),
                dateSoin, req.medecin.trim(), montant, taux, rembourse, "CERTIFIEE", signature));

        EmettreFeuilleDeSoinsResponse response = new EmettreFeuilleDeSoinsResponse();
        response.feuille = toXml(saved);
        return response;
    }

    @Transactional(readOnly = true)
    public ConsulterHistoriqueResponse consulterHistorique(ConsulterHistoriqueRequest req) {
        Assure assure = findAssure(req.patientId);
        ConsulterHistoriqueResponse response = new ConsulterHistoriqueResponse();
        response.feuille = feuilles.findByPatientIdOrderByDateSoinDescNumeroDesc(assure.getPatientId()).stream()
                .filter(f -> req.dateDebut == null || !f.getDateSoin().isBefore(req.dateDebut))
                .filter(f -> req.dateFin == null || !f.getDateSoin().isAfter(req.dateFin))
                .map(this::toXml)
                .toList();
        return response;
    }

    @Transactional(readOnly = true)
    public ComparerGarantiesResponse comparerGaranties(String patientIdA, String patientIdB) {
        Assure a = findAssure(patientIdA);
        Assure b = findAssure(patientIdB);
        Map<String, Couverture> couvA = couverturesByType(a.getPatientId());
        Map<String, Couverture> couvB = couverturesByType(b.getPatientId());

        ComparerGarantiesResponse response = new ComparerGarantiesResponse();
        response.patientIdA = a.getPatientId();
        response.patientIdB = b.getPatientId();
        for (String type : PRESTATIONS) {
            ComparaisonXml c = new ComparaisonXml();
            c.typePrestation = type;
            c.tauxA = taux(couvA.get(type));
            c.plafondA = plafond(couvA.get(type));
            c.tauxB = taux(couvB.get(type));
            c.plafondB = plafond(couvB.get(type));
            c.ecartTaux = c.tauxA - c.tauxB;
            c.ecartPlafond = c.plafondA.subtract(c.plafondB);
            response.comparaison.add(c);
        }
        return response;
    }

    // ---------- helpers ----------

    private Assure findAssure(String patientId) {
        String id = patientId == null ? "" : patientId.trim();
        return assures.findById(id).orElseThrow(() -> new PatientInconnuException(patientId));
    }

    private String checkPrestation(String type) {
        String value = type == null ? "" : type.trim().toUpperCase();
        if (!PRESTATIONS.contains(value)) {
            throw new PrestationInconnueException(type);
        }
        return value;
    }

    private boolean isExpired(Assure assure) {
        return "EXPIRE".equals(assure.getStatutDroits()) || assure.getDateFinDroits().isBefore(LocalDate.now());
    }

    // Format FS-YYYY-NNNNNN. Fine for a single instance (demo); two simultaneous calls could collide.
    private String nextNumero() {
        String prefix = "FS-" + Year.now().getValue() + "-";
        long next = feuilles.countByNumeroStartingWith(prefix) + 1;
        return prefix + String.format("%06d", next);
    }

    private static String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private Map<String, Couverture> couverturesByType(String patientId) {
        return couvertures.findByPatientId(patientId).stream()
                .collect(Collectors.toMap(Couverture::getTypePrestation, Function.identity()));
    }

    private static int taux(Couverture c) {
        return c == null ? 0 : c.getTauxRemboursement();
    }

    private static BigDecimal plafond(Couverture c) {
        return c == null ? BigDecimal.ZERO : c.getPlafondAnnuel();
    }

    private FeuilleSoinsXml toXml(FeuilleSoins f) {
        FeuilleSoinsXml x = new FeuilleSoinsXml();
        x.numero = f.getNumero();
        x.patientId = f.getPatientId();
        x.acteCode = f.getActeCode();
        x.dateSoin = f.getDateSoin();
        x.medecin = f.getMedecin();
        x.montant = f.getMontant();
        x.tauxApplique = f.getTauxApplique();
        x.montantRembourse = f.getMontantRembourse();
        x.statut = f.getStatut();
        x.signature = f.getSignature();
        return x;
    }
}