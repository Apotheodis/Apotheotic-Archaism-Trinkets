package dev.apotheotic.archaism.common.state;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Source-accurate counter transitions shared by all loaders. */
public final class SourceCounterService {
    public static final String BELT_BREAKER = "arena:belt_breaker";
    public static final String CHERRY_BLOSSOM_KILLS = "arena:cherry_blossom_charm";
    public static final String CHERRY_BLOSSOM_RESET_AT = "archaism:cherry_blossom_reset_at";
    public static final String TATTERS_KING_KILLS = "tatters_king";
    public static final String NIGHT_COUNTER = "arena:nights_without_sleep";
    public static final String SCULK_KILLS = "arena_sculkilling";
    public static final String FALLEN_SCYTHE_KILLS = "fallen_scythe";
    public static final String FALLEN_SCYTHE_JAVA_ITEM_ID = "archaism_trinkets:fallen_scythe";
    public static final String MOMENTUM_AMULET = "g:momentum_amulet_amulet";
    public static final String MOMENTUM_RESET_AT = "archaism:momentum_reset_at";
    public static final String BLOOD_EMBLEM_RESET_AT = "archaism:blood_emblem_reset_at";
    public static final String BLOOD_EMBLEM_ACTIVE_TAG = "bloodemblem_active";
    public static final String SHRINK_IMPRESSIONS_BRACELET = "arena:shrink_impressions_bracelet_charm";
    public static final String SHRINK_IMPRESSIONS_HITS = "arena:shrinkHits";

    private static final int BELT_RESET_DELAY_TICKS = 240;
    private static final String BELT_RESET_AT = "archaism:belt_reset_at";
    private static final int CHERRY_RESET_DELAY_TICKS = 1800;
    private static final int MOMENTUM_RESET_DELAY_TICKS = 80;

    private static final Map<String, HitCounterRule> HIT_COUNTERS = Map.ofEntries(
            Map.entry("arena:complexion_afinity_bracelet_charm", new HitCounterRule("complexion_hits", 6)),
            Map.entry("arena:nefrite_edged_sword_talisman", new HitCounterRule("edged_hits", 6)),
            Map.entry("arena:doble_edged_charm", new HitCounterRule("doble_edged_hits", 8)),
            Map.entry("arena:archaic_triple_edged_sword_archaiccharm", new HitCounterRule("triple_edged_hits", 9)),
            Map.entry("arena:demon_mask_face", new HitCounterRule("demon_mask_hits", 10)),
            Map.entry("arena:cherry_sword_charm", new HitCounterRule("cherry_sword_hits", 8)),
            Map.entry("arena:conscious_star_archaiccharm", new HitCounterRule("conscious_hits", 10))
    );

    private static final Map<String, Integer> SCULK_TIERS = Map.of(
            "arena:iron_sculk_ring_ring", 5,
            "arena:golden_sculk_ring_ring", 10,
            "arena:prismarine_sculk_ring_ring", 15,
            "arena:netherite_sculk_ring_ring", 20,
            "arena:marble_sculk_ring_ring", 25
    );
    private static final Map<String, String> UNEQUIP_RESETS = createUnequipResetMap();

    private SourceCounterService() {}

    /** Increment every active source hit counter once for a successful player hit. */
    public static List<HitCounterUpdate> onPlayerHit(
            SourceDynamicPropertyStore store,
            Set<String> activeOwnerKeys
    ) {
        List<HitCounterUpdate> updates = new ArrayList<>();
        for (Map.Entry<String, HitCounterRule> entry : HIT_COUNTERS.entrySet()) {
            if (!activeOwnerKeys.contains(entry.getKey())) continue;
            HitCounterRule rule = entry.getValue();
            int count = store.increment(rule.property());
            updates.add(new HitCounterUpdate(entry.getKey(), rule.property(), count, rule.limit(), count > rule.limit()));
        }
        return List.copyOf(updates);
    }

    /**
     * Tracks source shield counters when a player is hit by a living attacker.
     * Returns the flat retaliatory damage to apply to that attacker.
     */
    public static int onPlayerDamaged(
            SourceDynamicPropertyStore store,
            Set<String> activeOwnerKeys,
            boolean hasLivingAttacker
    ) {
        if (!hasLivingAttacker) return 0;
        int spikesDamage = 0;
        if (activeOwnerKeys.contains("arena:flesh_fnuckles_gauntlet")
                || activeOwnerKeys.contains("arena:flesh_fnuckles_gauntletleft")) {
            int count = store.increment("knuckles_reflect");
            if (count >= 3) {
                spikesDamage += 4;
                store.setInt("knuckles_reflect", 0);
            }
        }
        if (activeOwnerKeys.contains("arena:hero_shield_charm")) {
            int count = store.increment("heroshield");
            if (count >= 3) {
                spikesDamage += 7;
                store.setInt("heroshield", 0);
            }
        }
        return spikesDamage;
    }

