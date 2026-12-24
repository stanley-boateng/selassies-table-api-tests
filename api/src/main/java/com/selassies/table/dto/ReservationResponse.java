package com.selassies.table.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/** A reservation as returned by the /api/reservations routes. */
public record ReservationResponse(Long id, Long tableId, LocalDate date, LocalTime time,
                                  int partySize, String guestName, String phone) {
}
