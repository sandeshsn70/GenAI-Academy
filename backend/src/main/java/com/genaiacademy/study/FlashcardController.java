package com.genaiacademy.study;

import com.genaiacademy.common.*;
import com.genaiacademy.domain.Csv;
import com.genaiacademy.domain.Leitner;
import com.genaiacademy.progress.ProgressService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class FlashcardController {
    private final JdbcClient jdbc;
    private final Users users;
    private final Today today;
    private final ProgressService progress;
    private final ObjectMapper json;

    FlashcardController(JdbcClient jdbc, Users users, Today today, ProgressService progress, ObjectMapper json) {
        this.jdbc = jdbc;
        this.users = users;
        this.today = today;
        this.progress = progress;
        this.json = json;
    }

    public record Card(String front, String back, String topic, String difficulty) {}

    public record Deck(@NotBlank @Size(max = 160) String title, @NotBlank @Size(max = 60) String topic,
                       @NotNull @Pattern(regexp = "DRAFT|PUBLISHED") String status, @NotNull List<Card> cards) {}

    public record Review(long cardId, boolean known) {}

    public record Import(String format, String content) {}

    @GetMapping("/decks")
    public List<Map<String, Object>> decks() {
        return Db.camel(jdbc.sql("""
                select d.id, d.title, d.topic, (select count(*) from flashcards f where f.deck_id = d.id) as cards
                from flashcard_decks d where d.lesson_id is null and d.status = 'PUBLISHED' order by d.id limit 200""")
                .query().listOfRows());
    }

    @GetMapping("/decks/{id}")
    public Map<String, Object> deck(@PathVariable long id, Authentication auth) {
        var deck = Db.first(jdbc.sql("""
                select d.id, d.title, d.topic, d.status from flashcard_decks d where d.id = :id and (:admin
                  or (d.lesson_id is null and d.status = 'PUBLISHED')
                  or exists (select 1 from public_lessons p where p.id = d.lesson_id and p.publish_date <= :today))""")
                .param("id", id).param("admin", Users.isAdmin(auth)).param("today", today.get())
                .query().listOfRows(), "Deck");
        deck.put("cards", cards(id));
        return deck;
    }

    private List<Map<String, Object>> cards(long deck) {
        return Db.camel(jdbc.sql("""
                select id, front, back, topic, difficulty from flashcards where deck_id = :id order by position, id""")
                .param("id", deck).query().listOfRows());
    }

    @GetMapping("/me/reviews")
    public List<Map<String, Object>> reviews(@RequestParam long deckId, Authentication auth) {
        return Db.camel(jdbc.sql("""
                select r.card_id, r.box, to_char(r.due_date, 'YYYY-MM-DD') as due_date, r.reviews from flashcard_reviews r
                join flashcards f on f.id = r.card_id where r.user_id = :u and f.deck_id = :d""")
                .param("u", users.id(auth)).param("d", deckId).query().listOfRows());
    }

    @PostMapping("/me/reviews") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
    public void review(@RequestBody Review body, Authentication auth) {
        long u = users.id(auth);
        int box = jdbc.sql("select box from flashcard_reviews where user_id = :u and card_id = :c")
                .param("u", u).param("c", body.cardId()).query(Integer.class).optional().orElse(0);
        var next = Leitner.review(box, body.known());
        jdbc.sql("""
                insert into flashcard_reviews (user_id, card_id, box, due_date)
                select :u, id, :box, :due from flashcards where id = :c
                on conflict (user_id, card_id) do update set box = excluded.box, due_date = excluded.due_date,
                  reviews = flashcard_reviews.reviews + 1, reviewed_at = now()""")
                .param("u", u).param("c", body.cardId()).param("box", next.box())
                .param("due", today.get().plusDays(next.inDays())).update();
        progress.touch(u);
    }

    // ---- admin ----

    @GetMapping("/admin/decks")
    public List<Map<String, Object>> adminDecks() {
        return Db.camel(jdbc.sql("select id, title, topic, status, lesson_id from flashcard_decks order by id desc limit 500")
                .query().listOfRows());
    }

    @PostMapping("/admin/decks") @ResponseStatus(HttpStatus.CREATED) @Transactional
    public Map<String, Object> create(@Valid @RequestBody Deck in) {
        long id = jdbc.sql("insert into flashcard_decks (title, topic, status) values (:t, :topic, :s) returning id")
                .param("t", in.title()).param("topic", in.topic()).param("s", in.status())
                .query(Long.class).single();
        add(id, in.cards());
        return Map.of("id", id);
    }

    @PutMapping("/admin/decks/{id}") @Transactional
    public Map<String, Object> update(@PathVariable long id, @Valid @RequestBody Deck in) {
        int n = jdbc.sql("update flashcard_decks set title = :t, topic = :topic, status = :s where id = :id")
                .param("t", in.title()).param("topic", in.topic()).param("s", in.status()).param("id", id).update();
        if (n == 0) throw ApiException.notFound("Deck");
        // Cards with an unchanged front keep their id, so review history survives edits.
        List<Long> keep = new ArrayList<>(add(id, in.cards()));
        for (Long old : jdbc.sql("select id from flashcards where deck_id = :d").param("d", id).query(Long.class).list()) {
            if (!keep.contains(old)) jdbc.sql("delete from flashcards where id = :id").param("id", old).update();
        }
        return Map.of("id", id);
    }

    @DeleteMapping("/admin/decks/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        jdbc.sql("delete from flashcard_decks where id = :id").param("id", id).update();
    }

    @PostMapping("/admin/decks/{id}/import") @Transactional
    public Map<String, Object> importCards(@PathVariable long id, @RequestBody Import body) {
        return Map.of("imported", add(id, parse(body)).size());
    }

    @PostMapping("/admin/lessons/{lessonId}/flashcards") @Transactional
    public Map<String, Object> lessonCards(@PathVariable long lessonId, @RequestBody Import body) {
        String title = jdbc.sql("select title from lessons where id = :id").param("id", lessonId)
                .query(String.class).optional().orElseThrow(() -> ApiException.notFound("Lesson"));
        long deck = jdbc.sql("select id from flashcard_decks where lesson_id = :l order by id limit 1")
                .param("l", lessonId).query(Long.class).optional().orElseGet(() -> jdbc.sql("""
                        insert into flashcard_decks (title, lesson_id, status) values (:t, :l, 'PUBLISHED') returning id""")
                        .param("t", title.length() > 147 ? title.substring(0, 147) : title + " - cards")
                        .param("l", lessonId).query(Long.class).single());
        return Map.of("imported", add(deck, parse(body)).size(), "deckId", deck);
    }

    private List<Card> parse(Import body) {
        try {
            if ("json".equalsIgnoreCase(body.format()))
                return json.readValue(body.content(), new TypeReference<List<Card>>() {});
            return Csv.parse(body.content()).stream().map(r ->
                    new Card(r.get("front"), r.get("back"), r.get("topic"), r.get("difficulty"))).toList();
        } catch (JsonProcessingException e) {
            throw ApiException.badRequest("Invalid JSON: " + e.getOriginalMessage());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest(e.getMessage());
        }
    }

    /** Inserts or updates by front text. Returns the affected card ids. */
    private List<Long> add(long deck, List<Card> cards) {
        if (cards.size() > 1000) throw ApiException.badRequest("At most 1000 cards at a time");
        List<Long> ids = new ArrayList<>();
        int position = 0;
        for (Card c : cards) {
            if (c.front() == null || c.front().isBlank() || c.back() == null || c.back().isBlank())
                throw ApiException.badRequest("Every card needs a front and a back");
            String difficulty = c.difficulty() == null || c.difficulty().isBlank() ? "BEGINNER" : c.difficulty().toUpperCase(Locale.ROOT);
            String topic = c.topic() == null || c.topic().isBlank() ? "General" : c.topic();
            Long existing = jdbc.sql("select id from flashcards where deck_id = :d and front = :f order by id limit 1")
                    .param("d", deck).param("f", c.front()).query(Long.class).optional().orElse(null);
            String sql = existing == null ? """
                    insert into flashcards (deck_id, front, back, topic, difficulty, position)
                    values (:d, :f, :b, :topic, :difficulty, :pos) returning id""" : """
                    update flashcards set back = :b, topic = :topic, difficulty = :difficulty, position = :pos
                    where deck_id = :d and front = :f and id = :id returning id""";
            var statement = jdbc.sql(sql).param("d", deck).param("f", c.front()).param("b", c.back())
                    .param("topic", topic).param("difficulty", difficulty).param("pos", position++);
            if (existing != null) statement = statement.param("id", existing);
            ids.add(statement.query(Long.class).single());
        }
        return ids;
    }
}
