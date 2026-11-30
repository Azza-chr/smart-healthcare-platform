package tn.smarthealth.soapinsurance.exception;

import java.time.LocalDate;
import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

/** Business errors, each mapped to a SOAP Fault with a custom code. */
public final class Faults {

    private static final String NS = "{http://smarthealth.tn/insurance}";

    private Faults() {
    }

    @SoapFault(faultCode = FaultCode.CUSTOM, customFaultCode = NS + "PATIENT_INCONNU")
    public static class PatientInconnuException extends RuntimeException {
        public PatientInconnuException(String patientId) {
            super("Patient inconnu : " + patientId);
        }
    }

    @SoapFault(faultCode = FaultCode.CUSTOM, customFaultCode = NS + "DROITS_EXPIRES")
    public static class DroitsExpiresException extends RuntimeException {
        public DroitsExpiresException(String patientId, LocalDate dateFin) {
            super("Droits expirés pour " + patientId + " depuis le " + dateFin);
        }
    }

    @SoapFault(faultCode = FaultCode.CUSTOM, customFaultCode = NS + "ACTE_INCONNU")
    public static class ActeInconnuException extends RuntimeException {
        public ActeInconnuException(String code) {
            super("Acte inconnu : " + code);
        }
    }

    @SoapFault(faultCode = FaultCode.CUSTOM, customFaultCode = NS + "PRESTATION_INCONNUE")
    public static class PrestationInconnueException extends RuntimeException {
        public PrestationInconnueException(String type) {
            super("Type de prestation inconnu : " + type);
        }
    }

    @SoapFault(faultCode = FaultCode.CUSTOM, customFaultCode = NS + "REQUETE_INVALIDE")
    public static class RequeteInvalideException extends RuntimeException {
        public RequeteInvalideException(String message) {
            super(message);
        }
    }
}