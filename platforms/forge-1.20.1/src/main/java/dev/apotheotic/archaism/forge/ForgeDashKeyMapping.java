package dev.apotheotic.archaism.forge;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ArchaismTrinketsForge.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ForgeDashKeyMapping {
    public static final KeyMapping DASH = new KeyMapping(
            "key.archaism_trinkets.dash", InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(), "key.categories.archaism_trinkets");

    private ForgeDashKeyMapping() {}

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(DASH);
    }
}
