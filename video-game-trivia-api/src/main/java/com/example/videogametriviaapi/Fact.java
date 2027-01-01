package com.example.videogametriviaapi;

import java.time.Instant;

/** A trivia fact as returned by the API. */
public record Fact(String id, String fact, String category, Instant creationDate) {
}
