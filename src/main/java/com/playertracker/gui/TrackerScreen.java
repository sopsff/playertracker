package com.playertracker.gui;

import com.playertracker.PlayerTrackerClient;
import com.playertracker.config.TrackerConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/**
 * Main PlayerTracker configuration screen.
 *
 * Layout (800 × 300 logical area centred):
 * ┌─────────────────────────────────────────────────────────┐
 * │  PlayerTracker — Настройки                              │
 * ├────────────────────┬────────────────────────────────────┤
 * │  Список игроков    │  Настройки                         │
 * │  [name] [del]      │  Начальный сервер: [_]             │
 * │  ...               │  Макс. сервер:     [_]             │
 * │  [nick input][add] │  Задержка (мс):    [_]             │
 * │                    │  После макс:  STOP / REPEAT        │
 * │                    │  Команда: [_]                      │
 * │                    │  [x] Звук  [x] Экран               │
 * │                    │  [Слушать: ВКЛ/ВЫКЛ]               │
 * ├────────────────────┴────────────────────────────────────┤
 * │  Журнал событий                                         │
 * │  (прокрутка)                                            │
 * ├─────────────────────────────────────────────────────────┤
 * │                [Сохранить]  [Закрыть]                   │
 * └─────────────────────────────────────────────────────────┘
 */
public class TrackerScreen extends Screen {

    private static final int COL1_X    = 10;
    private static final int COL2_X    = 220;
    private static final int TOP_Y     = 30;
    private static final int ROW_H     = 18;
    private static final int LOG_TOP_Y = 200;
    private static final int LOG_LINES = 5;

    private final Screen parent;
    private final TrackerConfig cfg;

    // Left column — player list
    private TextFieldWidget addPlayerField;

    // Right column — settings
    private TextFieldWidget startServerField;
    private TextFieldWidget maxServerField;
    private TextFieldWidget delayField;
    private TextFieldWidget commandField;

    // Log scroll
    private int logScroll = 0;

    public TrackerScreen(Screen parent) {
        super(Text.literal("PlayerTracker — Настройки"));
        this.parent  = parent;
        this.cfg     = PlayerTrackerClient.CONFIG;
    }

    @Override
    protected void init() {
        super.init();
        rebuildWidgets();
    }

