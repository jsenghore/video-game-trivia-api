package com.example.videogametriviaapi;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests the rules for wrong answers. No Spring, no database. */
class QuestionRequestTest {

    private static QuestionRequest withWrongAnswers(List<String> wrongAnswers) {
        return new QuestionRequest("Who created Tetris?", "Alexey Pajitnov", "puzzle", wrongAnswers);
    }

    @Test
    void leavingWrongAnswersOutIsFine() {
        assertThat(withWrongAnswers(null).wrongAnswersProblem()).isNull();
        assertThat(withWrongAnswers(null).cleanedWrongAnswers()).isNull();
    }

    @Test
    void anEmptyListIsFine() {
        assertThat(withWrongAnswers(List.of()).wrongAnswersProblem()).isNull();
    }

    @Test
    void exactlyThreeDifferentAnswersIsFine() {
        assertThat(withWrongAnswers(List.of("Miyamoto", "Iwatani", "Nishikado")).wrongAnswersProblem()).isNull();
    }

    @Test
    void surroundingSpacesAreRemoved() {
        assertThat(withWrongAnswers(List.of("  A ", "B  ", " C")).cleanedWrongAnswers())
                .containsExactly("A", "B", "C");
    }

    @Test
    void twoAnswersIsNotEnough() {
        assertThat(withWrongAnswers(List.of("A", "B")).wrongAnswersProblem()).contains("exactly 3");
    }

    @Test
    void fourAnswersIsTooMany() {
        assertThat(withWrongAnswers(List.of("A", "B", "C", "D")).wrongAnswersProblem()).contains("exactly 3");
    }

    @Test
    void blankAnswersAreRejected() {
        assertThat(withWrongAnswers(List.of("A", "  ", "C")).wrongAnswersProblem()).contains("blank");
        assertThat(withWrongAnswers(Arrays.asList("A", null, "C")).wrongAnswersProblem()).contains("blank");
    }

    @Test
    void duplicateWrongAnswersAreRejectedIgnoringCase() {
        assertThat(withWrongAnswers(List.of("Miyamoto", "miyamoto", "Iwatani")).wrongAnswersProblem())
                .contains("different");
    }

    @Test
    void aWrongAnswerThatMatchesTheCorrectAnswerIsRejectedIgnoringCase() {
        assertThat(withWrongAnswers(List.of("alexey pajitnov", "B", "C")).wrongAnswersProblem())
                .contains("different");
    }

    @Test
    void aTooLongWrongAnswerIsRejected() {
        assertThat(withWrongAnswers(List.of("x".repeat(201), "B", "C")).wrongAnswersProblem())
                .contains("200 characters");
    }
}
