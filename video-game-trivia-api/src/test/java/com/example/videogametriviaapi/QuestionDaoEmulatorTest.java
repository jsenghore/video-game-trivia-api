package com.example.videogametriviaapi;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * Tests the real question database code against the local Firestore emulator.
 * Skipped automatically unless FIRESTORE_EMULATOR_HOST is set (see README).
 * Each test gets its own empty collection, so tests never affect each other.
 */
@EnabledIfEnvironmentVariable(named = "FIRESTORE_EMULATOR_HOST", matches = ".+")
class QuestionDaoEmulatorTest {

    private static Firestore firestore;

    private QuestionDao dao;

    @BeforeAll
    static void connect() {
        firestore = FirestoreOptions.newBuilder()
                .setProjectId("demo-trivia-test")
                .setEmulatorHost(System.getenv("FIRESTORE_EMULATOR_HOST"))
                .build()
                .getService();
    }

    @AfterAll
    static void disconnect() throws Exception {
        if (firestore != null) {
            firestore.close();
        }
    }

    @BeforeEach
    void freshCollection() {
        dao = new QuestionDao(firestore, "questions-test-" + UUID.randomUUID());
    }

    private Question add(String question, String answer, String category) {
        return dao.add(new QuestionRequest(question, answer, category));
    }

    private static Set<String> ids(List<Question> questions) {
        return questions.stream().map(Question::id).collect(Collectors.toSet());
    }

    @Test
    void addStoresTheQuestionAndFindReturnsIt() {
        Question created = add("  Who created Tetris?  ", " Alexey Pajitnov ", "  Puzzle ");

        assertThat(created.id()).isNotBlank();
        assertThat(created.question()).isEqualTo("Who created Tetris?");
        assertThat(created.correctAnswer()).isEqualTo("Alexey Pajitnov");
        assertThat(created.category()).isEqualTo("puzzle");
        assertThat(created.creationDate()).isNotNull();

        assertThat(dao.find(created.id())).contains(created);
    }

    @Test
    void findReturnsEmptyForAnUnknownId() {
        assertThat(dao.find("doesNotExist")).isEmpty();
    }

    @Test
    void findReturnsEmptyForAnIdFirestoreRejects() {
        assertThat(dao.find("__bad__")).isEmpty();
    }

    @Test
    void updateChangesEverythingButTheCreationDate() {
        Question created = add("Old question?", "Old answer", "rpg");

        Optional<Question> updated = dao.update(created.id(),
                new QuestionRequest("New question?", "New answer", "Strategy"));

        assertThat(updated).isPresent();
        assertThat(updated.get().question()).isEqualTo("New question?");
        assertThat(updated.get().correctAnswer()).isEqualTo("New answer");
        assertThat(updated.get().category()).isEqualTo("strategy");
        assertThat(updated.get().creationDate()).isEqualTo(created.creationDate());
        assertThat(dao.find(created.id())).isEqualTo(updated);
    }

    @Test
    void updateReturnsEmptyForAnUnknownId() {
        assertThat(dao.update("doesNotExist", new QuestionRequest("Q?", "A", "rpg"))).isEmpty();
    }

    @Test
    void deleteRemovesTheQuestion() {
        Question created = add("Delete me?", "Yes", "rpg");

        assertThat(dao.delete(created.id())).isTrue();
        assertThat(dao.find(created.id())).isEmpty();
        assertThat(dao.delete(created.id())).isFalse();
    }

    @Test
    void listReturnsEverythingNewestFirst() throws InterruptedException {
        Question first = add("First?", "A", "rpg");
        Thread.sleep(5);
        Question second = add("Second?", "A", "shooter");
        Thread.sleep(5);
        Question third = add("Third?", "A", "rpg");

        assertThat(dao.list()).containsExactly(third, second, first);
    }

    @Test
    void listByCategoryFiltersAndIgnoresCase() {
        Question rpg = add("RPG question?", "A", "rpg");
        add("Shooter question?", "A", "shooter");

        assertThat(dao.list("RPG")).containsExactly(rpg);
        assertThat(dao.list("strategy")).isEmpty();
    }

    @Test
    void listIsEmptyWhenThereAreNoQuestions() {
        assertThat(dao.list()).isEmpty();
    }

    @Test
    void quizIsEmptyWhenThereAreNoQuestions() {
        assertThat(dao.randomQuiz(5)).isEmpty();
        assertThat(dao.randomQuiz("rpg", 5)).isEmpty();
    }

    @Test
    void quizReturnsEverythingWhenThereAreFewerQuestionsThanRequested() {
        Set<String> stored = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            stored.add(add("Question " + i + "?", "Answer " + i, "rpg").id());
        }

        List<Question> quiz = dao.randomQuiz(5);

        assertThat(quiz).hasSize(3);
        assertThat(ids(quiz)).isEqualTo(stored);
    }

    @Test
    void quizReturnsTheRequestedNumberOfDifferentQuestions() {
        Set<String> stored = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            stored.add(add("Question " + i + "?", "Answer " + i, "rpg").id());
        }

        for (int run = 0; run < 10; run++) {
            List<Question> quiz = dao.randomQuiz(5);

            assertThat(quiz).hasSize(5);
            assertThat(ids(quiz)).hasSize(5);          // no repeats
            assertThat(stored).containsAll(ids(quiz)); // all real questions
        }
    }

    @Test
    void quizByCategoryOnlyReturnsThatCategoryAndIgnoresCase() {
        for (int i = 0; i < 4; i++) {
            add("RPG question " + i + "?", "A", "rpg");
            add("Shooter question " + i + "?", "A", "shooter");
        }

        List<Question> quiz = dao.randomQuiz("RPG", 3);

        assertThat(quiz).hasSize(3);
        assertThat(quiz).allMatch(q -> q.category().equals("rpg"));
        assertThat(dao.randomQuiz("strategy", 3)).isEmpty();
    }
}
