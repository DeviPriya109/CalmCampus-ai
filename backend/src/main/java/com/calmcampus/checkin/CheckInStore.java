package com.calmcampus.checkin;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class CheckInStore {

    private final JdbcClient db;

    CheckInStore(JdbcClient db) {
        this.db = db;
    }

    /** Oldest first. */
    public List<CheckIn> since(long user, LocalDate first) {
        return db.sql("""
                        SELECT day, stress, energy, sleep, study, breaks, due_soon FROM checkins
                        WHERE user_id = ? AND day >= ? ORDER BY day""")
                .params(user, first).query(CheckIn.class).list();
    }

    public List<CheckIn> all(long user) {
        return since(user, LocalDate.of(2000, 1, 1));
    }

    public void save(long user, CheckIn c) {
        db.sql("""
                        INSERT INTO checkins (user_id, day, stress, energy, sleep, study, breaks, due_soon) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT (user_id, day) DO UPDATE SET stress = excluded.stress, energy = excluded.energy, sleep = excluded.sleep,
                            study = excluded.study, breaks = excluded.breaks, due_soon = excluded.due_soon""")
                .params(user, c.day(), c.stress(), c.energy(), c.sleep(), c.study(), c.breaks(), c.dueSoon()).update();
    }
}
