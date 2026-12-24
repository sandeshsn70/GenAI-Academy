package com.genaiacademy.challenge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.genaiacademy.common.ApiException;
import com.genaiacademy.config.AppProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Talks to the separate sandbox service. Submitted code never runs in this process. */
@Component
public class ExecutionClient {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper json;
    private final AppProperties props;

    ExecutionClient(ObjectMapper json, AppProperties props) {
        this.json = json;
        this.props = props;
    }

    public JsonNode run(String language, String code, List<String> inputs, int timeLimitMs) {
        var config = props.execution();
        if (config == null || config.url() == null || config.url().isBlank())
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Code running is not switched on yet");
        try {
            var request = HttpRequest.newBuilder(URI.create(config.url() + "/run"))
                    .timeout(Duration.ofSeconds(120))
                    .header("Content-Type", "application/json")
                    .header("X-Exec-Token", config.token())
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(Map.of(
                            "language", language, "code", code, "inputs", inputs, "timeLimitMs", timeLimitMs))))
                    .build();
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) return json.readTree(response.body());
        } catch (IOException e) {
            // fall through to the message below
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The code runner is busy or unavailable. Try again.");
    }
}
