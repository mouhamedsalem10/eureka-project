package com.example.candidature.service;

import com.example.candidature.client.CandidatClient;
import com.example.candidature.client.JobClient;
import com.example.candidature.dto.ApplicationDetails;
import com.example.candidature.dto.ApplicationRequest;
import com.example.candidature.dto.ApplicationUpdate;
import com.example.candidature.dto.Candidate;
import com.example.candidature.dto.JobDto;
import com.example.candidature.model.Application;
import com.example.candidature.repository.ApplicationRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ApplicationService {

    private final ApplicationRepository repository;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public ApplicationService(ApplicationRepository repository, CandidatClient candidatClient,
                              JobClient jobClient) {
        this.repository = repository;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    public List<Application> findAll(Long candidateId, Long jobId) {
        if (candidateId != null && jobId != null) {
            return repository.findByCandidateIdAndJobId(candidateId, jobId);
        }
        if (candidateId != null) {
            return repository.findByCandidateId(candidateId);
        }
        if (jobId != null) {
            return repository.findByJobId(jobId);
        }
        return repository.findAll();
    }

    /** Une candidature enrichie : 2 appels Feign (candidat puis job). */
    public ApplicationDetails findDetails(Long id) {
        Application application = findOrThrow(id);
        // FeignException.NotFound (404) est converti en 404 par RestExceptionHandler
        Candidate candidate = candidatClient.findById(application.getCandidateId());
        JobDto job = jobClient.findById(application.getJobId());
        return new ApplicationDetails(application.getId(), application.getMotivation(),
                application.getApplicationDate(), candidate, job);
    }

    public Application create(ApplicationRequest request) {
        if (request.candidateId() == null || request.jobId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "candidateId et jobId sont obligatoires");
        }
        requireMotivation(request.motivation());
        // Règle 5 : la date ne peut pas être dans le futur (date du jour par défaut)
        LocalDate date = request.applicationDate() != null ? request.applicationDate() : LocalDate.now();
        requireNotFuture(date);

        // Règle 1 : le candidat doit exister (404 si CANDIDAT répond 404)
        candidatClient.findById(request.candidateId());

        // Règles 2 et 3 : le job doit exister (404) et être disponible (409)
        JobDto job = jobClient.findById(request.jobId());
        if (!job.available()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce job n'est plus disponible");
        }

        // Règle 4 : une seule candidature par couple (candidat, job)
        if (repository.existsByCandidateIdAndJobId(request.candidateId(), request.jobId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce candidat a déjà postulé à ce job");
        }

        return repository.save(new Application(request.candidateId(), request.jobId(),
                request.motivation().trim(), date));
    }

    public Application update(Long id, ApplicationUpdate update) {
        Application application = findOrThrow(id);
        if (update.motivation() != null) {
            requireMotivation(update.motivation());
            application.setMotivation(update.motivation().trim());
        }
        if (update.applicationDate() != null) {
            requireNotFuture(update.applicationDate());
            application.setApplicationDate(update.applicationDate());
        }
        return repository.save(application);
    }

    public void delete(Long id) {
        repository.delete(findOrThrow(id));
    }

    private Application findOrThrow(Long id) {
        return repository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Candidature introuvable"));
    }

    private void requireMotivation(String motivation) {
        if (motivation == null || motivation.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La motivation est obligatoire");
        }
    }

    private void requireNotFuture(LocalDate date) {
        if (date.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La date de candidature ne peut pas être dans le futur");
        }
    }
}
