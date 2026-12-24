package com.selassies.table.repository;

import com.selassies.table.model.Booking;
import com.selassies.table.model.BookingEvent;
import com.selassies.table.model.BookingEventType;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Repository;

/** History kept in memory, like the rest of the starter: it is lost on restart. */
@Repository
public class InMemoryBookingHistory implements BookingHistory {

    private final List<BookingEvent> events = new CopyOnWriteArrayList<>();
    private final Clock restaurantClock;

    public InMemoryBookingHistory(Clock restaurantClock) {
        this.restaurantClock = restaurantClock;
    }

    @Override
    public void recordCreated(Booking booking) {
        record(booking, BookingEventType.CREATED);
    }

    @Override
    public void recordCancelled(Booking booking) {
        record(booking, BookingEventType.CANCELLED);
    }

    @Override
    public List<BookingEvent> eventsOf(Long bookingId) {
        return events.stream().filter(event -> event.bookingId().equals(bookingId)).toList();
    }

    private void record(Booking booking, BookingEventType type) {
        events.add(new BookingEvent(booking.id(), type, restaurantClock.instant(), booking));
    }
}
