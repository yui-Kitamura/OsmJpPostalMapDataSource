package pro.eng.yui.oss.osm.jppostaldata.worker;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OverpassApiIntervalTest {

    @Test
    void firstRegionDoesNotWaitAndLaterRegionsUseConfiguredInterval() throws InterruptedException {
        List<Long> waits = new ArrayList<>();
        OverpassApiInterval interval = OverpassApiInterval.forTesting(5, waits::add);

        interval.waitBeforeNextRegion();
        interval.waitBeforeNextRegion();
        interval.waitBeforeNextRegion();

        assertEquals(List.of(5L, 5L), waits);
    }

    @Test
    void zeroIntervalDoesNotWait() throws InterruptedException {
        List<Long> waits = new ArrayList<>();
        OverpassApiInterval interval = OverpassApiInterval.forTesting(0, waits::add);

        interval.waitBeforeNextRegion();
        interval.waitBeforeNextRegion();

        assertEquals(List.of(), waits);
    }

    @Test
    void configuredValueDefaultsToFifteenSeconds() throws IOException, InterruptedException {
        String oldValue = System.getProperty("OVERPASS_API_INTERVAL");
        System.clearProperty("OVERPASS_API_INTERVAL");
        try {
            List<Long> waits = new ArrayList<>();
            OverpassApiInterval interval = OverpassApiInterval.configured(waits::add);

            interval.waitBeforeNextRegion();
            interval.waitBeforeNextRegion();

            assertEquals(List.of(15L), waits);
        } finally {
            if (oldValue == null) {
                System.clearProperty("OVERPASS_API_INTERVAL");
            } else {
                System.setProperty("OVERPASS_API_INTERVAL", oldValue);
            }
        }
    }

    @Test
    void systemPropertyOverridesApplicationProperties() throws IOException, InterruptedException {
        String oldValue = System.getProperty("OVERPASS_API_INTERVAL");
        System.setProperty("OVERPASS_API_INTERVAL", "2");
        try {
            List<Long> waits = new ArrayList<>();
            OverpassApiInterval interval = OverpassApiInterval.configured(waits::add);

            interval.waitBeforeNextRegion();
            interval.waitBeforeNextRegion();

            assertEquals(List.of(2L), waits);
        } finally {
            if (oldValue == null) {
                System.clearProperty("OVERPASS_API_INTERVAL");
            } else {
                System.setProperty("OVERPASS_API_INTERVAL", oldValue);
            }
        }
    }

    @Test
    void rejectsInvalidIntervalValues() {
        assertThrows(IllegalArgumentException.class, () -> OverpassApiInterval.parseInterval("invalid"));
        assertThrows(IllegalArgumentException.class, () -> OverpassApiInterval.parseInterval("-1"));
    }

    @Test
    void propagatesInterruptionFromWait() throws InterruptedException {
        OverpassApiInterval interval = OverpassApiInterval.forTesting(1, seconds -> {
            throw new InterruptedException();
        });
        interval.waitBeforeNextRegion();

        assertThrows(InterruptedException.class, interval::waitBeforeNextRegion);
    }
}