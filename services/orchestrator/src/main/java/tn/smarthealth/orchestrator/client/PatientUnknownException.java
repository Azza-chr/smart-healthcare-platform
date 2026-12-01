package tn.smarthealth.orchestrator.client;

/** Business answer, not an outage: the insurance system does not know this patient. */
public class PatientUnknownException extends RuntimeException {

    public PatientUnknownException(String message) {
        super(message);
    }
}