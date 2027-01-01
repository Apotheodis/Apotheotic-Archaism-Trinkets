package dev.apotheotic.archaism.forge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.Optional;

public final class ForgeDashNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ArchaismTrinketsForge.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static boolean registered;

    private ForgeDashNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.registerMessage(0, DashRequest.class,
                (message, buffer) -> { },
                buffer -> new DashRequest(),
                (message, contextSupplier) -> {
                    NetworkEvent.Context context = contextSupplier.get();
                    context.enqueueWork(() -> {
                        ServerPlayer player = context.getSender();
                        if (player != null) ForgePassiveEffects.performDash(player);
                    });
                    context.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, ExtraJumpRequest.class,
                (message, buffer) -> { },
                buffer -> new ExtraJumpRequest(),
                (message, contextSupplier) -> {
                    NetworkEvent.Context context = contextSupplier.get();
                    context.enqueueWork(() -> {
                        ServerPlayer player = context.getSender();
                        if (player != null) ForgePassiveEffects.performExtraJump(player);
                    });
                    context.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendExtraJump() { CHANNEL.sendToServer(new ExtraJumpRequest()); }

    public static void sendDash() {
        CHANNEL.sendToServer(new DashRequest());
    }

    private record DashRequest() {}
    private record ExtraJumpRequest() {}
}
