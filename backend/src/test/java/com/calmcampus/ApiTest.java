package com.calmcampus;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Requests through security, services and a real PostgreSQL database. It is always Wednesday, 4 March 2026, 10:00. */
@SpringBootTest
@AutoConfigureMockMvc
class ApiTest {

    private static final LocalDate LAST_WEEK = LocalDate.of(2026, 2, 23);
    private static final String DAY = "{\"stress\":4,\"energy\":2,\"sleep\":6.5,\"study\":3,\"breaks\":2}";

    private static volatile String received;
    private static volatile int mlStatus;
    private static HttpServer ml;

    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(Instant.parse("2026-03-04T04:30:00Z"), ZoneId.of("Asia/Kolkata"));
        }
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcClient db;
    @Autowired
    private org.springframework.context.ApplicationContext context;
    private MockHttpSession asha;

    @DynamicPropertySource
    static void startMl(DynamicPropertyRegistry properties) throws IOException {
        ml = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        ml.createContext("/", exchange -> {
            received = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] answer = "{\"trends\":null}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(mlStatus, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        ml.start();
        properties.add("calmcampus.ml-url", () -> "http://127.0.0.1:" + ml.getAddress().getPort());
    }

    @AfterAll
    static void stopMl() {
        ml.stop(0);
    }

    @BeforeEach
    void signUp() throws Exception {
        db.sql("DELETE FROM users").update();
        db.sql("DELETE FROM campuses").update();
        mlStatus = 200;
        asha = register("asha@example.com");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, MockHttpSession session, String body) throws Exception {
        return mvc.perform(request.session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions read(String path, MockHttpSession session) throws Exception {
        return mvc.perform(get(path).session(session));
    }

    private MockHttpSession register(String email) throws Exception {
        var body = "{\"fullName\":\"Test\",\"email\":\"%s\",\"password\":\"long-enough\"}".formatted(email);
        var result = send(post("/api/auth/register"), new MockHttpSession(), body).andExpect(status().isOk()).andReturn();
        return (MockHttpSession) result.getRequest().getSession();
    }

    private long addTask(MockHttpSession session, String due, int hours) throws Exception {
        var body = "{\"title\":\"Report\",\"course\":\"DBMS\",\"due\":\"%s\",\"hours\":%d}".formatted(due, hours);
        String answer = send(post("/api/tasks"), session, body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(answer, "$.id")).longValue();
    }

    private ResultActions saveSettings(MockHttpSession session, String campus, boolean shares) throws Exception {
        return send(put("/api/account/settings"), session, """
                {"dayStart":"17:00","weekdayHours":2,"weekendHours":3,"restDay":null,"campus":%s,"shares":%b}"""
                .formatted(campus == null ? null : "\"" + campus + "\"", shares));
    }

    @Test
    void plansTasksAndCountsFinishedHours() throws Exception {
        long id = addTask(asha, "2026-03-07", 6);
        read("/api/plan", asha).andExpect(jsonPath("$.days", hasSize(14)))
                .andExpect(jsonPath("$.days[0].date").value("2026-03-04"))
                .andExpect(jsonPath("$.days[0].blocks[0].start").value("17:00:00"))
                .andExpect(jsonPath("$.days[0].blocks", hasSize(2))).andExpect(jsonPath("$.unplaced", hasSize(0)));
        send(post("/api/tasks/" + id + "/hours"), asha, "").andExpect(status().isNoContent());
        send(post("/api/tasks/" + id + "/hours"), asha, "").andExpect(status().isNoContent());
        send(delete("/api/tasks/" + id + "/hours"), asha, "").andExpect(status().isNoContent());
        read("/api/tasks", asha).andExpect(jsonPath("$[0].hoursDone").value(1));
        read("/api/checkins", asha).andExpect(jsonPath("$.workedToday").value(1));
        send(delete("/api/tasks/" + id + "/hours"), asha, "").andExpect(status().isNoContent());
        send(delete("/api/tasks/" + id + "/hours"), asha, "").andExpect(status().isNotFound());
        send(post("/api/tasks"), asha, "{\"title\":\" \",\"course\":\"\",\"due\":\"2026-03-07\",\"hours\":1}")
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.detail").value("Enter a title."));
        send(put("/api/tasks/" + id), asha, "{\"title\":\"New\",\"course\":\"\",\"due\":\"2027-03-07\",\"hours\":1}")
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void checkInsRememberTheOpenWorkOfThatDay() throws Exception {
        addTask(asha, "2026-03-11", 6);
        addTask(asha, "2026-03-12", 9); // more than 7 days away
        send(put("/api/checkins/2026-03-04"), asha, DAY).andExpect(status().isOk()).andExpect(jsonPath("$.dueSoon").value(6));
        send(put("/api/checkins/2026-03-04"), asha, DAY.replace("4", "5")).andExpect(status().isOk());
        send(put("/api/checkins/2026-03-03"), asha, DAY).andExpect(status().isOk());
        read("/api/checkins", asha).andExpect(jsonPath("$.days", hasSize(2))).andExpect(jsonPath("$.days[1].stress").value(5));
        read("/api/plan", asha).andExpect(jsonPath("$.lighter").value(true)); // high stress and low energy
        for (String day : new String[]{"2026-03-02", "2026-03-05"}) {
            send(put("/api/checkins/" + day), asha, DAY).andExpect(status().isUnprocessableContent());
        }
        send(put("/api/checkins/2026-03-04"), asha, DAY.replace("6.5", "20")).andExpect(jsonPath("$.detail").value("Use 0 to 16 hours of sleep."));
    }

    @Test
    void theAnalysisGetsDaysButNoIdentity() throws Exception {
        send(put("/api/checkins/2026-03-04"), asha, DAY);
        read("/api/insights", asha).andExpect(status().isOk()).andExpect(jsonPath("$.trends").value(nullValue()));
        assertThat(received).contains("\"day\":\"2026-03-04\"", "\"dueSoon\":0").doesNotContain("asha", "user", "Test");
        mlStatus = 500;
        read("/api/insights", asha).andExpect(status().isServiceUnavailable());
        read("/api/signals", asha).andExpect(status().isOk()).andExpect(jsonPath("$.level").value("NOT_ENOUGH_DAYS"));
    }

    @Test
    void otherPeopleCannotSeeOrChangeAnything() throws Exception {
        long id = addTask(asha, "2026-03-07", 6);
        send(put("/api/checkins/2026-03-04"), asha, DAY);
        MockHttpSession ravi = register("ravi@example.com");
        read("/api/tasks", ravi).andExpect(jsonPath("$", hasSize(0)));
        read("/api/checkins", ravi).andExpect(jsonPath("$.days", hasSize(0)));
        send(post("/api/tasks/" + id + "/hours"), ravi, "").andExpect(status().isNotFound());
        send(delete("/api/tasks/" + id), ravi, "").andExpect(status().isNotFound());
        send(put("/api/tasks/" + id), ravi, "{\"title\":\"X\",\"course\":\"\",\"due\":\"2026-03-07\",\"hours\":1}").andExpect(status().isNotFound());
        read("/api/tasks", asha).andExpect(jsonPath("$[0].title").value("Report"));
    }

    private void addStudents(int count, int stress, int days, boolean shares) {
        for (int i = 0; i < count; i++) {
            long user = db.sql("INSERT INTO users (full_name, email, password_hash, demo, created_at) VALUES ('S', gen_random_uuid()::text, '', false, now()) RETURNING id")
                    .query(Long.class).single();
            db.sql("INSERT INTO settings SELECT ?, '17:00', 3, 3, NULL, id, ? FROM campuses WHERE name = 'North College'").params(user, shares).update();
            db.sql("INSERT INTO checkins SELECT ?, ?::date + g, ?, 3, 7, 4, 1, 0 FROM generate_series(1, ?) g").params(user, LAST_WEEK, stress, days).update();
        }
    }

    private void closeWeek() {
        ReflectionTestUtils.invokeMethod(context.getBean("campusWeeks"), "closeLastWeek");
    }

    @Test
    void campusAveragesNeedTenStudentsWhoAgreed() throws Exception {
        saveSettings(asha, null, true).andExpect(status().isUnprocessableContent());
        saveSettings(asha, "North College", true).andExpect(status().isOk());
        addStudents(9, 4, 5, true);
        addStudents(5, 5, 5, false); // did not agree
        addStudents(5, 5, 2, true); // too few days
        closeWeek();
        read("/api/campus", asha).andExpect(jsonPath("$.name").value("North College"))
                .andExpect(jsonPath("$.weeks", hasSize(1))).andExpect(jsonPath("$.weeks[0].stress").value(nullValue()));
        // A tenth student cannot change a week that is already closed.
        addStudents(1, 1, 5, true);
        closeWeek();
        read("/api/campus", asha).andExpect(jsonPath("$.weeks[0].stress").value(nullValue()));
    }

    @Test
    void campusAveragesCountEachStudentOnce() throws Exception {
        saveSettings(asha, "North College", false);
        addStudents(9, 2, 7 - 1, true);
        addStudents(3, 4, 3, true);
        closeWeek();
        read("/api/campus", asha).andExpect(jsonPath("$.weeks[0].week").value("2026-02-23"))
                .andExpect(jsonPath("$.weeks[0].stress").value(2.5)).andExpect(jsonPath("$.weeks[0].students").value(10));
        MockHttpSession ravi = register("ravi@example.com");
        read("/api/campus", ravi).andExpect(jsonPath("$.name").value(nullValue())).andExpect(jsonPath("$.weeks", hasSize(0)));
        saveSettings(ravi, " north  COLLEGE ", false).andExpect(jsonPath("$.campus").value("North College"));
    }

    @Test
    void usersCanTakeAndDeleteTheirData() throws Exception {
        addTask(asha, "2026-03-07", 6);
        send(put("/api/checkins/2026-03-04"), asha, DAY);
        read("/api/account/export", asha).andExpect(jsonPath("$.email").value("asha@example.com"))
                .andExpect(jsonPath("$.tasks", hasSize(1))).andExpect(jsonPath("$.checkIns[0].sleep").value(6.5));
        send(post("/api/account/delete"), asha, "{\"password\":\"wrong\"}").andExpect(status().isUnprocessableContent());
        send(post("/api/account/delete"), asha, "{\"password\":\"long-enough\"}").andExpect(status().isNoContent());
        assertThat(db.sql("SELECT (SELECT count(*) FROM users) + (SELECT count(*) FROM tasks) + (SELECT count(*) FROM checkins)")
                .query(Long.class).single()).isZero();
    }

    @Test
    void demoAccountsAreFullAndStayOutOfRealCampuses() throws Exception {
        var result = send(post("/api/auth/demo"), new MockHttpSession(), "").andExpect(status().isOk())
                .andExpect(jsonPath("$.demo").value(true)).andReturn();
        var demo = (MockHttpSession) result.getRequest().getSession();
        read("/api/tasks", demo).andExpect(jsonPath("$", hasSize(6)));
        read("/api/campus", demo).andExpect(jsonPath("$.weeks", hasSize(9)));
        read("/api/signals", demo).andExpect(jsonPath("$.level").value("CARE"));
        assertThat(db.sql("SELECT count(*) FROM checkins").query(Integer.class).single()).isGreaterThan(50);
        saveSettings(demo, "North College", true).andExpect(jsonPath("$.campus").value("Example campus (invented data)"));

        db.sql("INSERT INTO users (full_name, email, password_hash, demo, created_at) SELECT 'D', 'd' || g, '', true, now() FROM generate_series(1, 200) g").update();
        send(post("/api/auth/demo"), new MockHttpSession(), "").andExpect(status().isServiceUnavailable());
        assertThat(db.sql("SELECT count(*) FROM users WHERE demo").query(Integer.class).single()).isEqualTo(201);
    }

    @Test
    void loginIsProtected() throws Exception {
        mvc.perform(get("/api/checkins")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/tasks").session(asha)).andExpect(status().isForbidden());
        String wrong = "{\"email\":\"asha@example.com\",\"password\":\"wrong\"}";
        for (int i = 0; i < 5; i++) {
            send(post("/api/auth/login"), new MockHttpSession(), wrong).andExpect(status().isUnauthorized());
        }
        send(post("/api/auth/login"), new MockHttpSession(), wrong).andExpect(status().isTooManyRequests());
    }
}
