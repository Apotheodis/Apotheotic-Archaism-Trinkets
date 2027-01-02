package dev.apotheotic.archaism.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Client-only dash input. UNKNOWN deliberately leaves the key unbound by default. */
public final class ArchaismTrinketsFabricClient implements ClientModInitializer {
    private static KeyBinding dashKey;

    @Override
    public void onInitializeClient() {
        dashKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.archaism_trinkets.dash",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                "key.categories.archaism_trinkets"
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (dashKey.wasPressed()) {
                if (client.player != null && client.getNetworkHandler() != null) {
                    ClientPlayNetworking.send(new DashPayload());
                }
            }
            while (client.options.jumpKey.wasPressed()) {
                if (client.player != null && client.getNetworkHandler() != null
                        && !client.player.isOnGround() && client.player.getVelocity().y < -0.08D) {
                    ClientPlayNetworking.send(new ExtraJumpPayload());
                }
            }
        });
    }
}
