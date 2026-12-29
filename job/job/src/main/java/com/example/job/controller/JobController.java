package com.example.job.controller;

import com.example.job.producer.JobProducer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/jobs")
@Tag(name = "Job", description = "Gestion des offres d'emploi")
public class JobController {

    /**
     * available : une offre fermée (false) n'accepte plus de candidatures (règle 3 de l'atelier 3).
     * Absent dans le JSON d'un POST, il vaut true.
     */
    public record Job(Long id, String titre, String entreprise, String ville, Boolean available) {
    }

    private static final List<Job> JOBS = new CopyOnWriteArrayList<>(List.of(
            new Job(1L, "Développeur Java", "Esprit Tech", "Tunis", true),
            new Job(2L, "Ingénieur DevOps", "CloudCorp", "Sousse", true),
            new Job(3L, "Data Analyst", "DataLab", "Sfax", true)));

    private static final AtomicLong SEQ = new AtomicLong(3);

    private final int port;
    private final JobProducer jobProducer;

    public JobController(@Value("${server.port}") int port, JobProducer jobProducer) {
        this.port = port;
        this.jobProducer = jobProducer;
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

    @Operation(summary = "Ouvrir ou fermer une offre (available=true|false)")
    @ApiResponse(responseCode = "200", description = "Disponibilité mise à jour")
    @ApiResponse(responseCode = "404", description = "Offre introuvable")
    @PatchMapping("/{id}/availability")
    public Job updateAvailability(@PathVariable Long id, @RequestParam boolean available) {
        for (int i = 0; i < JOBS.size(); i++) {
            Job job = JOBS.get(i);
            if (job.id().equals(id)) {
                Job updated = new Job(job.id(), job.titre(), job.entreprise(), job.ville(), available);
                JOBS.set(i, updated);
                return updated;
            }
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Offre introuvable");
    }

    @Operation(summary = "Créer une offre et notifier les candidats via RabbitMQ")
    @ApiResponse(responseCode = "201", description = "Offre créée")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public Job create(@RequestBody Job request) {
        // 1. Sauvegarde (en mémoire) ; une nouvelle offre est disponible par défaut
        boolean available = request.available() == null || request.available();
        Job saved = new Job(SEQ.incrementAndGet(), request.titre(),
                request.entreprise(), request.ville(), available);
        JOBS.add(saved);

        // 2. Message simple
        String message = "Nouvelle offre disponible : " + saved.titre();

        // 3. Publication dans RabbitMQ
        jobProducer.envoyerNotification(message);

        // 4. Réponse REST
        return saved;
    }
}
