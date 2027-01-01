package com.example.videogametriviaapi;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The JSON body for adding or updating a question. */
public record QuestionRequest(
        @NotBlank @Size(max = 500) String question,
        @NotBlank @Size(max = 200) String correctAnswer,
        @NotBlank @Size(max = 50) String category) {
}
