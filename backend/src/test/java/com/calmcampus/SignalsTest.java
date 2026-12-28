package com.calmcampus;

import com.calmcampus.checkin.CheckIn;
import com.calmcampus.wellbeing.Signals;
import com.calmcampus.wellbeing.Signals.Level;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SignalsTest {

    private static List<CheckIn> days(int count, int stress, int energy, double sleep, double study, int breaks) {
        return Collections.nCopies(count, new CheckIn(LocalDate.of(2026, 3, 2), stress, energy, sleep, study, breaks, 0));
    }

    private static List<String> titles(Signals.Report report) {
        return report.signals().stream().map(Signals.Signal::title).toList();
    }

    @Test
    void aGoodWeekHasNoSignals() {
        assertThat(Signals.check(days(7, 3, 3, 7, 5, 3), 0)).isEqualTo(new Signals.Report(Level.STEADY, 7, List.of()));
    }

    @Test
    void threeDaysAreNotEnoughToJudge() {
        assertThat(Signals.check(days(3, 5, 1, 4, 9, 0), 0).level()).isEqualTo(Level.NOT_ENOUGH_DAYS);
    }

    @Test
    void eachRuleHasItsOwnReason() {
        assertThat(titles(Signals.check(days(4, 4, 3, 7, 2, 2), 0))).containsExactly("High stress on most days");
        assertThat(titles(Signals.check(days(4, 3, 3, 6.4, 2, 2), 0))).containsExactly("Short nights");
        assertThat(titles(Signals.check(days(4, 3, 2, 7, 2, 2), 0))).containsExactly("Low energy");
        assertThat(titles(Signals.check(days(4, 3, 3, 7, 5, 2), 0))).containsExactly("Long study days with few breaks");
        assertThat(Signals.check(days(4, 4, 3, 7, 2, 2), 0).signals().getFirst().reason())
                .isEqualTo("You rated your stress 4 or 5 on 4 of 4 days.");
    }

    @Test
    void twoSignalsTogetherAskForMoreCare() {
        assertThat(Signals.check(days(5, 4, 3, 7, 2, 2), 0).level()).isEqualTo(Level.WATCH);
        assertThat(Signals.check(days(5, 4, 2, 7, 2, 2), 0).level()).isEqualTo(Level.CARE);
        assertThat(Signals.check(List.of(), 6).level()).isEqualTo(Level.WATCH); // too much work, but nothing about the student
    }
}
