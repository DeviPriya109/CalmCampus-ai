package com.calmcampus.account;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class SettingsStore {

    private final JdbcClient db;

    SettingsStore(JdbcClient db) {
        this.db = db;
    }

    public Settings get(long user) {
        return db.sql("""
                        SELECT day_start, weekday_hours, weekend_hours, rest_day, c.name AS campus, shares
                        FROM settings LEFT JOIN campuses c ON c.id = campus_id WHERE user_id = ?""")
                .param(user).query(Settings.class).optional().orElse(Settings.DEFAULT);
    }

    @Transactional
    public void save(long user, Settings s) {
        Long campus = s.campus() == null || s.campus().isBlank() ? null : campusNamed(s.campus().strip().replaceAll("\\s+", " "));
        if (s.shares() && campus == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Enter your campus to take part in its averages.");
        }
        db.sql("""
                        INSERT INTO settings (user_id, day_start, weekday_hours, weekend_hours, rest_day, campus_id, shares)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT (user_id) DO UPDATE SET day_start = excluded.day_start, weekday_hours = excluded.weekday_hours,
                            weekend_hours = excluded.weekend_hours, rest_day = excluded.rest_day,
                            campus_id = excluded.campus_id, shares = excluded.shares""")
                .params(user, s.dayStart(), s.weekdayHours(), s.weekendHours(), s.restDay(), campus, s.shares()).update();
    }

    /** Finds the campus, or adds it. Capital letters do not matter. */
    private long campusNamed(String name) {
        db.sql("INSERT INTO campuses (name) VALUES (?) ON CONFLICT DO NOTHING").param(name).update();
        return db.sql("SELECT id FROM campuses WHERE lower(name) = lower(?)").param(name).query(Long.class).single();
    }
}
