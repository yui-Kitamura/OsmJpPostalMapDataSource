package pro.eng.yui.oss.osm.jppostaldata.worker;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

final class OverpassApiInterval {

    private static final String PROPERTY_NAME = "OVERPASS_API_INTERVAL";
    private static final long DEFAULT_INTERVAL_SECONDS = 15;

    private final long intervalSeconds;
    private final Sleeper sleeper;
    private boolean firstRegion = true;

    private OverpassApiInterval(long intervalSeconds, Sleeper sleeper) {
        this.intervalSeconds = intervalSeconds;
        this.sleeper = sleeper;
    }

    static OverpassApiInterval configured() throws IOException {
        return configured(TimeUnit.SECONDS::sleep);
    }

    static OverpassApiInterval configured(Sleeper sleeper) throws IOException {
        Properties properties = new Properties();
        try (InputStream input = OverpassApiInterval.class.getResourceAsStream("/application.properties")) {
            if (input != null) {
                properties.load(input);
            }
        }

        String configuredValue = System.getProperty(PROPERTY_NAME,
                properties.getProperty(PROPERTY_NAME, String.valueOf(DEFAULT_INTERVAL_SECONDS)));
        return new OverpassApiInterval(parseInterval(configuredValue), sleeper);
    }

    static OverpassApiInterval forTesting(long intervalSeconds, Sleeper sleeper) {
        if (intervalSeconds < 0) {
            throw new IllegalArgumentException(PROPERTY_NAME + " は0以上の秒数を指定してください");
        }
        return new OverpassApiInterval(intervalSeconds, sleeper);
    }

    static long parseInterval(String value) {
        try {
            long seconds = Long.parseLong(value.trim());
            if (seconds < 0) {
                throw new IllegalArgumentException(PROPERTY_NAME + " は0以上の秒数を指定してください");
            }
            return seconds;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(PROPERTY_NAME + " は0以上の秒数を指定してください: " + value, e);
        }
    }

    void waitBeforeNextRegion() throws InterruptedException {
        if (firstRegion) {
            firstRegion = false;
            return;
        }
        if (intervalSeconds > 0) {
            sleeper.sleep(intervalSeconds);
        }
    }

    @FunctionalInterface
    interface Sleeper {
        void sleep(long seconds) throws InterruptedException;
    }
}