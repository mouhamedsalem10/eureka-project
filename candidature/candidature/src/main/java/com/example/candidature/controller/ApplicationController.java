package com.example.candidature.controller;

import com.example.candidature.client.CandidatClient;
import com.example.candidature.dto.ApplicationDetails;
import com.example.candidature.dto.ApplicationRequest;
import com.example.candidature.dto.ApplicationUpdate;
import com.example.candidature.dto.Candidate;
import com.example.candidature.model.Application;
import com.example.candidature.service.ApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mic3/candidature")
@Tag(name = "Candidature", description = "Postuler à une offre (appels Feign vers candidat et job)")
public class ApplicationController {

    private final ApplicationService service;
    private final CandidatClient candidatClient;

    public ApplicationController(ApplicationService service, CandidatClient candidatClient) {
        this.service = service;
        this.candidatClient = candidatClient;
    }

    @Operation(summary = "Démonstration : récupérer un candidat via OpenFeign")
    @GetMapping("/candidat/{id}")
    public Candidate getCandidat(@PathVariable("id") Long id) {
        return candidatClient.findById(id);
    }

    @Operation(summary = "Lister les candidatures (filtres optionnels candidateId, jobId)")
    @GetMapping("/applications")
    public List<Application> findAll(@RequestParam(name = "candidateId", required = false) Long candidateId,
                                     @RequestParam(name = "jobId", required = false) Long jobId) {
        return service.findAll(candidateId, jobId);
    }

    @Operation(summary = "Une candidature enrichie avec le candidat et le job (2 appels Feign)")
    @GetMapping("/applications/{id}")
    public ApplicationDetails findById(@PathVariable("id") Long id) {
        return service.findDetails(id);
    }

    @Operation(summary = "Postuler à un job (règles 1 à 5)")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/applications")
    public Application create(@RequestBody ApplicationRequest request) {
        return service.create(request);
    }

    @Operation(summary = "Modifier la motivation ou la date")
    @PutMapping("/applications/{id}")
    public Application update(@PathVariable("id") Long id, @RequestBody ApplicationUpdate update) {
        return service.update(id, update);
    }

    @Operation(summary = "Retirer une candidature")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/applications/{id}")
    public void delete(@PathVariable("id") Long id) {
        service.delete(id);
    }
}
