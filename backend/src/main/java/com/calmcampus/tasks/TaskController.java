package com.calmcampus.tasks;

import com.calmcampus.account.SignedInUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
class TaskController {

    record TaskRequest(
            @NotBlank(message = "Enter a title.") @Size(max = 120, message = "The title is too long.") String title,
            @NotNull @Size(max = 60, message = "The course name is too long.") String course,
            @NotNull(message = "Choose a due date.") LocalDate due,
            @Min(value = 1, message = "Use 1 to 100 hours.") @Max(value = 100, message = "Use 1 to 100 hours.") int hours) {
    }

    private final TaskStore tasks;
    private final PlanService plans;
    private final Clock clock;

    TaskController(TaskStore tasks, PlanService plans, Clock clock) {
        this.tasks = tasks;
        this.plans = plans;
        this.clock = clock;
    }

    @GetMapping("/tasks")
    List<Task> list(@AuthenticationPrincipal SignedInUser user) {
        return tasks.all(user.id());
    }

    @GetMapping("/plan")
    Planner.Plan plan(@AuthenticationPrincipal SignedInUser user) {
        return plans.planFor(user.id());
    }

    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Long> add(@Valid @RequestBody TaskRequest body, @AuthenticationPrincipal SignedInUser user) {
        checkDate(body.due());
        if (tasks.all(user.id()).size() >= 200) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have 200 tasks. Delete old ones first.");
        }
        return Map.of("id", tasks.add(user.id(), body.title().strip(), body.course().strip(), body.due(), body.hours()));
    }

    @PutMapping("/tasks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void change(@PathVariable long id, @Valid @RequestBody TaskRequest body, @AuthenticationPrincipal SignedInUser user) {
        checkDate(body.due());
        tasks.change(user.id(), id, body.title().strip(), body.course().strip(), body.due(), body.hours());
    }

    @DeleteMapping("/tasks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id, @AuthenticationPrincipal SignedInUser user) {
        tasks.delete(user.id(), id);
    }

    @PostMapping("/tasks/{id}/hours")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void addHour(@PathVariable long id, @AuthenticationPrincipal SignedInUser user) {
        tasks.addHour(user.id(), id, LocalDate.now(clock));
    }

    @DeleteMapping("/tasks/{id}/hours")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeHour(@PathVariable long id, @AuthenticationPrincipal SignedInUser user) {
        tasks.removeHour(user.id(), id, LocalDate.now(clock));
    }

    private void checkDate(LocalDate due) {
        LocalDate today = LocalDate.now(clock);
        if (due.isBefore(today.minusDays(30)) || due.isAfter(today.plusDays(180))) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "The due date must be within the next 180 days.");
        }
    }
}
