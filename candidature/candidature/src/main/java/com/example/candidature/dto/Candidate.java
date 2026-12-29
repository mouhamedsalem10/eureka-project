package com.example.candidature.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Candidat renvoyé par GET /candidat/{id} (microservice CANDIDAT). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Candidate(Long id, String nom, String prenom, String email) {
}
