package com.selassies.table.service;

import com.selassies.table.exception.NotFoundException;
import com.selassies.table.exception.PartyTooLargeException;
import com.selassies.table.model.Booking;
import com.selassies.table.model.DiningTable;
import com.selassies.table.repository.BookingRepository;
import com.selassies.table.repository.DiningTableRepository;
import org.springframework.stereotype.Component;

/** Places a requested booking: the table must exist, seat the party and be free. */
@Component
public class BookingDesk {

    private final DiningTableRepository tables;
    private final BookingRepository bookings;
    private final SlotGuard slotGuard;

    public BookingDesk(DiningTableRepository tables, BookingRepository bookings,
                       SlotGuard slotGuard) {
        this.tables = tables;
        this.bookings = bookings;
        this.slotGuard = slotGuard;
    }

    /**
     * Saves the requested booking.
     *
     * @throws NotFoundException if the table does not exist
     * @throws PartyTooLargeException if the party is larger than the table's seats
     * @throws com.selassies.table.exception.SlotTakenException if the seating overlaps another
     */
    public Booking place(Booking requestedBooking) {
        DiningTable table = findTable(requestedBooking.tableId());
        if (!table.canSeat(requestedBooking.partySize())) {
            throw new PartyTooLargeException("A party of " + requestedBooking.partySize()
                    + " does not fit table " + table.getLabel()
                    + " (" + table.getSeats() + " seats)");
        }
        return slotGuard.saveIfFree(requestedBooking.seating(),
                () -> bookings.add(requestedBooking));
    }

    private DiningTable findTable(Long tableId) {
        return tables.findById(tableId)
                .orElseThrow(() -> new NotFoundException("Table " + tableId + " not found"));
    }
}
