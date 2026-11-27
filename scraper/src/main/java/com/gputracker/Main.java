package main.java.com.gputracker;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.IOException;

public class Main {
    public static void main(String[] args) throws IOException {
        // 1. Download and parse the page
        Document doc = Jsoup.connect("https://books.toscrape.com/")
                .userAgent("LearningScraper/1.0")
                .timeout(10_000)
                .get();

        // 2. Select every product card
        for (Element card : doc.select("article.product_pod")) {

            // 3. Pull fields out of each card
            String title = card.selectFirst("h3 a").attr("title");
            String priceText = card.selectFirst("p.price_color").text(); // "£51.77"
            String url = card.selectFirst("h3 a").absUrl("href");

            // 4. Clean the price into a number
            double price = Double.parseDouble(priceText.replaceAll("[^0-9.]", ""));

            System.out.println(title + " | " + price + " | " + url);
        }
    }
}