package com.selassies.table.controller;

import com.selassies.table.dto.AvailabilityQuery;
import com.selassies.table.dto.TableResponse;
import com.selassies.table.service.TableAvailability;
import jakarta.validation.Valid;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Serves the lookup of tables free for a party at a given date and time. */
@RestController
public class AvailabilityController implements AvailabilityApi {

    private final TableAvailability availability;

    public AvailabilityController(TableAvailability availability) {
        this.availability = availability;
    }

    @Override
    @GetMapping("/api/tables/availability")
    public List<TableResponse> freeTables(@ParameterObject @Valid AvailabilityQuery query) {
        return availability.freeTables(query);
    }
}
