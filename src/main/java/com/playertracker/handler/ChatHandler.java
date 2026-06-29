package com.playertracker.handler;

import com.playertracker.PlayerTrackerClient;
import com.playertracker.config.TrackerConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Listens to incoming chat messages and fires reactions when a tracked
 * player's join message is detected.
 */
public class ChatHandler {

    // Matches: "... <nickname> зашел на сервер" in plain text (stripped of colour codes)
    // The nickname capture group allows typical Minecraft nicknames (letters, digits, _)
    private static final Pattern JOIN_PATTERN = Pattern.compile(
            "([A-Za-z0-9_]{1,32})\\s+зашел(?:а)?\\s+на\\s+сервер",
            Pattern.UNICODE_CASE | Pattern.CASE_INSENSITIVE
    );

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("dd.MM HH:mm:ss");

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "PlayerTracker-Scheduler");
                t.setDaemon(true);
                return t;
            });

    /**
     * Called by the mixin every time a chat message arrives.
     *
     * @param rawText plain text of the message (colour codes already stripped)
     */
    public void onChatMessage(String rawText) {
        TrackerConfig cfg = PlayerTrackerClient.CONFIG;
        if (!cfg.trackingEnabled) return;

        Matcher m = JOIN_PATTERN.matcher(rawText);
        if (!m.find()) return;

        String nick = m.group(1);

        // Case-insensitive lookup
        String trackedNick = cfg.trackedPlayers.stream()
                .filter(p -> p.equalsIgnoreCase(nick))
                .findFirst()
                .orElse(null);

        if (trackedNick == null) return;

        handlePlayerJoin(trackedNick, cfg);
    }

    private void handlePlayerJoin(String player, TrackerConfig cfg) {
        String serverLabel = cfg.advanceServer(player);

        String timestamp = LocalDateTime.now().format(TIME_FMT);

        // Log entry
        cfg.addLogEntry(new TrackerConfig.LogEntry(timestamp, player, serverLabel != null ? serverLabel : "—"));
        cfg.save();

        // Screen notification
        if (cfg.screenNotification) {
            showOverlayMessage(player, serverLabel, timestamp);
        }

        // Sound notification
        if (cfg.soundNotification) {
            playPingSound();
        }

        if (serverLabel == null) {
            // STOP behaviour – no command sent
            showStopMessage(player);
            return;
        }

        // Build and schedule the command
        String command = cfg.reactionCommand
                .replace("{player}", player)
                .replace("{server}", serverLabel);

        scheduler.schedule(
                () -> sendCommand(command),
                cfg.reactionDelayMs,
                TimeUnit.MILLISECONDS
        );
    }

    // ── Minecraft thread helpers ──────────────────────────────────────────────

    private void showOverlayMessage(String player, String server, String time) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        client.execute(() -> {
            String serverStr = (server != null) ? server : "—";
            Text msg = Text.literal("[PT] " + time + " | " + player + " → " + serverStr)
                    .formatted(Formatting.AQUA);
            client.inGameHud.setOverlayMessage(msg, false);
        });
    }

    private void showStopMessage(String player) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        client.execute(() -> {
            Text msg = Text.literal("[PT] " + player + " — достигнут последний сервер, реакция остановлена.")
                    .formatted(Formatting.YELLOW);
            client.inGameHud.getChatHud().addMessage(msg);
        });
    }

    private void playPingSound() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;
        client.execute(() ->
                client.player.playSound(
                        SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.5f)
        );
    }

    private void sendCommand(String command) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;
        client.execute(() -> {
            if (command.startsWith("/")) {
                client.player.networkHandler.sendCommand(command.substring(1));
            } else {
                client.player.networkHandler.sendChatMessage(command);
            }
        });
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
