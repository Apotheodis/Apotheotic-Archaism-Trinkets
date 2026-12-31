package dev.apotheotic.archaism.fabric;

import dev.apotheotic.archaism.common.generated.GeneratedAccessoryIds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ArchaismTrinketsFabric implements ModInitializer {
    public static final String MOD_ID = "archaism_trinkets";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        for (String path : GeneratedAccessoryIds.LOCAL_ITEM_PATHS) {
            Registry.register(Registries.ITEM, new Identifier(MOD_ID, path), new Item(new Item.Settings().maxCount(1)));
        }
        LOGGER.info("Registered {} Archaism item entries.", GeneratedAccessoryIds.LOCAL_ITEM_PATHS.size());
        FabricPassiveEffects.register();
    }
}
