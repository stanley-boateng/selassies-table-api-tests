package com.selassies.table.model;

import java.time.Instant;

/** One change to a booking, with the booking as it stood right after it. Never changed. */
public record BookingEvent(Long bookingId, BookingEventType type, Instant at, Booking booking) {
}
