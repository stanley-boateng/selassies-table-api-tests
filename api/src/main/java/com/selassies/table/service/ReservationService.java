package com.selassies.table.service;

import com.selassies.table.dto.ReservationRequest;
import com.selassies.table.dto.ReservationResponse;
import com.selassies.table.exception.NotFoundException;
import com.selassies.table.model.Reservation;
import com.selassies.table.repository.DiningTableRepository;
import com.selassies.table.repository.ReservationRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

/** Reads and changes reservations made through the existing /api/reservations routes. */
@Service
public class ReservationService {

    private final ReservationRepository reservations;
    private final DiningTableRepository tables;
    private final SlotGuard slotGuard;

    public ReservationService(ReservationRepository reservations, DiningTableRepository tables,
                              SlotGuard slotGuard) {
        this.reservations = reservations;
        this.tables = tables;
        this.slotGuard = slotGuard;
    }

    /** Returns all reservations ordered by id, or only those on {@code date} when not null. */
    public List<ReservationResponse> list(LocalDate date) {
        List<Reservation> found = date == null
                ? reservations.findAll()
                : reservations.findByDate(date);
        return found.stream().map(ReservationService::toResponse).toList();
    }

    /**
     * Returns the reservation with this id.
     *
     * @throws NotFoundException if no reservation has the id
     */
    public ReservationResponse get(Long id) {
        return toResponse(find(id));
    }

    /**
     * Creates a reservation, sharing the booking lock so it cannot double-book a slot.
     *
     * @throws NotFoundException if the table does not exist
     * @throws com.selassies.table.exception.SlotTakenException if the seating overlaps another
     */
    public ReservationResponse create(ReservationRequest request) {
        requireTable(request.tableId());
        Reservation reservation = toReservation(null, request);
        Reservation saved = slotGuard.saveIfFree(reservation.seating(),
                () -> reservations.save(reservation));
        return toResponse(saved);
    }

    /**
     * Replaces a reservation, sharing the booking lock; it never clashes with its own old seating.
     *
     * @throws NotFoundException if the reservation or the table does not exist
     * @throws com.selassies.table.exception.SlotTakenException if the seating overlaps another
     */
    public ReservationResponse update(Long id, ReservationRequest request) {
        requireReservation(id);
        requireTable(request.tableId());
        Reservation reservation = toReservation(id, request);
        Reservation saved = slotGuard.moveIfFree(id, reservation.seating(),
                () -> reservations.save(reservation));
        return toResponse(saved);
    }

    /**
     * Deletes the reservation with this id.
     *
     * @throws NotFoundException if no reservation has the id
     */
    public void delete(Long id) {
        requireReservation(id);
        reservations.deleteById(id);
    }

    private Reservation find(Long id) {
        return reservations.findById(id).orElseThrow(() -> reservationNotFound(id));
    }

    private void requireReservation(Long id) {
        if (!reservations.existsById(id)) {
            throw reservationNotFound(id);
        }
    }

    private static NotFoundException reservationNotFound(Long id) {
        return new NotFoundException("Reservation " + id + " not found");
    }

    private void requireTable(Long tableId) {
        if (!tables.existsById(tableId)) {
            throw new NotFoundException("Table " + tableId + " not found");
        }
    }

    private static Reservation toReservation(Long id, ReservationRequest request) {
        return new Reservation(id, request.tableId(), request.date(), request.time(),
                request.partySize(), request.guestName(), request.phone());
    }

    static ReservationResponse toResponse(Reservation reservation) {
        return new ReservationResponse(reservation.getId(), reservation.getTableId(),
                reservation.getDate(), reservation.getTime(), reservation.getPartySize(),
                reservation.getGuestName(), reservation.getPhone());
    }
}
