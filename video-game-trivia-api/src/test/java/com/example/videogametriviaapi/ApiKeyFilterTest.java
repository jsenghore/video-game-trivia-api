package com.example.videogametriviaapi;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
 * Tests that the API key protects changes, and only changes. The database layer is faked out,
 * so the "verifyNoInteractions" checks prove a rejected request never reached the data code.
 */
class ApiKeyFilterTest {

    private static final Fact FACT = new Fact("f1", "A fact.", "rpg", Instant.parse("2026-01-01T12:00:00Z"));
    private static final Question QUESTION = new Question("q1", "Q?", "A", List.of(), "rpg",
            Instant.parse("2026-01-01T12:00:00Z"));

    private static final String FACT_JSON = "{\"fact\": \"A fact.\", \"category\": \"rpg\"}";
    private static final String QUESTION_JSON = "{\"question\": \"Q?\", \"correctAnswer\": \"A\", \"category\": \"rpg\"}";

    private final FactDao factDao = mock(FactDao.class);
    private final QuestionDao questionDao = mock(QuestionDao.class);

    private MockMvc mvcWithKey(String configuredKey) {
        when(factDao.random()).thenReturn(Optional.of(FACT));
        when(factDao.add(any(FactRequest.class))).thenReturn(FACT);
        when(factDao.update(any(), any(FactRequest.class))).thenReturn(Optional.of(FACT));
        when(factDao.delete("f1")).thenReturn(true);
        when(questionDao.add(any(QuestionRequest.class))).thenReturn(QUESTION);
        return MockMvcBuilders
                .standaloneSetup(new FactController(factDao), new QuestionController(questionDao))
                .addFilters(new ApiKeyFilter(new ApiKeyProperties(configuredKey)))
                .build();
    }

    // ---------- reading stays open ----------

    @Test
    void readingNeedsNoKey() throws Exception {
        mvcWithKey("secret").perform(get("/trivia/facts/random")).andExpect(status().isOk());
    }

    // ---------- changes need the key ----------

    @Test
    void addingWithoutAKeyIsRejected() throws Exception {
        mvcWithKey("secret").perform(post("/trivia/facts")
                        .contentType(MediaType.APPLICATION_JSON).content(FACT_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(factDao);
    }

    @Test
    void addingWithTheWrongKeyIsRejected() throws Exception {
        mvcWithKey("secret").perform(post("/trivia/facts")
                        .header("X-API-Key", "not-the-secret")
                        .contentType(MediaType.APPLICATION_JSON).content(FACT_JSON))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(factDao);
    }

    @Test
    void theKeyIsCaseSensitive() throws Exception {
        mvcWithKey("secret").perform(post("/trivia/facts")
                        .header("X-API-Key", "SECRET")
                        .contentType(MediaType.APPLICATION_JSON).content(FACT_JSON))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(factDao);
    }

    @Test
    void addingWithTheRightKeyWorks() throws Exception {
        mvcWithKey("secret").perform(post("/trivia/facts")
                        .header("X-API-Key", "secret")
                        .contentType(MediaType.APPLICATION_JSON).content(FACT_JSON))
                .andExpect(status().isCreated());
    }

    @Test
    void updatingNeedsTheKey() throws Exception {
        MockMvc mvc = mvcWithKey("secret");

        mvc.perform(put("/trivia/facts/f1").contentType(MediaType.APPLICATION_JSON).content(FACT_JSON))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(factDao);

        mvc.perform(put("/trivia/facts/f1").header("X-API-Key", "secret")
                        .contentType(MediaType.APPLICATION_JSON).content(FACT_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void deletingNeedsTheKey() throws Exception {
        MockMvc mvc = mvcWithKey("secret");

        mvc.perform(delete("/trivia/facts/f1")).andExpect(status().isUnauthorized());
        verifyNoInteractions(factDao);

        mvc.perform(delete("/trivia/facts/f1").header("X-API-Key", "secret"))
                .andExpect(status().isNoContent());
    }

    @Test
    void questionsAreProtectedToo() throws Exception {
        MockMvc mvc = mvcWithKey("secret");

        mvc.perform(post("/trivia/questions").contentType(MediaType.APPLICATION_JSON).content(QUESTION_JSON))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(questionDao);

        mvc.perform(post("/trivia/questions").header("X-API-Key", "secret")
                        .contentType(MediaType.APPLICATION_JSON).content(QUESTION_JSON))
                .andExpect(status().isCreated());
    }

    @Test
    void spacesAroundTheConfiguredKeyAndTheHeaderAreIgnored() throws Exception {
        mvcWithKey("  secret ").perform(post("/trivia/facts")
                        .header("X-API-Key", " secret  ")
                        .contentType(MediaType.APPLICATION_JSON).content(FACT_JSON))
                .andExpect(status().isCreated());
    }

    // ---------- no key configured: changes are refused, reading still works ----------

    @Test
    void whenNoKeyIsConfiguredChangesAreRefusedEvenWithAHeader() throws Exception {
        for (String configured : new String[] {null, "", "   "}) {
            MockMvc mvc = mvcWithKey(configured);

            mvc.perform(post("/trivia/facts").header("X-API-Key", "anything")
                            .contentType(MediaType.APPLICATION_JSON).content(FACT_JSON))
                    .andExpect(status().isUnauthorized());
            mvc.perform(post("/trivia/facts").header("X-API-Key", "")
                            .contentType(MediaType.APPLICATION_JSON).content(FACT_JSON))
                    .andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(questionDao);
    }

    @Test
    void whenNoKeyIsConfiguredReadingStillWorks() throws Exception {
        mvcWithKey(null).perform(get("/trivia/facts/random")).andExpect(status().isOk());
    }
}
