package main.java.com.gputracker.scrapers;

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

    // Browse URL for desktop GPUs. Adjust filters as needed.
    private static final String URL =
            "https://www.newegg.com/p/pl?d=rtx+4070";

    @Override
    public String sourceName() { return "newegg"; }

    @Override
    public List<RawListing> scrape() throws Exception {
        String html = fetchHtml(URL);
        Document doc = Jsoup.parse(html);

        // Newegg wraps each product in a `.item-cell`.
        Elements cards = doc.select(".item-cell");
        log.info("Newegg: found {} product cards on page", cards.size());

        List<RawListing> out = new ArrayList<>();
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
                log.warn("Newegg: skipped a malformed card", e);
            }
        }
        log.info("Newegg: scraped {} listings", out.size());
        return out;
    }
}