package dev.apotheotic.archaism.neoforge;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = ArchaismTrinketsNeoForge.MOD_ID, value = Dist.CLIENT)
public final class NeoForgeDashKeyInput {
    private NeoForgeDashKeyInput() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (NeoForgeDashKeyMapping.DASH.consumeClick()) {
            if (Minecraft.getInstance().getConnection() != null) {
                PacketDistributor.sendToServer(new NeoForgeDashPayload());
            }
        }
    }
}
