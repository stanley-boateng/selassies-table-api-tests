package com.selassies.table.service;

import com.selassies.table.dto.BookingResponse;
import com.selassies.table.exception.BookingCancelledException;
import com.selassies.table.exception.IdempotencyKeyReusedException;
import com.selassies.table.exception.RequestInProgressException;
import com.selassies.table.model.Booking;
import com.selassies.table.model.IdempotencyKey;
import com.selassies.table.model.IdempotencyRecord;
import com.selassies.table.repository.BookingHistory;
import com.selassies.table.repository.BookingRepository;
import com.selassies.table.repository.IdempotencyRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Creates each booking at most once per Idempotency-Key. A key moves from IN_PROGRESS to
 * COMPLETED, or to FAILED on any error; a FAILED key may run again with the same request.
 */
@Component
public class IdempotentBookingCreator {

    private final IdempotencyRepository idempotencyRecords;
    private final BookingDesk bookingDesk;
    private final BookingRepository bookings;
    private final BookingHistory history;

    public IdempotentBookingCreator(IdempotencyRepository idempotencyRecords,
                                    BookingDesk bookingDesk, BookingRepository bookings,
                                    BookingHistory history) {
        this.idempotencyRecords = idempotencyRecords;
        this.bookingDesk = bookingDesk;
        this.bookings = bookings;
        this.history = history;
    }

    /**
     * Places the requested booking, or answers a retry with the outcome of the first request.
     *
     * @throws IdempotencyKeyReusedException if the key was used with a different request
     * @throws RequestInProgressException if a request with the key is still being processed
     * @throws BookingCancelledException if the key's booking has been cancelled since
     */
    public BookingCreation create(IdempotencyKey idempotencyKey, Booking requestedBooking) {
        IdempotencyRecord claim =
                IdempotencyRecord.inProgress(idempotencyKey.value(), requestedBooking);
        Optional<IdempotencyRecord> previous = idempotencyRecords.saveIfAbsent(claim);
        if (previous.isEmpty()) {
            return placeClaimed(claim);
        }
        return retry(previous.get(), claim);
    }

    private BookingCreation retry(IdempotencyRecord previous, IdempotencyRecord claim) {
        if (!previous.matches(claim.requestedBooking())) {
            throw new IdempotencyKeyReusedException(previous.key());
        }
        if (previous.isInProgress()) {
            throw new RequestInProgressException(previous.key());
        }
        if (previous.isFailed()) {
            return placeAgain(previous, claim);
        }
        Booking original = bookings.getById(previous.bookingId()).requireConfirmed();
        return BookingCreation.replayed(BookingResponse.from(original));
    }

    /** Nothing was saved last time, so running the request again is safe. */
    private BookingCreation placeAgain(IdempotencyRecord failed, IdempotencyRecord claim) {
        if (!idempotencyRecords.replace(failed, claim)) {
            throw new RequestInProgressException(claim.key());
        }
        return placeClaimed(claim);
    }

    private BookingCreation placeClaimed(IdempotencyRecord claim) {
        Booking saved = placeAndSettleKey(claim);
        history.recordCreated(saved);
        return BookingCreation.created(BookingResponse.from(saved));
    }

    /**
     * Places the booking and settles the key: COMPLETED, or FAILED on any failure. The finally
     * block makes sure no error, expected or not, leaves the key IN_PROGRESS, where every retry
     * would get 409 for ever. The error itself still reaches the caller.
     */
    private Booking placeAndSettleKey(IdempotencyRecord claim) {
        IdempotencyRecord outcome = claim.failed();
        try {
            Booking saved = bookingDesk.place(claim.requestedBooking());
            outcome = claim.completed(saved.id());
            return saved;
        } finally {
            idempotencyRecords.settle(claim, outcome);
        }
    }
}
