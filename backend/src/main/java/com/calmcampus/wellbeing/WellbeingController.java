package com.calmcampus.wellbeing;

import com.calmcampus.account.SignedInUser;
import com.calmcampus.checkin.CheckInStore;
import com.calmcampus.tasks.PlanService;
import com.calmcampus.tasks.Planner;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

import java.time.Clock;
import java.time.LocalDate;

@RestController
@RequestMapping("/api")
class WellbeingController {

    private final CheckInStore checkIns;
    private final PlanService plans;
    private final AnalysisClient analysis;
    private final Clock clock;

    WellbeingController(CheckInStore checkIns, PlanService plans, AnalysisClient analysis, Clock clock) {
        this.checkIns = checkIns;
        this.plans = plans;
        this.analysis = analysis;
        this.clock = clock;
    }

    @GetMapping("/signals")
    Signals.Report signals(@AuthenticationPrincipal SignedInUser user) {
        int notFitting = plans.planFor(user.id()).unplaced().stream().mapToInt(Planner.Unplaced::hours).sum();
        return Signals.check(checkIns.since(user.id(), LocalDate.now(clock).minusDays(6)), notFitting);
    }

    @GetMapping("/insights")
    JsonNode insights(@AuthenticationPrincipal SignedInUser user) {
        return analysis.analyse(checkIns.since(user.id(), LocalDate.now(clock).minusDays(89)));
    }
}
