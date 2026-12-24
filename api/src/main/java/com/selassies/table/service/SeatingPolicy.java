package com.selassies.table.service;

import com.selassies.table.exception.InvalidRequestException;
import com.selassies.table.model.Seating;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import org.springframework.stereotype.Component;

/**
 * When a seating may start: not in the past, not beyond the booking horizon, and no later than
 * the last seating.
 */
@Component
public class SeatingPolicy {

    private static final int HOURS_IN_A_DAY = 24;

    /**
     * Every seating must end by midnight, so the last one starts one seating length before it:
     * 22:00 for a 2-hour seating. An assumption on the owner's behalf, to be confirmed by her.
     */
    public static final int LAST_SEATING_HOUR = HOURS_IN_A_DAY - Seating.HOURS;

    /**
     * How many days ahead a seating may be booked, counted from today. An assumption on the
     * owner's behalf, to be confirmed by her.
     */
    public static final int HORIZON_DAYS = 90;

    static final LocalTime LAST_SEATING = LocalTime.of(LAST_SEATING_HOUR, 0);
    static final Period BOOKING_HORIZON = Period.ofDays(HORIZON_DAYS);

    private final Clock restaurantClock;

    public SeatingPolicy(Clock restaurantClock) {
        this.restaurantClock = restaurantClock;
    }

    /**
     * Checks the date and time together against the restaurant's clock.
     *
     * @throws InvalidRequestException if the start is in the past, beyond the booking horizon
     *     or after the last seating
     */
    public void checkBookable(LocalDate date, LocalTime time) {
        if (LocalDateTime.of(date, time).isBefore(LocalDateTime.now(restaurantClock))) {
            throw new InvalidRequestException("date", "date and time must not be in the past");
        }
        if (isBeyondHorizon(date)) {
            throw new InvalidRequestException("date",
                    "must be no more than " + BOOKING_HORIZON.getDays() + " days ahead");
        }
        if (time.isAfter(LAST_SEATING)) {
            throw new InvalidRequestException("time",
                    "must be no later than the last seating at " + LAST_SEATING);
        }
    }

    private boolean isBeyondHorizon(LocalDate date) {
        LocalDate furthestBookableDate = LocalDate.now(restaurantClock).plus(BOOKING_HORIZON);
        return date.isAfter(furthestBookableDate);
    }
}
