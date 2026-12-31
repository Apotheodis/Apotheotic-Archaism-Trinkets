package dev.apotheotic.archaism.forge;

import dev.apotheotic.archaism.common.generated.GeneratedAccessoryIds;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ArchaismTrinketsForge.MOD_ID)
public final class ArchaismTrinketsForge {
    public static final String MOD_ID = "archaism_trinkets";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    static {
        for (String path : GeneratedAccessoryIds.LOCAL_ITEM_PATHS) {
            ITEMS.register(path, () -> new Item(new Item.Properties().stacksTo(1)));
        }
    }

    public ArchaismTrinketsForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        MinecraftForge.EVENT_BUS.register(new ForgePassiveEffects());
        LOGGER.info("Registered {} Archaism item entries.", GeneratedAccessoryIds.LOCAL_ITEM_PATHS.size());
    }
}
