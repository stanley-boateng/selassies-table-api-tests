package com.selassies.table.dto;

/** A table as returned by the /api/tables routes. */
public record TableResponse(Long id, String label, int seats, String area) {
}
