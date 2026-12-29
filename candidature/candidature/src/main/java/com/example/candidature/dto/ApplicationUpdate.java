package com.example.candidature.dto;

import java.time.LocalDate;

/** Corps du PUT : modifier la motivation et/ou la date (les champs absents restent inchangés). */
public record ApplicationUpdate(String motivation, LocalDate applicationDate) {
}
