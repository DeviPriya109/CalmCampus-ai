package com.calmcampus;

import com.calmcampus.account.Settings;
import com.calmcampus.tasks.Planner;
import com.calmcampus.tasks.Planner.Block;
import com.calmcampus.tasks.Planner.Plan;
import com.calmcampus.tasks.Task;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class PlannerTest {

    private static final LocalDateTime MONDAY = LocalDateTime.of(2026, 3, 2, 9, 0);
    private static final LocalDate TODAY = MONDAY.toLocalDate();

    private static Settings settings(int weekday, int weekend, Integer restDay) {
        return new Settings(LocalTime.of(17, 0), weekday, weekend, restDay, null, false);
    }

    private static Task task(long id, int dueInDays, int hours) {
        return new Task(id, "Task " + id, "", TODAY.plusDays(dueInDays), hours, 0);
    }

    private static List<Integer> load(Plan plan, int days) {
        return plan.days().stream().limit(days).map(d -> d.blocks().size()).toList();
    }

    private static int missing(Plan plan) {
        return plan.unplaced().stream().mapToInt(Planner.Unplaced::hours).sum();
    }

    @Test
    void spreadsWorkEvenlyAndStopsTheDayBeforeTheDeadline() {
        Plan plan = Planner.plan(MONDAY, List.of(task(1, 4, 8)), settings(3, 3, null), 0, false);
        assertThat(load(plan, 6)).containsExactly(2, 2, 2, 2, 0, 0);
        assertThat(plan.unplaced()).isEmpty();
        assertThat(plan.days()).hasSize(14);
    }

    @Test
    void keepsTheRestDayFree() {
        Plan plan = Planner.plan(MONDAY, List.of(task(1, 14, 40)), settings(3, 4, 7), 0, false);
        assertThat(load(plan, 14)).element(6).isEqualTo(0);
        assertThat(load(plan, 14)).element(13).isEqualTo(0);
    }

    @Test
    void addsBreaks() {
        Plan plan = Planner.plan(MONDAY, List.of(task(1, 1, 3)), settings(3, 3, null), 0, false);
        assertThat(plan.days().getFirst().blocks()).extracting(Block::start)
                .containsExactly(LocalTime.of(17, 0), LocalTime.of(18, 0), LocalTime.of(19, 30));
        assertThat(plan.days().getFirst().blocks().getFirst().end()).isEqualTo(LocalTime.of(17, 50));
    }

    @Test
    void saysWhatDoesNotFit() {
        Plan plan = Planner.plan(MONDAY, List.of(task(1, 2, 10), task(2, -3, 1)), settings(3, 3, null), 0, false);
        assertThat(plan.unplaced()).singleElement().satisfies(u -> {
            assertThat(u.taskId()).isEqualTo(1);
            assertThat(u.hours()).isEqualTo(5);
        });
        assertThat(plan.days().getFirst().blocks()).extracting(Block::taskId).contains(2L); // the late task is for today
    }

    @Test
    void countsWorkThatIsAlreadyDoneToday() {
        assertThat(load(Planner.plan(MONDAY, List.of(task(1, 1, 5)), settings(3, 3, null), 2, false), 1)).containsExactly(1);
    }

    @Test
    void neverPlansInThePastOrLateAtNight() {
        Plan evening = Planner.plan(TODAY.atTime(20, 10), List.of(task(1, 1, 5)), settings(5, 5, null), 0, false);
        assertThat(evening.days().getFirst().blocks()).extracting(Block::start).containsExactly(LocalTime.of(20, 30), LocalTime.of(21, 30));
        Plan night = Planner.plan(TODAY.atTime(23, 40), List.of(task(1, 1, 5)), settings(5, 5, null), 0, false);
        assertThat(night.days().getFirst().blocks()).isEmpty();
    }

    @Test
    void givesTiredStudentsLighterDaysOnlyIfEverythingStillFits() {
        Plan relaxed = Planner.plan(MONDAY, List.of(task(1, 5, 12)), settings(3, 3, null), 0, true);
        assertThat(relaxed.lighter()).isTrue();
        assertThat(relaxed.unplaced()).isEmpty();
        assertThat(load(relaxed, 2)).allMatch(hours -> hours <= 2);
        Plan tight = Planner.plan(MONDAY, List.of(task(1, 5, 15)), settings(3, 3, null), 0, true);
        assertThat(tight.lighter()).isFalse();
        assertThat(tight.unplaced()).isEmpty();
    }

    /**
     * The least work that must be left out is known from a formula: for each deadline, compare all work due by then
     * with all hours until then. The planner must reach it, whatever the tasks are.
     */
    @Test
    void neverLeavesOutWorkThatCouldFit() {
        Random random = new Random(1);
        for (int round = 0; round < 500; round++) {
            List<Task> tasks = new ArrayList<>();
            for (int i = 0; i < 1 + random.nextInt(6); i++) {
                tasks.add(task(i, 1 + random.nextInt(12), 1 + random.nextInt(14)));
            }
            Plan plan = Planner.plan(MONDAY, tasks, settings(random.nextInt(5), random.nextInt(5), 1 + random.nextInt(7)), 0, false);
            int least = 0;
            for (Task last : tasks) {
                int work = tasks.stream().filter(t -> !t.due().isAfter(last.due())).mapToInt(Task::hours).sum();
                int time = plan.days().stream().filter(d -> d.date().isBefore(last.due())).mapToInt(Planner.Day::hours).sum();
                least = Math.max(least, work - time);
            }
            assertThat(missing(plan)).isEqualTo(least);
            for (Planner.Day day : plan.days()) {
                assertThat(day.blocks().size()).isLessThanOrEqualTo(day.hours());
                assertThat(day.blocks()).allMatch(b -> day.date().isBefore(tasks.get((int) b.taskId()).due()));
            }
        }
    }
}
