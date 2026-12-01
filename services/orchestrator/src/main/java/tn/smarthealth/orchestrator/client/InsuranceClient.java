package tn.smarthealth.orchestrator.client;

import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

@Component
public class InsuranceClient {

    private static final String NS = "http://smarthealth.tn/insurance";
    private static final MediaType XML = new MediaType("text", "xml", StandardCharsets.UTF_8);

    public record InsuranceResult(boolean open, String status, int rate, String reason) {
    }

    private final RestClient client;

    public InsuranceClient(@Value("${services.soap-url}") String url,
                           @Value("${orchestrator.soap-timeout-ms}") int timeoutMs) {
        this.client = RestClients.create(url, timeoutMs);
    }

    public InsuranceResult check(String patientId) {
        String request = "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:ins=\""
                + NS + "\"><soapenv:Body><ins:verifierDroitsCNAMRequest><ins:patientId>" + escape(patientId)
                + "</ins:patientId><ins:typePrestation>CONSULTATION</ins:typePrestation>"
                + "</ins:verifierDroitsCNAMRequest></soapenv:Body></soapenv:Envelope>";
        String response;
        try {
            response = client.post().uri("/ws").contentType(XML).body(request).retrieve().body(String.class);
        } catch (RestClientResponseException e) {
            // A SOAP Fault comes back as HTTP 500 with the Fault in the body
            String fault = faultCode(e.getResponseBodyAsString());
            if ("PATIENT_INCONNU".equals(fault)) {
                throw new PatientUnknownException("Patient inconnu de l'assurance : " + patientId);
            }
            throw new RemoteCallException("SOAP : HTTP " + e.getStatusCode().value()
                    + (fault != null ? " " + fault : ""), e);
        } catch (ResourceAccessException e) {
            throw new RemoteCallException("SOAP injoignable : " + RestClients.rootMessage(e), e);
        }
        try {
            Document doc = parse(response);
            return new InsuranceResult(
                    Boolean.parseBoolean(text(doc, "droitsOuverts")),
                    text(doc, "statutDroits"),
                    new BigDecimal(text(doc, "tauxRemboursement")).intValue(),
                    text(doc, "motif"));
        } catch (IOException | SAXException | ParserConfigurationException | RuntimeException e) {
            throw new RemoteCallException("Réponse SOAP illisible", e);
        }
    }

    private static Document parse(String xml) throws IOException, SAXException, ParserConfigurationException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    private static String text(Document doc, String localName) {
        NodeList nodes = doc.getElementsByTagNameNS(NS, localName);
        return nodes.getLength() == 0 ? null : nodes.item(0).getTextContent();
    }

    private static String faultCode(String body) {
        try {
            NodeList nodes = parse(body).getElementsByTagName("faultcode");
            if (nodes.getLength() == 0) {
                return null;
            }
            String code = nodes.item(0).getTextContent().trim();
            return code.substring(code.lastIndexOf(':') + 1);
        } catch (Exception e) {
            return null;
        }
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}