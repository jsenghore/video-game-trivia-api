package com.example.videogametriviaapi;

import com.google.api.core.ApiFuture;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * All database logic for facts. Each fact is one document in the "triviaFacts" collection:
 * { fact: string, category: string (lowercase), creationDate: timestamp }.
 * The document ID is the fact's ID.
 */
@Component
public class FactDao {

    private static final int MAX_LIST_SIZE = 1000;

    private static final String COLLECTION = "triviaFacts";

    private final CollectionReference facts;

    @Autowired
    public FactDao(Firestore firestore) {
        this(firestore, COLLECTION);
    }

    /** Lets tests use their own throwaway collection. */
    FactDao(Firestore firestore, String collectionName) {
        this.facts = firestore.collection(collectionName);
    }

    public Fact add(FactRequest request) {
        DocumentReference ref = facts.document(); // Firestore picks a unique ID
        String text = request.fact().strip();
        String category = normalize(request.category());
        // Firestore stores timestamps to the microsecond, so round here to match.
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);

        Map<String, Object> data = new HashMap<>();
        data.put("fact", text);
        data.put("category", category);
        data.put("creationDate", Timestamp.ofTimeSecondsAndNanos(now.getEpochSecond(), now.getNano()));
        await(ref.set(data));

        return new Fact(ref.getId(), text, category, now);
    }

    /** All facts, newest first (at most {@value #MAX_LIST_SIZE}). */
    public List<Fact> list() {
        return listFrom(facts);
    }

    public List<Fact> list(String category) {
        return listFrom(facts.whereEqualTo("category", normalize(category)));
    }

    /**
     * Sorting happens here rather than in the database query, because filtering by category
     * and sorting by date together would need a custom Firestore index.
     */
    private List<Fact> listFrom(Query query) {
        return await(query.limit(MAX_LIST_SIZE).get()).getDocuments().stream()
                .map(FactDao::toFact)
                .sorted(Comparator.comparing(Fact::creationDate, Comparator.nullsLast(Comparator.<Instant>reverseOrder())))
                .toList();
    }

    public Optional<Fact> find(String id) {
        return reference(id).flatMap(ref -> {
            DocumentSnapshot doc = await(ref.get());
            return doc.exists() ? Optional.of(toFact(doc)) : Optional.empty();
        });
    }

    /** Changes the text and category. The creation date stays as it was. */
    public Optional<Fact> update(String id, FactRequest request) {
        return reference(id).flatMap(ref -> {
            DocumentSnapshot existing = await(ref.get());
            if (!existing.exists()) {
                return Optional.empty();
            }
            String text = request.fact().strip();
            String category = normalize(request.category());
            await(ref.update("fact", text, "category", category));
            return Optional.of(new Fact(id, text, category, toInstant(existing.getTimestamp("creationDate"))));
        });
    }

    /** Returns true if the fact existed and was deleted. */
    public boolean delete(String id) {
        return reference(id).map(ref -> {
            if (!await(ref.get()).exists()) {
                return false;
            }
            await(ref.delete());
            return true;
        }).orElse(false);
    }

    public Optional<Fact> random() {
        return randomFrom(facts);
    }

    public Optional<Fact> random(String category) {
        return randomFrom(facts.whereEqualTo("category", normalize(category)));
    }

    /**
     * Picks a random document by counting the matches and then skipping a random number
     * of them. Simple and needs no special index; it reads up to N documents per call,
     * which is fine for a few thousand facts.
     */
    private Optional<Fact> randomFrom(Query query) {
        long total = await(query.count().get()).getCount();
        if (total == 0) {
            return Optional.empty();
        }
        int skip = ThreadLocalRandom.current().nextInt((int) Math.min(total, Integer.MAX_VALUE));
        List<QueryDocumentSnapshot> docs = await(query.offset(skip).limit(1).get()).getDocuments();
        if (docs.isEmpty()) {
            // Facts were deleted between the count and the read; just take the first one.
            docs = await(query.limit(1).get()).getDocuments();
        }
        return docs.stream().findFirst().map(FactDao::toFact);
    }

    /** Firestore rejects some IDs outright (such as "__x__" or ".."); treat those as "not found". */
    private Optional<DocumentReference> reference(String id) {
        try {
            return Optional.of(facts.document(id));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static String normalize(String category) {
        return category.strip().toLowerCase(Locale.ROOT);
    }

    private static Fact toFact(DocumentSnapshot doc) {
        return new Fact(doc.getId(), doc.getString("fact"), doc.getString("category"),
                toInstant(doc.getTimestamp("creationDate")));
    }

    private static Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanos());
    }

    /** Waits for a Firestore call to finish. */
    private static <T> T await(ApiFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for Firestore", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Firestore request failed", e.getCause());
        }
    }
}
