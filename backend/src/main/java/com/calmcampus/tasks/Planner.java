package com.calmcampus.tasks;

import com.calmcampus.account.Settings;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns open tasks into a study plan with breaks. It has no database and no clock, so it is easy to test.
 *
 * <p>Work is split into blocks of one hour (50 minutes of work, 10 minutes of rest). Tasks are taken in the order of
 * their deadlines. Each block goes to the day with the lightest load on which it can still be done in time.
 *
 * <p>This loses no work that could fit: a task that comes later may use every day an earlier task may use, and more.
 * So it does not matter which of the free hours the earlier task took, only how many.
 */
public final class Planner {

    static final LocalTime DAY_END = LocalTime.of(23, 0);
    private static final int BLOCKS_BEFORE_REST = 2;
    private static final int REST_MINUTES = 30;
    private static final int DAYS_SHOWN = 14;

    public record Block(LocalTime start, LocalTime end, long taskId, String title, String course) {
    }

    /** hours: what this day can take. */
    public record Day(LocalDate date, int hours, List<Block> blocks) {
    }

    public record Unplaced(long taskId, String title, LocalDate due, int hours) {
    }

    /** lighter: today and tomorrow were planned with less work because the student is worn out. */
    public record Plan(List<Day> days, List<Unplaced> unplaced, boolean lighter) {
    }

    private Planner() {
    }

    /** A worn out student gets two lighter days, but only if everything still gets done in time. */
    public static Plan plan(LocalDateTime now, List<Task> tasks, Settings settings, int workedToday, boolean wornOut) {
        Plan normal = plan(now, tasks, settings, workedToday, 0);
        if (!wornOut) {
            return normal;
        }
        Plan lighter = plan(now, tasks, settings, workedToday, 2);
        return missing(lighter) > missing(normal) ? normal : lighter;
    }

    private static int missing(Plan plan) {
        return plan.unplaced().stream().mapToInt(Unplaced::hours).sum();
    }

    private static Plan plan(LocalDateTime now, List<Task> tasks, Settings settings, int workedToday, int lightDays) {
        LocalDate today = now.toLocalDate();
        List<Task> open = tasks.stream().filter(t -> t.hoursLeft() > 0).sorted(Comparator.comparing(Task::due)).toList();
        LocalDate end = today.plusDays(DAYS_SHOWN - 1);
        if (!open.isEmpty() && lastDay(open.getLast(), today).isAfter(end)) {
            end = lastDay(open.getLast(), today);
        }

        Map<LocalDate, Integer> capacity = new LinkedHashMap<>();
        Map<LocalDate, List<Task>> work = new LinkedHashMap<>();
        for (LocalDate day = today; !day.isAfter(end); day = day.plusDays(1)) {
            int hours = wantedHours(day, settings);
            if (day.isBefore(today.plusDays(lightDays))) {
                hours = hours * 2 / 3;
            }
            if (day.equals(today)) {
                hours = Math.max(0, hours - workedToday);
            }
            capacity.put(day, Math.min(hours, blocksThatFit(startOf(day, now, settings))));
            work.put(day, new ArrayList<>());
        }

        List<Unplaced> unplaced = new ArrayList<>();
        for (Task task : open) {
            int left = task.hoursLeft();
            while (left > 0) {
                LocalDate day = lightestDay(lastDay(task, today), capacity, work);
                if (day == null) {
                    unplaced.add(new Unplaced(task.id(), task.title(), task.due(), left));
                    break;
                }
                work.get(day).add(task);
                left--;
            }
        }
        List<Day> days = work.keySet().stream().limit(DAYS_SHOWN)
                .map(day -> new Day(day, capacity.get(day), timetable(startOf(day, now, settings), work.get(day)))).toList();
        return new Plan(days, unplaced, lightDays > 0);
    }

    /** Work ends the day before the deadline. Late tasks and tasks due today are for today. */
    private static LocalDate lastDay(Task task, LocalDate today) {
        LocalDate dayBefore = task.due().minusDays(1);
        return dayBefore.isBefore(today) ? today : dayBefore;
    }

    private static int wantedHours(LocalDate day, Settings settings) {
        DayOfWeek weekday = day.getDayOfWeek();
        if (settings.restDay() != null && weekday.getValue() == settings.restDay()) {
            return 0;
        }
        return weekday.getValue() >= 6 ? settings.weekendHours() : settings.weekdayHours();
    }

    /** The day whose hours would be used least after one more block, or null if every day is full. */
    private static LocalDate lightestDay(LocalDate last, Map<LocalDate, Integer> capacity, Map<LocalDate, List<Task>> work) {
        LocalDate best = null;
        double lowest = 1.0001; // a full day is exactly 1
        for (LocalDate day : work.keySet()) {
            if (day.isAfter(last)) {
                break;
            }
            double load = (work.get(day).size() + 1.0) / capacity.get(day); // 0 hours give infinity
            if (load < lowest - 1e-9) {
                best = day;
                lowest = load;
            }
        }
        return best;
    }

    /** Today cannot start in the past: use the next half hour. */
    private static LocalTime startOf(LocalDate day, LocalDateTime now, Settings settings) {
        LocalTime start = settings.dayStart();
        if (!day.equals(now.toLocalDate()) || !now.toLocalTime().isAfter(start)) {
            return start;
        }
        if (now.getHour() >= DAY_END.getHour()) {
            return DAY_END;
        }
        return now.getMinute() < 30 ? LocalTime.of(now.getHour(), 30) : LocalTime.of(now.getHour() + 1, 0);
    }

    private static int blocksThatFit(LocalTime start) {
        int minutes = (DAY_END.toSecondOfDay() - start.toSecondOfDay()) / 60;
        int blocks = 0;
        while ((blocks + 1) * 60 + blocks / BLOCKS_BEFORE_REST * REST_MINUTES <= minutes) {
            blocks++;
        }
        return blocks;
    }

    private static List<Block> timetable(LocalTime start, List<Task> tasks) {
        List<Block> blocks = new ArrayList<>();
        LocalTime time = start;
        for (Task task : tasks) {
            if (!blocks.isEmpty() && blocks.size() % BLOCKS_BEFORE_REST == 0) {
                time = time.plusMinutes(REST_MINUTES);
            }
            blocks.add(new Block(time, time.plusMinutes(50), task.id(), task.title(), task.course()));
            time = time.plusMinutes(60);
        }
        return blocks;
    }
}
