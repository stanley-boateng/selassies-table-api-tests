package com.selassies.table.repository;

import com.selassies.table.exception.NotFoundException;
import com.selassies.table.model.Booking;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/**
 * Keeps bookings in memory, confirmed and cancelled alike, and gives each a new id when it is
 * added. Contents are lost on restart.
 */
@Repository
public class BookingRepository {

    private final Map<Long, Booking> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    /** Stores the booking under the next free id and returns it with that id. */
    public Booking add(Booking booking) {
        Booking saved = booking.withId(sequence.incrementAndGet());
        store.put(saved.id(), saved);
        return saved;
    }

    /** The confirmed bookings of one date, earliest seating first. */
    public List<Booking> findConfirmedByDate(LocalDate date) {
        return store.values().stream()
                .filter(booking -> booking.date().equals(date))
                .filter(booking -> !booking.isCancelled())
                .sorted(Comparator.comparing(Booking::time).thenComparing(Booking::id))
                .toList();
    }

    /**
     * Returns the booking, confirmed or cancelled.
     *
     * @throws NotFoundException if no booking has the id
     */
    public Booking getById(Long id) {
        return Optional.ofNullable(store.get(id)).orElseThrow(() -> bookingNotFound(id));
    }

    /**
     * Checks that a booking, confirmed or cancelled, has this id.
     *
     * @throws NotFoundException if no booking has the id
     */
    public void requireExists(Long id) {
        if (!store.containsKey(id)) {
            throw bookingNotFound(id);
        }
    }

    /**
     * Swaps the booking for its replacement only if the stored one is still {@code expected}, as
     * one atomic step.
     *
     * @return whether the swap happened
     */
    public boolean replace(Booking expected, Booking replacement) {
        return store.replace(expected.id(), expected, replacement);
    }

    private static NotFoundException bookingNotFound(Long id) {
        return new NotFoundException("Booking " + id + " not found");
    }
}
