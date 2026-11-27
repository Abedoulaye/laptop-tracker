package main.java.com.gputracker;

import com.gputracker.api.ApiClient;
import com.gputracker.normalize.Normalizer;
import com.gputracker.scheduler.ScrapeScheduler;
import com.gputracker.scrapers.BhScraper;
import com.gputracker.scrapers.NeweggScraper;
import com.gputracker.scrapers.Scraper;

import java.time.Duration;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        String apiBase = System.getenv().getOrDefault("API_BASE_URL", "http://localhost:8080");
        Duration interval = Duration.ofHours(4);

        List<Scraper> scrapers = List.of(
                new NeweggScraper(),
                new BhScraper()
        );

        ScrapeScheduler scheduler = new ScrapeScheduler(
                scrapers, new Normalizer(), new ApiClient(apiBase), interval);

        Runtime.getRuntime().addShutdownHook(new Thread(scheduler::stop));
        scheduler.start();
    }
}