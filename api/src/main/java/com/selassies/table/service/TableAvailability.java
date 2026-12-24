package com.selassies.table.service;

import com.selassies.table.dto.AvailabilityQuery;
import com.selassies.table.dto.TableResponse;
import com.selassies.table.model.DiningTable;
import com.selassies.table.model.Seating;
import com.selassies.table.repository.DiningTableRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Which tables could take a party at a given time. A read-only snapshot: it takes no lock and
 * holds nothing, so a table listed here can still be booked by someone else first, and the
 * booking itself is what decides (409 SLOT_TAKEN).
 */
@Service
public class TableAvailability {

    private static final Comparator<DiningTable> SMALLEST_FIRST =
            Comparator.comparingInt(DiningTable::getSeats).thenComparing(DiningTable::getId);

    private final SeatingPolicy seatingPolicy;
    private final DiningTableRepository tables;
    private final SlotOccupancy occupancy;

    public TableAvailability(SeatingPolicy seatingPolicy, DiningTableRepository tables,
                             SlotOccupancy occupancy) {
        this.seatingPolicy = seatingPolicy;
        this.tables = tables;
        this.occupancy = occupancy;
    }

    /**
     * Free tables big enough for the party, smallest first so the best fit leads the list.
     *
     * @throws com.selassies.table.exception.InvalidRequestException if the time is in the past,
     *         more than 90 days ahead or after the last seating
     */
    public List<TableResponse> freeTables(AvailabilityQuery query) {
        seatingPolicy.checkBookable(query.date(), query.time());
        return tables.findAll().stream()
                .filter(table -> table.canSeat(query.partySize()))
                .filter(table -> isFree(table, query))
                .sorted(SMALLEST_FIRST)
                .map(TableService::toResponse)
                .toList();
    }

    private boolean isFree(DiningTable table, AvailabilityQuery query) {
        Seating seating = new Seating(table.getId(), query.date(), query.time());
        return !occupancy.isTaken(seating);
    }
}
