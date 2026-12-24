package com.selassies.table.model;

import com.selassies.table.exception.BookingCancelledException;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A guest's claim on one table for one seating. The id is null until the booking is saved.
 */
public record Booking(
        Long id,
        Long tableId,
        LocalDate date,
        LocalTime time,
        int partySize,
        String guestName,
        String phone,
        BookingStatus status) {

    /** Returns a new, unsaved booking (no id) that is confirmed. */
    public static Booking confirmed(Long tableId, LocalDate date, LocalTime time,
                                    int partySize, String guestName, String phone) {
        return new Booking(null, tableId, date, time, partySize, guestName, phone,
                BookingStatus.CONFIRMED);
    }

    /** Tells whether the booking was cancelled. */
    public boolean isCancelled() {
        return status == BookingStatus.CANCELLED;
    }

    /** Returns a copy of this booking marked cancelled; this booking is unchanged. */
    public Booking cancelled() {
        return new Booking(id, tableId, date, time, partySize, guestName, phone,
                BookingStatus.CANCELLED);
    }

    /**
     * Returns this booking if it is still live.
     *
     * @throws BookingCancelledException if it was cancelled
     */
    public Booking requireConfirmed() {
        if (isCancelled()) {
            throw new BookingCancelledException(id);
        }
        return this;
    }

    /** Returns the table, date and start time this booking holds. */
    public Seating seating() {
        return new Seating(tableId, date, time);
    }

    /** Returns a copy of this booking with the given id; this booking is unchanged. */
    public Booking withId(Long newId) {
        return new Booking(newId, tableId, date, time, partySize, guestName, phone, status);
    }
}
