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
@RequestMapping("/trivia/questions")
public class QuestionController {

    static final int MAX_QUIZ_SIZE = 20;

    private final QuestionDao dao;

    public QuestionController(QuestionDao dao) {
        this.dao = dao;
    }

    /** All questions, newest first. Optional ?category=rpg to show only one category. */
    @GetMapping
    public List<Question> list(@RequestParam(required = false) String category) {
        return category == null || category.isBlank() ? dao.list() : dao.list(category);
    }

    /** A quiz of random questions. Optional ?count=N (default 5, at most 20). Empty list if there are none. */
    @GetMapping("/quiz")
    public List<Question> quiz(@RequestParam(defaultValue = "5") int count) {
        return dao.randomQuiz(limit(count));
    }

    @GetMapping("/quiz/{category}")
    public List<Question> quizInCategory(@PathVariable String category,
                                         @RequestParam(defaultValue = "5") int count) {
        return dao.randomQuiz(category, limit(count));
    }

    @GetMapping("/{id}")
    public Question get(@PathVariable String id) {
        return dao.find(id).orElseThrow(() -> notFound("Question not found: " + id));
    }

    @PostMapping
    public ResponseEntity<Question> add(@Valid @RequestBody QuestionRequest request) {
        Question created = dao.add(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public Question update(@PathVariable String id, @Valid @RequestBody QuestionRequest request) {
        return dao.update(id, request).orElseThrow(() -> notFound("Question not found: " + id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        if (!dao.delete(id)) {
            throw notFound("Question not found: " + id);
        }
    }

    private static int limit(int count) {
        return Math.max(1, Math.min(count, MAX_QUIZ_SIZE));
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
