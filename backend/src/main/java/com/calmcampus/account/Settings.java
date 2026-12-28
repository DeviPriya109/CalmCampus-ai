package com.calmcampus.account;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

/** How a student wants to study, and whether they count in the campus averages. restDay: 1 is Monday, null is none. */
public record Settings(
        @NotNull(message = "Choose a start time.") LocalTime dayStart,
        @Min(value = 0, message = "Use 0 to 10 hours a day.") @Max(value = 10, message = "Use 0 to 10 hours a day.") int weekdayHours,
        @Min(value = 0, message = "Use 0 to 10 hours a day.") @Max(value = 10, message = "Use 0 to 10 hours a day.") int weekendHours,
        @Min(1) @Max(7) Integer restDay,
        @Size(max = 100, message = "The campus name is too long.") String campus,
        boolean shares) {

    static final Settings DEFAULT = new Settings(LocalTime.of(17, 0), 3, 4, 7, null, false);
}
