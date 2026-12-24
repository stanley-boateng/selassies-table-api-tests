package com.amalitech.selassiestable.apitests.support;

import java.time.LocalDate;
import java.time.LocalTime;

/** One seating start on one table: what a booking or reservation holds. */
public record Slot(long tableId, LocalDate date, LocalTime time) {

    /** The same table and date at another time. */
    public Slot at(LocalTime otherTime) {
        return new Slot(tableId, date, otherTime);
    }

    /** The same date and time on another table. */
    public Slot onTable(long otherTableId) {
        return new Slot(otherTableId, date, time);
    }
}
