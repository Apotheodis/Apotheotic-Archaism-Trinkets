package dev.apotheotic.archaism.neoforge;

import dev.apotheotic.archaism.common.accessory.ItemProfile;
import dev.apotheotic.archaism.common.generated.GeneratedItemProfiles;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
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
        for (ItemProfile profile : GeneratedItemProfiles.PROFILES) {
            ITEMS.register(profile.itemPath(), () -> {
                Item.Properties properties = new Item.Properties().stacksTo(profile.maxStackSize());
                if (profile.maxDamage() > 0) properties.durability(profile.maxDamage());
                if (profile.fireResistant()) properties.fireResistant();
                properties.rarity(toRarity(profile.rarity()));
                return new Item(properties);
            });
        }
    }

    public ArchaismTrinketsNeoForge(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(NeoForgePassiveEffects::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(NeoForgePassiveEffects::onLivingDamage);
        NeoForge.EVENT_BUS.addListener(NeoForgePassiveEffects::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(NeoForgePassiveEffects::onBlockBreak);
        LOGGER.info("Registered {} Archaism item profiles.", GeneratedItemProfiles.PROFILES.size());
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
