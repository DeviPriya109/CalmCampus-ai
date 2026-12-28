package com.calmcampus;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.time.ZoneId;

@SpringBootApplication
@EnableScheduling
public class CalmCampusApplication {

    public static void main(String[] args) {
        SpringApplication.run(CalmCampusApplication.class, args);
    }

    /** All code asks this clock for the date, so tests can choose the day. */
    @Bean
    Clock clock(@Value("${calmcampus.zone}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
