package tn.smarthealth.orchestrator.client;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class DashboardClient {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() { };
    private static final String MUTATION = "mutation($input: FicheInterventionInput!) "
            + "{ creerFicheIntervention(input: $input) { id statut } }";

    private final RestClient client;

    public DashboardClient(@Value("${services.graphql-url}") String url,
                           @Value("${orchestrator.graphql-timeout-ms}") int timeoutMs) {
        this.client = RestClients.create(url, timeoutMs);
    }

    /** Creates the intervention sheet and returns its id. */
    public String createSheet(String patientId, String alertRef, String summary) {
        Map<String, Object> payload = Map.of(
                "query", MUTATION,
                "variables", Map.of("input", Map.of(
                        "patientId", patientId, "alerteRef", alertRef, "resume", summary)));
        Map<String, Object> response;
        try {
            response = client.post().uri("/graphql").contentType(MediaType.APPLICATION_JSON)
                    .body(payload).retrieve().body(MAP);
        } catch (RestClientResponseException e) {
            throw new RemoteCallException("GraphQL : HTTP " + e.getStatusCode().value() + " "
                    + RestClients.shorten(e.getResponseBodyAsString(), 150), e);
        } catch (ResourceAccessException e) {
            throw new RemoteCallException("GraphQL injoignable : " + RestClients.rootMessage(e), e);
        }
        if (response == null || response.get("errors") != null) {
            throw new RemoteCallException("GraphQL : " + RestClients.shorten(String.valueOf(response), 200), null);
        }
        if (response.get("data") instanceof Map<?, ?> data
                && data.get("creerFicheIntervention") instanceof Map<?, ?> sheet) {
            return String.valueOf(sheet.get("id"));
        }
        throw new RemoteCallException("Réponse GraphQL inattendue", null);
    }
}