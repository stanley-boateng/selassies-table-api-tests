package com.selassies.table.dto;

import com.selassies.table.model.Booking;
import com.selassies.table.model.BookingStatus;
import java.time.LocalDate;
import java.time.LocalTime;

/** A booking as the API returns it, including whether it is confirmed or cancelled. */
public record BookingResponse(
        Long id,
        Long tableId,
        LocalDate date,
        LocalTime time,
        int partySize,
        String guestName,
        String phone,
        BookingStatus status) {

    /** Copies every field of the booking into its API form. */
    public static BookingResponse from(Booking booking) {
        return new BookingResponse(booking.id(), booking.tableId(), booking.date(),
                booking.time(), booking.partySize(), booking.guestName(), booking.phone(),
                booking.status());
    }
}
