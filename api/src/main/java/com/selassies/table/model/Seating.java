package com.selassies.table.model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** One table held from a start time for one fixed-length seating. */
public record Seating(Long tableId, LocalDate date, LocalTime start) {

    /**
     * How long a party holds its table, in hours. An assumption on the owner's behalf, matching
     * how tables are usually turned; to be confirmed by her.
     */
    public static final int HOURS = 2;

    /** {@link #HOURS} as a duration. */
    public static final Duration LENGTH = Duration.ofHours(HOURS);

    /**
     * Whether the two seatings need the same table at the same time. Date and time are compared
     * together, so a seating that runs past midnight clashes with one early the next day.
     */
    public boolean overlaps(Seating other) {
        return tableId.equals(other.tableId)
                && Duration.between(startsAt(), other.startsAt()).abs().compareTo(LENGTH) < 0;
    }

    private LocalDateTime startsAt() {
        return date.atTime(start);
    }
}
