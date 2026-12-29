package com.example.candidature.client;

import com.example.candidature.dto.JobDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "job")
public interface JobClient {

    // chemin exact du contrôleur de job
    @GetMapping("/jobs/{id}")
    JobDto findById(@PathVariable("id") Long id);
}
