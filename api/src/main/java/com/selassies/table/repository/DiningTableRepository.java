package com.selassies.table.repository;

import com.selassies.table.model.DiningTable;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/** Keeps the tables in memory, seeded with the restaurant's four tables at start-up. */
@Repository
public class DiningTableRepository {

    private final Map<Long, DiningTable> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public DiningTableRepository() {
        save(new DiningTable(null, "T1", 2, "Window"));
        save(new DiningTable(null, "T2", 4, "Main floor"));
        save(new DiningTable(null, "T3", 4, "Main floor"));
        save(new DiningTable(null, "T4", 6, "Terrace"));
    }

    /** Returns all tables ordered by id. */
    public List<DiningTable> findAll() {
        return store.values().stream().sorted(Comparator.comparing(DiningTable::getId)).toList();
    }

    /** Returns the table with this id, or an empty Optional if there is none. */
    public Optional<DiningTable> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    /** Tells whether a table with this id exists. */
    public boolean existsById(Long id) {
        return store.containsKey(id);
    }

    /**
     * Stores the table, assigning the next id when it has none and replacing any table with the
     * same id. Returns the stored copy.
     */
    public DiningTable save(DiningTable table) {
        Long id = table.getId() != null ? table.getId() : sequence.incrementAndGet();
        DiningTable saved = new DiningTable(id, table.getLabel(), table.getSeats(),
                table.getArea());
        store.put(id, saved);
        return saved;
    }

    /** Removes the table with this id; does nothing if there is none. */
    public void deleteById(Long id) {
        store.remove(id);
    }
}
