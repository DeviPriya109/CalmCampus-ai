package com.calmcampus.campus;

import com.calmcampus.account.SignedInUser;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
class CampusController {

    record CampusRow(long id, String name, boolean shares) {
    }

    /** name is null for students who have not entered a campus. */
    record Campus(String name, boolean shares, int minStudents, List<CampusWeeks.Week> weeks) {
    }

    private final JdbcClient db;
    private final CampusWeeks weeks;

    CampusController(JdbcClient db, CampusWeeks weeks) {
        this.db = db;
        this.weeks = weeks;
    }

    @GetMapping("/api/campus")
    Campus campus(@AuthenticationPrincipal SignedInUser user) {
        return db.sql("SELECT c.id, c.name, shares FROM settings JOIN campuses c ON c.id = campus_id WHERE user_id = ?")
                .param(user.id()).query(CampusRow.class).optional()
                .map(c -> new Campus(c.name(), c.shares(), CampusWeeks.MIN_STUDENTS, weeks.of(c.id())))
                .orElse(new Campus(null, false, CampusWeeks.MIN_STUDENTS, List.of()));
    }
}
