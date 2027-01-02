package dev.apotheotic.archaism.forge;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ArchaismTrinketsForge.MOD_ID, value = Dist.CLIENT)
public final class ForgeDashKeyInput {
    private ForgeDashKeyInput() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (ForgeDashKeyMapping.DASH.consumeClick()) {
            if (Minecraft.getInstance().getConnection() != null) ForgeDashNetwork.sendDash();
        }
        Minecraft minecraft = Minecraft.getInstance();
        while (minecraft.options.keyJump.consumeClick()) {
            if (minecraft.player != null && minecraft.getConnection() != null
                    && !minecraft.player.onGround() && minecraft.player.getDeltaMovement().y < -0.08D) {
                ForgeDashNetwork.sendExtraJump();
            }
        }
    }
}
