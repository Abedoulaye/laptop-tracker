package main.java.com.gputracker.model;

/**
 * The unmodified output of a single product card on a site.
 * Keep raw strings — do NOT parse or clean anything here.
 * If normalization misbehaves later, this is your evidence of "what the site actually said."
 */
public record RawListing(
        String source,      // "newegg" / "bh"
        String url,         // absolute product page URL
        String rawTitle,    // e.g. "ASUS TUF Gaming GeForce RTX 4070 Ti OC 12GB"
        String rawPrice,    // e.g. "$799.99"
        String rawStock,    // e.g. "In Stock", "OUT OF STOCK", "Add to Cart"
        String rawImageUrl  // may be null
) {}