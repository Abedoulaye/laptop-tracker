package main.java.com.gputracker.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * The clean, API-ready version of a listing.
 * Built via a builder because it has enough fields that positional construction gets error-prone.
 */
public record GpuListing( // reminder: records are a special type of class used to store data automatically generating constructors getters etc
        String source,
        String url,
        String brand,
        String model,
        int vramGb,
        BigDecimal price,
        String currency,
        boolean inStock,
        Instant scrapedAt
) {
    public static Builder builder() { return new Builder(); }
    // A Builder is a helper object used to create another object step by step.
    // Instead of passing all values into a constructor, you set them one at a time and then call .build() to create the final object.
    public static final class Builder {
        private String source;
        private String url;
        private String brand;
        private String model;
        private int vramGb;
        private BigDecimal price;
        private String currency = "USD";
        private boolean inStock;
        private Instant scrapedAt = Instant.now();

        public Builder source(String v) { 
            source = v; return this; // they all just accept a value and assign it to the corresponding field, returning this is what allows them to chain together
        }
        public Builder url(String v) { 
            url = v; return this; 
        }
        public Builder brand(String v) { 
            brand = v; return this; 
        }
        public Builder model(String v) { 
            model = v; return this; 
        }
        public Builder vramGb(int v) { 
            vramGb = v; return this; 
        }
        public Builder price(BigDecimal v) { 
            price = v; return this; 
        }
        public Builder currency(String v) { 
            currency = v; return this; 
        }
        public Builder inStock(boolean v) { 
            inStock = v; return this; 
        }
        public Builder scrapedAt(Instant v) { 
            scrapedAt = v; return this; 
        }

        public GpuListing build() {
            return new GpuListing(source, url, brand, model, vramGb,
                    price, currency, inStock, scrapedAt);
        }
    }
}