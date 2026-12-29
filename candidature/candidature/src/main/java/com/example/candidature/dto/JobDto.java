package com.example.candidature.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Offre renvoyée par GET /jobs/{id} (microservice JOB). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record JobDto(Long id, String titre, String entreprise, String ville, boolean available) {
}
