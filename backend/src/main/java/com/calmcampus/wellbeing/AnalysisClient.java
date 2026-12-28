package com.calmcampus.wellbeing;

import com.calmcampus.checkin.CheckIn;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Calls the Python service. It gets only the days, never a name or a user number. */
@Component
class AnalysisClient {

    private final RestClient http;

    AnalysisClient(@Value("${calmcampus.ml-url}") String url) {
        // The Python server speaks HTTP/1.1 only.
        var requests = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(3)).build());
        requests.setReadTimeout(Duration.ofSeconds(20));
        this.http = RestClient.builder().baseUrl(url).requestFactory(requests).build();
    }

    JsonNode analyse(List<CheckIn> days) {
        try {
            return http.post().uri("/analyse").body(Map.of("days", days)).retrieve().body(JsonNode.class);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The analysis did not answer. Everything else still works.", e);
        }
    }
}
