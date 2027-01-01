package com.example.videogametriviaapi;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The JSON body for adding or updating a question.
 *
 * wrongAnswers is optional. When given, it must be empty or hold exactly 3 different answers.
 * When adding, leaving it out means "no wrong answers yet". When updating, leaving it out
 * keeps the existing ones, and an empty list clears them.
 */
public record QuestionRequest(
        @NotBlank @Size(max = 500) String question,
        @NotBlank @Size(max = 200) String correctAnswer,
        @NotBlank @Size(max = 50) String category,
        List<String> wrongAnswers) {

    public static final int WRONG_ANSWER_COUNT = 3;
    private static final int MAX_ANSWER_LENGTH = 200;

    /** The wrong answers with surrounding spaces removed, or null if the request left the field out. */
    public List<String> cleanedWrongAnswers() {
        if (wrongAnswers == null) {
            return null;
        }
        return wrongAnswers.stream().map(answer -> answer == null ? "" : answer.strip()).toList();
    }

    /** Returns a message describing what is wrong with the wrong answers, or null if they are fine. */
    public String wrongAnswersProblem() {
        List<String> wrong = cleanedWrongAnswers();
        if (wrong == null || wrong.isEmpty()) {
            return null;
        }
        if (wrong.size() != WRONG_ANSWER_COUNT) {
            return "wrongAnswers must be empty or contain exactly " + WRONG_ANSWER_COUNT + " answers";
        }
        Set<String> seen = new HashSet<>();
        seen.add(correctAnswer.strip().toLowerCase(Locale.ROOT));
        for (String answer : wrong) {
            if (answer.isBlank()) {
                return "wrongAnswers must not contain blank answers";
            }
            if (answer.length() > MAX_ANSWER_LENGTH) {
                return "each wrong answer can be at most " + MAX_ANSWER_LENGTH + " characters";
            }
            if (!seen.add(answer.toLowerCase(Locale.ROOT))) {
                return "wrongAnswers must be different from each other and from the correct answer";
            }
        }
        return null;
    }
}
