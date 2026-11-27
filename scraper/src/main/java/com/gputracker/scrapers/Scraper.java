package main.java.com.gputracker.scrapers;

import com.gputracker.model.RawListing;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

/**
 * One class per site. The scheduler and everything downstream
 * only ever sees this interface — adding a site = one new class.
 */
public interface Scraper {

    /** Identifier used in the RawListing.source field and in logs. */
    String sourceName();

    /** Fetch and parse one page (or a few) into raw listings. */
    List<RawListing> scrape() throws Exception;

    /**
     * Shared HTTP GET helper — same headers/timeouts for everyone.
     * Kept on the interface so scrapers don't each reimplement UA handling.
     */
    default String fetchHtml(String url) throws Exception {
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                        "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .GET()
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new RuntimeException("GET " + url + " returned " + resp.statusCode());
        }
        return resp.body();
    }
}