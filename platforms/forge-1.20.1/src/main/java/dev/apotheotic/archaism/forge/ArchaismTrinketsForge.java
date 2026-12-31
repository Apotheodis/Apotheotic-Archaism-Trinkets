package dev.apotheotic.archaism.forge;

import dev.apotheotic.archaism.common.accessory.ItemProfile;
import dev.apotheotic.archaism.common.generated.GeneratedItemProfiles;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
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
        for (ItemProfile profile : GeneratedItemProfiles.PROFILES) {
            ITEMS.register(profile.itemPath(), () -> {
                Item.Properties properties = new Item.Properties().stacksTo(profile.maxStackSize());
                if (profile.maxDamage() > 0) properties.durability(profile.maxDamage());
                if (profile.fireResistant()) properties.fireResistant();
                properties.rarity(toRarity(profile.rarity()));
                return new ProfiledItem(properties, profile.enchantedGlint());
            });
        }
    }

    public ArchaismTrinketsForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        ForgeDashNetwork.register();
        MinecraftForge.EVENT_BUS.register(new ForgePassiveEffects());
        LOGGER.info("Registered {} Archaism item profiles.", GeneratedItemProfiles.PROFILES.size());
    }

    private static final class ProfiledItem extends Item {
        private final boolean alwaysGlint;

        private ProfiledItem(Properties properties, boolean alwaysGlint) {
            super(properties);
            this.alwaysGlint = alwaysGlint;
        }

        @Override
        public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
            return alwaysGlint || super.isFoil(stack);
        }
    }

    private static Rarity toRarity(String rarity) {
        return switch (rarity) {
            case "uncommon" -> Rarity.UNCOMMON;
            case "rare" -> Rarity.RARE;
            case "epic" -> Rarity.EPIC;
            default -> Rarity.COMMON;
        };
    }
}
