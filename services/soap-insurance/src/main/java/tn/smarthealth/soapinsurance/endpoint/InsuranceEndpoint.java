package tn.smarthealth.soapinsurance.endpoint;

import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import tn.smarthealth.soapinsurance.service.InsuranceService;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.ComparerGarantiesRequest;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.ComparerGarantiesResponse;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.ConsulterHistoriqueRequest;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.ConsulterHistoriqueResponse;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.EmettreFeuilleDeSoinsRequest;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.EmettreFeuilleDeSoinsResponse;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.VerifierDroitsCNAMRequest;
import tn.smarthealth.soapinsurance.ws.InsuranceMessages.VerifierDroitsCNAMResponse;

@Endpoint
public class InsuranceEndpoint {

    private static final String NS = "http://smarthealth.tn/insurance";

    private final InsuranceService service;

    public InsuranceEndpoint(InsuranceService service) {
        this.service = service;
    }

    @PayloadRoot(namespace = NS, localPart = "verifierDroitsCNAMRequest")
    @ResponsePayload
    public VerifierDroitsCNAMResponse verifierDroitsCNAM(@RequestPayload VerifierDroitsCNAMRequest request) {
        return service.verifierDroits(request.patientId, request.typePrestation);
    }

    @PayloadRoot(namespace = NS, localPart = "emettreFeuilleDeSoinsRequest")
    @ResponsePayload
    public EmettreFeuilleDeSoinsResponse emettreFeuilleDeSoins(@RequestPayload EmettreFeuilleDeSoinsRequest request) {
        return service.emettreFeuille(request);
    }

    @PayloadRoot(namespace = NS, localPart = "consulterHistoriqueRequest")
    @ResponsePayload
    public ConsulterHistoriqueResponse consulterHistorique(@RequestPayload ConsulterHistoriqueRequest request) {
        return service.consulterHistorique(request);
    }

    @PayloadRoot(namespace = NS, localPart = "comparerGarantiesRequest")
    @ResponsePayload
    public ComparerGarantiesResponse comparerGaranties(@RequestPayload ComparerGarantiesRequest request) {
        return service.comparerGaranties(request.patientIdA, request.patientIdB);
    }
}