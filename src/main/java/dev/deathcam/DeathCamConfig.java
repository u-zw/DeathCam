package dev.deathcam;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Small client-side settings file stored in config/deathcam.properties. */
public final class DeathCamConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("deathcam.properties");

    public static final double MIN_SPEED = 0.0;
    public static final double MAX_SPEED = 5.0;

    public static double speed = 0.35;
    public static boolean smoothMovement = true;
    public static boolean showHud = true;
    public static boolean showOtherGhosts = true; // see other DeathCam users' ghosts (needs a relay)
    public static final String DEFAULT_RELAY = ""; // put the address of a relay you host here to have ghost sharing work out of the box
    public static String relay = DEFAULT_RELAY;               // host:port of a ghost relay (tools/relay/Relay.java); empty = off
    public static boolean deathMarker = false; // red beam over your dead body, with the distance to it
    public static boolean showHand = true; // first-person hand and held item while in freecam
    /** Animated hotbar selector: 0 = off, 1 = opacity pulse, 2 = size pulse, 3 = both. */

    private DeathCamConfig() {}

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            p.load(in);
            speed = clamp(parseDouble(p.getProperty("speed"), 0.35), MIN_SPEED, MAX_SPEED);
            smoothMovement = Boolean.parseBoolean(p.getProperty("smoothMovement", "true"));
            showHud = Boolean.parseBoolean(p.getProperty("showHud", "true"));
            showHand = Boolean.parseBoolean(p.getProperty("showHand", "true"));
            deathMarker = Boolean.parseBoolean(p.getProperty("deathMarker", "false"));
            showOtherGhosts = Boolean.parseBoolean(p.getProperty("showOtherGhosts", "true"));
            relay = p.getProperty("relay", DEFAULT_RELAY).trim();
        } catch (IOException | IllegalArgumentException ignored) {
            // Defaults remain active if the config cannot be read. Properties#load throws
            // IllegalArgumentException for a malformed unicode escape, which must not crash the game at startup.
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("speed", Double.toString(speed));
        p.setProperty("smoothMovement", Boolean.toString(smoothMovement));
        p.setProperty("showHud", Boolean.toString(showHud));
        p.setProperty("showHand", Boolean.toString(showHand));
        p.setProperty("deathMarker", Boolean.toString(deathMarker));
        p.setProperty("showOtherGhosts", Boolean.toString(showOtherGhosts));
        p.setProperty("relay", relay == null ? "" : relay);
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) {
                p.store(out, "DeathCam client settings");
            }
        } catch (IOException ignored) {
            // The mod continues to work with in-memory settings.
        }
    }

    private static double parseDouble(String value, double fallback) {
        try {
            if (value == null) return fallback;
            double d = Double.parseDouble(value.trim());
            // "NaN" parses fine and would poison the camera position, so treat it (and infinities) as invalid
            return Double.isFinite(d) ? d : fallback;
        } catch (NumberFormatException ignored) { return fallback; }
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
