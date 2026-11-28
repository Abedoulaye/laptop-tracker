package com.gputracker.scheduler;

import com.gputracker.api.ApiClient;
import com.gputracker.model.GpuListing;
import com.gputracker.model.RawListing;
import com.gputracker.normalize.Normalizer;
import com.gputracker.scrapers.Scraper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


// ScrapeScheduler.java is responsible for orchestrating the scraping process and decidiing when it runs
public class ScrapeScheduler {

    private static final Logger log = LoggerFactory.getLogger(ScrapeScheduler.class);

    private final List<Scraper> scrapers;
    private final Normalizer normalizer;
    private final ApiClient api;
    private final Duration interval;
    private final ScheduledExecutorService executor;

    public ScrapeScheduler(List<Scraper> scrapers,
                           Normalizer normalizer,
                           ApiClient api,
                           Duration interval) {
        this.scrapers = scrapers;
        this.normalizer = normalizer;
        this.api = api;
        this.interval = interval;
        this.executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "scrape-scheduler");
            t.setDaemon(false);
            return t;
        });
    }

    public void start() {
        long seconds = interval.toSeconds();
        executor.scheduleAtFixedRate(this::runOnce, 0, seconds, TimeUnit.SECONDS);
        log.info("Scheduler started; interval = {}s", seconds);
    }

    public void stop() {
        log.info("Shutting down scheduler");
        executor.shutdown();
    }

    private void runOnce() {
        Instant start = Instant.now();
        log.info("=== scrape run start ===");

        // 1. Scrape every site (isolated: one failure doesn't stop the others)
        List<RawListing> raw = new ArrayList<>();
        for (Scraper scraper : scrapers) {
            try {
                raw.addAll(scraper.scrape());
            } catch (Exception e) {
                log.error("Scraper {} failed", scraper.sourceName(), e);
            }
        }
        log.info("Scraped {} raw listings total", raw.size());

        // 2. Normalize
        List<GpuListing> clean = new ArrayList<>();
        int dropped = 0;
        for (RawListing r : raw) {
            try {
                GpuListing g = normalizer.normalize(r);
                if (g.price() == null) {
                    log.debug("skipping unpriceable listing: {}", r.rawTitle());
                    dropped++;
                    continue;
                }
                clean.add(g);
            } catch (Exception e) {
                log.warn("Failed to normalize {}", r.url(), e);
                dropped++;
            }
        }
        log.info("Normalized {} listings (dropped {} unpriceable)", clean.size(), dropped);

        // 3. Ship
        try {
            api.postListings(clean);
        } catch (Exception e) {
            log.error("Failed to post to API", e);
        }

        log.info("=== scrape run finished in {}ms ===",
                Duration.between(start, Instant.now()).toMillis());
    }
}