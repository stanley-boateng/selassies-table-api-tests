package com.amalitech.selassiestable.apitests.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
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

    @Test
    void anHourAgoToTheMinute_isInTheRestaurantsZone_andHasNoSeconds() {
        // 18:45:30 UTC is 19:45:30 in Lagos (UTC+1).
        Clock clock = Clock.fixed(Instant.parse("2026-12-24T18:45:30Z"), ZoneId.of("Africa/Lagos"));
        RestaurantCalendar sut = new RestaurantCalendar(clock);

        LocalDateTime result = sut.anHourAgoToTheMinute();

        assertEquals(LocalDateTime.of(2026, 12, 24, 18, 45), result);
    }

    @Test
    void anHourAgoToTheMinute_fallsOnTheDayBefore_inTheFirstHourAfterMidnight() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-24T00:20:00Z"), ZoneId.of("UTC"));
        RestaurantCalendar sut = new RestaurantCalendar(clock);

        LocalDateTime result = sut.anHourAgoToTheMinute();

        assertEquals(LocalDateTime.of(2026, 12, 23, 23, 20), result);
    }
}
