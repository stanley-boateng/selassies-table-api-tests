package com.selassies.table.model;

/** A table in the restaurant, with its label, number of seats and area. */
public class DiningTable {
    private final Long id;
    private final String label;
    private final int seats;
    private final String area;

    /** Creates a table; the id is null until the table is saved. */
    public DiningTable(Long id, String label, int seats, String area) {
        this.id = id;
        this.label = label;
        this.seats = seats;
        this.area = area;
    }

    /** Returns the id, or null for a table not yet saved. */
    public Long getId() {
        return id;
    }

    /** Returns the label staff use for the table, such as T1. */
    public String getLabel() {
        return label;
    }

    /** Returns how many guests the table seats. */
    public int getSeats() {
        return seats;
    }

    /** Returns the part of the restaurant the table is in. */
    public String getArea() {
        return area;
    }

    /** Tells whether a party of this size fits at the table. */
    public boolean canSeat(int partySize) {
        return partySize <= seats;
    }
}
