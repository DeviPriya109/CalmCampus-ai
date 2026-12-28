package com.calmcampus.tasks;

import com.calmcampus.account.SettingsStore;
import com.calmcampus.checkin.CheckIn;
import com.calmcampus.checkin.CheckInStore;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Collects what the planner needs. Plans are not stored: they are worked out again whenever something changes. */
@Service
public class PlanService {

    private final TaskStore tasks;
    private final SettingsStore settings;
    private final CheckInStore checkIns;
    private final Clock clock;

    PlanService(TaskStore tasks, SettingsStore settings, CheckInStore checkIns, Clock clock) {
        this.tasks = tasks;
        this.settings = settings;
        this.checkIns = checkIns;
        this.clock = clock;
    }

    public Planner.Plan planFor(long user) {
        LocalDate today = LocalDate.now(clock);
        boolean wornOut = checkIns.since(user, today.minusDays(1)).stream().reduce((first, last) -> last)
                .filter(CheckIn::wornOut).isPresent();
        return Planner.plan(LocalDateTime.now(clock), tasks.all(user), settings.get(user), tasks.hoursWorkedOn(user, today), wornOut);
    }
}
