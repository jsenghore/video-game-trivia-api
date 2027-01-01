package com.example.videogametriviaapi;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The JSON body for adding or updating a fact. */
public record FactRequest(
        @NotBlank @Size(max = 1000) String fact,
        @NotBlank @Size(max = 50) String category) {
}
