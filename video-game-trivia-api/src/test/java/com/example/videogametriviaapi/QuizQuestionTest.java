package com.example.videogametriviaapi;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tests how a question is turned into shuffled quiz choices. No Spring, no database. */
class QuizQuestionTest {

    private final Question question = new Question("q1", "Who created Tetris?", "Alexey Pajitnov",
            List.of("Shigeru Miyamoto", "Toru Iwatani", "Tomohiro Nishikado"), "puzzle",
            Instant.parse("2026-01-01T12:00:00Z"));

    @Test
    void choicesHoldTheCorrectAnswerAndAllThreeWrongOnes() {
        QuizQuestion quiz = QuizQuestion.from(question);

        assertThat(quiz.id()).isEqualTo("q1");
        assertThat(quiz.question()).isEqualTo("Who created Tetris?");
        assertThat(quiz.category()).isEqualTo("puzzle");
        assertThat(quiz.correctAnswer()).isEqualTo("Alexey Pajitnov");
        assertThat(quiz.choices()).containsExactlyInAnyOrder(
                "Alexey Pajitnov", "Shigeru Miyamoto", "Toru Iwatani", "Tomohiro Nishikado");
    }

    @Test
    void theCorrectAnswerDoesNotAlwaysLandInTheSamePlace() {
        Set<Integer> positions = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            positions.add(QuizQuestion.from(question).choices().indexOf("Alexey Pajitnov"));
        }

        // With 4 slots and 200 tries, landing in only one slot is astronomically unlikely.
        assertThat(positions.size()).isGreaterThan(1);
    }

    @Test
    void theOriginalQuestionIsNotChanged() {
        QuizQuestion.from(question);

        assertThat(question.wrongAnswers()).containsExactly("Shigeru Miyamoto", "Toru Iwatani", "Tomohiro Nishikado");
    }
}
