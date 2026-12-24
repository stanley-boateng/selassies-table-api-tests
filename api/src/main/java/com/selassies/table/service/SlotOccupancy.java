package com.selassies.table.service;

import com.selassies.table.model.Booking;
import com.selassies.table.model.Reservation;
import com.selassies.table.model.Seating;
import com.selassies.table.repository.BookingRepository;
import com.selassies.table.repository.ReservationRepository;
import java.time.LocalDate;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * Whether a seating is already taken by a confirmed booking or a legacy reservation. The one
 * place the overlap rule is applied, for the clash check and the availability lookup alike.
 */
@Component
public class SlotOccupancy {

    private final BookingRepository bookings;
    private final ReservationRepository reservations;

    public SlotOccupancy(BookingRepository bookings, ReservationRepository reservations) {
        this.bookings = bookings;
        this.reservations = reservations;
    }

    /** Whether any confirmed booking or legacy reservation overlaps the seating. */
    public boolean isTaken(Seating seating) {
        return isTaken(seating, reservation -> false);
    }

    /** Whether the seating is taken, not counting the reservation that is being moved. */
    public boolean isTakenExcept(Seating seating, Long movingReservationId) {
        return isTaken(seating, reservation -> reservation.getId().equals(movingReservationId));
    }

    private boolean isTaken(Seating seating, Predicate<Reservation> isIgnored) {
        return daysReaching(seating.date())
                .anyMatch(date -> isTakenBySeatingsOn(date, seating, isIgnored));
    }

    /**
     * The days whose seatings can overlap one on this date. A seating is far shorter than a day,
     * so only the evening before and the early morning after can reach across midnight.
     */
    private static Stream<LocalDate> daysReaching(LocalDate date) {
        return Stream.of(date.minusDays(1), date, date.plusDays(1));
    }

    private boolean isTakenBySeatingsOn(LocalDate date, Seating seating,
                                        Predicate<Reservation> isIgnored) {
        boolean heldByBooking = bookings.findConfirmedByDate(date).stream()
                .map(Booking::seating)
                .anyMatch(seating::overlaps);
        boolean heldByReservation = reservations.findByDate(date).stream()
                .filter(isIgnored.negate())
                .map(Reservation::seating)
                .anyMatch(seating::overlaps);
        return heldByBooking || heldByReservation;
    }
}
