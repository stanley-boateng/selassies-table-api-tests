package com.selassies.table.controller;

import com.selassies.table.dto.TableRequest;
import com.selassies.table.dto.TableResponse;
import com.selassies.table.service.TableService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Serves the /api/tables routes for listing and managing the restaurant's tables. */
@RestController
@RequestMapping("/api/tables")
public class TableController implements TableApi {

    private final TableService service;

    public TableController(TableService service) {
        this.service = service;
    }

    /** Returns all tables ordered by id. */
    @Override
    @GetMapping
    public List<TableResponse> list() {
        return service.list();
    }

    /** Returns the table with this id, or 404 Not Found if there is none. */
    @Override
    @GetMapping("/{id}")
    public TableResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    /** Adds a table and answers 201 Created with its URL in the Location header. */
    @Override
    @PostMapping
    public ResponseEntity<TableResponse> create(@Valid @RequestBody TableRequest request) {
        TableResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** Overwrites the table with this id, or answers 404 Not Found if there is none. */
    @Override
    @PutMapping("/{id}")
    public TableResponse update(@PathVariable Long id, @Valid @RequestBody TableRequest request) {
        return service.update(id, request);
    }

    /** Removes the table with this id and answers 204 No Content, or 404 if unknown. */
    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
