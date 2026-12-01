package tn.smarthealth.orchestrator.client;

/** A remote service did not answer, or answered with an error. */
public class RemoteCallException extends RuntimeException {

    public RemoteCallException(String message, Throwable cause) {
        super(message, cause);
    }
}