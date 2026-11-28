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

public class NeweggScraper implements Scraper {

    private static final Logger log = LoggerFactory.getLogger(NeweggScraper.class);

    private static final String URL =
            "https://www.newegg.com/GPUs-Video-Graphics-Cards/SubCategory/ID-48?Tpk=gpu";

    @Override
    public String sourceName() { return "newegg"; }

    @Override
    public List<RawListing> scrape() throws Exception {
        List<RawListing> out = new ArrayList<>();

        for (int page = 1; page <= 3; page++) {
            String pageUrl = URL + "&page=" + page;
            log.info("Newegg: fetching page {}", page);

            String html = fetchHtml(pageUrl);
            Document doc = Jsoup.parse(html);

            Elements cards = doc.select(".item-cell");
            log.info("Newegg: found {} product cards on page {}", cards.size(), page);

            if (cards.isEmpty()) {
                log.info("Newegg: page {} empty, stopping", page);
                break;
            }

            for (Element card : cards) {
                try {
                    Element link  = card.selectFirst("a.item-title");
                    Element price = card.selectFirst(".price-current");
                    Element stock = card.selectFirst(".item-promo, .btn-message");

                    if (link == null || price == null) continue;

                    String title = link.text().trim();
                    String url   = link.absUrl("href");
                    String priceText = price.text().trim();
                    String stockText = stock == null ? "" : stock.text().trim();

                    if (title.isEmpty() || url.isEmpty()) continue;

                    out.add(new RawListing(sourceName(), url, title, priceText, stockText, null));
                } catch (Exception e) {
                    log.warn("Newegg: skipped a malformed card on page {}", page, e);
                }
            }

            Thread.sleep(1500); // polite between pages
        }

        log.info("Newegg: scraped {} listings total", out.size());
        return out;
    }
}