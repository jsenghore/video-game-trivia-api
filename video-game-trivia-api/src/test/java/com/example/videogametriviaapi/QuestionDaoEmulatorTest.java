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

    private static final List<String> WRONG = List.of("Wrong 1", "Wrong 2", "Wrong 3");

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

    /** Adds a multiple-choice question (with three wrong answers). */
    private Question add(String question, String answer, String category) {
        return dao.add(new QuestionRequest(question, answer, category, WRONG));
    }

    /** Adds a question without wrong answers. */
    private Question addPlain(String question, String answer, String category) {
        return dao.add(new QuestionRequest(question, answer, category, null));
    }

    private static Set<String> ids(List<Question> questions) {
        return questions.stream().map(Question::id).collect(Collectors.toSet());
    }

    @Test
    void addStoresTheQuestionAndFindReturnsIt() {
        Question created = dao.add(new QuestionRequest(
                "  Who created Tetris?  ", " Alexey Pajitnov ", "  Puzzle ", List.of(" A ", "B", "C ")));

        assertThat(created.id()).isNotBlank();
        assertThat(created.question()).isEqualTo("Who created Tetris?");
        assertThat(created.correctAnswer()).isEqualTo("Alexey Pajitnov");
        assertThat(created.wrongAnswers()).containsExactly("A", "B", "C");
        assertThat(created.category()).isEqualTo("puzzle");
        assertThat(created.creationDate()).isNotNull();

        assertThat(dao.find(created.id())).contains(created);
    }

    @Test
    void addWithoutWrongAnswersStoresNone() {
        Question created = addPlain("Who?", "Me", "rpg");

        assertThat(created.wrongAnswers()).isEmpty();
        assertThat(dao.find(created.id()).orElseThrow().wrongAnswers()).isEmpty();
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
                new QuestionRequest("New question?", "New answer", "Strategy", List.of("X", "Y", "Z")));

        assertThat(updated).isPresent();
        assertThat(updated.get().question()).isEqualTo("New question?");
        assertThat(updated.get().correctAnswer()).isEqualTo("New answer");
        assertThat(updated.get().wrongAnswers()).containsExactly("X", "Y", "Z");
        assertThat(updated.get().category()).isEqualTo("strategy");
        assertThat(updated.get().creationDate()).isEqualTo(created.creationDate());
        assertThat(dao.find(created.id())).isEqualTo(updated);
    }

    @Test
    void updateWithoutWrongAnswersKeepsTheExistingOnes() {
        Question created = add("Question?", "Answer", "rpg");

        Optional<Question> updated = dao.update(created.id(),
                new QuestionRequest("Reworded question?", "Answer", "rpg", null));

        assertThat(updated.orElseThrow().wrongAnswers()).isEqualTo(WRONG);
        assertThat(dao.find(created.id()).orElseThrow().wrongAnswers()).isEqualTo(WRONG);
    }

    @Test
    void updateWithAnEmptyListClearsTheWrongAnswers() {
        Question created = add("Question?", "Answer", "rpg");

        Optional<Question> updated = dao.update(created.id(),
                new QuestionRequest("Question?", "Answer", "rpg", List.of()));

        assertThat(updated.orElseThrow().wrongAnswers()).isEmpty();
        assertThat(dao.find(created.id()).orElseThrow().wrongAnswers()).isEmpty();
        assertThat(dao.randomQuiz(5)).isEmpty();
    }

    @Test
    void updateCanAddWrongAnswersToAPlainQuestion() {
        Question created = addPlain("Question?", "Answer", "rpg");
        assertThat(dao.randomQuiz(5)).isEmpty();

        dao.update(created.id(), new QuestionRequest("Question?", "Answer", "rpg", WRONG));

        assertThat(ids(dao.randomQuiz(5))).containsExactly(created.id());
    }

    @Test
    void updateReturnsEmptyForAnUnknownId() {
        assertThat(dao.update("doesNotExist", new QuestionRequest("Q?", "A", "rpg", null))).isEmpty();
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
        Question second = addPlain("Second?", "A", "shooter");
        Thread.sleep(5);
        Question third = add("Third?", "A", "rpg");

        // The list shows all questions, with or without wrong answers.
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
    void quizSkipsQuestionsWithoutWrongAnswers() {
        Set<String> multipleChoice = new HashSet<>();
        multipleChoice.add(add("With choices 1?", "A", "rpg").id());
        multipleChoice.add(add("With choices 2?", "A", "rpg").id());
        addPlain("Plain 1?", "A", "rpg");
        addPlain("Plain 2?", "A", "rpg");

        assertThat(ids(dao.randomQuiz(10))).isEqualTo(multipleChoice);
        assertThat(ids(dao.randomQuiz("rpg", 10))).isEqualTo(multipleChoice);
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
