package tn.smarthealth.restappointments.controller;

import java.net.URI;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.smarthealth.restappointments.dto.RendezVousDto;
import tn.smarthealth.restappointments.dto.RendezVousRequest;
import tn.smarthealth.restappointments.dto.RendezVousUpdateRequest;
import tn.smarthealth.restappointments.dto.UrgenceRequest;
import tn.smarthealth.restappointments.exception.ForbiddenException;
import tn.smarthealth.restappointments.service.RendezVousService;

@RestController
@RequestMapping("/rendez-vous")
public class RendezVousController {

    private final RendezVousService rendezVousService;

    public RendezVousController(RendezVousService rendezVousService) {
        this.rendezVousService = rendezVousService;
    }

    @PostMapping
    public ResponseEntity<RendezVousDto> reserver(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-Patient-Id", required = false) String userPatientId,
            @Valid @RequestBody RendezVousRequest request) {
        verifierAcces(role, userPatientId, request.patientId());
        return created(rendezVousService.reserver(request));
    }

    @PostMapping("/urgence")
    public ResponseEntity<RendezVousDto> urgence(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-Patient-Id", required = false) String userPatientId,
            @Valid @RequestBody UrgenceRequest request) {
        verifierAcces(role, userPatientId, request.patientId());
        return created(rendezVousService.urgence(request));
    }

    @GetMapping("/{id}")
    public RendezVousDto get(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-Patient-Id", required = false) String userPatientId,
            @PathVariable Integer id) {
        verifierProprietaire(role, userPatientId, id);
        return rendezVousService.get(id);
    }

    @PutMapping("/{id}")
    public RendezVousDto modifier(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-Patient-Id", required = false) String userPatientId,
            @PathVariable Integer id,
            @Valid @RequestBody RendezVousUpdateRequest request) {
        verifierProprietaire(role, userPatientId, id);
        return rendezVousService.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> annuler(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-Patient-Id", required = false) String userPatientId,
            @PathVariable Integer id) {
        verifierProprietaire(role, userPatientId, id);
        rendezVousService.annuler(id);
        return ResponseEntity.noContent().build();
    }

    // Un patient n'agit que sur ses propres rendez-vous
    private void verifierProprietaire(String role, String userPatientId, Integer rdvId) {
        if ("PATIENT".equals(role)) {
            verifierAcces(role, userPatientId, rendezVousService.patientDe(rdvId));
        }
    }

    private void verifierAcces(String role, String userPatientId, String cible) {
        if ("PATIENT".equals(role) && !cible.equals(userPatientId)) {
            throw new ForbiddenException("Access denied to another patient's appointment");
        }
    }

    private ResponseEntity<RendezVousDto> created(RendezVousDto dto) {
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/rendez-vous/{id}").buildAndExpand(dto.id()).toUri();
        return ResponseEntity.created(location).body(dto);
    }
}