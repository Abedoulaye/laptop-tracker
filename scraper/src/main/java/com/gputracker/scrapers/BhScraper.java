package com.gputracker.scrapers;

import com.gputracker.model.RawListing;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class BhScraper implements Scraper {

    private static final Logger log = LoggerFactory.getLogger(BhScraper.class);

    private static final String URL =
            "https://www.bhphotovideo.com/c/buy/Graphic-Cards/ci/6567?origSearch=gpu&sts=ma";

    @Override
    public String sourceName() { return "bh"; }

    @Override
    public List<RawListing> scrape() throws Exception {
        String html = fetchHtml(URL);
        Document doc = Jsoup.parse(html);

        // B&H tags product cards with data-selenium attributes.
        Elements cards = doc.select("[data-selenium=miniProductPage]");
        log.info("B&H: found {} product cards on page", cards.size());

        List<RawListing> out = new ArrayList<>();
        for (Element card : cards) {
            try {
                Element nameEl  = card.selectFirst("[data-selenium=miniProductPageProductName]");
                Element priceEl = card.selectFirst("[data-selenium=miniProductPagePrice]");
                Element availEl = card.selectFirst("[data-selenium=miniProductPageProductAvailability]");
                Element linkEl  = card.selectFirst("a[href]");

                if (nameEl == null || priceEl == null || linkEl == null) continue;

                String title = nameEl.text().trim();
                String url   = linkEl.absUrl("href");
                String priceText = priceEl.text().trim();
                String stockText = availEl == null ? "" : availEl.text().trim();

                if (title.isEmpty() || url.isEmpty()) continue;

                out.add(new RawListing(sourceName(), url, title, priceText, stockText, null));
            } catch (Exception e) {
                log.warn("B&H: skipped a malformed card", e);
            }
        }
        log.info("B&H: scraped {} listings", out.size());

        // TEMP DEBUG — remove after selectors are fixed
        if (!cards.isEmpty()) {
            Element c = cards.first();
            log.info("B&H DEBUG inner matches — name: {}, price: {}, avail: {}, link: {}",
                    c.selectFirst("[data-selenium=miniProductPageProductName]") != null,
                    c.selectFirst("[data-selenium=miniProductPagePrice]") != null,
                    c.selectFirst("[data-selenium=miniProductPageProductAvailability]") != null,
                    c.selectFirst("a[href]") != null);
            // ... existing 800-char dump
        }
        return out;
    }
    
}