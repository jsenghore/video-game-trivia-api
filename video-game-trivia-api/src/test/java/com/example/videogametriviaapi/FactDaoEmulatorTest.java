package com.example.videogametriviaapi;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * Tests the real database code against the local Firestore emulator.
 * Skipped automatically unless FIRESTORE_EMULATOR_HOST is set (see README).
 * Each test gets its own empty collection, so tests never affect each other.
 */
@EnabledIfEnvironmentVariable(named = "FIRESTORE_EMULATOR_HOST", matches = ".+")
class FactDaoEmulatorTest {

    private static Firestore firestore;

    private FactDao dao;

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
        dao = new FactDao(firestore, "facts-test-" + UUID.randomUUID());
    }

    private Fact add(String fact, String category) {
        return dao.add(new FactRequest(fact, category));
    }

    @Test
    void addStoresTheFactAndFindReturnsIt() {
        Fact created = add("  Tetris was created in 1984.  ", "  Puzzle ");

        assertThat(created.id()).isNotBlank();
        assertThat(created.fact()).isEqualTo("Tetris was created in 1984.");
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
    void updateChangesTextAndCategoryButKeepsTheCreationDate() {
        Fact created = add("Old text.", "rpg");

        Optional<Fact> updated = dao.update(created.id(), new FactRequest("New text.", "Strategy"));

        assertThat(updated).isPresent();
        assertThat(updated.get().fact()).isEqualTo("New text.");
        assertThat(updated.get().category()).isEqualTo("strategy");
        assertThat(updated.get().creationDate()).isEqualTo(created.creationDate());
        assertThat(dao.find(created.id())).isEqualTo(updated);
    }

    @Test
    void updateReturnsEmptyForAnUnknownId() {
        assertThat(dao.update("doesNotExist", new FactRequest("Text.", "rpg"))).isEmpty();
    }

    @Test
    void deleteRemovesTheFact() {
        Fact created = add("Delete me.", "rpg");

        assertThat(dao.delete(created.id())).isTrue();
        assertThat(dao.find(created.id())).isEmpty();
        assertThat(dao.delete(created.id())).isFalse();
    }

    @Test
    void listReturnsEverythingNewestFirst() throws InterruptedException {
        Fact first = add("First fact", "rpg");
        Thread.sleep(5);
        Fact second = add("Second fact", "shooter");
        Thread.sleep(5);
        Fact third = add("Third fact", "rpg");

        assertThat(dao.list()).containsExactly(third, second, first);
    }

    @Test
    void listByCategoryFiltersAndIgnoresCase() {
        Fact rpg = add("RPG fact", "rpg");
        add("Shooter fact", "shooter");

        assertThat(dao.list("RPG")).containsExactly(rpg);
        assertThat(dao.list("strategy")).isEmpty();
    }

    @Test
    void listIsEmptyWhenThereAreNoFacts() {
        assertThat(dao.list()).isEmpty();
    }

    @Test
    void randomIsEmptyWhenThereAreNoFacts() {
        assertThat(dao.random()).isEmpty();
        assertThat(dao.random("rpg")).isEmpty();
    }

    @Test
    void randomReturnsStoredFactsAndVaries() {
        Set<String> stored = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            stored.add(add("Fact number " + i, "rpg").id());
        }

        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 30; i++) {
            Fact fact = dao.random().orElseThrow();
            assertThat(stored).contains(fact.id());
            seen.add(fact.id());
        }
        // With 3 facts and 30 draws, seeing only one is astronomically unlikely.
        assertThat(seen.size()).isGreaterThan(1);
    }

    @Test
    void randomByCategoryOnlyReturnsThatCategoryAndIgnoresCase() {
        add("RPG fact one", "rpg");
        add("RPG fact two", "rpg");
        add("Shooter fact one", "shooter");
        add("Shooter fact two", "shooter");

        for (int i = 0; i < 15; i++) {
            assertThat(dao.random("RPG").orElseThrow().category()).isEqualTo("rpg");
        }
        assertThat(dao.random("strategy")).isEmpty();
    }
}
