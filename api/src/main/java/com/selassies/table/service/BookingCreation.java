package com.selassies.table.service;

import com.selassies.table.dto.BookingResponse;

/**
 * The outcome of a create request: the booking, and whether it was replayed for a retry rather
 * than created by this request.
 */
public record BookingCreation(BookingResponse booking, boolean replayed) {

    static BookingCreation created(BookingResponse booking) {
        return new BookingCreation(booking, false);
    }

    static BookingCreation replayed(BookingResponse booking) {
        return new BookingCreation(booking, true);
    }
}
