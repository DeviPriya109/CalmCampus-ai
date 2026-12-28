package com.calmcampus.tasks;

import java.time.LocalDate;

/** An assignment or exam to prepare. Hours are whole numbers, because the planner works in blocks of one hour. */
public record Task(long id, String title, String course, LocalDate due, int hours, int hoursDone) {

    public int hoursLeft() {
        return Math.max(0, hours - hoursDone);
    }
}
