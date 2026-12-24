package com.selassies.table.repository;

import com.selassies.table.model.Booking;
import com.selassies.table.model.BookingEvent;
import java.util.List;

/**
 * The record of what happened to bookings. Entries are only ever added. Kept behind this
 * interface so that moving history to a database means replacing one implementation.
 */
public interface BookingHistory {

    /** Adds a CREATED event holding the booking as it was saved. */
    void recordCreated(Booking booking);

    /** Adds a CANCELLED event holding the booking as it was cancelled. */
    void recordCancelled(Booking booking);

    /** The events of one booking, oldest first. */
    List<BookingEvent> eventsOf(Long bookingId);
}
