package com.calmcampus.tasks;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

/** Every query names the user, so nobody can reach another student's tasks. */
@Repository
public class TaskStore {

    private final JdbcClient db;

    TaskStore(JdbcClient db) {
        this.db = db;
    }

    public List<Task> all(long user) {
        return db.sql("""
                        SELECT t.id, title, course, due, t.hours, coalesce(sum(w.hours), 0) AS hours_done
                        FROM tasks t LEFT JOIN work w ON w.task_id = t.id
                        WHERE user_id = ? GROUP BY t.id ORDER BY due, t.id""")
                .param(user).query(Task.class).list();
    }

    public long add(long user, String title, String course, LocalDate due, int hours) {
        return db.sql("INSERT INTO tasks (user_id, title, course, due, hours) VALUES (?, ?, ?, ?, ?) RETURNING id")
                .params(user, title, course, due, hours).query(Long.class).single();
    }

    void change(long user, long id, String title, String course, LocalDate due, int hours) {
        mustExist(db.sql("UPDATE tasks SET title = ?, course = ?, due = ?, hours = ? WHERE id = ? AND user_id = ?")
                .params(title, course, due, hours, id, user).update());
    }

    void delete(long user, long id) {
        mustExist(db.sql("DELETE FROM tasks WHERE id = ? AND user_id = ?").params(id, user).update());
    }

    public void addHour(long user, long id, LocalDate day) {
        mustExist(db.sql("""
                        INSERT INTO work (task_id, day, hours) SELECT id, ?, 1 FROM tasks WHERE id = ? AND user_id = ?
                        ON CONFLICT (task_id, day) DO UPDATE SET hours = work.hours + 1""")
                .params(day, id, user).update());
    }

    /** Takes back one hour of today, for a click by mistake. */
    @Transactional
    void removeHour(long user, long id, LocalDate day) {
        int deleted = db.sql("""
                        DELETE FROM work WHERE task_id = ? AND day = ? AND hours = 1
                        AND task_id IN (SELECT id FROM tasks WHERE user_id = ?)""")
                .params(id, day, user).update();
        if (deleted == 0) {
            mustExist(db.sql("""
                            UPDATE work SET hours = hours - 1 WHERE task_id = ? AND day = ?
                            AND task_id IN (SELECT id FROM tasks WHERE user_id = ?)""")
                    .params(id, day, user).update());
        }
    }

    public int hoursWorkedOn(long user, LocalDate day) {
        return db.sql("SELECT coalesce(sum(w.hours), 0) FROM work w JOIN tasks t ON t.id = task_id WHERE user_id = ? AND day = ?")
                .params(user, day).query(Integer.class).single();
    }

    private static void mustExist(int rows) {
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found.");
        }
    }
}
