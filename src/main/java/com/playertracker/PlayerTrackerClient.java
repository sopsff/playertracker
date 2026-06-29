package com.playertracker;

import com.playertracker.config.TrackerConfig;
import com.playertracker.handler.ChatHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class PlayerTrackerClient implements ClientModInitializer {

    public static final String MOD_ID = "playertracker";

    /** Global config instance — loaded once, mutated by GUI, persisted on change. */
    public static TrackerConfig CONFIG;

    /** Core chat-processing logic. */
    public static ChatHandler CHAT_HANDLER;

    /** Keybinding to open the GUI (default: G). */
    public static KeyBinding OPEN_GUI_KEY;

    @Override
    public void onInitializeClient() {
        CONFIG = TrackerConfig.load();
        CHAT_HANDLER = new ChatHandler();

        // Register keybinding
        OPEN_GUI_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.playertracker.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.playertracker"
        ));

        // Register tick event for keybinding check
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
                .END_CLIENT_TICK.register(client -> {
                    while (OPEN_GUI_KEY.wasPressed()) {
                        client.setScreen(new com.playertracker.gui.TrackerScreen(client.currentScreen));
                    }
                });

        // Clean shutdown
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> CHAT_HANDLER.shutdown());

        System.out.println("[PlayerTracker] Mod initialised. Tracking "
                + CONFIG.trackedPlayers.size() + " player(s).");
    }
}
