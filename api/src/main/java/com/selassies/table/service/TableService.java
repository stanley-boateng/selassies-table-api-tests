package com.selassies.table.service;

import com.selassies.table.dto.TableRequest;
import com.selassies.table.dto.TableResponse;
import com.selassies.table.exception.NotFoundException;
import com.selassies.table.model.DiningTable;
import com.selassies.table.repository.DiningTableRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** Reads and changes the restaurant's tables. */
@Service
public class TableService {

    private final DiningTableRepository tables;

    public TableService(DiningTableRepository tables) {
        this.tables = tables;
    }

    /** Returns all tables ordered by id. */
    public List<TableResponse> list() {
        return tables.findAll().stream().map(TableService::toResponse).toList();
    }

    /**
     * Returns the table with this id.
     *
     * @throws NotFoundException if no table has the id
     */
    public TableResponse get(Long id) {
        return toResponse(find(id));
    }

    /** Adds a table under a newly assigned id and returns it. */
    public TableResponse create(TableRequest request) {
        DiningTable table = new DiningTable(null, request.label(), request.seats(), request.area());
        return toResponse(tables.save(table));
    }

    /**
     * Overwrites the table with this id and returns it.
     *
     * @throws NotFoundException if no table has the id
     */
    public TableResponse update(Long id, TableRequest request) {
        requireTable(id);
        DiningTable table = new DiningTable(id, request.label(), request.seats(), request.area());
        return toResponse(tables.save(table));
    }

    /**
     * Removes the table with this id, even when reservations or bookings still use it.
     *
     * @throws NotFoundException if no table has the id
     */
    public void delete(Long id) {
        requireTable(id);
        tables.deleteById(id);
    }

    private DiningTable find(Long id) {
        return tables.findById(id).orElseThrow(() -> tableNotFound(id));
    }

    private void requireTable(Long id) {
        if (!tables.existsById(id)) {
            throw tableNotFound(id);
        }
    }

    private static NotFoundException tableNotFound(Long id) {
        return new NotFoundException("Table " + id + " not found");
    }

    static TableResponse toResponse(DiningTable table) {
        return new TableResponse(table.getId(), table.getLabel(), table.getSeats(),
                table.getArea());
    }
}
