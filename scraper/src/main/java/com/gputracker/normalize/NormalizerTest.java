package main.java.com.gputracker.normalize;

import com.gputracker.model.GpuListing;
import com.gputracker.model.RawListing;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class NormalizerTest {

    private final Normalizer n = new Normalizer();

    @Test
    void parsesAsusNvidiaCard() {
        RawListing raw = new RawListing("newegg", "https://x",
                "ASUS TUF Gaming GeForce RTX 4070 Ti OC 12GB GDDR6X",
                "$799.99", "In Stock", null);

        GpuListing g = n.normalize(raw);

        assertEquals("ASUS", g.brand());
        assertTrue(g.model().contains("RTX 4070"));
        assertEquals(12, g.vramGb());
        assertEquals(new BigDecimal("799.99"), g.price());
        assertTrue(g.inStock());
    }

    @Test
    void parsesOutOfStockAndCommaPrice() {
        RawListing raw = new RawListing("newegg", "https://x",
                "MSI Ventus RTX 4090 24GB", "$1,599.00", "OUT OF STOCK", null);

        GpuListing g = n.normalize(raw);

        assertEquals("MSI", g.brand());
        assertEquals(24, g.vramGb());
        assertEquals(new BigDecimal("1599.00"), g.price());
        assertFalse(g.inStock());
    }

    @Test
    void unknownBrandFallsBack() {
        RawListing raw = new RawListing("x", "u", "Weird GPU 8GB", "$0", "", null);
        GpuListing g = n.normalize(raw);
        assertEquals("Unknown", g.brand());
    }
}