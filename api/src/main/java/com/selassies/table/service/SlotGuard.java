package com.selassies.table.service;

import com.selassies.table.exception.SlotTakenException;
import com.selassies.table.model.Seating;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Makes "is the slot free?" and "save it" one step. Bookings and legacy reservations go through
 * the same lock, so nothing can be saved between another request's check and its save.
 *
 * <p>One lock for the whole restaurant: a restaurant takes a few bookings a minute and the
 * locked work is a lookup in memory, so the wait is negligible. The guarantee holds within one
 * running instance only.
 */
@Component
public class SlotGuard {

    private final ReentrantLock lock = new ReentrantLock();
    private final SlotOccupancy occupancy;

    public SlotGuard(SlotOccupancy occupancy) {
        this.occupancy = occupancy;
    }

    /**
     * Runs the save if no booking or reservation overlaps the seating.
     *
     * @throws SlotTakenException if the seating overlaps another one on the same table
     */
    public <T> T saveIfFree(Seating seating, Supplier<T> save) {
        return runIfFree(seating, () -> occupancy.isTaken(seating), save);
    }

    /**
     * Runs the save if the seating is free, not counting the reservation being moved.
     *
     * @throws SlotTakenException if the seating overlaps another one on the same table
     */
    public <T> T moveIfFree(Long reservationId, Seating seating, Supplier<T> save) {
        return runIfFree(seating, () -> occupancy.isTakenExcept(seating, reservationId), save);
    }

    private <T> T runIfFree(Seating seating, BooleanSupplier isTaken, Supplier<T> save) {
        lock.lock();
        try {
            if (isTaken.getAsBoolean()) {
                throw new SlotTakenException(seating);
            }
            return save.get();
        } finally {
            lock.unlock();
        }
    }
}