    /**
     * Count incoming hits from living attackers while Shrink Impressions is equipped.
     * The source grants hidden Resistance II for 80 ticks on every sixth hit.
     */
    public static boolean onShrinkImpressionsHit(
            SourceDynamicPropertyStore store,
            Set<String> activeOwnerKeys,
            boolean hasLivingAttacker
    ) {
        if (!hasLivingAttacker || !activeOwnerKeys.contains(SHRINK_IMPRESSIONS_BRACELET)) return false;
        int hits = store.increment(SHRINK_IMPRESSIONS_HITS);
        if (hits < 6) return false;
        store.setInt(SHRINK_IMPRESSIONS_HITS, 0);
        return true;
    }

    /**
     * Applies the state transitions executed immediately after the source hit-counter update.
     * The returned flags describe the bonus to apply in the loader damage adapter.
     */
    public static OffensiveHitOutcome resolvePlayerHit(
            SourceDynamicPropertyStore store,
            Set<String> activeOwnerKeys,
            Set<String> runtimeTags,
            ConsumerTagAccess tags
    ) {
        List<HitCounterUpdate> updates = onPlayerHit(store, activeOwnerKeys);
        boolean edgedSword = false;
        boolean complexion = false;
        boolean doubleEdged = false;
        boolean tripleEdged = false;
        boolean cherrySword = false;
        boolean consciousStar = false;
        boolean demonMask = false;

        for (HitCounterUpdate update : updates) {
            if (update.ownerKey().equals("arena:demon_mask_face")) {
                if (runtimeTags.contains("mask9_ready")) {
                    demonMask = true;
                    store.setInt(update.property(), 0);
                    tags.remove("mask9_ready");
                } else if (update.newCount() >= update.limit()) {
                    tags.add("mask9_ready");
                }
                continue;
            }
            if (!update.thresholdExceeded()) continue;
            store.setInt(update.property(), 0);
            switch (update.ownerKey()) {
                case "arena:nefrite_edged_sword_talisman" -> edgedSword = true;
                case "arena:complexion_afinity_bracelet_charm" -> complexion = true;
                case "arena:doble_edged_charm" -> doubleEdged = true;
                case "arena:archaic_triple_edged_sword_archaiccharm" -> tripleEdged = true;
                case "arena:cherry_sword_charm" -> cherrySword = true;
                case "arena:conscious_star_archaiccharm" -> consciousStar = true;
                default -> { }
            }
        }

        boolean tattersKing = activeOwnerKeys.contains("arena:dream_tatters_of_the_king_body")
                && store.getInt(TATTERS_KING_KILLS, 0) >= 3;
        if (tattersKing) store.setInt(TATTERS_KING_KILLS, 0);

        return new OffensiveHitOutcome(edgedSword, complexion, doubleEdged, tripleEdged,
                cherrySword, consciousStar, demonMask, tattersKing);
    }

    /**
     * Increments counters updated from the Bedrock player-killed-entity handler.
     * Blossom kills reset 1,800 * ring bonus ticks after the last kill.
     */
    public static KillCounterUpdate onPlayerKill(
            SourceDynamicPropertyStore store,
            Set<String> activeOwnerKeys,
            boolean holdingFallenScythe,
            long gameTime
    ) {
        int tatters = 0;
        int blossom = 0;
        int sculk = store.getInt(SCULK_KILLS, 0);
        int fallen = store.getInt(FALLEN_SCYTHE_KILLS, 0);

        if (activeOwnerKeys.contains("arena:dream_tatters_of_the_king_body")) {
            tatters = store.increment(TATTERS_KING_KILLS);
        }
        if (activeOwnerKeys.contains("arena:cherry_blossom_charm")) {
            blossom = store.increment(CHERRY_BLOSSOM_KILLS);
            int ringBonus = 1;
            if (activeOwnerKeys.contains("arena:golden_blossom_ring_ring")) ringBonus += 1;
            if (activeOwnerKeys.contains("arena:prismarine_blossom_ring_ring")) ringBonus += 2;
            if (activeOwnerKeys.contains("arena:netherite_blossom_ring_ring")) ringBonus += 3;
            if (activeOwnerKeys.contains("arena:marble_blossom_ring_ring")) ringBonus += 4;
            store.setNumber(CHERRY_BLOSSOM_RESET_AT, gameTime + (long) CHERRY_RESET_DELAY_TICKS * ringBonus);
        }
        int sculkLimit = 0;
        for (Map.Entry<String, Integer> entry : SCULK_TIERS.entrySet()) {
            if (activeOwnerKeys.contains(entry.getKey())) sculkLimit = Math.max(sculkLimit, entry.getValue());
        }
        if (sculkLimit > 0 && sculk < sculkLimit) {
            sculk = store.increment(SCULK_KILLS);
        }
        if (holdingFallenScythe && fallen < 5) {
            fallen = store.increment(FALLEN_SCYTHE_KILLS);
        }
        return new KillCounterUpdate(tatters, blossom, sculk, fallen);
    }

