package com.example.candidature.exception;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Transforme les erreurs de la communication distante en réponses HTTP de candidature :
 * 404 (candidat/job introuvable), 503 (service arrêté ou absent d'Eureka), 502 (JSON illisible).
 */
@RestControllerAdvice
public class RestExceptionHandler {

    /** Candidat ou job introuvable : le service distant a répondu 404. */
    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, Object>> notFound(FeignException.NotFound e) {
        return body(HttpStatus.NOT_FOUND, "Candidat ou job introuvable");
    }

    /** Service arrêté : connexion refusée / délai dépassé. */
    @ExceptionHandler(RetryableException.class)
    public ResponseEntity<Map<String, Object>> unavailable(RetryableException e) {
        return body(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible");
    }

    /** Réponse JSON du service distant impossible à convertir en DTO. */
    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, Object>> badGateway(DecodeException e) {
        return body(HttpStatus.BAD_GATEWAY, "Réponse illisible du service distant");
    }

    /**
     * Autres erreurs Feign : 503 renvoyé par le LoadBalancer quand le service est absent
     * du registre Eureka ("Load balancer does not contain an instance..."), sinon 502.
     */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> feign(FeignException e) {
        if (e.status() == HttpStatus.SERVICE_UNAVAILABLE.value() || e.status() == -1) {
            return body(HttpStatus.SERVICE_UNAVAILABLE, "Service distant indisponible");
        }
        if (e.status() == 401 || e.status() == 403) {
            return body(HttpStatus.valueOf(e.status()), "Token absent, invalide ou sans le rôle requis");
        }
        return body(HttpStatus.BAD_GATEWAY, "Erreur du service distant (HTTP " + e.status() + ")");
    }

    /** Garde-fou de la contrainte d'unicité (candidateId, jobId) en cas de requêtes simultanées. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> conflict(DataIntegrityViolationException e) {
        return body(HttpStatus.CONFLICT, "Ce candidat a déjà postulé à ce job");
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String message) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("timestamp", Instant.now().toString());
        map.put("status", status.value());
        map.put("error", status.getReasonPhrase());
        map.put("message", message);
        return ResponseEntity.status(status).body(map);
    }
}
