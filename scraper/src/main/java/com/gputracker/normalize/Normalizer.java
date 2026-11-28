package main.java.com.gputracker.normalize;

import com.gputracker.model.GpuListing;
import com.gputracker.model.RawListing;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure functions. No network. Takes a RawListing, returns a GpuListing.
 * Every messy-string concern lives here so it can be unit-tested and fixed in one place.
 */

// This file, Normalizer.java, is responsible for taking messy GPU listing data scraped from websites and turning it into clean, structured GpuListing objects.

public class Normalizer {

    private static final Set<String> KNOWN_BRANDS = Set.of(
            "ASUS", "MSI", "GIGABYTE", "EVGA", "PNY", "ZOTAC", "SAPPHIRE",
            "XFX", "POWERCOLOR", "ASROCK", "NVIDIA", "AMD", "FOUNDERS EDITION",
            "PALIT", "GAINWARD", "INNO3D", "COLORFUL", "BIOSTAR", "PNY"
    );

    // Matches "RTX 4070", "RTX 4070 Ti", "RTX 4070 SUPER", "RX 7900 XTX", etc.
    private static final Pattern MODEL_PATTERN = Pattern.compile(
            "\\b(RTX|RX|GTX)\\s*\\d{4}\\s*(Ti|SUPER|XT|XTX|GRE)?",
            Pattern.CASE_INSENSITIVE);

    // Matches "12GB", "16 GB", "24GB"
    private static final Pattern VRAM_PATTERN = Pattern.compile(
            "(\\d{1,2})\\s*GB", Pattern.CASE_INSENSITIVE);

    // Matches "$1,599.00", "799.99"
    private static final Pattern PRICE_PATTERN = Pattern.compile(
            "([\\d,]+\\.?\\d*)");

    public GpuListing normalize(RawListing raw) {
        return GpuListing.builder()
                .source(raw.source())
                .url(raw.url())
                .brand(extractBrand(raw.rawTitle()).orElse("Unknown"))
                .model(extractModel(raw.rawTitle()).orElse(raw.rawTitle()))
                .vramGb(extractVram(raw.rawTitle()).orElse(0))
                .price(parsePrice(raw.rawPrice()).orElse(null))
                .currency("USD")
                .inStock(parseStock(raw.rawStock()))
                .build();
    }

    private Optional<String> extractBrand(String title) {
        if (title == null) return Optional.empty();
        String upper = title.toUpperCase();
        // Longest match wins so "FOUNDERS EDITION" beats accidental short matches
        return KNOWN_BRANDS.stream()
                .filter(upper::contains)
                .max((a, b) -> Integer.compare(a.length(), b.length()));
    }

    private Optional<String> extractModel(String title) {
        if (title == null) return Optional.empty();
        Matcher m = MODEL_PATTERN.matcher(title);
        if (m.find()) {
            return Optional.of(m.group().replaceAll("\\s+", " ").trim().toUpperCase());
        }
        return Optional.empty();
    }

    private Optional<Integer> extractVram(String title) {
        if (title == null) return Optional.empty();
        Matcher m = VRAM_PATTERN.matcher(title);
        if (m.find()) {
            try {
                int gb = Integer.parseInt(m.group(1));
                if (gb >= 2 && gb <= 48) return Optional.of(gb); // sanity window
            } catch (NumberFormatException ignored) {}
        }
        return Optional.empty();
    }

    private Optional<BigDecimal> parsePrice(String raw) {
        if (raw == null) return Optional.empty();
        Matcher m = PRICE_PATTERN.matcher(raw);
        if (!m.find()) return Optional.empty();
        try {
            return Optional.of(new BigDecimal(m.group(1).replace(",", "")));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private boolean parseStock(String raw) {
        if (raw == null) return false;
        String s = raw.toLowerCase().trim();
        if (s.isEmpty()) return false;
        // Check negatives first — "out of stock" contains "stock"
        if (s.contains("out of stock") || s.contains("sold out") || s.contains("unavailable")) {
            return false;
        }
        return s.contains("in stock") || s.contains("add to cart") || s.contains("ships");
    }
}