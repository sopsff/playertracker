package com.playertracker.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Path;
import java.util.*;

public class TrackerConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir().resolve("playertracker.json");

    // ── Tracked players ──────────────────────────────────────────────────────
    public List<String> trackedPlayers = new ArrayList<>(List.of(
            "YT_Rof_Lega", "_toxic_rosa_", "sopsf"
    ));

    // ── Server sequence ───────────────────────────────────────────────────────
    /** Starting server number (e.g. 1 → "S1") */
    public int startServer = 1;

    /** Maximum server number */
    public int maxServer = 8;

    /**
     * What to do after the last server:
     *   STOP   – stop reacting
     *   REPEAT – loop back to startServer
     */
    public AfterMaxBehavior afterMaxBehavior = AfterMaxBehavior.STOP;

    // ── Reaction ──────────────────────────────────────────────────────────────
    /** Delay in milliseconds before sending the reaction command */
    public long reactionDelayMs = 500;

    /** Command template: {player} → nick, {server} → server label (e.g. S3) */
    public String reactionCommand = "/server {server}";

    // ── Notifications ─────────────────────────────────────────────────────────
    public boolean soundNotification  = true;
    public boolean screenNotification = true;

    // ── Tracking toggle ───────────────────────────────────────────────────────
    public boolean trackingEnabled = true;

    // ── Per-player state (persisted) ──────────────────────────────────────────
    /** Maps player nickname → last server index (1-based, equals startServer initially) */
    public Map<String, Integer> playerServerState = new HashMap<>();

    // ── Event log (persisted, capped at 200 entries) ──────────────────────────
    public List<LogEntry> eventLog = new ArrayList<>();

    public static final int LOG_CAP = 200;

    // ─────────────────────────────────────────────────────────────────────────

    public enum AfterMaxBehavior {
        STOP, REPEAT
    }

    public record LogEntry(String timestamp, String player, String server) {}

    // ── Load / Save ───────────────────────────────────────────────────────────

    public static TrackerConfig load() {
        File file = CONFIG_PATH.toFile();
        if (!file.exists()) {
            TrackerConfig cfg = new TrackerConfig();
            cfg.save();
            return cfg;
        }
        try (Reader r = new FileReader(file)) {
            TrackerConfig cfg = GSON.fromJson(r, TrackerConfig.class);
            return cfg != null ? cfg : new TrackerConfig();
        } catch (IOException e) {
            System.err.println("[PlayerTracker] Failed to load config: " + e.getMessage());
            return new TrackerConfig();
        }
    }

    public void save() {
        try {
            CONFIG_PATH.toFile().getParentFile().mkdirs();
            try (Writer w = new FileWriter(CONFIG_PATH.toFile())) {
                GSON.toJson(this, w);
            }
        } catch (IOException e) {
            System.err.println("[PlayerTracker] Failed to save config: " + e.getMessage());
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Returns the current server label for a player (e.g. "S3"),
     * initialising state if the player is seen for the first time.
     */
    public String getCurrentServer(String player) {
        int idx = playerServerState.getOrDefault(player, startServer);
        return "S" + idx;
    }

    /**
     * Advances the server state for a player and returns the NEW server label.
     * Returns null when AfterMaxBehavior=STOP and the max has been reached.
     */
    public String advanceServer(String player) {
        int current = playerServerState.getOrDefault(player, startServer);
        if (current > maxServer) {
            if (afterMaxBehavior == AfterMaxBehavior.REPEAT) {
                current = startServer;
            } else {
                return null; // STOP
            }
        }
        String label = "S" + current;
        int next = current + 1;
        if (next > maxServer && afterMaxBehavior == AfterMaxBehavior.STOP) {
            next = maxServer + 1; // sentinel: "past max"
        } else if (next > maxServer) {
            next = startServer;
        }
        playerServerState.put(player, next);
        return label;
    }

    /** Resets a player's server counter to startServer. */
    public void resetPlayer(String player) {
        playerServerState.put(player, startServer);
    }

    public void addLogEntry(LogEntry entry) {
        eventLog.add(0, entry); // newest first
        if (eventLog.size() > LOG_CAP) {
            eventLog = new ArrayList<>(eventLog.subList(0, LOG_CAP));
        }
    }
}
