package dev.apotheotic.archaism.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = ArchaismTrinketsNeoForge.MOD_ID,
        bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NeoForgeDashKeyMapping {
    public static final KeyMapping DASH = new KeyMapping(
            "key.archaism_trinkets.dash", InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(), "key.categories.archaism_trinkets");

    private NeoForgeDashKeyMapping() {}

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(DASH);
    }
}
