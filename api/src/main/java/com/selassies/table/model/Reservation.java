package com.selassies.table.model;

import java.time.LocalDate;
import java.time.LocalTime;

/** A reservation made through the existing /api/reservations routes. */
public class Reservation {
    private final Long id;
    private final Long tableId;
    private final LocalDate date;
    private final LocalTime time;
    private final int partySize;
    private final String guestName;
    private final String phone;

    /** Creates a reservation; the id is null until it is saved. */
    public Reservation(Long id, Long tableId, LocalDate date, LocalTime time,
                       int partySize, String guestName, String phone) {
        this.id = id;
        this.tableId = tableId;
        this.date = date;
        this.time = time;
        this.partySize = partySize;
        this.guestName = guestName;
        this.phone = phone;
    }

    /** Returns the id, or null for a reservation not yet saved. */
    public Long getId() {
        return id;
    }

    /** Returns the id of the reserved table. */
    public Long getTableId() {
        return tableId;
    }

    /** Returns the date of the reservation. */
    public LocalDate getDate() {
        return date;
    }

    /** Returns the time the seating starts. */
    public LocalTime getTime() {
        return time;
    }

    /** Returns the number of guests. */
    public int getPartySize() {
        return partySize;
    }

    /** Returns the name the reservation is under. */
    public String getGuestName() {
        return guestName;
    }

    /** Returns the phone number to reach the guest. */
    public String getPhone() {
        return phone;
    }

    /** Returns the table, date and start time this reservation holds. */
    public Seating seating() {
        return new Seating(tableId, date, time);
    }
}
