package com.example.videogametriviaapi;

import java.time.Instant;
import java.util.List;

/**
 * A trivia question as returned by the list, get, add and update endpoints.
 * wrongAnswers is either empty (not multiple choice yet) or holds exactly 3 answers.
 */
public record Question(String id, String question, String correctAnswer, List<String> wrongAnswers,
                       String category, Instant creationDate) {
}
