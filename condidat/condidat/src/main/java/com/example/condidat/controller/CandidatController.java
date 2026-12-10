package com.example.condidat.controller;

import com.example.condidat.model.Candidat;
import com.example.condidat.repository.CandidatRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/candidat")
@Tag(name = "Candidat", description = "Gestion des candidats")
public class CandidatController {

    private final CandidatRepository repository;
    private final int port;

    public CandidatController(CandidatRepository repository, @Value("${server.port}") int port) {
        this.repository = repository;
        this.port = port;
    }

    @Operation(summary = "Lister les candidats")
    @PreAuthorize("hasAnyRole('user', 'admin')")
    @GetMapping
    public List<Candidat> findAll() {
        return repository.findAll();
    }

    @PreAuthorize("hasAnyRole('user', 'admin')")
    @Operation(summary = "Port de l'instance qui répond (observer le load balancing de la Gateway)")
    @GetMapping("/instance")
    public Map<String, Object> instance() {
        return Map.of("service", "candidat", "port", port);
    }

    @Operation(summary = "Récupérer un candidat par ID")
    @PreAuthorize("hasAnyRole('user', 'admin')")
    @ApiResponse(responseCode = "200", description = "Candidat trouvé")
    @ApiResponse(responseCode = "404", description = "Candidat introuvable")
    @GetMapping("/{id}")
    public Candidat findById(@PathVariable Long id) {
        return repository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidat introuvable"));
    }

    @Operation(summary = "Créer un candidat")
    @PreAuthorize("hasRole('admin')")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public Candidat create(@RequestBody Candidat candidat) {
        candidat.setId(null);
        return repository.save(candidat);
    }
}
