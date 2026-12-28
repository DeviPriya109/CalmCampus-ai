package com.calmcampus.checkin;

import java.time.LocalDate;

/** What a student reported about one day. dueSoon: open hours of work that were due within 7 days on that day. */
public record CheckIn(LocalDate day, int stress, int energy, double sleep, double study, int breaks, int dueSoon) {

    public boolean wornOut() {
        return stress >= 4 && energy <= 2;
    }
}
