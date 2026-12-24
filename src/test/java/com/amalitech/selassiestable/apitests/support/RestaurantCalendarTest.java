package com.amalitech.selassiestable.apitests.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class RestaurantCalendarTest {

    @Test
    void daysFromToday_countsFromTheRestaurantsDate_notTheMachinesDate() {
        // 23:30 UTC on 31 Dec is already 1 Jan in Auckland.
        Clock clock = Clock.fixed(Instant.parse("2026-12-31T23:30:00Z"),
                ZoneId.of("Pacific/Auckland"));
        RestaurantCalendar sut = new RestaurantCalendar(clock);

        LocalDate result = sut.daysFromToday(7);

        assertEquals(LocalDate.of(2027, 1, 8), result);
    }

    @Test
    void daysFromToday_acceptsNegativeDays_forDatesInThePast() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-24T12:00:00Z"), ZoneId.of("UTC"));
        RestaurantCalendar sut = new RestaurantCalendar(clock);

        LocalDate result = sut.daysFromToday(-1);

        assertEquals(LocalDate.of(2026, 12, 23), result);
    }
}
