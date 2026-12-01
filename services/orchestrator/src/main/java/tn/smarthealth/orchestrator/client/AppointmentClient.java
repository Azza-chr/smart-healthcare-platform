package tn.smarthealth.orchestrator.client;

import java.net.ConnectException;
import java.net.http.HttpConnectTimeoutException;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class AppointmentClient {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() { };

    public record EmergencyBooking(long id, String doctor, String start) {
    }

    private final RestClient client;
    private final int attempts;
    private final long delayMs;

    public AppointmentClient(@Value("${services.rest-url}") String url,
                             @Value("${orchestrator.rest-timeout-ms}") int timeoutMs,
                             @Value("${orchestrator.rest-attempts}") int attempts,
                             @Value("${orchestrator.retry-delay-ms}") long delayMs) {
        this.client = RestClients.create(url, timeoutMs);
        this.attempts = attempts;
        this.delayMs = delayMs;
    }

    public EmergencyBooking bookEmergency(String patientId, String reason) {
        Map<String, Object> body = Map.of("patientId", patientId, "motif", reason);
        RemoteCallException last = null;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                Map<String, Object> response = client.post().uri("/rendez-vous/urgence")
                        .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(MAP);
                return toBooking(response);
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                last = new RemoteCallException("REST : HTTP " + status + " "
                        + RestClients.shorten(e.getResponseBodyAsString(), 150), e);
                if (status != 502 && status != 503 && status != 504) {
                    throw last;   // 404 (no slot), 409, 400...: retrying would not help
                }
            } catch (ResourceAccessException e) {
                last = new RemoteCallException("REST injoignable : " + RestClients.rootMessage(e), e);
                if (!connectFailure(e)) {
                    throw last;   // after a read timeout the booking may exist: never book twice
                }
            }
            if (attempt < attempts) {
                pause();
            }
        }
        throw new RemoteCallException(last.getMessage() + " (" + attempts + " tentatives)", last);
    }

    private static EmergencyBooking toBooking(Map<String, Object> response) {
        if (response == null || !(response.get("id") instanceof Number id)) {
            throw new RemoteCallException("Réponse REST inattendue", null);
        }
        String doctor = null;
        String start = null;
        if (response.get("creneau") instanceof Map<?, ?> slot) {
            doctor = String.valueOf(slot.get("medecinNom"));
            start = String.valueOf(slot.get("debut"));
        }
        return new EmergencyBooking(id.longValue(), doctor, start);
    }

    private static boolean connectFailure(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof ConnectException || t instanceof HttpConnectTimeoutException) {
                return true;
            }
        }
        return false;
    }

    private void pause() {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RemoteCallException("Interrompu pendant une nouvelle tentative", e);
        }
    }
}