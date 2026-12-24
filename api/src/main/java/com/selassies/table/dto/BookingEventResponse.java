package com.selassies.table.dto;

import com.selassies.table.model.BookingEvent;
import com.selassies.table.model.BookingEventType;
import java.time.Instant;

/** One entry of a booking's history: what happened, when, and the booking as it was then. */
public record BookingEventResponse(BookingEventType type, Instant at, BookingResponse booking) {

    /** Copies the event, with its booking in API form. */
    public static BookingEventResponse from(BookingEvent event) {
        return new BookingEventResponse(event.type(), event.at(),
                BookingResponse.from(event.booking()));
    }
}
