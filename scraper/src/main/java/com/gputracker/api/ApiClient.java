package main.java.com.gputracker.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.gputracker.model.GpuListing;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

/**
 * The only class that knows the Go API exists.
 * POSTs a batch of GpuListing as JSON.
 */
public class ApiClient {

    private final String baseUrl;
    private final HttpClient http; // Handles communication with our Go backend.
    private final ObjectMapper mapper; // Converts our Java objects into JSON.

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1)
                : baseUrl; // If the URL ends with /, remove the final /.
        this.http = HttpClient.newBuilder() 
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule()); 
    }

    /**
     * POST the batch to /api/ingest/listings.
     * Retries up to 3 times on 5xx or network errors with backoff.
     * Throws on 4xx (that's a payload bug — no point retrying).
     */
    public void postListings(List<GpuListing> listings) throws Exception { //  * POSTs a batch of GpuListing as JSON.

        if (listings.isEmpty()) return;

        String body = mapper.writeValueAsString(listings);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/ingest/listings"))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        Exception lastErr = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() < 300) return;

                if (resp.statusCode() < 500) {
                    throw new IllegalStateException(
                            "4xx from API: " + resp.statusCode() + " — " + resp.body());
                }
                lastErr = new RuntimeException(
                        "5xx from API: " + resp.statusCode() + " — " + resp.body());
            } catch (IllegalStateException e) {
                throw e; // 4xx — don't retry
            } catch (Exception e) {
                lastErr = e;
            }
            Thread.sleep(1000L * attempt * attempt); // 1s, 4s, 9s
        }
        throw lastErr;
    }
}