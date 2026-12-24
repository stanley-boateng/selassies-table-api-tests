package com.selassies.table.service;

import com.selassies.table.dto.BookingEventResponse;
import com.selassies.table.dto.BookingRequest;
import com.selassies.table.dto.BookingResponse;
import com.selassies.table.exception.BookingCancelledException;
import com.selassies.table.exception.InvalidRequestException;
import com.selassies.table.exception.NotFoundException;
import com.selassies.table.model.Booking;
import com.selassies.table.model.IdempotencyKey;
import com.selassies.table.repository.BookingHistory;
import com.selassies.table.repository.BookingRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Creates, reads and cancels bookings, and reports their history. Cancelling keeps the booking
 * and records an event instead of removing it.
 */
@Service
public class BookingService {

    private final SeatingPolicy seatingPolicy;
    private final IdempotentBookingCreator creator;
    private final BookingRepository bookings;
    private final BookingHistory history;

    public BookingService(SeatingPolicy seatingPolicy, IdempotentBookingCreator creator,
                          BookingRepository bookings, BookingHistory history) {
        this.seatingPolicy = seatingPolicy;
        this.creator = creator;
        this.bookings = bookings;
        this.history = history;
    }

    /**
     * Creates a booking once per Idempotency-Key. A retry with the same key and request gets the
     * original booking back instead of a second one.
     *
     * @throws InvalidRequestException if the start is in the past, more than 90 days ahead or
     *     after the last seating
     * @see IdempotentBookingCreator#create for the refusals that depend on the key and the table
     */
    public BookingCreation create(IdempotencyKey idempotencyKey, BookingRequest request) {
        Booking requestedBooking = Booking.confirmed(request.tableId(), request.date(),
                request.time(), request.partySize(), request.guestName(), request.phone());
        seatingPolicy.checkBookable(requestedBooking.date(), requestedBooking.time());
        return creator.create(idempotencyKey, requestedBooking);
    }

    /**
     * Returns one live booking.
     *
     * @throws NotFoundException if no booking has the id
     * @throws BookingCancelledException if the booking was cancelled
     */
    public BookingResponse get(Long id) {
        return BookingResponse.from(bookings.getById(id).requireConfirmed());
    }

    /** Returns the confirmed bookings of one date, earliest seating first. */
    public List<BookingResponse> list(LocalDate date) {
        return bookings.findConfirmedByDate(date).stream().map(BookingResponse::from).toList();
    }

    /**
     * Cancels a booking; nothing is removed. Cancelling again changes nothing and adds no event.
     *
     * @throws NotFoundException if no booking has the id
     */
    public void cancel(Long id) {
        Booking booking = bookings.getById(id);
        Booking cancelled = booking.cancelled();
        if (!booking.isCancelled() && bookings.replace(booking, cancelled)) {
            history.recordCancelled(cancelled);
        }
    }

    /**
     * Returns everything that happened to a booking, oldest first, cancelled or not.
     *
     * @throws NotFoundException if no booking has the id
     */
    public List<BookingEventResponse> history(Long id) {
        bookings.requireExists(id);
        return history.eventsOf(id).stream().map(BookingEventResponse::from).toList();
    }
}
