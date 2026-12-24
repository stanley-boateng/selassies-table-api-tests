package com.amalitech.selassiestable.apitests.support;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Turns the day offsets in test data into real dates, using the restaurant's time zone so that
 * "today" means the same day to the tests as it does to the API.
 */
public class RestaurantCalendar {

    private final Clock clock;

    /** Creates a calendar that reads the given clock, normally the restaurant's zone. */
    public RestaurantCalendar(Clock clock) {
        this.clock = clock;
    }

    /** Returns the restaurant's date the given number of days from today; negative is past. */
    public LocalDate daysFromToday(int days) {
        return LocalDate.now(clock).plusDays(days);
    }

    /** The restaurant's local date and time one hour ago, to the minute. */
    public LocalDateTime anHourAgoToTheMinute() {
        return LocalDateTime.now(clock).minusHours(1).truncatedTo(ChronoUnit.MINUTES);
    }
}