    /** Expire the cherry-blossom streak after the last source timeout would have fired. */
    public static boolean expireTimedCounters(SourceDynamicPropertyStore store, long gameTime) {
        double resetAt = store.getNumber(CHERRY_BLOSSOM_RESET_AT, -1);
        if (resetAt < 0 || gameTime < resetAt) return false;
        store.setInt(CHERRY_BLOSSOM_KILLS, 0);
        store.remove(CHERRY_BLOSSOM_RESET_AT);
        return true;
    }

    /** Preserve fractional Bedrock XP awards until they accumulate to whole Java XP points. */
    public static int accrueExperienceBonus(SourceDynamicPropertyStore store, double bonus) {
        if (!Double.isFinite(bonus) || bonus <= 0.0D) return 0;
        double total = Math.max(0.0D, store.getNumber("archaism:xp_bonus_remainder", 0.0D)) + bonus;
        int wholePoints = (int) Math.min(Integer.MAX_VALUE, Math.floor(total + 1.0e-9D));
        store.setNumber("archaism:xp_bonus_remainder", total - wholePoints);
        return wholePoints;
    }

    /** Activates the source Bloodbound Emblem's 60-tick runtime owner tag. */
    public static void activateBloodEmblem(
            SourceDynamicPropertyStore store,
            long gameTime,
            ConsumerTagAccess tags
    ) {
        tags.add(BLOOD_EMBLEM_ACTIVE_TAG);
        store.setNumber(BLOOD_EMBLEM_RESET_AT, gameTime + 60L);
    }

    /** Expires Bloodbound Emblem's runtime owner tag at the source timeout. */
    public static boolean expireBloodEmblem(
            SourceDynamicPropertyStore store,
            long gameTime,
            ConsumerTagAccess tags
    ) {
        double resetAt = store.getNumber(BLOOD_EMBLEM_RESET_AT, -1);
        if (resetAt < 0 || gameTime < resetAt) return false;
        tags.remove(BLOOD_EMBLEM_ACTIVE_TAG);
        store.remove(BLOOD_EMBLEM_RESET_AT);
        return true;
    }

    /** Expires the source momentum counter after 80 ticks without a block break. */
    public static boolean expireMomentumCounter(SourceDynamicPropertyStore store, long gameTime) {
        double resetAt = store.getNumber(MOMENTUM_RESET_AT, -1);
        if (resetAt < 0 || gameTime < resetAt) return false;
        store.setInt(MOMENTUM_AMULET, 0);
        store.remove(MOMENTUM_RESET_AT);
        return true;
    }

    /** Increment the V1.4 expansion's momentum amulet; it decays 80 ticks after the latest block break. */
    public static int onMomentumBlockBroken(SourceDynamicPropertyStore store, Set<String> activeOwnerKeys, long gameTime) {
        if (!activeOwnerKeys.contains(MOMENTUM_AMULET)) return store.getInt(MOMENTUM_AMULET, 0);
        int count = store.increment(MOMENTUM_AMULET);
        store.setNumber(MOMENTUM_RESET_AT, gameTime + MOMENTUM_RESET_DELAY_TICKS);
        return count;
    }

    /** Consecutive block-break counter from mining.js; returns true at the repair threshold. */
    public static boolean onBlockBroken(SourceDynamicPropertyStore store, long gameTime) {
        double lastBreak = store.getNumber("archaism:belt_last_break_tick", -1);
        if (lastBreak < 0 || gameTime - lastBreak > BELT_RESET_DELAY_TICKS) {
            store.setInt(BELT_BREAKER, 0);
        }
        int count = store.increment(BELT_BREAKER);
        store.setNumber("archaism:belt_last_break_tick", gameTime);
        store.setNumber(BELT_RESET_AT, gameTime + BELT_RESET_DELAY_TICKS);
        return count >= 63;
    }

