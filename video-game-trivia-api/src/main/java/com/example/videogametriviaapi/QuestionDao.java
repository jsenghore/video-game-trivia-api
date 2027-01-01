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
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * All database logic for trivia questions. Each question is one document in the
 * "triviaQuestions" collection:
 * { question: string, correctAnswer: string, category: string (lowercase), creationDate: timestamp }.
 * The document ID is the question's ID.
 */
@Component
public class QuestionDao {

    private static final int MAX_LIST_SIZE = 1000;

    private static final String COLLECTION = "triviaQuestions";

    private final CollectionReference questions;

    @Autowired
    public QuestionDao(Firestore firestore) {
        this(firestore, COLLECTION);
    }

    /** Lets tests use their own throwaway collection. */
    QuestionDao(Firestore firestore, String collectionName) {
        this.questions = firestore.collection(collectionName);
    }

    public Question add(QuestionRequest request) {
        DocumentReference ref = questions.document(); // Firestore picks a unique ID
        String text = request.question().strip();
        String answer = request.correctAnswer().strip();
        String category = normalize(request.category());
        // Firestore stores timestamps to the microsecond, so round here to match.
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);

        Map<String, Object> data = new HashMap<>();
        data.put("question", text);
        data.put("correctAnswer", answer);
        data.put("category", category);
        data.put("creationDate", Timestamp.ofTimeSecondsAndNanos(now.getEpochSecond(), now.getNano()));
        await(ref.set(data));

        return new Question(ref.getId(), text, answer, category, now);
    }

    /** All questions, newest first (at most {@value #MAX_LIST_SIZE}). */
    public List<Question> list() {
        return listFrom(questions);
    }

    public List<Question> list(String category) {
        return listFrom(questions.whereEqualTo("category", normalize(category)));
    }

    /**
     * Sorting happens here rather than in the database query, because filtering by category
     * and sorting by date together would need a custom Firestore index.
     */
    private List<Question> listFrom(Query query) {
        return await(query.limit(MAX_LIST_SIZE).get()).getDocuments().stream()
                .map(QuestionDao::toQuestion)
                .sorted(Comparator.comparing(Question::creationDate, Comparator.nullsLast(Comparator.<Instant>reverseOrder())))
                .toList();
    }

    public Optional<Question> find(String id) {
        return reference(id).flatMap(ref -> {
            DocumentSnapshot doc = await(ref.get());
            return doc.exists() ? Optional.of(toQuestion(doc)) : Optional.empty();
        });
    }

    /** Changes the question, answer and category. The creation date stays as it was. */
    public Optional<Question> update(String id, QuestionRequest request) {
        return reference(id).flatMap(ref -> {
            DocumentSnapshot existing = await(ref.get());
            if (!existing.exists()) {
                return Optional.empty();
            }
            String text = request.question().strip();
            String answer = request.correctAnswer().strip();
            String category = normalize(request.category());
            await(ref.update("question", text, "correctAnswer", answer, "category", category));
            return Optional.of(new Question(id, text, answer, category,
                    toInstant(existing.getTimestamp("creationDate"))));
        });
    }

    /** Returns true if the question existed and was deleted. */
    public boolean delete(String id) {
        return reference(id).map(ref -> {
            if (!await(ref.get()).exists()) {
                return false;
            }
            await(ref.delete());
            return true;
        }).orElse(false);
    }

    /** Up to {@code count} different random questions (fewer if the database has fewer). */
    public List<Question> randomQuiz(int count) {
        return pickRandom(questions, count);
    }

    public List<Question> randomQuiz(String category, int count) {
        return pickRandom(questions.whereEqualTo("category", normalize(category)), count);
    }

    /**
     * Counts the matches, then picks distinct random positions and reads those documents.
     * If there are no more matches than requested, it simply returns all of them, shuffled.
     */
    private List<Question> pickRandom(Query query, int count) {
        long total = await(query.count().get()).getCount();
        if (total == 0) {
            return List.of();
        }

        List<QueryDocumentSnapshot> docs = new ArrayList<>();
        if (total <= count) {
            docs.addAll(await(query.get()).getDocuments());
            Collections.shuffle(docs);
        } else {
            int bound = (int) Math.min(total, Integer.MAX_VALUE);
            Set<Integer> positions = new LinkedHashSet<>();
            while (positions.size() < count) {
                positions.add(ThreadLocalRandom.current().nextInt(bound));
            }
            for (int position : positions) {
                await(query.offset(position).limit(1).get()).getDocuments().stream().findFirst().ifPresent(docs::add);
            }
            // If questions were deleted mid-way we may come back with one fewer; that's fine for a quiz.
        }
        return docs.stream().map(QuestionDao::toQuestion).toList();
    }

    /** Firestore rejects some IDs outright (such as "__x__" or ".."); treat those as "not found". */
    private Optional<DocumentReference> reference(String id) {
        try {
            return Optional.of(questions.document(id));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static String normalize(String category) {
        return category.strip().toLowerCase(Locale.ROOT);
    }

    private static Question toQuestion(DocumentSnapshot doc) {
        return new Question(doc.getId(), doc.getString("question"), doc.getString("correctAnswer"),
                doc.getString("category"), toInstant(doc.getTimestamp("creationDate")));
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
