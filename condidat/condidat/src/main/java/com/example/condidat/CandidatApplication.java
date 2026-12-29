package com.example.condidat;

import com.example.condidat.model.Candidat;
import com.example.condidat.repository.CandidatRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableDiscoveryClient
public class CandidatApplication {

    public static void main(String[] args) {
        SpringApplication.run(CandidatApplication.class, args);
    }

    /** Données de démonstration (H2 en mémoire : chaque instance a les siennes). */
    @Bean
    CommandLineRunner seed(CandidatRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.save(new Candidat("Ben Ali", "Sami", "sami.benali@example.com"));
                repository.save(new Candidat("Trabelsi", "Lina", "lina.trabelsi@example.com"));
                repository.save(new Candidat("Gharbi", "Omar", "omar.gharbi@example.com"));
            }
        };
    }
}
