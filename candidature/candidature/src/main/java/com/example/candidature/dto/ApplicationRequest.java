package com.example.candidature.dto;

import java.time.LocalDate;

/** Corps du POST : postuler à un job. applicationDate est facultative (date du jour par défaut). */
public record ApplicationRequest(Long candidateId, Long jobId, String motivation, LocalDate applicationDate) {
}
