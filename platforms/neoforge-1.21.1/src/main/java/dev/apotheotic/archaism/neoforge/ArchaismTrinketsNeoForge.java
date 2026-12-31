package dev.apotheotic.archaism.neoforge;

import dev.apotheotic.archaism.common.generated.GeneratedAccessoryIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ArchaismTrinketsNeoForge.MOD_ID)
public final class ArchaismTrinketsNeoForge {
    public static final String MOD_ID = "archaism_trinkets";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD_ID);

    static {
        for (String path : GeneratedAccessoryIds.LOCAL_ITEM_PATHS) {
            ITEMS.register(path, () -> new Item(new Item.Properties().stacksTo(1)));
        }
    }

    public ArchaismTrinketsNeoForge(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(NeoForgePassiveEffects::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(NeoForgePassiveEffects::onLivingDamage);
        NeoForge.EVENT_BUS.addListener(NeoForgePassiveEffects::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(NeoForgePassiveEffects::onBlockBreak);
        LOGGER.info("Registered {} Archaism item entries.", GeneratedAccessoryIds.LOCAL_ITEM_PATHS.size());
    }
}