    /** Resets the belt-break streak after the source's 240-tick idle timeout. */
    public static boolean expireBeltBreakerCounter(SourceDynamicPropertyStore store, long gameTime) {
        double resetAt = store.getNumber(BELT_RESET_AT, -1);
        if (resetAt < 0 || gameTime < resetAt) return false;
        store.setInt(BELT_BREAKER, 0);
        store.remove(BELT_RESET_AT);
        store.remove("archaism:belt_last_break_tick");
        return true;
    }

    /** Called when the Night's Devouring Mask is worn; increments only once each night. */
    public static int updateNightCounter(
            SourceDynamicPropertyStore store,
            Set<String> runtimeTags,
            boolean wearingNightMask,
            boolean sleeping,
            boolean isNight,
            boolean sourceIntervalTick,
            ConsumerTagAccess tags
    ) {
        if (!wearingNightMask) {
            store.setInt(NIGHT_COUNTER, 0);
            tags.remove("arena:night_counted");
            return 0;
        }
        if (sleeping) {
            store.setInt(NIGHT_COUNTER, 0);
            tags.remove("arena:night_counted");
            return 0;
        }
        if (!isNight) {
            tags.remove("arena:night_counted");
            return store.getInt(NIGHT_COUNTER, 0);
        }
        if (sourceIntervalTick && !runtimeTags.contains("arena:night_counted")) {
            tags.add("arena:night_counted");
            return store.increment(NIGHT_COUNTER);
        }
        return store.getInt(NIGHT_COUNTER, 0);
    }

    /** Source trinkets.js clears counters on unequip; this preserves that behavior. */
    public static void resetUnequippedCounters(SourceDynamicPropertyStore store, Set<String> activeOwnerKeys) {
        UNEQUIP_RESETS.forEach((ownerKey, property) -> {
            if (!activeOwnerKeys.contains(ownerKey)) store.setInt(property, 0);
        });
    }

    /** Also clears the Demon Mask's ready flag when its source trinket is unequipped. */
    public static void resetUnequippedCounters(
            SourceDynamicPropertyStore store,
            Set<String> activeOwnerKeys,
            Set<String> runtimeTags,
            ConsumerTagAccess tags
    ) {
        resetUnequippedCounters(store, activeOwnerKeys);
        if (!activeOwnerKeys.contains("arena:demon_mask_face") && runtimeTags.contains("mask9_ready")) {
            tags.remove("mask9_ready");
        }
    }

    /** Reset values that the Bedrock source explicitly clears on player death. */
    public static void onPlayerDeath(SourceDynamicPropertyStore store) {
        store.setInt(FALLEN_SCYTHE_KILLS, 0);
    }

    private static Map<String, String> createUnequipResetMap() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("arena:doble_edged_charm", "doble_edged_hits");
        values.put("arena:archaic_triple_edged_sword_archaiccharm", "triple_edged_hits");
        values.put("arena:nefrite_edged_sword_talisman", "edged_hits");
        values.put("arena:complexion_afinity_bracelet_charm", "complexion_hits");
        values.put("arena:demon_mask_face", "demon_mask_hits");
        values.put("arena:dream_tatters_of_the_king_body", TATTERS_KING_KILLS);
        values.put("arena:cherry_sword_charm", "cherry_sword_hits");
        values.put("arena:conscious_star_archaiccharm", "conscious_hits");
        values.put("arena:archaic_reckless_archer_archaiccharm", "reckless_hits");
        values.put("arena:flesh_fnuckles_gauntlet", "knuckles_reflect");
        values.put("arena:flesh_fnuckles_gauntletleft", "knuckles_reflect");
        values.put("arena:hero_shield_charm", "heroshield");
        SCULK_TIERS.keySet().forEach(owner -> values.put(owner, SCULK_KILLS));
        values.put("arena:fallen_sculk_ring_ring", SCULK_KILLS);
        return Map.copyOf(values);
    }

    public record HitCounterRule(String property, int limit) {}
    public record HitCounterUpdate(String ownerKey, String property, int newCount, int limit, boolean thresholdExceeded) {}
    public record OffensiveHitOutcome(
            boolean edgedSword,
            boolean complexion,
            boolean doubleEdged,
            boolean tripleEdged,
            boolean cherrySword,
            boolean consciousStar,
            boolean demonMask,
            boolean tattersKing
    ) {
        public boolean hasAnyBonus() {
            return edgedSword || complexion || doubleEdged || tripleEdged
                    || cherrySword || consciousStar || demonMask || tattersKing;
        }
    }
    public record KillCounterUpdate(int tattersKing, int cherryBlossom, int sculk, int fallenScythe) {}

    /** Avoids a loader dependency for the two player-tag operations needed by night counting. */
    public interface ConsumerTagAccess {
        void add(String tag);
        void remove(String tag);
    }
}