    private void rebuildWidgets() {
        clearChildren();

        int y = TOP_Y;

        // ── Left: player list ─────────────────────────────────────────────────
        List<String> players = cfg.trackedPlayers;
        for (int i = 0; i < players.size(); i++) {
            final String nick = players.get(i);
            final int iy = y + i * ROW_H;
            // Delete button
            addDrawableChild(ButtonWidget.builder(
                    Text.literal("✕").formatted(Formatting.RED),
                    btn -> {
                        cfg.trackedPlayers.remove(nick);
                        rebuildWidgets();
                    })
                    .dimensions(COL1_X, iy, 16, 14)
                    .build());
            // Reset state button
            addDrawableChild(ButtonWidget.builder(
                    Text.literal("↺"),
                    btn -> {
                        cfg.resetPlayer(nick);
                        cfg.save();
                    })
                    .dimensions(COL1_X + 18, iy, 16, 14)
                    .build());
        }

        int addY = y + players.size() * ROW_H + 4;
        addPlayerField = addDrawableChild(new TextFieldWidget(
                textRenderer, COL1_X, addY, 130, 16, Text.literal("Ник игрока")));
        addPlayerField.setPlaceholder(Text.literal("Ник игрока").formatted(Formatting.DARK_GRAY));

        addDrawableChild(ButtonWidget.builder(Text.literal("+ Добавить"), btn -> {
            String nick = addPlayerField.getText().trim();
            if (!nick.isEmpty() && !cfg.trackedPlayers.contains(nick)) {
                cfg.trackedPlayers.add(nick);
                addPlayerField.setText("");
                rebuildWidgets();
            }
        }).dimensions(COL1_X + 134, addY, 68, 16).build());

        // ── Right: settings ───────────────────────────────────────────────────
        int sy = y;

        startServerField = addDrawableChild(new TextFieldWidget(
                textRenderer, COL2_X + 130, sy, 40, 16, Text.literal("1")));
        startServerField.setText(String.valueOf(cfg.startServer));
        sy += ROW_H + 2;

        maxServerField = addDrawableChild(new TextFieldWidget(
                textRenderer, COL2_X + 130, sy, 40, 16, Text.literal("8")));
        maxServerField.setText(String.valueOf(cfg.maxServer));
        sy += ROW_H + 2;

        delayField = addDrawableChild(new TextFieldWidget(
                textRenderer, COL2_X + 130, sy, 60, 16, Text.literal("500")));
        delayField.setText(String.valueOf(cfg.reactionDelayMs));
        sy += ROW_H + 2;

        // After-max behaviour toggle
        addDrawableChild(ButtonWidget.builder(
                Text.literal("После макс: " + cfg.afterMaxBehavior.name()),
                btn -> {
                    cfg.afterMaxBehavior = (cfg.afterMaxBehavior == TrackerConfig.AfterMaxBehavior.STOP)
                            ? TrackerConfig.AfterMaxBehavior.REPEAT
                            : TrackerConfig.AfterMaxBehavior.STOP;
                    btn.setMessage(Text.literal("После макс: " + cfg.afterMaxBehavior.name()));
                })
                .dimensions(COL2_X, sy, 200, 16)
                .build());
        sy += ROW_H + 2;

        commandField = addDrawableChild(new TextFieldWidget(
                textRenderer, COL2_X, sy, 200, 16, Text.literal("/server {server}")));
        commandField.setText(cfg.reactionCommand);
        commandField.setMaxLength(128);
        sy += ROW_H + 4;

        // Sound toggle
        addDrawableChild(ButtonWidget.builder(
                Text.literal("Звук: " + (cfg.soundNotification ? "ВКЛ" : "ВЫКЛ")),
                btn -> {
                    cfg.soundNotification = !cfg.soundNotification;
                    btn.setMessage(Text.literal("Звук: " + (cfg.soundNotification ? "ВКЛ" : "ВЫКЛ")));
                })
                .dimensions(COL2_X, sy, 96, 16)
                .build());

        // Screen toggle
        addDrawableChild(ButtonWidget.builder(
                Text.literal("Экран: " + (cfg.screenNotification ? "ВКЛ" : "ВЫКЛ")),
                btn -> {
                    cfg.screenNotification = !cfg.screenNotification;
                    btn.setMessage(Text.literal("Экран: " + (cfg.screenNotification ? "ВКЛ" : "ВЫКЛ")));
                })
                .dimensions(COL2_X + 100, sy, 100, 16)
                .build());
        sy += ROW_H + 2;

        // Master tracking toggle
        addDrawableChild(ButtonWidget.builder(
                Text.literal("Слежка: " + (cfg.trackingEnabled ? "ВКЛ" : "ВЫКЛ"))
                        .formatted(cfg.trackingEnabled ? Formatting.GREEN : Formatting.RED),
                btn -> {
                    cfg.trackingEnabled = !cfg.trackingEnabled;
                    btn.setMessage(
                            Text.literal("Слежка: " + (cfg.trackingEnabled ? "ВКЛ" : "ВЫКЛ"))
                                    .formatted(cfg.trackingEnabled ? Formatting.GREEN : Formatting.RED));
                })
                .dimensions(COL2_X, sy, 130, 16)
                .build());

        // ── Log scroll buttons ────────────────────────────────────────────────
        addDrawableChild(ButtonWidget.builder(Text.literal("▲"), btn -> {
            if (logScroll > 0) logScroll--;
        }).dimensions(width - 24, LOG_TOP_Y, 14, 14).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("▼"), btn -> {
            int max = Math.max(0, cfg.eventLog.size() - LOG_LINES);
            if (logScroll < max) logScroll++;
        }).dimensions(width - 24, LOG_TOP_Y + 16, 14, 14).build());

        // ── Bottom bar ────────────────────────────────────────────────────────
        addDrawableChild(ButtonWidget.builder(Text.literal("Сохранить"), btn -> save())
                .dimensions(width / 2 - 104, height - 28, 100, 20)
                .build());

        addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, btn -> {
            save();
            close();
        }).dimensions(width / 2 + 4, height - 28, 100, 20).build());
    }

    private void save() {
        try { cfg.startServer = Integer.parseInt(startServerField.getText().trim()); } catch (NumberFormatException ignored) {}
        try { cfg.maxServer   = Integer.parseInt(maxServerField.getText().trim()); }   catch (NumberFormatException ignored) {}
        try { cfg.reactionDelayMs = Long.parseLong(delayField.getText().trim()); }      catch (NumberFormatException ignored) {}
        cfg.reactionCommand = commandField.getText().trim();
        cfg.save();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);

        // ── Title ─────────────────────────────────────────────────────────────
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("PlayerTracker — Настройки").formatted(Formatting.AQUA),
                width / 2, 10, 0xFFFFFF);

        // ── Column headers ───────────────────────────────────────────────────
        ctx.drawTextWithShadow(textRenderer,
                Text.literal("Отслеживаемые игроки").formatted(Formatting.YELLOW),
                COL1_X, TOP_Y - 12, 0xFFFFFF);

        ctx.drawTextWithShadow(textRenderer,
                Text.literal("Настройки").formatted(Formatting.YELLOW),
                COL2_X, TOP_Y - 12, 0xFFFFFF);

        // ── Player rows (nick + current server) ───────────────────────────────
        List<String> players = cfg.trackedPlayers;
        for (int i = 0; i < players.size(); i++) {
            String nick = players.get(i);
            String state = cfg.getCurrentServer(nick);
            ctx.drawTextWithShadow(textRenderer,
                    Text.literal(nick + "  →  " + state).formatted(Formatting.WHITE),
                    COL1_X + 38, TOP_Y + i * ROW_H + 3, 0xFFFFFF);
        }

        // ── Settings labels ───────────────────────────────────────────────────
        int sy = TOP_Y;
        ctx.drawTextWithShadow(textRenderer, Text.literal("Нач. сервер:"), COL2_X, sy + 4, 0xAAAAAA);
        sy += ROW_H + 2;
        ctx.drawTextWithShadow(textRenderer, Text.literal("Макс. сервер:"), COL2_X, sy + 4, 0xAAAAAA);
        sy += ROW_H + 2;
        ctx.drawTextWithShadow(textRenderer, Text.literal("Задержка (мс):"), COL2_X, sy + 4, 0xAAAAAA);
        sy += ROW_H + 2 + ROW_H + 2; // skip behaviour toggle
        ctx.drawTextWithShadow(textRenderer, Text.literal("Команда:"), COL2_X, sy - 14, 0xAAAAAA);

        // ── Separator ─────────────────────────────────────────────────────────
        ctx.fill(0, LOG_TOP_Y - 2, width, LOG_TOP_Y - 1, 0xFF555555);

        // ── Event log ─────────────────────────────────────────────────────────
        ctx.drawTextWithShadow(textRenderer,
                Text.literal("Журнал событий").formatted(Formatting.YELLOW),
                COL1_X, LOG_TOP_Y + 1, 0xFFFFFF);

        List<TrackerConfig.LogEntry> log = cfg.eventLog;
        for (int i = 0; i < LOG_LINES; i++) {
            int idx = logScroll + i;
            if (idx >= log.size()) break;
            TrackerConfig.LogEntry entry = log.get(idx);
            String line = entry.timestamp() + " | " + entry.player() + " → " + entry.server();
            ctx.drawTextWithShadow(textRenderer,
                    Text.literal(line).formatted(Formatting.GRAY),
                    COL1_X, LOG_TOP_Y + 12 + i * 12, 0xFFFFFF);
        }

        // ── Divider between columns ───────────────────────────────────────────
        ctx.fill(COL2_X - 6, TOP_Y - 14, COL2_X - 5, LOG_TOP_Y - 4, 0xFF555555);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseY > LOG_TOP_Y) {
            int max = Math.max(0, cfg.eventLog.size() - LOG_LINES);
            logScroll = (int) Math.max(0, Math.min(max, logScroll - verticalAmount));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
