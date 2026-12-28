package com.calmcampus.wellbeing;

import com.calmcampus.checkin.CheckIn;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Wellness alerts from the last 7 days. These are plain rules and not machine learning, so a student can always see
 * why an alert appears. The limits are our own choice. They are not a medical test, and the texts say so.
 */
public final class Signals {

    static final int DAYS_NEEDED = 4;

    public enum Level { NOT_ENOUGH_DAYS, STEADY, WATCH, CARE }

    public record Signal(String title, String reason, String idea) {
    }

    public record Report(Level level, int days, List<Signal> signals) {
    }

    private Signals() {
    }

    public static Report check(List<CheckIn> week, int hoursThatDoNotFit) {
        List<Signal> found = new ArrayList<>();
        if (week.size() >= DAYS_NEEDED) {
            long stressful = count(week, c -> c.stress() >= 4);
            if (stressful >= 4) {
                found.add(new Signal("High stress on most days",
                        "You rated your stress 4 or 5 on %d of %d days.".formatted(stressful, week.size()),
                        "Pick one thing to drop or move this week. Talking to someone you trust helps too."));
            }
            double sleep = average(week, CheckIn::sleep);
            if (sleep < 6.5) {
                found.add(new Signal("Short nights",
                        String.format(Locale.ROOT, "You slept %.1f hours on average. Most adults need at least 7.", sleep),
                        "Set a fixed time to stop studying tonight, one hour before bed."));
            }
            double energy = average(week, CheckIn::energy);
            if (energy <= 2.5) {
                found.add(new Signal("Low energy",
                        String.format(Locale.ROOT, "Your energy was %.1f out of 5 on average.", energy),
                        "Plan one evening without study work this week."));
            }
            long withoutBreaks = count(week, c -> c.study() >= 4 && c.breaks() * 2 < c.study());
            if (withoutBreaks >= 3) {
                found.add(new Signal("Long study days with few breaks",
                        "On %d days you studied 4 hours or more with less than one break for every 2 hours.".formatted(withoutBreaks),
                        "Follow the breaks in your plan: 10 minutes every hour, and a longer one after 2 hours."));
            }
        }
        int aboutTheStudent = found.size();
        if (hoursThatDoNotFit > 0) {
            found.add(new Signal("More work than time",
                    "%d hours of work do not fit before their deadlines.".formatted(hoursThatDoNotFit),
                    "Ask for more time early, or make a task smaller. Working through the night rarely helps."));
        }
        Level level = aboutTheStudent >= 2 ? Level.CARE
                : !found.isEmpty() ? Level.WATCH
                : week.size() < DAYS_NEEDED ? Level.NOT_ENOUGH_DAYS : Level.STEADY;
        return new Report(level, week.size(), found);
    }

    private static long count(List<CheckIn> week, Predicate<CheckIn> rule) {
        return week.stream().filter(rule).count();
    }

    private static double average(List<CheckIn> week, ToDoubleFunction<CheckIn> value) {
        return week.stream().mapToDouble(value).average().orElseThrow();
    }
}
