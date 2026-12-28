package com.calmcampus.demo;

import com.calmcampus.account.Settings;
import com.calmcampus.account.SettingsStore;
import com.calmcampus.checkin.CheckIn;
import com.calmcampus.checkin.CheckInStore;
import com.calmcampus.tasks.TaskStore;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Random;

/** Invented data for demo accounts. The app marks these accounts, and they never count for a real campus. */
@Component
public class DemoData {

    static final int DAYS = 63;
    private static final int MAX_ACCOUNTS = 200;
    private static final String CAMPUS = "Example campus (invented data)";

    private final JdbcClient db;
    private final TaskStore tasks;
    private final CheckInStore checkIns;
    private final SettingsStore settings;
    private final Clock clock;

    DemoData(JdbcClient db, TaskStore tasks, CheckInStore checkIns, SettingsStore settings, Clock clock) {
        this.db = db;
        this.tasks = tasks;
        this.checkIns = checkIns;
        this.settings = settings;
        this.clock = clock;
    }

    /** Demo accounts live for one day. */
    @Scheduled(fixedDelayString = "PT1H")
    void deleteOld() {
        db.sql("DELETE FROM users WHERE demo AND created_at < now() - interval '1 day'").update();
    }

    /** Call this before creating the account, so a refused visitor leaves nothing behind. */
    public void checkRoom() {
        if (db.sql("SELECT count(*) FROM users WHERE demo").query(Integer.class).single() >= MAX_ACCOUNTS) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Many people are trying the demo. Please come back later.");
        }
    }

    @Transactional
    public void fill(long user) {
        LocalDate today = LocalDate.now(clock);
        addCampus(today);
        settings.save(user, new Settings(LocalTime.of(17, 0), 3, 4, DayOfWeek.SUNDAY.getValue(), CAMPUS, true));
        addTasks(user, today);
        addCheckIns(user, today);
    }

    private void addTasks(long user, LocalDate today) {
        long report = tasks.add(user, "Database project report", "DBMS", today.plusDays(4), 7);
        tasks.addHour(user, report, today.minusDays(1));
        tasks.addHour(user, report, today.minusDays(2));
        tasks.add(user, "Assignment 3: scheduling", "Operating Systems", today.plusDays(3), 4);
        tasks.add(user, "Mid-term revision", "Computer Networks", today.plusDays(9), 10);
        tasks.add(user, "Lab record", "Machine Learning", today.plusDays(6), 3);
        tasks.add(user, "Seminar slides", "Technical Communication", today.plusDays(13), 5);
        long done = tasks.add(user, "Problem sheet 5", "Discrete Mathematics", today.minusDays(2), 1);
        tasks.addHour(user, done, today.minusDays(3));
    }

    /** Stress follows the workload and the sleep of the last two nights, plus chance. Work piles up towards the end. */
    private void addCheckIns(long user, LocalDate today) {
        Random random = new Random(9); // chosen because this student shows every feature of the app
        double mood = 0;
        CheckIn before = null;
        for (int i = DAYS; i >= 1; i--) {
            LocalDate day = today.minusDays(i);
            double wave = Math.sin((DAYS - i) / 6.5) + (i < 14 ? 1.3 - i / 14.0 : 0);
            int dueSoon = (int) Math.max(0, Math.round(12 + 7 * wave + 2.5 * random.nextGaussian()));
            double study = half(clamp(2.5 + dueSoon / 7.0 + 0.8 * random.nextGaussian(), 0, 9));
            double sleep = half(clamp(7.4 - dueSoon / 18.0 + 1.1 * random.nextGaussian(), 4, 10));
            double lastSleep = before == null ? 7 : before.sleep();
            mood = 0.1 * mood + 0.055 * (dueSoon - 12) - 0.15 * (sleep - 7) - 0.65 * (lastSleep - 7) + 0.3 * random.nextGaussian();
            int stress = (int) Math.round(clamp(2.8 + mood, 1, 5));
            int energy = (int) Math.round(clamp(3.3 + 0.6 * (sleep - 7) - 0.3 * mood + 0.5 * random.nextGaussian(), 1, 5));
            int breaks = (int) clamp(Math.round(study / 1.6 + random.nextGaussian()), 0, 8);
            CheckIn checkIn = new CheckIn(day, stress, energy, sleep, study, breaks, dueSoon);
            before = checkIn;
            if (i == 1 || random.nextDouble() > 0.06) { // nobody checks in every day
                checkIns.save(user, checkIn);
            }
        }
    }

    private void addCampus(LocalDate today) {
        db.sql("INSERT INTO campuses (name, demo) VALUES (?, true) ON CONFLICT DO NOTHING").param(CAMPUS).update();
        LocalDate monday = today.minusDays(8).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for (int i = 0; i < 9; i++) {
            LocalDate week = monday.minusWeeks(i);
            Random random = new Random(week.toEpochDay());
            double load = Math.sin(week.toEpochDay() / 7.0 / 1.6);
            db.sql("""
                            INSERT INTO campus_weeks (campus_id, week, students, stress, energy, sleep, study)
                            SELECT id, ?, ?, round(?::numeric, 1), round(?::numeric, 1), round(?::numeric, 1), round(?::numeric, 1)
                            FROM campuses WHERE name = ? ON CONFLICT DO NOTHING""")
                    .params(week, 40 + 10 * random.nextInt(3), 3 + 0.5 * load + 0.1 * random.nextGaussian(),
                            3.2 - 0.3 * load + 0.1 * random.nextGaussian(), 6.9 - 0.4 * load + 0.1 * random.nextGaussian(),
                            3.6 + 0.9 * load + 0.1 * random.nextGaussian(), CAMPUS).update();
        }
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }

    private static double half(double value) {
        return Math.round(value * 2) / 2.0;
    }
}
