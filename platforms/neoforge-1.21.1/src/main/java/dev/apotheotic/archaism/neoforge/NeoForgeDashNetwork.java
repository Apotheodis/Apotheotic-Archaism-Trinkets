package dev.apotheotic.archaism.neoforge;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Registers the server-bound dash request payload. */
public final class NeoForgeDashNetwork {
    private NeoForgeDashNetwork() {}

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(
                NeoForgeDashPayload.TYPE,
                NeoForgeDashPayload.STREAM_CODEC,
                NeoForgeDashNetwork::handleDash);
        event.registrar("1").playToServer(
                NeoForgeExtraJumpPayload.TYPE,
                NeoForgeExtraJumpPayload.STREAM_CODEC,
                NeoForgeDashNetwork::handleExtraJump);
    }

    private static void handleDash(NeoForgeDashPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            NeoForgePassiveEffects.performDash(player);
        }
    }

    private static void handleExtraJump(NeoForgeExtraJumpPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            NeoForgePassiveEffects.performExtraJump(player);
        }
    }
}
