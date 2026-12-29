package com.example.candidature.client;

import com.example.candidature.dto.Candidate;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// name = nom du service dans Eureka
@FeignClient(name = "candidat")
public interface CandidatClient {

    // chemin exact du contrôleur de candidat
    @GetMapping("/candidat/{id}")
    Candidate findById(@PathVariable("id") Long id);
}
