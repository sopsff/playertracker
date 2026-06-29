package com.playertracker.mixin;

import com.playertracker.PlayerTrackerClient;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatHud.class)
public class ChatHudMixin {

    /**
     * Intercepts every message added to the chat HUD.
     * We strip all formatting codes and pass plain text to ChatHandler.
     */
    @Inject(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"))
    private void playertracker$onAddMessage(Text message, CallbackInfo ci) {
        if (PlayerTrackerClient.CHAT_HANDLER == null) return;
        // getString() returns the plain string representation without colour codes
        String plain = message.getString();
        PlayerTrackerClient.CHAT_HANDLER.onChatMessage(plain);
    }
}
