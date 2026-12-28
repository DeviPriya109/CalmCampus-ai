package com.calmcampus.campus;

import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * Campus averages that do not give away what one student answered:
 * only students who agreed, at least 10 of them, one average for each student, and only finished weeks.
 *
 * <p>A finished week is stored once and never changed. Otherwise someone could compare the numbers before and after
 * one student joins, and work out that student's answers.
 */
@Component
class CampusWeeks {

    static final int MIN_STUDENTS = 10;
    private static final int MIN_DAYS = 3; // check-ins a student needs in the week

    record Week(LocalDate week, Integer students, Double stress, Double energy, Double sleep, Double study) {
    }

    private final JdbcClient db;
    private final Clock clock;

    CampusWeeks(JdbcClient db, Clock clock) {
        this.db = db;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "PT1H")
    void closeLastWeek() {
        // Sunday can still be filled in on Monday, so a week is finished on Tuesday.
        LocalDate week = LocalDate.now(clock).minusDays(8).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        int added = db.sql("""
                        WITH student AS (
                            SELECT s.campus_id, avg(stress) AS stress, avg(energy) AS energy, avg(sleep) AS sleep, avg(study) AS study
                            FROM checkins c JOIN settings s USING (user_id)
                            WHERE s.shares AND c.day BETWEEN :week AND :week + 6
                            GROUP BY s.campus_id, user_id HAVING count(*) >= :minDays),
                        campus AS (
                            SELECT campus_id, count(*) AS students, avg(stress) AS stress, avg(energy) AS energy,
                                   avg(sleep) AS sleep, avg(study) AS study
                            FROM student GROUP BY campus_id HAVING count(*) >= :minStudents)
                        INSERT INTO campus_weeks (campus_id, week, students, stress, energy, sleep, study)
                        SELECT c.id, :week, students / 10 * 10, round(stress, 1), round(energy, 1), round(sleep, 1), round(study, 1)
                        FROM campuses c LEFT JOIN campus ON campus_id = c.id WHERE NOT c.demo
                        ON CONFLICT DO NOTHING""")
                .param("week", week, java.sql.Types.DATE).param("minDays", MIN_DAYS).param("minStudents", MIN_STUDENTS).update();
        if (added > 0) {
            LoggerFactory.getLogger(CampusWeeks.class).info("Closed week {} for {} campuses", week, added);
        }
    }

    List<Week> of(long campus) {
        return db.sql("""
                        SELECT week, students, stress, energy, sleep, study FROM
                        (SELECT * FROM campus_weeks WHERE campus_id = ? ORDER BY week DESC LIMIT 12) latest ORDER BY week""")
                .param(campus).query(Week.class).list();
    }
}
