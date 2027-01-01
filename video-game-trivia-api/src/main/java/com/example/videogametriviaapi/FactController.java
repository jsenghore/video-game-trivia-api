package com.example.videogametriviaapi;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/trivia/facts")
public class FactController {

    private final FactDao dao;

    public FactController(FactDao dao) {
        this.dao = dao;
    }

    /** All facts, newest first. Optional ?category=rpg to show only one category. */
    @GetMapping
    public List<Fact> list(@RequestParam(required = false) String category) {
        return category == null || category.isBlank() ? dao.list() : dao.list(category);
    }

    @GetMapping("/random")
    public Fact random() {
        return dao.random().orElseThrow(() -> notFound("There are no facts yet"));
    }

    @GetMapping("/random/{category}")
    public Fact randomInCategory(@PathVariable String category) {
        return dao.random(category)
                .orElseThrow(() -> notFound("No facts found in category '" + category + "'"));
    }

    @GetMapping("/{id}")
    public Fact get(@PathVariable String id) {
        return dao.find(id).orElseThrow(() -> notFound("Fact not found: " + id));
    }

    @PostMapping
    public ResponseEntity<Fact> add(@Valid @RequestBody FactRequest request) {
        Fact created = dao.add(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public Fact update(@PathVariable String id, @Valid @RequestBody FactRequest request) {
        return dao.update(id, request).orElseThrow(() -> notFound("Fact not found: " + id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        if (!dao.delete(id)) {
            throw notFound("Fact not found: " + id);
        }
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
