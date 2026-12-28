package com.calmcampus.account;

import com.calmcampus.checkin.CheckIn;
import com.calmcampus.checkin.CheckInStore;
import com.calmcampus.tasks.Task;
import com.calmcampus.tasks.TaskStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Settings, and the two rights of every user: take your data with you, and delete it. */
@RestController
@RequestMapping("/api/account")
class AccountController {

    record Export(String fullName, String email, Settings settings, List<Task> tasks, List<CheckIn> checkIns) {
    }

    record DeleteRequest(String password) {
    }

    private final AccountService accounts;
    private final SettingsStore settings;
    private final TaskStore tasks;
    private final CheckInStore checkIns;

    AccountController(AccountService accounts, SettingsStore settings, TaskStore tasks, CheckInStore checkIns) {
        this.accounts = accounts;
        this.settings = settings;
        this.tasks = tasks;
        this.checkIns = checkIns;
    }

    @GetMapping("/settings")
    Settings settings(@AuthenticationPrincipal SignedInUser user) {
        return settings.get(user.id());
    }

    @PutMapping("/settings")
    Settings save(@Valid @RequestBody Settings body, @AuthenticationPrincipal SignedInUser user) {
        if (accounts.get(user.id()).isDemo()) { // invented data must never count for a real campus
            Settings old = settings.get(user.id());
            body = new Settings(body.dayStart(), body.weekdayHours(), body.weekendHours(), body.restDay(), old.campus(), old.shares());
        }
        settings.save(user.id(), body);
        return settings.get(user.id());
    }

    @GetMapping("/export")
    Export export(@AuthenticationPrincipal SignedInUser user) {
        User account = accounts.get(user.id());
        return new Export(account.getFullName(), account.getEmail(), settings.get(user.id()), tasks.all(user.id()), checkIns.all(user.id()));
    }

    @PostMapping("/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@RequestBody DeleteRequest body, @AuthenticationPrincipal SignedInUser user, HttpServletRequest request) {
        accounts.delete(user.id(), body.password() == null ? "" : body.password());
        request.getSession().invalidate();
    }
}
