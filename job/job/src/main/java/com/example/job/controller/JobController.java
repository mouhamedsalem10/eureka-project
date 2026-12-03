package com.example.job.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/jobs")
@Tag(name = "Job", description = "Gestion des offres d'emploi")
public class JobController {

    public record Job(Long id, String titre, String entreprise, String ville) {
    }

    private static final List<Job> JOBS = List.of(
            new Job(1L, "Développeur Java", "Esprit Tech", "Tunis"),
            new Job(2L, "Ingénieur DevOps", "CloudCorp", "Sousse"),
            new Job(3L, "Data Analyst", "DataLab", "Sfax"));

    private final int port;

    public JobController(@Value("${server.port}") int port) {
        this.port = port;
    }

    @Operation(summary = "Lister les offres")
    @GetMapping
    public List<Job> findAll() {
        return JOBS;
    }

    @Operation(summary = "Port de l'instance qui répond")
    @GetMapping("/instance")
    public Map<String, Object> instance() {
        return Map.of("service", "job", "port", port);
    }

    @Operation(summary = "Récupérer une offre par ID")
    @ApiResponse(responseCode = "200", description = "Offre trouvée")
    @ApiResponse(responseCode = "404", description = "Offre introuvable")
    @GetMapping("/{id}")
    public Job findById(@PathVariable Long id) {
        return JOBS.stream().filter(j -> j.id().equals(id)).findFirst().orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable"));
    }
}
