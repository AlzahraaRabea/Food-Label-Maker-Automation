package org.example.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Properties;

/**
 * Central configuration. Lookup order for every key:
 *   1) environment variable   (what CI uses)
 *   2) JVM system property    (-DKEY=value)
 *   3) config/credentials.properties (local, git-ignored)
 *   4) default
 * Credentials are never printed or logged.
 */
public final class Config {

    public static final String BASE_URL = "https://app.foodlabelmaker.com";
    public static final String DEMO_RECIPE_NAME = "[DEMO] Chocolate Chip Cookies";

    private static final Path CREDENTIALS_FILE = Paths.get("config", "credentials.properties");
    private static final Properties FILE = loadFile();

    private Config() {
    }

    public static String email() {
        return required("FLM_EMAIL");
    }

    public static String password() {
        return required("FLM_PASSWORD");
    }

    /** Recipe the suite works in. Default = the built-in sample recipe. */
    public static String recipeName() {
        return get("FLM_RECIPE_NAME", DEMO_RECIPE_NAME);
    }

    public static boolean headless() {
        return Boolean.parseBoolean(get("HEADLESS", "false"));
    }

    /** Default explicit-wait timeout for normal UI conditions. */
    public static Duration timeout() {
        return Duration.ofSeconds(Long.parseLong(get("WAIT_SECONDS", "20")));
    }

    /** How long we wait for the free-demo popup to appear. */
    public static Duration popupWait() {
        return Duration.ofSeconds(Long.parseLong(get("POPUP_WAIT_SECONDS", "15")));
    }

    /** How long we watch to prove the popup does NOT appear (1 or 2 ingredients). */
    public static Duration noPopupWatch() {
        return Duration.ofSeconds(Long.parseLong(get("NO_POPUP_WATCH_SECONDS", "3")));
    }

    // ---------------------------------------------------------------------

    private static String required(String key) {
        String value = get(key, null);
        if (value == null || value.isBlank() || value.startsWith("your-")) {
            throw new IllegalStateException(
                    key + " is not set. Fill config/credentials.properties or set the " + key + " environment variable.");
        }
        return value.trim();
    }

    private static String get(String key, String defaultValue) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) value = System.getProperty(key);
        if (value == null || value.isBlank()) value = FILE.getProperty(key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }

    private static Properties loadFile() {
        Properties props = new Properties();
        if (Files.exists(CREDENTIALS_FILE)) {
            try (InputStream in = Files.newInputStream(CREDENTIALS_FILE)) {
                props.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + CREDENTIALS_FILE, e);
            }
        }
        return props;
    }
}
