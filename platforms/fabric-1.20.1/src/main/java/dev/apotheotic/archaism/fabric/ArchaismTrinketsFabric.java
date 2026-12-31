package dev.apotheotic.archaism.fabric;

import dev.apotheotic.archaism.common.accessory.ItemProfile;
import dev.apotheotic.archaism.common.generated.GeneratedItemProfiles;
import net.fabricmc.api.ModInitializer;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ArchaismTrinketsFabric implements ModInitializer {
    public static final String MOD_ID = "archaism_trinkets";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        for (ItemProfile profile : GeneratedItemProfiles.PROFILES) {
            Item.Settings settings = new Item.Settings().maxCount(profile.maxStackSize());
            if (profile.maxDamage() > 0) settings.maxDamage(profile.maxDamage());
            if (profile.fireResistant()) settings.fireproof();
            settings.rarity(toRarity(profile.rarity()));
            Registry.register(Registries.ITEM, new Identifier(MOD_ID, profile.itemPath()), new ProfiledItem(settings, profile.enchantedGlint()));
        }
        LOGGER.info("Registered {} Archaism item profiles.", GeneratedItemProfiles.PROFILES.size());
        FabricPassiveEffects.register();
    }

    private static final class ProfiledItem extends Item {
        private final boolean alwaysGlint;

        private ProfiledItem(Settings settings, boolean alwaysGlint) {
            super(settings);
            this.alwaysGlint = alwaysGlint;
        }

        @Override
        public boolean hasGlint(net.minecraft.item.ItemStack stack) {
            return alwaysGlint || super.hasGlint(stack);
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
