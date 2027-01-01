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
 * Tests the REST endpoints on their own, with the database layer faked out.
 * No Firestore, emulator or Docker needed.
 */
class FactControllerTest {

    private static final Fact TETRIS = new Fact(
            "abc123", "Tetris was created in 1984 by Alexey Pajitnov.", "puzzle",
            Instant.parse("2026-01-01T12:00:00Z"));

    private final FactDao dao = mock(FactDao.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FactController(dao)).build();

    // ---------- GET random ----------

    @Test
    void randomReturnsAFact() throws Exception {
        when(dao.random()).thenReturn(Optional.of(TETRIS));

        mvc.perform(get("/trivia/facts/random"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("abc123"))
                .andExpect(jsonPath("$.fact").value(TETRIS.fact()))
                .andExpect(jsonPath("$.category").value("puzzle"))
                .andExpect(jsonPath("$.creationDate").exists());
    }

    @Test
    void randomReturns404WhenThereAreNoFacts() throws Exception {
        when(dao.random()).thenReturn(Optional.empty());

        mvc.perform(get("/trivia/facts/random")).andExpect(status().isNotFound());
    }

    @Test
    void randomInCategoryPassesTheCategoryAlong() throws Exception {
        when(dao.random("puzzle")).thenReturn(Optional.of(TETRIS));

        mvc.perform(get("/trivia/facts/random/puzzle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("puzzle"));
        verify(dao).random("puzzle");
    }

    @Test
    void randomInCategoryReturns404WhenCategoryIsEmpty() throws Exception {
        when(dao.random("nothing")).thenReturn(Optional.empty());

        mvc.perform(get("/trivia/facts/random/nothing")).andExpect(status().isNotFound());
    }

    // ---------- GET list ----------

    @Test
    void listReturnsEverything() throws Exception {
        when(dao.list()).thenReturn(List.of(TETRIS));

        mvc.perform(get("/trivia/facts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("abc123"));
    }

    @Test
    void listCanFilterByCategory() throws Exception {
        when(dao.list("puzzle")).thenReturn(List.of(TETRIS));

        mvc.perform(get("/trivia/facts").param("category", "puzzle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("puzzle"));

        verify(dao).list("puzzle");
    }

    @Test
    void listTreatsABlankCategoryAsNoFilter() throws Exception {
        when(dao.list()).thenReturn(List.of());

        mvc.perform(get("/trivia/facts").param("category", "")).andExpect(status().isOk());

        verify(dao).list();
    }

    @Test
    void listReturnsAnEmptyListWhenThereIsNothing() throws Exception {
        when(dao.list()).thenReturn(List.of());

        mvc.perform(get("/trivia/facts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ---------- GET by id ----------

    @Test
    void getByIdReturnsTheFact() throws Exception {
        when(dao.find("abc123")).thenReturn(Optional.of(TETRIS));

        mvc.perform(get("/trivia/facts/abc123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("abc123"));
    }

    @Test
    void getByIdReturns404ForUnknownId() throws Exception {
        when(dao.find("nope")).thenReturn(Optional.empty());

        mvc.perform(get("/trivia/facts/nope")).andExpect(status().isNotFound());
    }

    // ---------- POST ----------

    @Test
    void postCreatesAFactAndReturns201WithLocation() throws Exception {
        when(dao.add(any(FactRequest.class))).thenReturn(TETRIS);

        mvc.perform(post("/trivia/facts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fact": "Tetris was created in 1984 by Alexey Pajitnov.", "category": "Puzzle"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/trivia/facts/abc123"))
                .andExpect(jsonPath("$.id").value("abc123"));

        verify(dao).add(new FactRequest("Tetris was created in 1984 by Alexey Pajitnov.", "Puzzle"));
    }

    @Test
    void postRejectsABlankFact() throws Exception {
        mvc.perform(post("/trivia/facts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fact\": \"   \", \"category\": \"rpg\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsAMissingCategory() throws Exception {
        mvc.perform(post("/trivia/facts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fact\": \"Something true.\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsATooLongFact() throws Exception {
        String tooLong = "x".repeat(1001);

        mvc.perform(post("/trivia/facts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fact\": \"" + tooLong + "\", \"category\": \"rpg\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    @Test
    void postRejectsMalformedJson() throws Exception {
        mvc.perform(post("/trivia/facts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("this is not json"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    // ---------- PUT ----------

    @Test
    void putUpdatesAnExistingFact() throws Exception {
        when(dao.update(eq("abc123"), any(FactRequest.class))).thenReturn(Optional.of(TETRIS));

        mvc.perform(put("/trivia/facts/abc123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fact\": \"Tetris was created in 1984 by Alexey Pajitnov.\", \"category\": \"puzzle\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("abc123"));
    }

    @Test
    void putReturns404ForUnknownId() throws Exception {
        when(dao.update(eq("nope"), any(FactRequest.class))).thenReturn(Optional.empty());

        mvc.perform(put("/trivia/facts/nope")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fact\": \"Anything.\", \"category\": \"rpg\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void putRejectsInvalidBody() throws Exception {
        mvc.perform(put("/trivia/facts/abc123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fact\": \"\", \"category\": \"rpg\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dao);
    }

    // ---------- DELETE ----------

    @Test
    void deleteReturns204WhenTheFactExisted() throws Exception {
        when(dao.delete("abc123")).thenReturn(true);

        mvc.perform(delete("/trivia/facts/abc123")).andExpect(status().isNoContent());
    }

    @Test
    void deleteReturns404ForUnknownId() throws Exception {
        when(dao.delete("nope")).thenReturn(false);

        mvc.perform(delete("/trivia/facts/nope")).andExpect(status().isNotFound());
    }
}
