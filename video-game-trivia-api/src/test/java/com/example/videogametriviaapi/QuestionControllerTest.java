package com.example.videogametriviaapi;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * Tests the question endpoints on their own, with the database layer faked out.
 * No Firestore, emulator or Docker needed.
 */
class QuestionControllerTest {

    private static final Question TETRIS = new Question(
            "q1", "Who created Tetris?", "Alexey Pajitnov",
            List.of("Shigeru Miyamoto", "Gabe Newell", "Hideo Kojima"),
            "puzzle", Instant.parse("2026-01-01T12:00:00Z"));
    private static final Question PACMAN = new Question(
            "q2", "Which ghost is red in Pac-Man?", "Blinky",
            List.of("Pinky", "Inky", "Clyde"),
            "arcade", Instant.parse("2026-01-02T12:00:00Z"));

    private final QuestionDao dao = mock(QuestionDao.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new QuestionController(dao)).build();

    // ---------- GET list ----------

    @Test
    void listReturnsEverythingIncludingWrongAnswers() throws Exception {
        when(dao.list()).thenReturn(List.of(TETRIS));

        mvc.perform(get("/trivia/questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("q1"))
                .andExpect(jsonPath("$[0].correctAnswer").value("Alexey Pajitnov"))
                .andExpect(jsonPath("$[0].wrongAnswers.length()").value(3))
                .andExpect(jsonPath("$[0].wrongAnswers[0]").value("Shigeru Miyamoto"))
                .andExpect(jsonPath("$[0].creationDate").exists());
    }

    @Test
    void listCanFilterByCategory() throws Exception {
        when(dao.list("puzzle")).thenReturn(List.of(TETRIS));

        mvc.perform(get("/trivia/questions").param("category", "puzzle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("puzzle"));

        verify(dao).list("puzzle");
    }

    @Test
    void listTreatsABlankCategoryAsNoFilter() throws Exception {
        when(dao.list()).thenReturn(List.of());

        mvc.perform(get("/trivia/questions").param("category", "")).andExpect(status().isOk());

        verify(dao).list();
    }

    @Test
    void listReturnsAnEmptyListWhenThereIsNothing() throws Exception {
        when(dao.list()).thenReturn(List.of());

        mvc.perform(get("/trivia/questions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ---------- GET quiz ----------

    @Test
    void quizReturnsShuffledChoicesWithTheCorrectAnswerMixedIn() throws Exception {
        when(dao.randomQuiz(5)).thenReturn(List.of(TETRIS, PACMAN));

        mvc.perform(get("/trivia/questions/quiz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("q1"))
                .andExpect(jsonPath("$[0].question").value("Who created Tetris?"))
                .andExpect(jsonPath("$[0].category").value("puzzle"))
                .andExpect(jsonPath("$[0].correctAnswer").value("Alexey Pajitnov"))
                .andExpect(jsonPath("$[0].choices.length()").value(4))
                .andExpect(jsonPath("$[0].choices[?(@ == 'Alexey Pajitnov')]").exists())
                .andExpect(jsonPath("$[0].choices[?(@ == 'Gabe Newell')]").exists())
                .andExpect(jsonPath("$[0].wrongAnswers").doesNotExist());
    }

    @Test
    void quizRespectsTheCountParameter() throws Exception {
        when(dao.randomQuiz(3)).thenReturn(List.of(TETRIS));

        mvc.perform(get("/trivia/questions/quiz").param("count", "3")).andExpect(status().isOk());

        verify(dao).randomQuiz(3);
    }

    @Test
    void quizCapsTheCountAtTwenty() throws Exception {
        when(dao.randomQuiz(20)).thenReturn(List.of());

        mvc.perform(get("/trivia/questions/quiz").param("count", "500")).andExpect(status().isOk());

        verify(dao).randomQuiz(20);
    }

    @Test
    void quizRaisesACountBelowOneToOne() throws Exception {
        when(dao.randomQuiz(1)).thenReturn(List.of());

        mvc.perform(get("/trivia/questions/quiz").param("count", "0")).andExpect(status().isOk());

        verify(dao).randomQuiz(1);
    }

    @Test
    void quizRejectsANonNumericCount() throws Exception {
        mvc.perform(get("/trivia/questions/quiz").param("count", "lots")).andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void quizReturnsAnEmptyListWhenThereAreNoQuestions() throws Exception {
        when(dao.randomQuiz(5)).thenReturn(List.of());

        mvc.perform(get("/trivia/questions/quiz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void quizInCategoryPassesTheCategoryAlong() throws Exception {
        when(dao.randomQuiz("puzzle", 5)).thenReturn(List.of(TETRIS));

        mvc.perform(get("/trivia/questions/quiz/puzzle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("puzzle"))
                .andExpect(jsonPath("$[0].choices.length()").value(4));

        verify(dao).randomQuiz("puzzle", 5);
    }

    @Test
    void quizInCategoryReturnsAnEmptyListForAnEmptyCategory() throws Exception {
        when(dao.randomQuiz("nothing", 5)).thenReturn(List.of());

        mvc.perform(get("/trivia/questions/quiz/nothing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ---------- GET by id ----------

    @Test
    void getByIdReturnsTheQuestion() throws Exception {
        when(dao.find("q1")).thenReturn(Optional.of(TETRIS));

        mvc.perform(get("/trivia/questions/q1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("q1"))
                .andExpect(jsonPath("$.wrongAnswers.length()").value(3));
    }

    @Test
    void getByIdReturns404ForUnknownId() throws Exception {
        when(dao.find("nope")).thenReturn(Optional.empty());

        mvc.perform(get("/trivia/questions/nope")).andExpect(status().isNotFound());
    }

    // ---------- POST ----------

    @Test
    void postCreatesAQuestionAndReturns201WithLocation() throws Exception {
        when(dao.add(any(QuestionRequest.class))).thenReturn(TETRIS);

        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"question": "Who created Tetris?", "correctAnswer": "Alexey Pajitnov", "category": "Puzzle"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/trivia/questions/q1"))
                .andExpect(jsonPath("$.id").value("q1"));

        verify(dao).add(new QuestionRequest("Who created Tetris?", "Alexey Pajitnov", "Puzzle", null));
    }

    @Test
    void postAcceptsThreeWrongAnswers() throws Exception {
        when(dao.add(any(QuestionRequest.class))).thenReturn(TETRIS);

        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"question": "Who created Tetris?", "correctAnswer": "Alexey Pajitnov", "category": "puzzle",
                                 "wrongAnswers": ["Shigeru Miyamoto", "Gabe Newell", "Hideo Kojima"]}
                                """))
                .andExpect(status().isCreated());

        verify(dao).add(new QuestionRequest("Who created Tetris?", "Alexey Pajitnov", "puzzle",
                List.of("Shigeru Miyamoto", "Gabe Newell", "Hideo Kojima")));
    }

    @Test
    void postAcceptsAnEmptyWrongAnswersList() throws Exception {
        when(dao.add(any(QuestionRequest.class))).thenReturn(TETRIS);

        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Q?\", \"correctAnswer\": \"A\", \"category\": \"rpg\", \"wrongAnswers\": []}"))
                .andExpect(status().isCreated());
    }

    @Test
    void postRejectsTwoWrongAnswers() throws Exception {
        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Q?\", \"correctAnswer\": \"A\", \"category\": \"rpg\", \"wrongAnswers\": [\"B\", \"C\"]}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsFourWrongAnswers() throws Exception {
        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Q?\", \"correctAnswer\": \"A\", \"category\": \"rpg\", \"wrongAnswers\": [\"B\", \"C\", \"D\", \"E\"]}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsDuplicateWrongAnswers() throws Exception {
        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Q?\", \"correctAnswer\": \"A\", \"category\": \"rpg\", \"wrongAnswers\": [\"B\", \"b\", \"C\"]}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsAWrongAnswerThatEqualsTheCorrectAnswer() throws Exception {
        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Q?\", \"correctAnswer\": \"Blinky\", \"category\": \"rpg\", \"wrongAnswers\": [\"blinky\", \"C\", \"D\"]}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsABlankWrongAnswer() throws Exception {
        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Q?\", \"correctAnswer\": \"A\", \"category\": \"rpg\", \"wrongAnswers\": [\"B\", \"\", \"D\"]}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsABlankQuestion() throws Exception {
        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \" \", \"correctAnswer\": \"A\", \"category\": \"rpg\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsAMissingAnswer() throws Exception {
        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Who?\", \"category\": \"rpg\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsAMissingCategory() throws Exception {
        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Who?\", \"correctAnswer\": \"Me\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsATooLongQuestion() throws Exception {
        String tooLong = "x".repeat(501);

        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"" + tooLong + "\", \"correctAnswer\": \"A\", \"category\": \"rpg\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsMalformedJson() throws Exception {
        mvc.perform(post("/trivia/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("this is not json"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    // ---------- PUT ----------

    @Test
    void putUpdatesAnExistingQuestion() throws Exception {
        when(dao.update(eq("q1"), any(QuestionRequest.class))).thenReturn(Optional.of(TETRIS));

        mvc.perform(put("/trivia/questions/q1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Who created Tetris?\", \"correctAnswer\": \"Alexey Pajitnov\", \"category\": \"puzzle\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("q1"));

        // Leaving wrongAnswers out means "keep the existing ones".
        verify(dao).update("q1", new QuestionRequest("Who created Tetris?", "Alexey Pajitnov", "puzzle", null));
    }

    @Test
    void putCanSetWrongAnswers() throws Exception {
        when(dao.update(eq("q1"), any(QuestionRequest.class))).thenReturn(Optional.of(TETRIS));

        mvc.perform(put("/trivia/questions/q1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Q?\", \"correctAnswer\": \"A\", \"category\": \"rpg\", \"wrongAnswers\": [\"B\", \"C\", \"D\"]}"))
                .andExpect(status().isOk());

        verify(dao).update("q1", new QuestionRequest("Q?", "A", "rpg", List.of("B", "C", "D")));
    }

    @Test
    void putRejectsTwoWrongAnswers() throws Exception {
        mvc.perform(put("/trivia/questions/q1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Q?\", \"correctAnswer\": \"A\", \"category\": \"rpg\", \"wrongAnswers\": [\"B\", \"C\"]}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void putReturns404ForUnknownId() throws Exception {
        when(dao.update(eq("nope"), any(QuestionRequest.class))).thenReturn(Optional.empty());

        mvc.perform(put("/trivia/questions/nope")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"Q?\", \"correctAnswer\": \"A\", \"category\": \"rpg\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void putRejectsInvalidBody() throws Exception {
        mvc.perform(put("/trivia/questions/q1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\": \"\", \"correctAnswer\": \"A\", \"category\": \"rpg\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    // ---------- DELETE ----------

    @Test
    void deleteReturns204WhenTheQuestionExisted() throws Exception {
        when(dao.delete("q1")).thenReturn(true);

        mvc.perform(delete("/trivia/questions/q1")).andExpect(status().isNoContent());
    }

    @Test
    void deleteReturns404ForUnknownId() throws Exception {
        when(dao.delete("nope")).thenReturn(false);

        mvc.perform(delete("/trivia/questions/nope")).andExpect(status().isNotFound());
    }
}
