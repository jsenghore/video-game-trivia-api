package com.example.videogametriviaapi;

import java.time.Instant;

/** A trivia question as returned by the API. */
public record Question(String id, String question, String correctAnswer, String category, Instant creationDate) {
}
