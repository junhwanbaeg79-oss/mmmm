package com.example.telekinesis;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

public class TelekinesisClient implements ClientModInitializer {
    public static KeyBinding telekinesisKey;
    private boolean prevUsePressed = false;

    @Override
    public void onInitializeClient() {
        telekinesisKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.telekinesis.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                "category.telekinesis.main"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            while (telekinesisKey.wasPressed()) {
                ClientPlayNetworking.send(TelekinesisMod.TOGGLE_TELEKINESIS_ID, PacketByteBufs.empty());
            }

            boolean usePressed = client.options.useKey.isPressed();
            if (usePressed && !prevUsePressed && client.crosshairTarget != null
                    && client.crosshairTarget.getType() == HitResult.Type.MISS) {
                ClientPlayNetworking.send(TelekinesisMod.THROW_TELEKINESIS_ID, PacketByteBufs.empty());
            }
            prevUsePressed = usePressed;
        });
    }
}
