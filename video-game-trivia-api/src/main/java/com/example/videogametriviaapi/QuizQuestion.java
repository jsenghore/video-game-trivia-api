package com.example.videogametriviaapi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A question as it appears in a quiz: the correct answer and the wrong answers are
 * shuffled together into "choices". The correct answer is included too, so the
 * app showing the quiz can check the player's pick.
 */
public record QuizQuestion(String id, String question, String category, List<String> choices, String correctAnswer) {

    static QuizQuestion from(Question question) {
        List<String> choices = new ArrayList<>(question.wrongAnswers());
        choices.add(question.correctAnswer());
        Collections.shuffle(choices);
        return new QuizQuestion(question.id(), question.question(), question.category(),
                List.copyOf(choices), question.correctAnswer());
    }
}
