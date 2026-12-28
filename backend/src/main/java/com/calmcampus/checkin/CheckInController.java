package com.calmcampus.checkin;

import com.calmcampus.account.SignedInUser;
import com.calmcampus.tasks.Task;
import com.calmcampus.tasks.TaskStore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/checkins")
class CheckInController {

    record CheckInRequest(
            @Min(value = 1, message = "Choose your stress level.") @Max(5) int stress,
            @Min(value = 1, message = "Choose your energy level.") @Max(5) int energy,
            @Min(value = 0, message = "Use 0 to 16 hours of sleep.") @Max(value = 16, message = "Use 0 to 16 hours of sleep.") double sleep,
            @Min(value = 0, message = "Use 0 to 16 hours of study.") @Max(value = 16, message = "Use 0 to 16 hours of study.") double study,
            @Min(value = 0, message = "Use 0 to 20 breaks.") @Max(value = 20, message = "Use 0 to 20 breaks.") int breaks) {
    }

    /** today comes from the server, so all pages agree on which day it is. */
    record History(LocalDate today, int workedToday, List<CheckIn> days) {
    }

    private final CheckInStore checkIns;
    private final TaskStore tasks;
    private final Clock clock;

    CheckInController(CheckInStore checkIns, TaskStore tasks, Clock clock) {
        this.checkIns = checkIns;
        this.tasks = tasks;
        this.clock = clock;
    }

    @GetMapping
    History list(@AuthenticationPrincipal SignedInUser user) {
        LocalDate today = LocalDate.now(clock);
        return new History(today, tasks.hoursWorkedOn(user.id(), today), checkIns.since(user.id(), today.minusDays(89)));
    }

    @PutMapping("/{day}")
    CheckIn save(@PathVariable LocalDate day, @Valid @RequestBody CheckInRequest body, @AuthenticationPrincipal SignedInUser user) {
        LocalDate today = LocalDate.now(clock);
        // Memory of older days is not reliable, and the open work of that day is no longer known.
        if (!day.equals(today) && !day.equals(today.minusDays(1))) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "You can check in for today and yesterday.");
        }
        int dueSoon = tasks.all(user.id()).stream()
                .filter(t -> !t.due().isAfter(day.plusDays(7))).mapToInt(Task::hoursLeft).sum();
        CheckIn saved = new CheckIn(day, body.stress(), body.energy(), body.sleep(), body.study(), body.breaks(), dueSoon);
        checkIns.save(user.id(), saved);
        return saved;
    }
}
