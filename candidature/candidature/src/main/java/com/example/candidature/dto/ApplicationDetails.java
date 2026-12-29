package com.example.candidature.dto;

import java.time.LocalDate;

/** Candidature enrichie avec le candidat et le job (2 appels Feign). */
public record ApplicationDetails(Long id, String motivation, LocalDate applicationDate,
                                 Candidate candidate, JobDto job) {
}
