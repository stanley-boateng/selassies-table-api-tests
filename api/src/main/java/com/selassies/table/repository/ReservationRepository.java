package com.selassies.table.repository;

import com.selassies.table.model.Reservation;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/** Keeps reservations in memory, seeded with two sample reservations at start-up. */
@Repository
public class ReservationRepository {

    private final Map<Long, Reservation> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public ReservationRepository() {
        save(new Reservation(null, 2L, LocalDate.of(2026, 12, 12), LocalTime.of(19, 0), 4,
                "Sample Guest One", "0200000001"));
        save(new Reservation(null, 1L, LocalDate.of(2026, 12, 12), LocalTime.of(20, 0), 2,
                "Sample Guest Two", "0200000002"));
    }

    /** Returns all reservations ordered by id. */
    public List<Reservation> findAll() {
        return store.values().stream().sorted(Comparator.comparing(Reservation::getId)).toList();
    }

    /** Returns the reservations on this date, ordered by id. */
    public List<Reservation> findByDate(LocalDate date) {
        return findAll().stream()
                .filter(reservation -> reservation.getDate().equals(date))
                .toList();
    }

    /** Returns the reservation with this id, or an empty Optional if there is none. */
    public Optional<Reservation> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    /** Tells whether a reservation with this id exists. */
    public boolean existsById(Long id) {
        return store.containsKey(id);
    }

    /**
     * Stores the reservation, assigning the next id when it has none and replacing any
     * reservation with the same id. Returns the stored copy.
     */
    public Reservation save(Reservation reservation) {
        Long id = reservation.getId() != null ? reservation.getId() : sequence.incrementAndGet();
        Reservation saved = new Reservation(id, reservation.getTableId(), reservation.getDate(),
                reservation.getTime(), reservation.getPartySize(), reservation.getGuestName(),
                reservation.getPhone());
        store.put(id, saved);
        return saved;
    }

    /** Removes the reservation with this id; does nothing if there is none. */
    public void deleteById(Long id) {
        store.remove(id);
    }
}
