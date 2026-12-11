package com.example.condidat;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/candidats")
public class CandidatController {

    public record Candidat(int id, String nom, String prenom, String email) {}

    private final List<Candidat> candidats = List.of(
        new Candidat(1, "Ben Ali", "Sami", "sami@example.com"),
        new Candidat(2, "Trabelsi", "Ines", "ines@example.com"),
        new Candidat(3, "Gharbi", "Yassine", "yassine@example.com")
    );

    @GetMapping
    public List<Candidat> getAll() {
        return candidats;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Candidat> getById(@PathVariable("id") int id) {
        return candidats.stream()
            .filter(c -> c.id() == id)
            .findFirst()
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
}
