package dev.apotheotic.archaism.forge;
import dev.apotheotic.archaism.common.combat.RetaliationCalculator;
import dev.apotheotic.archaism.common.combat.ArmorSetRetaliationCalculator;
import dev.apotheotic.archaism.common.combat.AttackerFamilyRetaliationCalculator;
import dev.apotheotic.archaism.common.combat.RandomShieldRetaliationCalculator;
import dev.apotheotic.archaism.common.combat.EvasionCalculator;
import dev.apotheotic.archaism.common.combat.EvasionTeleportCalculator;
import dev.apotheotic.archaism.common.combat.ConsciousStarCalculator;
import dev.apotheotic.archaism.common.movement.DashImpulseCalculator;
import dev.apotheotic.archaism.common.movement.ExtraJumpImpulseCalculator;
import dev.apotheotic.archaism.common.combat.SacredSkullCalculator;
import dev.apotheotic.archaism.common.combat.VictimHitAbilityCalculator;
import dev.apotheotic.archaism.common.combat.KillAbilityCalculator;
import dev.apotheotic.archaism.common.combat.KillExperienceCalculator;
import dev.apotheotic.archaism.common.combat.StaffAbilityCalculator;
import dev.apotheotic.archaism.common.combat.StaffAbilityScheduler;
import dev.apotheotic.archaism.common.combat.StaffFangPattern;
import dev.apotheotic.archaism.common.combat.StaffSummonCalculator;
import dev.apotheotic.archaism.common.combat.HydraFireballCalculator;
import dev.apotheotic.archaism.common.combat.ArchaicArnoldCalculator;
import dev.apotheotic.archaism.common.combat.StaffPiglinSummonCalculator;
import dev.apotheotic.archaism.common.combat.StaffMaskChargeCalculator;
import dev.apotheotic.archaism.common.combat.StaffSkeletonSummonCalculator;
import dev.apotheotic.archaism.common.combat.StaffTeleportCalculator;
import dev.apotheotic.archaism.common.combat.StaffTeleportState;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraft.core.registries.Registries;


import dev.apotheotic.archaism.common.effects.ActiveEffectCalculator;
import dev.apotheotic.archaism.common.effects.AccessoryEffectService;
import dev.apotheotic.archaism.common.effects.AccessoryRuntimeData;
import dev.apotheotic.archaism.common.effects.ManagedStatusEffectOwnership;
import dev.apotheotic.archaism.common.effects.PassiveEffectCalculator;
import dev.apotheotic.archaism.common.effects.SourceConditionContext;
import dev.apotheotic.archaism.common.state.TaggedSourceDynamicPropertyStore;
import dev.apotheotic.archaism.common.state.SourceDynamicPropertyStore;
import dev.apotheotic.archaism.common.state.SourceCounterService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import dev.apotheotic.archaism.common.stats.AccessoryAttributeProjection;
import dev.apotheotic.archaism.common.stats.AccessoryStats;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.util.UUID;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Server-authoritative adapter from Curios 5.14 to the common source effect engine. */
final class ForgePassiveEffects {
    private static final int UPDATE_INTERVAL_TICKS = 50;
    private static final String DASH_USES_KEY = "archaism:dash_uses";
    private static final String DASH_LAST_TICK_KEY = "archaism:dash_last_tick";
    private static final String JUMP_USES_KEY = "archaism:jump_uses";
    private static final String INFERNAL_CHARGE_TAG = "arena:infernal_charge";
    private static final String INFERNAL_CHARGE_UNTIL_KEY = "archaism:infernal_charge_until";
    private static final String INFERNAL_CHARGE_NEXT_DAMAGE_KEY = "archaism:infernal_charge_next_damage";
    private static final String JUMP_LAST_TICK_KEY = "archaism:jump_last_tick";
    private static final ThreadLocal<Boolean> APPLYING_SPIKES = ThreadLocal.withInitial(() -> false);

        /** Executes the source-defined Conscious Star active charm on the logical server. */
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) return;
        performConsciousStar(player);
        if (event.getHand() == InteractionHand.MAIN_HAND) performStaffUse(player);
    }

    private static void performStaffUse(ServerPlayer player) {
        if (player.isRemoved() || !player.isAlive()) return;
        ItemStack usedStack = player.getMainHandItem();
        if (usedStack.isEmpty()) return;
        String usedItemId = BuiltInRegistries.ITEM.getKey(usedStack.getItem()).toString();
        String usedSourceId = AccessoryEffectService.resolveSourceIdentifier(
                AccessoryRuntimeData.ACCESSORIES, usedItemId);
        if (!StaffAbilityCalculator.isStaffItem(usedSourceId)) return;

        String mainHandSourceId = usedSourceId;
        String headItemId = BuiltInRegistries.ITEM.getKey(
                player.getItemBySlot(EquipmentSlot.HEAD).getItem()).toString();
        String headItemSourceId = AccessoryEffectService.resolveSourceIdentifier(
                AccessoryRuntimeData.ACCESSORIES, headItemId);
        long tick = player.serverLevel().getGameTime();
        StaffAbilityCalculator.UseResult result = StaffAbilityCalculator.resolveUse(
                activeOwnerKeys(player), headItemSourceId, usedSourceId, mainHandSourceId,
                player.isShiftKeyDown(), tick, dynamicStore(player));
        switch (result.action()) {
            case MODE_CHANGED -> player.displayClientMessage(Component.literal(result.mode().displayName()), true);
            case ON_COOLDOWN -> player.displayClientMessage(Component.literal(
                    "Cooldown: " + (long) Math.ceil(result.remainingCooldownTicks() / 20.0D) + "s"), true);
            case ACTIVATED -> {
                if (result.mode().sourceModeId() == 21) playStaffSupersonicCharge(player);
                boolean ready = result.mode().sourceModeId() != 15 || captureStaffSpawnTarget(player);
                if (ready) StaffAbilityScheduler.schedule(player.getUUID(),
                        tick + result.mode().delayTicks(), result.mode().sourceModeId());
                else playStaffTeleportFailure(player);
                damageStaffMainHand(player);
            }
            default -> { }
        }
    }

    private static void damageStaffMainHand(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty() || !stack.isDamageableItem()) return;
        int nextDamage = stack.getDamageValue() + 3;
        if (nextDamage >= stack.getMaxDamage()) {
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            player.broadcastBreakEvent(EquipmentSlot.MAINHAND);
        } else {
            stack.setDamageValue(nextDamage);
        }
    }

    private static void processPendingStaffCasts(ServerPlayer player) {
        long tick = player.serverLevel().getGameTime();
        for (StaffAbilityScheduler.PendingCast pending
                : StaffAbilityScheduler.drainDue(player.getUUID(), tick)) {
            if (pending.taskType() == StaffAbilityScheduler.TaskType.TELEPORT_ARRIVAL_FEEDBACK) {
                playStaffTeleportArrivalFeedback(player);
                continue;
            }
            StaffAbilityCalculator.Mode mode = StaffAbilityCalculator.modeBySourceId(pending.sourceModeId());
            if (mode != null) executeStaffMode(player, mode);
        }
    }

    /** Spawns source-positioned vanilla Evoker Fangs after the source cast delay. */
    private static void spawnStaffFangs(ServerPlayer player, boolean line) {
        Vec3 direction = player.getLookAngle();
        var positions = line
                ? StaffFangPattern.line(direction.x, direction.y, direction.z)
                : StaffFangPattern.circle(direction.x, direction.z);
        var level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        for (StaffFangPattern.FangPosition offset : positions) {
            double x = player.getX() + offset.x();
            double y = player.getY() + offset.y();
            double z = player.getZ() + offset.z();
            var hit = level.clip(new net.minecraft.world.level.ClipContext(
                    new net.minecraft.world.phys.Vec3(x, y + 1.0D, z),
                    new net.minecraft.world.phys.Vec3(x, level.getMinBuildHeight() - 1.0D, z),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, player));
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) continue;
            double fangX = Math.floor(hit.getLocation().x) + 0.5D;
            double fangZ = Math.floor(hit.getLocation().z) + 0.5D;
            var fang = new net.minecraft.world.entity.projectile.EvokerFangs(
                    level, fangX, hit.getLocation().y, fangZ, 0.0F, offset.warmupTicks(), player);
            level.addFreshEntity(fang);
        }
    }

    private static String vexOwnerTag(ServerPlayer player) { return "archaism:vex_owner:" + player.getUUID(); }
    private static String vexControllerTag(ServerPlayer player) { return "archaism:vex_controller:" + player.getUUID(); }
    private static String vexTeamName(ServerPlayer player) { return "avx" + player.getUUID().toString().replace("-", "").substring(0, 12); }

    private static PlayerTeam ensureVexTeam(ServerPlayer player) {
        Scoreboard scoreboard = player.getServer().getScoreboard();
        PlayerTeam team = player.getTeam() instanceof PlayerTeam current ? current : null;
        if (team == null) {
            String name = vexTeamName(player);
            team = scoreboard.getPlayerTeam(name);
            if (team == null) team = scoreboard.addPlayerTeam(name);
            scoreboard.addPlayerToTeam(player.getScoreboardName(), team);
            player.addTag("archaism:vex_temp_team");
        }
        return team;
    }

    private static void addToVexTeam(ServerPlayer player, Entity entity) {
        PlayerTeam team = ensureVexTeam(player);
        player.getServer().getScoreboard().addPlayerToTeam(entity.getScoreboardName(), team);
    }

    private static Set<String> staffEquipmentSourceIds(ServerPlayer player) {
        Set<String> ids = new HashSet<>();
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            ids.add(AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES, itemId));
        }
        return ids;
    }

    private static List<Vex> getOwnedVexes(ServerPlayer player) {
        String ownerTag = vexOwnerTag(player);
        return player.serverLevel().getEntities(EntityTypeTest.forClass(Vex.class),
                vex -> vex.isAlive() && vex.getTags().contains(ownerTag))
                .stream().map(Vex.class::cast).toList();
    }

    private static String staffSummonOwnerTag(ServerPlayer player) {
        return "archaism:staff_summon_owner:" + player.getUUID();
    }

    /** Includes legacy Vexes and every new staff summon for one shared source cap. */
    private static List<LivingEntity> getOwnedStaffSummons(ServerPlayer player) {
        List<LivingEntity> result = new ArrayList<>();
        String ownerTag = staffSummonOwnerTag(player);
        String legacyVexTag = vexOwnerTag(player);
        for (Entity entity : player.serverLevel().getAllEntities()) {
            if (entity instanceof LivingEntity living && living.isAlive()
                    && (living.getTags().contains(ownerTag)
                    || (living instanceof Vex && living.getTags().contains(legacyVexTag)))) {
                result.add(living);
            }
        }
        return result;
    }

    private static void relocateOwnedStaffSummons(ServerPlayer player, List<LivingEntity> summons) {
        Vec3 direction = player.getLookAngle();
        List<StaffSummonCalculator.SummonPosition> positions =
                StaffSummonCalculator.ring(direction.x, direction.z, summons.size());
        for (int index = 0; index < summons.size(); index++) {
            LivingEntity summon = summons.get(index);
            if (summon.distanceToSqr(player) < 20.0D * 20.0D) continue;
            StaffSummonCalculator.SummonPosition offset = positions.get(index);
            summon.moveTo(player.getX() + offset.x(), player.getY() + offset.y(),
                    player.getZ() + offset.z(), summon.getYRot(), summon.getXRot());
        }
    }

    private static Evoker findOrCreateVexController(ServerPlayer player, List<Vex> vexes) {
        var level = player.serverLevel();
        String tag = vexControllerTag(player);
        for (Evoker controller : level.getEntities(EntityTypeTest.forClass(Evoker.class),
                entity -> entity.getTags().contains(tag))) {
            controller.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
            addToVexTeam(player, controller);
            return controller;
        }
        if (vexes.isEmpty()) return null;
        Evoker controller = EntityType.EVOKER.create(level);
        if (controller == null) return null;
        controller.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        controller.setNoAi(true);
        controller.setInvisible(true);
        controller.setInvulnerable(true);
        controller.setSilent(true);
        controller.setNoGravity(true);
        controller.addTag(tag);
        level.addFreshEntity(controller);
        addToVexTeam(player, controller);
        for (Vex vex : vexes) vex.setOwner(controller);
        return controller;
    }

    private static void processOwnedVexSummons(ServerPlayer player) {
        if (!player.getTags().contains("archaism:has_vex_summons")
                && !player.getTags().contains("archaism:has_staff_summons")
                && !player.getTags().contains("archaism:vex_temp_team")) return;
        List<Vex> vexes = getOwnedVexes(player);
        List<LivingEntity> summons = getOwnedStaffSummons(player);
        Evoker controller = findOrCreateVexController(player, vexes);
        if (vexes.isEmpty() && controller != null) {
            controller.discard();
            controller = null;
        }
        if (summons.isEmpty()) {
            if (player.getTags().contains("archaism:vex_temp_team")) {
                Scoreboard scoreboard = player.getServer().getScoreboard();
                PlayerTeam team = scoreboard.getPlayerTeam(vexTeamName(player));
                if (team != null) {
                    scoreboard.removePlayerFromTeam(player.getScoreboardName(), team);
                    scoreboard.removePlayerTeam(team);
                }
                player.removeTag("archaism:vex_temp_team");
            }
            player.removeTag("archaism:has_vex_summons");
            player.removeTag("archaism:has_staff_summons");
            return;
        }
        for (LivingEntity summon : summons) {
            addToVexTeam(player, summon);
            if (summon instanceof Vex vex) {
                if (controller != null && vex.getOwner() != controller) vex.setOwner(controller);
            }
            if (summon instanceof Mob mob) {
                updateOwnedSummonTargeting(player, mob, controller);
                updateOwnedSummonFollow(player, mob);
            }
        }
    }

    /**
     * Mirrors the source owner_hurt_by_target (priority 1) and owner_hurt_target
     * (priority 2) goals. Each combat-history timestamp is consumed once per
     * summon, and valid self-defense targets remain untouched without a new event.
     */
    private static void updateOwnedSummonTargeting(ServerPlayer player, Mob mob,
            Evoker controller) {
        LivingEntity attacker = player.getLastHurtByMob();
        int attackerTimestamp = player.getLastHurtByMobTimestamp();
        String attackerTimestampTag = StaffSummonCalculator.ownerHurtByTimestampTag(attackerTimestamp);
        boolean attackerEventPending = !mob.getTags().contains(attackerTimestampTag);
        boolean attackerTargetValid = isValidOwnedSummonTarget(player, mob, attacker, controller);

        LivingEntity attackedTarget = player.getLastHurtMob();
        int targetTimestamp = player.getLastHurtMobTimestamp();
        String targetTimestampTag = StaffSummonCalculator.ownerHurtTargetTimestampTag(targetTimestamp);
        boolean attackedTargetEventPending = !mob.getTags().contains(targetTimestampTag);

        // A consumed priority-1 owner-hurt-by goal continues to hold the target while it remains alive.
        if (attacker != null && attacker.isAlive() && mob.getTarget() == attacker
                && mob.getTags().contains(attackerTimestampTag)) return;
        boolean attackedTargetValid = isValidOwnedSummonTarget(player, mob, attackedTarget, controller);

        StaffSummonCalculator.OwnerTargetEvent event = StaffSummonCalculator.selectOwnerTargetEvent(
                attackerEventPending, attackerTargetValid,
                attackedTargetEventPending, attackedTargetValid);
        if (event == StaffSummonCalculator.OwnerTargetEvent.OWNER_HURT_BY) {
            replaceOwnedSummonTimestampTag(mob, StaffSummonCalculator.OWNER_HURT_BY_TIMESTAMP_PREFIX,
                    attackerTimestampTag);
            mob.setTarget(attacker);
            return;
        }
        if (event == StaffSummonCalculator.OwnerTargetEvent.OWNER_HURT_TARGET) {
            replaceOwnedSummonTimestampTag(mob, StaffSummonCalculator.OWNER_HURT_TARGET_TIMESTAMP_PREFIX,
                    targetTimestampTag);
            mob.setTarget(attackedTarget);
            return;
        }

        // Preserve valid self-defence or previously selected owner targets when no new goal can acquire.
        if (mob.getTarget() != null && mob.getTarget().isAlive()) return;
        if (!mob.getTags().contains(StaffSummonCalculator.ANGELIC_VEX_SOURCE_TAG)) return;

        LivingEntity nearest = player.serverLevel().getEntitiesOfClass(
                LivingEntity.class, mob.getBoundingBox().inflate(70.0D),
                candidate -> candidate.isAlive() && candidate != mob && candidate != controller
                        && candidate.getType().getCategory() == MobCategory.MONSTER
                        && !candidate.isAlliedTo(player) && mob.hasLineOfSight(candidate)
                        && StaffSummonCalculator.isWithinAngelicVexMonsterTargetRange(
                                mob.distanceToSqr(candidate)))
                .stream().min(java.util.Comparator.comparingDouble(
                        (LivingEntity candidate) -> mob.distanceToSqr(candidate))).orElse(null);
        if (nearest != null) mob.setTarget(nearest);
    }


    private static boolean isValidOwnedSummonTarget(ServerPlayer player, Mob mob,
            LivingEntity target, Evoker controller) {
        return target != null && target.isAlive() && target != player && target != mob && target != controller
                && !target.isAlliedTo(player)
                && StaffSummonCalculator.isWithinOwnerTargetRange(mob.distanceToSqr(target));
    }

    private static void replaceOwnedSummonTimestampTag(Mob mob, String prefix, String replacement) {
        for (String tag : new ArrayList<>(mob.getTags())) {
            if (tag.startsWith(prefix)) mob.removeTag(tag);
        }
        mob.addTag(replacement);
    }


    /**
     * Bedrock owner-follow equivalent: start beyond 8 blocks, stop inside 4,
     * and let the mob's combat target take precedence over owner navigation.
     */
    private static void updateOwnedSummonFollow(ServerPlayer player, Mob mob) {
        boolean following = mob.getTags().contains(StaffSummonCalculator.OWNER_FOLLOW_TAG);
        if (mob.getTarget() != null && mob.getTarget().isAlive()) {
            if (following) {
                mob.getNavigation().stop();
                mob.removeTag(StaffSummonCalculator.OWNER_FOLLOW_TAG);
            }
            return;
        }

        double distanceSquared = mob.distanceToSqr(player);
        if (StaffSummonCalculator.shouldStopOwnerFollow(distanceSquared)) {
            if (following) {
                mob.getNavigation().stop();
                mob.removeTag(StaffSummonCalculator.OWNER_FOLLOW_TAG);
            }
            return;
        }

        if ((StaffSummonCalculator.shouldStartOwnerFollow(distanceSquared) || following)
                && (!following || mob.getNavigation().isDone())) {
            if (mob.getNavigation().moveTo(player, StaffSummonCalculator.OWNER_FOLLOW_SPEED)) {
                mob.addTag(StaffSummonCalculator.OWNER_FOLLOW_TAG);
            }
        }
    }

    private static void summonVexes(ServerPlayer player) {
        summonVexes(player, StaffSummonCalculator.VEX_BASE_COUNT, "arena:vex");
    }

    /** Uses source-specific summon identity so fallback attributes match the selected Bedrock entity. */
    private static void summonVexes(ServerPlayer player, int baseCount, String sourceEntityId) {
        var level = player.serverLevel();
        List<LivingEntity> existingSummons = getOwnedStaffSummons(player);
        relocateOwnedStaffSummons(player, existingSummons);
        List<Vex> existingVexes = getOwnedVexes(player);

        String mainHandId = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).toString();
        String mainHandSource = AccessoryEffectService.resolveSourceIdentifier(
                AccessoryRuntimeData.ACCESSORIES, mainHandId);
        StaffSummonCalculator.Bonuses bonuses = StaffSummonCalculator.calculateBonuses(
                activeOwnerKeys(player), staffEquipmentSourceIds(player), mainHandSource);
        int count = StaffSummonCalculator.summonCount(baseCount, bonuses.summonCount(), existingSummons.size());
        if (count <= 0) return;

        Evoker controller = findOrCreateVexController(player, existingVexes);
        if (controller == null) {
            controller = EntityType.EVOKER.create(level);
            if (controller == null) return;
            controller.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
            controller.setNoAi(true);
            controller.setInvisible(true);
            controller.setInvulnerable(true);
            controller.setSilent(true);
            controller.setNoGravity(true);
            controller.addTag(vexControllerTag(player));
            level.addFreshEntity(controller);
            addToVexTeam(player, controller);
        }

        Vec3 direction = player.getLookAngle();
        List<StaffSummonCalculator.SummonPosition> positions =
                StaffSummonCalculator.ring(direction.x, direction.z, count);
        String ownerTag = vexOwnerTag(player);
        String staffOwnerTag = staffSummonOwnerTag(player);
        for (StaffSummonCalculator.SummonPosition offset : positions) {
            ArchaismVexEntity vex = new ArchaismVexEntity(level);
            vex.setIncomingDamageMultiplier(
                    StaffSummonCalculator.sourceSummonIncomingDamageMultiplier(sourceEntityId));
            if (vex == null) continue;
            vex.moveTo(player.getX() + offset.x(), player.getY() + offset.y(),
                    player.getZ() + offset.z(), player.getYRot(), player.getXRot());
            vex.setOwner(controller);
            vex.addTag(ownerTag);
            vex.addTag(staffOwnerTag);
            vex.addTag("archaism:staff_summon");
            vex.addTag(StaffSummonCalculator.sourceEntityTag(sourceEntityId));
            var attack = vex.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attack != null) attack.setBaseValue(
                    StaffSummonCalculator.sourceSummonAttackDamage(sourceEntityId) + bonuses.meleeDamage());
            var movement = vex.getAttribute(Attributes.MOVEMENT_SPEED);
            if (movement != null) movement.setBaseValue(
                    StaffSummonCalculator.sourceSummonMovementSpeed(sourceEntityId));
            var health = vex.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) {
                health.setBaseValue(StaffSummonCalculator.sourceSummonMaxHealth(sourceEntityId, bonuses.health()));
                vex.setHealth((float) health.getValue());
            }
            level.addFreshEntity(vex);
            addToVexTeam(player, vex);
        }
        player.addTag("archaism:has_vex_summons");
        player.addTag("archaism:has_staff_summons");
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.4D, 0.25D, 0.4D, 0.02D);
    }

    /** Starts the source 60-second mask charge after its seven-tick cast delay. */
    private static void activateStaffMaskCharge(ServerPlayer player) {
        SourceDynamicPropertyStore state = dynamicStore(player);
        state.setNumber(StaffMaskChargeCalculator.EXPIRY_KEY,
                StaffMaskChargeCalculator.expiryTick(player.level().getGameTime()));
        player.addTag(StaffMaskChargeCalculator.ACTIVE_TAG);
        var level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                player.getX(), player.getY() + 1.0D, player.getZ(), 10,
                0.25D, 0.2D, 0.25D, 0.02D);
        processStaffMaskCharge(player);
    }

    /** Expires the source tag and reconciles both combat modifiers every server tick. */
    private static void processStaffMaskCharge(ServerPlayer player) {
        SourceDynamicPropertyStore state = dynamicStore(player);
        boolean active = player.getTags().contains(StaffMaskChargeCalculator.ACTIVE_TAG);
        double expiresAt = state.getNumber(StaffMaskChargeCalculator.EXPIRY_KEY, 0.0D);
        if (active && !StaffMaskChargeCalculator.isActive(player.level().getGameTime(), expiresAt)) {
            player.removeTag(StaffMaskChargeCalculator.ACTIVE_TAG);
            state.setNumber(StaffMaskChargeCalculator.EXPIRY_KEY, 0.0D);
            active = false;
        } else if (!active && expiresAt != 0.0D) {
            state.setNumber(StaffMaskChargeCalculator.EXPIRY_KEY, 0.0D);
        }
        applyMaskChargeModifiers(player, active);
    }

    private static void applyMaskChargeModifiers(ServerPlayer player, boolean active) {
        applyMaskChargeModifier(player.getAttribute(Attributes.ATTACK_DAMAGE),
                UUID.fromString("4a1f94ce-7e67-4f17-a98b-000000000004"),
                "archaism_trinkets_mask_charge_damage", StaffMaskChargeCalculator.OUTGOING_DAMAGE_BONUS,
                AttributeModifier.Operation.MULTIPLY_TOTAL, active);
        applyMaskChargeModifier(player.getAttribute(Attributes.ATTACK_KNOCKBACK),
                UUID.fromString("4a1f94ce-7e67-4f17-a98b-000000000005"),
                "archaism_trinkets_mask_charge_knockback", StaffMaskChargeCalculator.ATTACK_KNOCKBACK_BONUS,
                AttributeModifier.Operation.ADDITION, active);
    }

    private static void applyMaskChargeModifier(AttributeInstance instance, UUID id, String name,
            double amount, AttributeModifier.Operation operation, boolean active) {
        if (instance == null) return;
        AttributeModifier current = instance.getModifier(id);
        if (!active) {
            if (current != null) instance.removeModifier(id);
            return;
        }
        if (current == null) instance.addTransientModifier(new AttributeModifier(id, name, amount, operation));
    }

    /** Starts the 600-tick Infernal Charge after the source seven-tick cast delay. */
    private static void activateStaffInfernalCharge(ServerPlayer player) {
        long now = player.level().getGameTime();
        dynamicStore(player).setNumber(INFERNAL_CHARGE_NEXT_DAMAGE_KEY,
                dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator.firstDamageTick(now));
        dynamicStore(player).setNumber(INFERNAL_CHARGE_UNTIL_KEY,
                dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator.expiryTick(now));
        player.addTag(INFERNAL_CHARGE_TAG);
        var level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                player.getX(), player.getY() + 1.0D, player.getZ(), 16,
                0.55D, 0.45D, 0.55D, 0.025D);
    }

    /** One server tick of the source aura. Spatially queries only the caster's five-block region. */
    private static void processStaffInfernalCharge(ServerPlayer player) {
        if (!player.getTags().contains(INFERNAL_CHARGE_TAG)) return;
        SourceDynamicPropertyStore state = dynamicStore(player);
        long now = player.level().getGameTime();
        double expiresAt = state.getNumber(INFERNAL_CHARGE_UNTIL_KEY, 0.0D);
        if (!Double.isFinite(expiresAt) || expiresAt <= now) {
            player.removeTag(INFERNAL_CHARGE_TAG);
            state.setNumber(INFERNAL_CHARGE_UNTIL_KEY, 0.0D);
            state.setNumber(INFERNAL_CHARGE_NEXT_DAMAGE_KEY, 0.0D);
            return;
        }
        player.removeEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE);
        player.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);
        long nextDamageTick = (long) state.getNumber(INFERNAL_CHARGE_NEXT_DAMAGE_KEY, 0.0D);
        if (now < nextDamageTick) return;
        state.setNumber(INFERNAL_CHARGE_NEXT_DAMAGE_KEY,
                dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator.nextDamageTick(now));
        if (player.getTags().contains("arena:cursed_active")) return;
        var level = player.serverLevel();
        var fireType = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                .getHolderOrThrow(net.minecraft.world.damagesource.DamageTypes.ON_FIRE);
        var fireDamage = new net.minecraft.world.damagesource.DamageSource(fireType, player, player);
        for (net.minecraft.world.entity.Entity target : level.getEntities(
                player, player.getBoundingBox().inflate(
                        dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator.MAXIMUM_RADIUS),
                entity -> true)) {
            if (target instanceof net.minecraft.world.entity.item.ItemEntity
                    || target instanceof net.minecraft.world.entity.ExperienceOrb) continue;
            if (target instanceof net.minecraft.world.entity.TamableAnimal tameable && tameable.isTame()) continue;
            if (target instanceof net.minecraft.world.entity.animal.horse.AbstractHorse horse && horse.isTamed()) continue;
            if (!dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator
                    .isTargetInRange(target.distanceToSqr(player))) continue;
            target.setSecondsOnFire(5);
            target.hurt(fireDamage,
                    dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator.DAMAGE_PER_TICK);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                    target.getX(), target.getY() + 0.8D, target.getZ(), 2,
                    0.12D, 0.18D, 0.12D, 0.01D);
        }
    }

    /** Mode 25: Bedrock selfResist is Resistance III for 200 ticks, duration-engine only. */
    private static void executeStaffSelfResistance(ServerPlayer player) {
        int duration = dev.apotheotic.archaism.common.combat.StaffSelfResistanceCalculator
                .durationTicks(activeOwnerKeys(player));
        var level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                player.getX(), player.getY() - 0.7D, player.getZ(),
                8, 0.2D, 0.12D, 0.2D, 0.015D);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration,
                dev.apotheotic.archaism.common.combat.StaffSelfResistanceCalculator.BASE_AMPLIFIER));
    }

    /** Source mode7: spawn four-plus owned skeleton fallbacks on the source radial formation. */
    private static void summonStaffSkeletons(ServerPlayer player) {
        var level = player.serverLevel();
        List<LivingEntity> existingSummons = getOwnedStaffSummons(player);
        relocateOwnedStaffSummons(player, existingSummons);
        String mainHandId = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).toString();
        String mainHandSource = AccessoryEffectService.resolveSourceIdentifier(
                AccessoryRuntimeData.ACCESSORIES, mainHandId);
        StaffSummonCalculator.Bonuses bonuses = StaffSummonCalculator.calculateBonuses(
                activeOwnerKeys(player), staffEquipmentSourceIds(player), mainHandSource);
        int count = StaffSummonCalculator.summonCount(
                StaffSkeletonSummonCalculator.BASE_COUNT, bonuses.summonCount(), existingSummons.size());
        if (count <= 0) return;

        StaffSkeletonSummonCalculator.SourceVariant variant = StaffSkeletonSummonCalculator.resolveVariant(
                level.dimension().location().toString(), level.getDayTime());
        net.minecraft.world.entity.EntityType<? extends Mob> type =
                switch (variant) {
                    case STRAY -> net.minecraft.world.entity.EntityType.STRAY;
                    case SKELETON_PIGLIN -> EntityType.PIGLIN;
                    case SKELETON, PARCHED -> net.minecraft.world.entity.EntityType.SKELETON;
                };
        Vec3 direction = player.getLookAngle();
        List<StaffSummonCalculator.SummonPosition> positions =
                StaffSummonCalculator.ring(direction.x, direction.z, count);
        String ownerTag = staffSummonOwnerTag(player);
        int spawned = 0;
        for (StaffSummonCalculator.SummonPosition offset : positions) {
            double x = player.getX() + offset.x();
            double y = player.getY() + offset.y();
            double z = player.getZ() + offset.z();
            var ground = level.clip(new net.minecraft.world.level.ClipContext(
                    new net.minecraft.world.phys.Vec3(x, y + 1.0D, z),
                    new net.minecraft.world.phys.Vec3(x, level.getMinBuildHeight() - 1.0D, z),
                    net.minecraft.world.level.ClipContext.Block.OUTLINE,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, player));
            if (ground.getType() == net.minecraft.world.phys.HitResult.Type.MISS) continue;
            net.minecraft.world.entity.Mob summon;
            if (variant == StaffSkeletonSummonCalculator.SourceVariant.PARCHED) {
                summon = new ArchaismParchedSkeleton(level);
                summon.addTag("archaism:parched_summon");
                var parchedMovement = summon.getAttribute(Attributes.MOVEMENT_SPEED);
                if (parchedMovement != null) parchedMovement.setBaseValue(StaffSkeletonSummonCalculator.PARCHED_MOVEMENT_SPEED);
            } else {
                summon = type.create(level);
            }
            if (summon == null) continue;
            summon.moveTo(x, y, z, player.getYRot(), player.getXRot());
            summon.addTag(ownerTag);
            summon.addTag("archaism:staff_summon");
            summon.addTag(StaffSummonCalculator.sourceEntityTag(
                    StaffSkeletonSummonCalculator.sourceEntityId(variant)));
            if (variant == StaffSkeletonSummonCalculator.SourceVariant.STRAY) {
                summon.addTag(StaffSummonCalculator.STRAY_SUMMON_TAG);
                summon.addTag(StaffSummonCalculator.strayMeleeBonusTag(bonuses.meleeDamage()));
            }
            StaffPiglinSummonCalculator.CombatStyle piglinStyle = null;
            if (summon instanceof net.minecraft.world.entity.monster.AbstractSkeleton skeleton) {
                summon.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOW));
                skeleton.reassessWeaponGoal();
                summon.goalSelector.removeAllGoals(goal -> goal instanceof net.minecraft.world.entity.ai.goal.RangedBowAttackGoal<?>);
                summon.goalSelector.addGoal(4, new net.minecraft.world.entity.ai.goal.RangedBowAttackGoal<>(
                        skeleton, 1.0D,
                        StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(variant, bonuses.rangedAttackBonus()),
                        StaffSkeletonSummonCalculator.rangedAttackRadius(variant, bonuses.rangedAttackBonus())));
            }
            if (variant == StaffSkeletonSummonCalculator.SourceVariant.SKELETON_PIGLIN) {
                piglinStyle = StaffPiglinSummonCalculator.resolveSpawnStyle(level.random.nextBoolean());
                if (piglinStyle == StaffPiglinSummonCalculator.CombatStyle.RANGED) {
                    summon.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CROSSBOW));
                    summon.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW));
                    summon.addTag("archaism:piglin_ranged");
                    summon.addTag(
                            StaffPiglinSummonCalculator.rangedBonusTag(bonuses.rangedAttackBonus()));
                    var movement = summon.getAttribute(Attributes.MOVEMENT_SPEED);
                    if (movement != null) {
                        movement.setBaseValue(StaffPiglinSummonCalculator.BASE_MOVEMENT_SPEED
                                * StaffPiglinSummonCalculator.rangedSpeedMultiplier(bonuses.rangedAttackBonus()));
                    }
                } else {
                    summon.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_SWORD));
                    summon.addTag("archaism:piglin_melee");
                }
            }
            summon.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    StaffSkeletonSummonCalculator.INITIAL_SLOWNESS_TICKS,
                    StaffSkeletonSummonCalculator.INITIAL_SLOWNESS_AMPLIFIER, false, false, false));
            var attack = summon.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attack != null && (variant != StaffSkeletonSummonCalculator.SourceVariant.SKELETON_PIGLIN
                    || summon.getTags().contains("archaism:piglin_melee"))) {
                double baseAttack = StaffSummonCalculator.sourceSummonAttackDamage(
                        StaffSkeletonSummonCalculator.sourceEntityId(variant));
                attack.setBaseValue(baseAttack + bonuses.meleeDamage());
            }
            var health = summon.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) {
                health.setBaseValue(StaffSummonCalculator.sourceSummonMaxHealth(
                        StaffSkeletonSummonCalculator.sourceEntityId(variant), bonuses.health()));
                summon.setHealth((float) health.getValue());
            }
            if (level.addFreshEntity(summon)) {
                addToVexTeam(player, summon);
                spawned++;
            }
        }
        if (spawned > 0) {
            player.addTag("archaism:has_staff_summons");
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                    player.getX(), player.getY() + 1.0D, player.getZ(), 12,
                    0.4D, 0.25D, 0.4D, 0.02D);
        }
    }

    /** Source custom Calamity entity is unavailable; use a native Wither Skeleton fallback with shared ownership/cap. */
    private static void summonCalamitySkeletons(ServerPlayer player) {
        var level = player.serverLevel();
        List<LivingEntity> existingSummons = getOwnedStaffSummons(player);
        relocateOwnedStaffSummons(player, existingSummons);
        String mainHandId = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).toString();
        String mainHandSource = AccessoryEffectService.resolveSourceIdentifier(
                AccessoryRuntimeData.ACCESSORIES, mainHandId);
        StaffSummonCalculator.Bonuses bonuses = StaffSummonCalculator.calculateBonuses(
                activeOwnerKeys(player), staffEquipmentSourceIds(player), mainHandSource);
        int count = StaffSummonCalculator.summonCount(2, bonuses.summonCount(), existingSummons.size());
        if (count <= 0) return;

        Vec3 direction = player.getLookAngle();
        List<StaffSummonCalculator.SummonPosition> positions =
                StaffSummonCalculator.ring(direction.x, direction.z, count);
        String ownerTag = staffSummonOwnerTag(player);
        for (StaffSummonCalculator.SummonPosition offset : positions) {
            ArchaismCalamityWitherSkeleton knight = new ArchaismCalamityWitherSkeleton(level);
            if (knight == null) continue;
            knight.moveTo(player.getX() + offset.x(), player.getY() + offset.y(),
                    player.getZ() + offset.z(), player.getYRot(), player.getXRot());
            knight.addTag(ownerTag);
            knight.addTag(StaffSummonCalculator.CALAMITY_KNIGHT_TAG);
            knight.addTag("archaism:staff_summon");
            knight.addTag(StaffSummonCalculator.sourceEntityTag("arena:calamity_wither_skeleton"));
            var attack = knight.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attack != null) attack.setBaseValue(StaffSummonCalculator.sourceSummonAttackDamage("arena:calamity_wither_skeleton") + bonuses.meleeDamage());
            var movement = knight.getAttribute(Attributes.MOVEMENT_SPEED);
            if (movement != null) movement.setBaseValue(
                    StaffSummonCalculator.sourceSummonMovementSpeed("arena:calamity_wither_skeleton"));
            var health = knight.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) {
                health.setBaseValue(StaffSummonCalculator.sourceSummonMaxHealth(
                        "arena:calamity_wither_skeleton", bonuses.health()));
                knight.setHealth((float) health.getValue());
            }
            level.addFreshEntity(knight);
            addToVexTeam(player, knight);
        }
        player.addTag("archaism:has_staff_summons");
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.4D, 0.25D, 0.4D, 0.02D);
    }

    /** Fires the source Hydra projectile with source motion and explosion behavior. */
    private static void spawnStaffFireball(ServerPlayer player) {
        var level = player.serverLevel();
        Vec3 direction = player.getLookAngle();
        HydraFireballEntity fireball = new HydraFireballEntity(level, player, direction);
        level.addFreshEntity(fireball);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        Vec3 origin = player.getEyePosition();
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                origin.x, origin.y, origin.z, 8, 0.18D, 0.18D, 0.18D, 0.01D);
    }

    /** Performs the source 25-to-1 forward scan after its cast delay. */
    private static void teleportStaffForward(ServerPlayer player) {
        if (player.isRemoved() || !player.isAlive()) return;
        var level = player.serverLevel();
        Vec3 direction = player.getLookAngle();
        for (StaffTeleportCalculator.Candidate candidate : StaffTeleportCalculator.forwardCandidates(
                player.getX(), player.getY(), player.getZ(), direction.x, direction.z)) {
            BlockPos target = new BlockPos(candidate.blockX(), candidate.blockY(), candidate.blockZ());
            BlockPos below = target.below();
            if (!level.isInWorldBounds(target) || !level.isInWorldBounds(target.above())
                    || !level.isInWorldBounds(below) || !level.hasChunkAt(target)) continue;
            if (!level.getBlockState(target).isAir() || level.getBlockState(below).isAir()) continue;

            double destinationX = candidate.destinationX();
            double destinationY = candidate.destinationY();
            double destinationZ = candidate.destinationZ();
            AABB destinationBox = player.getBoundingBox().move(
                    destinationX - player.getX(),
                    destinationY - player.getY(),
                    destinationZ - player.getZ());
            if (!level.noCollision(player, destinationBox)) continue;

            player.teleportTo(level, destinationX, destinationY, destinationZ, player.getYRot(), player.getXRot());
            StaffAbilityScheduler.scheduleTeleportArrivalFeedback(player.getUUID(), level.getGameTime() + 10L);
            return;
        }
    }

    /** Vanilla substitute for the missing Bedrock Apollo arrival particle. */
    private static void playStaffTeleportArrivalFeedback(ServerPlayer player) {
        var level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,
                player.getX(), player.getY() + player.getBbHeight() * 0.5D, player.getZ(),
                24, 0.35D, 0.45D, 0.35D, 0.2D);
    }

    private static boolean captureStaffSpawnTarget(ServerPlayer player) {
        BlockPos spawn = player.getRespawnPosition();
        if (spawn == null) return false;
        StaffTeleportState.recordSpawn(dynamicStore(player), spawn.getX() + 0.5D, spawn.getY() + 1.0D,
                spawn.getZ() + 0.5D, player.getRespawnDimension().location().toString(),
                player.getTags(), player::addTag, player::removeTag);
        return true;
    }

    private static void teleportStaffToStoredPosition(ServerPlayer player, boolean spawnPoint) {
        SourceDynamicPropertyStore store = dynamicStore(player);
        StaffTeleportState.Position destination = spawnPoint
                ? StaffTeleportState.spawn(store, player.getTags())
                : StaffTeleportState.death(store, player.getTags());
        if (destination == null) {
            if (!spawnPoint) StaffAbilityScheduler.scheduleTeleportArrivalFeedback(
                    player.getUUID(), player.serverLevel().getGameTime() + 20L);
            else playStaffTeleportFailure(player);
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(destination.dimension());
        if (id == null) { playStaffTeleportFailure(player); return; }
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
        var target = player.getServer().getLevel(key);
        if (target == null) { playStaffTeleportFailure(player); return; }
        BlockPos block = BlockPos.containing(destination.x(), destination.y(), destination.z());
        if (!target.isInWorldBounds(block) || !target.getWorldBorder().isWithinBounds(block)) {
            playStaffTeleportFailure(player); return;
        }
        target.getChunkSource().getChunk(block.getX() >> 4, block.getZ() >> 4, ChunkStatus.FULL, true);
        AABB box = player.getBoundingBox().move(destination.x() - player.getX(),
                destination.y() - player.getY(), destination.z() - player.getZ());
        if (!target.noCollision(player, box)) { playStaffTeleportFailure(player); return; }
        player.teleportTo(target, destination.x(), destination.y(), destination.z(), player.getYRot(), player.getXRot());
        if (spawnPoint) StaffTeleportState.clearSpawn(store, player.getTags(), player::removeTag);
        else StaffTeleportState.clearDeath(store, player.getTags(), player::removeTag);
        StaffAbilityScheduler.scheduleTeleportArrivalFeedback(player.getUUID(), target.getGameTime() + 20L);
    }

    private static void playStaffTeleportFailure(ServerPlayer player) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(),
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static List<LivingEntity> staffAuraTargets(ServerPlayer player) {
        AABB bounds = player.getBoundingBox().inflate(
                dev.apotheotic.archaism.common.combat.StaffAuraCalculator.MAXIMUM_AURA_DISTANCE);
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, bounds,
                target -> target != player
                        && !(target instanceof net.minecraft.world.entity.decoration.ArmorStand)
                        && dev.apotheotic.archaism.common.combat.StaffAuraCalculator
                                .isWithinAura(target.distanceToSqr(player)));
    }

    private static boolean isStaffTargetTamed(LivingEntity target) {
        return (target instanceof TamableAnimal tameable && tameable.isTame())
                || (target instanceof net.minecraft.world.entity.animal.horse.AbstractHorse horse
                        && horse.isTamed());
    }

    /** Mode 18: grants Regeneration to the aura and adds source magic damage to undead. */
    private static void executeStaffSacredAura(ServerPlayer player) {
        var level = player.serverLevel();
        List<LivingEntity> targets = staffAuraTargets(player);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                player.getX(), player.getY() + 0.1D, player.getZ(), 14, 0.45D, 0.25D, 0.45D, 0.025D);
        for (LivingEntity target : targets) {
            target.addEffect(new MobEffectInstance(MobEffects.REGENERATION,
                    dev.apotheotic.archaism.common.combat.StaffAuraCalculator.SACRED_AURA_REGENERATION_DURATION_TICKS,
                    dev.apotheotic.archaism.common.combat.StaffAuraCalculator.SACRED_AURA_REGENERATION_AMPLIFIER));
            if (target.getMobType() == net.minecraft.world.entity.MobType.UNDEAD) {
                target.hurt(player.damageSources().magic(),
                        dev.apotheotic.archaism.common.combat.StaffAuraCalculator.SACRED_AURA_UNDEAD_DAMAGE);
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                        target.getX(), target.getY() + 1.0D, target.getZ(), 5, 0.15D, 0.25D, 0.15D, 0.02D);
            }
        }
    }

    private static void executeStaffLifesteal(ServerPlayer player) {
        var level = player.serverLevel();
        List<LivingEntity> targets = staffAuraTargets(player);
        float initialHealth = player.getHealth();
        float maximumHealth = player.getMaxHealth();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                player.getX(), player.getY() + 0.1D, player.getZ(), 14, 0.45D, 0.25D, 0.45D, 0.025D);

        int eligibleTargets = 0;
        for (LivingEntity target : targets) {
            if (isStaffTargetTamed(target)) continue;
            target.hurt(player.damageSources().magic(),
                    dev.apotheotic.archaism.common.combat.StaffAuraCalculator.LIFESTEAL_DAMAGE);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                    target.getX(), target.getY() + 1.0D, target.getZ(), 5, 0.15D, 0.25D, 0.15D, 0.02D);
            eligibleTargets++;
        }
        player.heal(dev.apotheotic.archaism.common.combat.StaffAuraCalculator
                .calculateHealingAmount(initialHealth, maximumHealth, eligibleTargets));
    }

    private static void executeStaffAreaFangs(ServerPlayer player) {
        var level = player.serverLevel();
        List<LivingEntity> targets = staffAuraTargets(player);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                player.getX(), player.getY() + 0.1D, player.getZ(), 14, 0.45D, 0.25D, 0.45D, 0.025D);

        for (LivingEntity target : targets) {
            if (isStaffTargetTamed(target)) continue;
            double x = target.getX();
            double z = target.getZ();
            double rayStartY = dev.apotheotic.archaism.common.combat.StaffAuraCalculator
                    .fangRayStartY(target.getY());
            var hit = level.clip(new net.minecraft.world.level.ClipContext(
                    new net.minecraft.world.phys.Vec3(x, rayStartY, z),
                    new net.minecraft.world.phys.Vec3(x, level.getMinBuildHeight() - 1.0D, z),
                    net.minecraft.world.level.ClipContext.Block.OUTLINE,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, player));
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) continue;
            double fangX = Math.floor(hit.getLocation().x) + 0.5D;
            double fangZ = Math.floor(hit.getLocation().z) + 0.5D;
            var fang = new net.minecraft.world.entity.projectile.EvokerFangs(
                    level, fangX, hit.getLocation().y, fangZ, 0.0F, 0, player);
            level.addFreshEntity(fang);
        }
    }

    private static double staffLightningDistanceSquared(double ax, double ay, double az, double bx, double by, double bz) {
        double dx = ax - bx;
        double dy = ay - by;
        double dz = az - bz;
        return dx * dx + dy * dy + dz * dz;
    }

    private static List<LivingEntity> findStaffLightningTargets(
            ServerPlayer player, double x, double y, double z, double range, List<UUID> visited) {
        AABB bounds = new AABB(x - range, y - range, z - range, x + range, y + range, z + range);
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, bounds,
                target -> target != player && target.isAlive()
                        && !(target instanceof net.minecraft.world.entity.decoration.ArmorStand)
                        && !visited.contains(target.getUUID())
                        && dev.apotheotic.archaism.common.combat.StaffLightningCalculator.isWithinRange(
                                staffLightningDistanceSquared(target.getX(), target.getY(), target.getZ(), x, y, z), range));
    }

    private static void startStaffThunderbolt(ServerPlayer player, int sourceModeId) {
        var level = player.serverLevel();
        int spellLevel = sourceModeId == 20 ? 3 : 1;
        var parameters = dev.apotheotic.archaism.common.combat.StaffLightningCalculator.initial(
                spellLevel, StaffAbilityCalculator.calculateAmplifierBonus(activeOwnerKeys(player)));
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.TRIDENT_THUNDER,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, (float) parameters.pitch());
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                player.getX(), player.getY() + 1.0D, player.getZ(), 10, 0.35D, 0.35D, 0.35D, 0.04D);

        List<UUID> visited = List.of(player.getUUID());
        List<LivingEntity> targets = findStaffLightningTargets(
                player, player.getX(), player.getY(), player.getZ(), parameters.range(), visited);
        if (targets.isEmpty()) return;
        LivingEntity first = targets.get(0);
        dev.apotheotic.archaism.common.combat.StaffLightningChainScheduler.scheduleSegment(
                player.getUUID(), level.getGameTime(), level.dimension().location().toString(), first.getUUID(),
                player.getX(), player.getY(), player.getZ(), first.getX(), first.getY(), first.getZ(),
                parameters.damage(), parameters.range(), parameters.pitch(), visited);
    }

    private static void processPendingStaffLightning(ServerPlayer player) {
        var level = player.serverLevel();
        String dimensionId = level.dimension().location().toString();
        for (var task : dev.apotheotic.archaism.common.combat.StaffLightningChainScheduler.drainDue(
                player.getUUID(), level.getGameTime(), dimensionId)) {
            if (task.type() == dev.apotheotic.archaism.common.combat.StaffLightningChainScheduler.TaskType.TRAIL_PARTICLE) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                        task.x(), task.y(), task.z(), 2, 0.0D, 0.0D, 0.0D, 0.01D);
                continue;
            }
            net.minecraft.world.entity.Entity entity = level.getEntity(task.targetId());
            if (!(entity instanceof LivingEntity target) || !target.isAlive()) continue;
            target.hurt(player.damageSources().magic(), (float) task.damage());
            level.playSound(null, task.x(), task.y(), task.z(),
                    net.minecraft.sounds.SoundEvents.TRIDENT_THUNDER,
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, (float) task.pitch());
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                    task.x(), task.y() + 1.0D, task.z(), 12, 0.3D, 0.3D, 0.3D, 0.05D);

            var next = dev.apotheotic.archaism.common.combat.StaffLightningCalculator.next(
                    new dev.apotheotic.archaism.common.combat.StaffLightningCalculator.Parameters(
                            task.damage(), task.range(), task.pitch()));
            if (!dev.apotheotic.archaism.common.combat.StaffLightningCalculator.shouldContinue(next.damage())) continue;
            List<UUID> visited = new ArrayList<>(task.visited());
            if (!visited.contains(target.getUUID())) visited.add(target.getUUID());
            List<LivingEntity> candidates = findStaffLightningTargets(
                    player, task.x(), task.y(), task.z(), next.range(), visited);
            if (candidates.isEmpty()) continue;
            LivingEntity nextTarget = candidates.get(0);
            dev.apotheotic.archaism.common.combat.StaffLightningChainScheduler.scheduleSegment(
                    player.getUUID(), level.getGameTime(), dimensionId, nextTarget.getUUID(),
                    task.x(), task.y(), task.z(), nextTarget.getX(), nextTarget.getY(), nextTarget.getZ(),
                    next.damage(), next.range(), next.pitch(), visited);
        }
    }

    private static void playStaffSupersonicCharge(ServerPlayer player) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.WARDEN_SONIC_CHARGE,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.5F, 2.5F);
    }

    private static void executeStaffSupersonic(ServerPlayer player) {
        var level = player.serverLevel();
        double originX = player.getX();
        double originY = player.getY();
        double originZ = player.getZ();
        Set<String> owners = activeOwnerKeys(player);
        int amplifierBonus = StaffAbilityCalculator.calculateAmplifierBonus(owners);
        var parameters = StaffAbilityCalculator.calculateEffectParameters(
                StaffAbilityCalculator.modeBySourceId(21), owners);
        double radius = dev.apotheotic.archaism.common.combat.StaffSupersonicCalculator.MAXIMUM_TARGET_DISTANCE;
        AABB bounds = new AABB(originX - radius, originY - radius, originZ - radius,
                originX + radius, originY + radius, originZ + radius);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, bounds,
                target -> target != player
                        && !(target instanceof net.minecraft.world.entity.decoration.ArmorStand)
                        && dev.apotheotic.archaism.common.combat.StaffSupersonicCalculator.isWithinAura(
                                staffLightningDistanceSquared(target.getX(), target.getY(), target.getZ(),
                                        originX, originY, originZ)));
        level.playSound(null, originX, originY, originZ,
                net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.5F, 2.3F);
        level.playSound(null, originX, originY, originZ,
                net.minecraft.sounds.SoundEvents.WARDEN_SONIC_BOOM,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.5F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SONIC_BOOM,
                originX, originY + 1.0D, originZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,
                originX, originY + 0.5D, originZ, 24, 1.1D, 0.35D, 1.1D, 0.08D);
        for (LivingEntity target : targets) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    parameters.durationTicks(), parameters.amplifier()));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,
                    parameters.durationTicks(), parameters.amplifier()));
            target.hurt(player.damageSources().magic(),
                    dev.apotheotic.archaism.common.combat.StaffSupersonicCalculator.MAGIC_DAMAGE);
            var knockback = dev.apotheotic.archaism.common.combat.StaffSupersonicCalculator.calculateKnockback(
                    target.getX() - originX, target.getZ() - originZ, amplifierBonus);
            target.setDeltaMovement(target.getDeltaMovement().add(
                    knockback.directionX() * knockback.strength(),
                    knockback.verticalStrength(),
                    knockback.directionZ() * knockback.strength()));
            target.hurtMarked = true;
        }
    }

    private static void executeStaffMode(ServerPlayer player, StaffAbilityCalculator.Mode mode) {
        if (player.isRemoved() || !player.isAlive()) return;
        if (mode.kind() == StaffAbilityCalculator.Kind.SELF_HEAL) {
            player.addEffect(new MobEffectInstance(MobEffects.HEAL, 1, 1));
            return;
        }
        if (mode.kind() == StaffAbilityCalculator.Kind.DASH) {
            Vec3 direction = player.getLookAngle();
            double strength = StaffAbilityCalculator.calculateDashStrength(activeOwnerKeys(player));
            player.setDeltaMovement(player.getDeltaMovement().add(
                    direction.x * strength, 0.5D, direction.z * strength));
            player.hurtMarked = true;
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.SUMMON_SKELETONS) {
            summonStaffSkeletons(player);
            return;
        }
        if (mode.kind() == StaffAbilityCalculator.Kind.SUMMON_VEXES) {
            summonVexes(player);
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.SUMMON_CALAMITY_SKELETONS) {
            summonCalamitySkeletons(player);
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.SUMMON_ANGELIC_VEXES) {
            summonVexes(player, 2, "arena:angelic_vex");
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.SUMMON_ARCANE_VEXES) {
            summonVexes(player, 2, "arena:arcane_vex");
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.SELF_RESIST) {
            executeStaffSelfResistance(player);
            return;
        }
        if (mode.kind() == StaffAbilityCalculator.Kind.MASK_CHARGE) {
            activateStaffMaskCharge(player);
            return;
        }
        if (mode.kind() == StaffAbilityCalculator.Kind.INFERNAL_CHARGE) {
            activateStaffInfernalCharge(player);
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.CIRCLE_FANGS
                || mode.kind() == StaffAbilityCalculator.Kind.LINE_FANGS) {
            spawnStaffFangs(player, mode.kind() == StaffAbilityCalculator.Kind.LINE_FANGS);
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.SUPERSONIC) {
            executeStaffSupersonic(player);
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.LIGHTNING_CHAIN) {
            startStaffThunderbolt(player, mode.sourceModeId());
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.INSTANT_HEALTH_AURA) {
            executeStaffSacredAura(player);
            return;
        }
        if (mode.kind() == StaffAbilityCalculator.Kind.LIFESTEAL) {
            executeStaffLifesteal(player);
            return;
        }
        if (mode.kind() == StaffAbilityCalculator.Kind.AREA_FANGS) {
            executeStaffAreaFangs(player);
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.FIREBALL) {
            spawnStaffFireball(player);
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.TELEPORT) {
            teleportStaffForward(player);
            return;
        }
        if (mode.kind() == StaffAbilityCalculator.Kind.TELEPORT_LAST_DEATH) {
            teleportStaffToStoredPosition(player, false);
            return;
        }
        if (mode.kind() == StaffAbilityCalculator.Kind.TELEPORT_SPAWN) {
            teleportStaffToStoredPosition(player, true);
            return;
        }

        if (mode.kind() == StaffAbilityCalculator.Kind.WIND_KNOCKBACK) {
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL,
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
            player.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                    player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.45D, 0.25D, 0.45D, 0.02D);
            player.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD,
                    player.getX(), player.getY() + 1.2D, player.getZ(), 18, 0.55D, 0.25D, 0.55D, 0.04D);
            AABB bounds = player.getBoundingBox().inflate(StaffAbilityCalculator.WIND_KNOCKBACK_RADIUS);
            for (Entity target : player.serverLevel().getEntities(player, bounds,
                    entity -> !(entity instanceof ItemEntity) && !(entity instanceof ExperienceOrb))) {
                double distanceSquared = target.distanceToSqr(player);
                if (distanceSquared < 1.0D
                        || distanceSquared > StaffAbilityCalculator.WIND_KNOCKBACK_RADIUS
                                * StaffAbilityCalculator.WIND_KNOCKBACK_RADIUS) continue;
                double dx = target.getX() - player.getX();
                double dz = target.getZ() - player.getZ();
                double horizontalDistance = Math.hypot(dx, dz);
                double strength = StaffAbilityCalculator.calculateWindKnockbackStrength(horizontalDistance);
                target.setDeltaMovement(target.getDeltaMovement().add(
                        horizontalDistance < 1.0E-7D ? 0.0D : dx / horizontalDistance * strength,
                        StaffAbilityCalculator.WIND_KNOCKBACK_VERTICAL_STRENGTH,
                        horizontalDistance < 1.0E-7D ? 0.0D : dz / horizontalDistance * strength));
                target.hurtMarked = true;
            }
            return;
        }

        StaffAbilityCalculator.EffectParameters parameters =
                StaffAbilityCalculator.calculateEffectParameters(mode, activeOwnerKeys(player));
        ResourceLocation effectId = ResourceLocation.tryParse(parameters.effectId());
        if (effectId == null || parameters.durationTicks() <= 0) return;
        MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(effectId);
        if (effect == null) return;

        AABB searchBox = player.getBoundingBox().inflate(7.0D);
        for (LivingEntity target : player.serverLevel().getEntitiesOfClass(
                LivingEntity.class, searchBox, entity -> entity != player
                        && entity.distanceToSqr(player) >= 1.0D
                        && entity.distanceToSqr(player) <= 49.0D)) {
            boolean eligible = mode.targetGroup() == StaffAbilityCalculator.TargetGroup.MONSTERS
                    ? target.getType().getCategory() == MobCategory.MONSTER
                    : target instanceof ServerPlayer
                            || target instanceof TamableAnimal tameable && tameable.isTame()
                            || target instanceof IronGolem;
            if (!eligible) continue;
            target.addEffect(new MobEffectInstance(
                    effect, parameters.durationTicks(), parameters.amplifier(), false, true, true));
        }
    }

    private static void performConsciousStar(ServerPlayer player) {
        if (player.isRemoved() || !player.isAlive()) return;
        ItemStack mainHand = player.getMainHandItem();
        SourceDynamicPropertyStore state = dynamicStore(player);
        long tick = player.serverLevel().getGameTime();
        ConsciousStarCalculator.Result activation = ConsciousStarCalculator.resolve(
                activeOwnerKeys(player), player.isShiftKeyDown(), !mainHand.isEmpty(),
                player.experienceLevel, tick,
                state.getNumber(ConsciousStarCalculator.COOLDOWN_KEY, 0.0D));
        if (!activation.allowed()) {
            if (activation.denial() == ConsciousStarCalculator.Denial.INSUFFICIENT_EXPERIENCE) {
                player.displayClientMessage(Component.literal("Conscious Star requires 10 XP levels."), true);
            }
            return;
        }

        player.giveExperienceLevels(-activation.experienceLevelCost());
        state.setNumber(ConsciousStarCalculator.COOLDOWN_KEY, activation.cooldownUntilTick());
        var level = player.serverLevel();
        var damageSource = player.damageSources().indirectMagic(player, player);
        double range = ConsciousStarCalculator.MAXIMUM_TARGET_DISTANCE;
        for (Entity target : level.getEntities(player, player.getBoundingBox().inflate(range))) {
            if (target instanceof ItemEntity || target instanceof ExperienceOrb) continue;
            double distanceSquared = target.distanceToSqr(player);
            if (distanceSquared < ConsciousStarCalculator.MINIMUM_TARGET_DISTANCE
                    * ConsciousStarCalculator.MINIMUM_TARGET_DISTANCE
                    || distanceSquared > range * range) continue;

            double dx = target.getX() - player.getX();
            double dz = target.getZ() - player.getZ();
            double horizontalLength = Math.sqrt(dx * dx + dz * dz);
            double scale = horizontalLength < 1.0E-7D ? 0.0D : 1.0D / horizontalLength;
            target.hurt(damageSource, (float) ConsciousStarCalculator.DAMAGE);
            target.setDeltaMovement(target.getDeltaMovement().add(
                    dx * scale * ConsciousStarCalculator.HORIZONTAL_KNOCKBACK,
                    ConsciousStarCalculator.VERTICAL_KNOCKBACK,
                    dz * scale * ConsciousStarCalculator.HORIZONTAL_KNOCKBACK));
            target.hurtMarked = true;
        }
    }

@SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        long gameTime = player.serverLevel().getGameTime();
        applyArchaicArnoldDeathMark(player, gameTime);
        SourceDynamicPropertyStore movementState = dynamicStore(player);
        if (player.onGround()) {
            if (movementState.getInt(DASH_USES_KEY, 0) != 0) movementState.setInt(DASH_USES_KEY, 0);
            if (movementState.getInt(JUMP_USES_KEY, 0) != 0) movementState.setInt(JUMP_USES_KEY, 0);
        }
        updatePersistentTimers(player, gameTime);
        processPendingStaffCasts(player);
        processPendingStaffLightning(player);
        processOwnedVexSummons(player);
        processStaffInfernalCharge(player);
        processStaffMaskCharge(player);
        reconcilePassiveEffects(player);
        if (Math.floorMod(gameTime, UPDATE_INTERVAL_TICKS) == 0) updatePlayer(player);
    }


    /** Server-authoritative dash validation and impulse application. */
    public static void performDash(ServerPlayer player) {
        if (player.isRemoved() || !player.isAlive()) return;
        Vec3 velocity = player.getDeltaMovement();
        SourceDynamicPropertyStore movementState = dynamicStore(player);
        int usedDashes = Math.max(0, movementState.getInt(DASH_USES_KEY, 0));
        long currentTick = player.serverLevel().getGameTime();
        if (currentTick <= (long) movementState.getNumber(DASH_LAST_TICK_KEY, -1.0D)) return;
        boolean falling = !player.onGround() && velocity.y < -0.08D;
        boolean cursed = player.getTags().contains("arena:cursed_active");
        DashImpulseCalculator.Result dash = DashImpulseCalculator.resolve(
                activeOwnerKeys(player), usedDashes, falling, cursed,
                velocity.x, velocity.z);
        if (!dash.allowed()) return;
        player.setDeltaMovement(velocity.add(dash.impulseX(), dash.impulseY(), dash.impulseZ()));
        player.hurtMarked = true;
        movementState.setInt(DASH_USES_KEY, dash.nextUsedCount());
        movementState.setNumber(DASH_LAST_TICK_KEY, currentTick);
    }

    /** Server-authoritative extra-jump validation and impulse application. */
    public static void performExtraJump(ServerPlayer player) {
        if (player.isRemoved() || !player.isAlive()) return;
        Vec3 velocity = player.getDeltaMovement();
        SourceDynamicPropertyStore state = dynamicStore(player);
        long tick = player.serverLevel().getGameTime();
        if (tick <= (long) state.getNumber(JUMP_LAST_TICK_KEY, -1.0D)) return;
        boolean falling = !player.onGround() && velocity.y < -0.08D;
        ExtraJumpImpulseCalculator.Result jump = ExtraJumpImpulseCalculator.resolve(
                activeOwnerKeys(player), Math.max(0, state.getInt(JUMP_USES_KEY, 0)),
                falling, player.getTags().contains("arena:cursed_active"), velocity.x, velocity.z);
        if (!jump.allowed()) return;
        player.setDeltaMovement(velocity.add(jump.impulseX(), jump.impulseY(), jump.impulseZ()));
        player.hurtMarked = true;
        state.setInt(JUMP_USES_KEY, jump.nextUsedCount());
        state.setNumber(JUMP_LAST_TICK_KEY, tick);
    }

    private static void applyStraySummonMeleeEffect(LivingEntity attacker, LivingEntity target) {
        if (!attacker.getTags().contains(StaffSummonCalculator.STRAY_SUMMON_TAG)) return;
        int meleeBonus = 0;
        for (int candidate = 1; candidate <= 10; candidate++) {
            if (attacker.getTags().contains(StaffSummonCalculator.strayMeleeBonusTag(candidate))) {
                meleeBonus = candidate;
                break;
            }
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                StaffSummonCalculator.strayMeleeSlownessDurationTicks(meleeBonus),
                0, false, true, true));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.getAmount() <= 0 || APPLYING_SPIKES.get()) return;
        ServerPlayer evasionVictim = event.getEntity() instanceof ServerPlayer candidate
                && !candidate.getTags().contains("arena:cursed_active") ? candidate : null;
        double evasionHealthBefore = evasionVictim == null ? 0.0D : evasionVictim.getHealth();
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && event.getSource().getDirectEntity() == attacker) {
            applyStraySummonMeleeEffect(attacker, event.getEntity());
        }
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && event.getSource().getDirectEntity() == attacker
                && attacker.getTags().contains(StaffSummonCalculator.CALAMITY_KNIGHT_TAG)) {
            event.getEntity().addEffect(new MobEffectInstance(MobEffects.WITHER,
                    StaffSummonCalculator.CALAMITY_WITHER_DURATION_TICKS, 0, false, true, true));
        }
        if (event.getEntity() instanceof ServerPlayer victim
                && !victim.getTags().contains("arena:cursed_active")) {
            applyVictimHitEffects(victim, event.getSource().getEntity() != null);
            LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity livingAttacker
                    ? livingAttacker : null;
            boolean entityAttackOrProjectile = attacker != null
                    && (event.getSource().getDirectEntity() == attacker
                            || event.getSource().getDirectEntity() instanceof Projectile);
            applyReflectiveSpikes(victim, attacker, event.getAmount(), entityAttackOrProjectile, false);
            if (attacker != null) {
                applyRetaliatoryHitEffects(victim, attacker);
                applySacredSkullRetaliation(victim, attacker, event.getAmount(),
                        event.getSource().getDirectEntity() == attacker, false);
            }
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            if (attacker.getTags().contains(INFERNAL_CHARGE_TAG)
                    && !attacker.getTags().contains("arena:cursed_active")) {
                attacker.heal(dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator
                        .calculateLifeStealHealing(event.getAmount()));
            }
            LivingEntity target = event.getEntity();
            SourceCounterService.OffensiveHitOutcome outcome = recordPlayerHit(attacker);
            applyOffensiveStatusEffects(attacker, target, outcome);
            applySourceHitEffects(attacker, target,
                    event.getSource().getDirectEntity() instanceof Projectile ? "projectile" : "entityAttack");
            applySacredSkullCritical(attacker, target, event.getAmount());
        }
        if (evasionVictim != null && applyPlayerEvasion(
                evasionVictim, event.getAmount(), event.getSource().getMsgId(),
                event.getSource().getDirectEntity() instanceof Projectile,
                evasionHealthBefore, Math.max(0.0D, evasionHealthBefore - event.getAmount()))) {
            evasionVictim.setHealth((float) Math.min(evasionVictim.getMaxHealth(), evasionHealthBefore));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            StaffAbilityScheduler.clear(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        StaffTeleportState.copyPersistentTags(event.getOriginal().getTags(), event.getEntity().getTags(),
                event.getEntity()::addTag, event.getEntity()::removeTag);
    }

    @SubscribeEvent(priority = EventPriority.MONITOR, receiveCanceled = false)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim) {
            StaffAbilityScheduler.clear(victim.getUUID());
            StaffTeleportState.recordDeath(dynamicStore(victim), victim.getX(), victim.getY(), victim.getZ(),
                    victim.level().dimension().location().toString(), victim.getTags(), victim::addTag, victim::removeTag);
            SourceCounterService.onPlayerDeath(dynamicStore(victim));
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            applyKillAbilities(attacker, event.getEntity());
            recordPlayerKill(attacker);
        }
    }

    @SubscribeEvent(priority = EventPriority.MONITOR, receiveCanceled = false)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) recordBlockBreak(player);
    }

    /** Applies original Bedrock active hit effects with finite source durations. */
    private static Map<String, ActiveEffectCalculator.ActiveEffect> calculateActiveHitEffects(ServerPlayer attacker, String damageCause) {
        return ActiveEffectCalculator.calculate(
                AccessoryRuntimeData.ACTIVE_EFFECT_RULES,
                activeOwnerKeys(attacker),
                path -> {
                    if ("damageSource.cause".equals(path)) return damageCause;
                    if ("attacker.getComponent('minecraft:health').currentValue".equals(path)) return attacker.getHealth();
                    if ("attacker.dimension.id".equals(path)) return attacker.level().dimension().location().toString();
                    throw new IllegalArgumentException("Unsupported source active-effect path: " + path);
                });
    }

    private static void applySourceHitEffects(ServerPlayer attacker, LivingEntity target, String damageCause) {
        if (attacker == target) return;
        Map<String, ActiveEffectCalculator.ActiveEffect> effects = calculateActiveHitEffects(attacker, damageCause);
        for (ActiveEffectCalculator.ActiveEffect active : effects.values()) {
            int amplifier = Math.max(0, active.amplifierLevel() - 1);
            int duration = active.durationTicks();
            if ("freezing".equals(active.effectId())) {
                target.setTicksFrozen(Math.min(140, Math.max(target.getTicksFrozen(), duration)));
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(active.effectId().indexOf(':') >= 0 ? active.effectId() : "minecraft:" + active.effectId());
            if (id == null) continue;
            MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(id);
            if (effect == null) continue;
            target.addEffect(new MobEffectInstance(effect, duration, amplifier, false, true, true));
        }
    }
    private static void applyOffensiveStatusEffects(ServerPlayer attacker, LivingEntity target,
                                                        SourceCounterService.OffensiveHitOutcome outcome) {
        if (attacker == target) return;
        if (outcome.demonMask()) target.setSecondsOnFire(10);
        if (outcome.tripleEdged()) target.setSecondsOnFire(4);
        else if (outcome.doubleEdged()) target.setSecondsOnFire(2);
        if (outcome.cherrySword()) {
            for (TamableAnimal ally : attacker.serverLevel().getEntitiesOfClass(
                    TamableAnimal.class, attacker.getBoundingBox().inflate(4.0), TamableAnimal::isTame)) {
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 180, 0));
            }
        }
    }

    private static SourceCounterService.OffensiveHitOutcome recordPlayerHit(ServerPlayer player) {
        return SourceCounterService.resolvePlayerHit(
                dynamicStore(player),
                activeOwnerKeys(player),
                player.getTags(),
                new SourceCounterService.ConsumerTagAccess() {
                    @Override public void add(String tag) { player.addTag(tag); }
                    @Override public void remove(String tag) { player.removeTag(tag); }
                }
        );
    }

    private static void applyKillAbilities(ServerPlayer attacker, LivingEntity killedEntity) {
        awardKillExperience(attacker, killedEntity);
        KillAbilityCalculator.Outcome outcome = KillAbilityCalculator.calculate(
                activeOwnerKeys(attacker), killedEntity.getType().getCategory() == MobCategory.MONSTER,
                Set.of("minecraft:pillager", "minecraft:evoker", "minecraft:vindicator",
                        "minecraft:illusioner", "minecraft:ravager").contains(BuiltInRegistries.ENTITY_TYPE.getKey(killedEntity.getType()).toString()),
                BuiltInRegistries.ENTITY_TYPE.getKey(killedEntity.getType()).toString());
        for (KillAbilityCalculator.DropGrant drop : outcome.drops()) {
            ResourceLocation itemId = ResourceLocation.tryParse(drop.itemId());
            if (itemId == null || attacker.getRandom().nextFloat() >= drop.chance()) continue;
            var soulItem = BuiltInRegistries.ITEM.get(itemId);
            if (soulItem != null && !soulItem.equals(net.minecraft.world.item.Items.AIR)) {
                killedEntity.spawnAtLocation(new ItemStack(soulItem));
            }
        }
        for (KillAbilityCalculator.EffectGrant grant : outcome.effects()) {
            ResourceLocation id = ResourceLocation.tryParse(grant.effectId());
            if (id == null) continue;
            MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(id);
            if (effect != null) {
                attacker.addEffect(new MobEffectInstance(effect, grant.durationTicks(),
                        grant.amplifier(), false, true, true));
            }
        }
        if (outcome.regenerateNearbyNonMonsters()) {
            for (LivingEntity nearby : attacker.serverLevel().getEntitiesOfClass(
                    LivingEntity.class, attacker.getBoundingBox().inflate(4.0D),
                    target -> target.getType().getCategory() != MobCategory.MONSTER
                            && target.distanceToSqr(attacker) <= 16.0D)) {
                nearby.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 140, 0,
                        false, true, true));
            }
        }
        if (outcome.buryNearbyMonsters()) {
            for (LivingEntity nearby : killedEntity.level().getEntitiesOfClass(
                    LivingEntity.class, killedEntity.getBoundingBox().inflate(2.0D),
                    target -> target != killedEntity
                            && target.getType().getCategory() == MobCategory.MONSTER
                            && target.distanceToSqr(killedEntity) <= 4.0D)) {
                nearby.teleportTo(nearby.getX(), nearby.getY() - 2.0D, nearby.getZ());
            }
        }
        if (outcome.activateSkullKill()) attacker.addTag("skull_kill");
        if (outcome.activateBloodEmblem()) {
            SourceCounterService.activateBloodEmblem(dynamicStore(attacker), attacker.level().getGameTime(),
                    new SourceCounterService.ConsumerTagAccess() {
                        @Override public void add(String tag) { attacker.addTag(tag); }
                        @Override public void remove(String tag) { attacker.removeTag(tag); }
                    });
        }
    }

    private static void awardKillExperience(ServerPlayer attacker, LivingEntity killedEntity) {
        if (attacker.getTags().contains("arena:cursed_active")) return;
        Set<String> owners = activeOwnerKeys(attacker);
        String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(killedEntity.getType()).toString();
        boolean boss = KillExperienceCalculator.isBossEntityType(entityId);
        boolean brute = KillExperienceCalculator.isBruteEntityType(entityId);
        boolean special = KillExperienceCalculator.isSpecialEntityType(entityId);
        boolean normalMob = killedEntity.getType().getCategory() == MobCategory.MONSTER;
        boolean passive = killedEntity instanceof Mob && !normalMob;
        boolean baby = killedEntity.isBaby();
        boolean undead = killedEntity.getMobType() == net.minecraft.world.entity.MobType.UNDEAD;
        double bonus = KillExperienceCalculator.calculateBonus(
                owners, passive, baby, undead, normalMob, special, brute, boss);
        int points = SourceCounterService.accrueExperienceBonus(dynamicStore(attacker), bonus);
        if (points > 0) attacker.giveExperiencePoints(points);
    }

    private static void recordPlayerKill(ServerPlayer player) {
        Set<String> owners = activeOwnerKeys(player);
        String mainHandId = BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).toString();
        SourceCounterService.onPlayerKill(
                dynamicStore(player), owners, mainHandId.equals(SourceCounterService.FALLEN_SCYTHE_JAVA_ITEM_ID),
                player.level().getGameTime());
    }

    /** Source-backed retaliation effects granted by accessories on the victim. */
    private static void applyVictimHitEffects(ServerPlayer victim, boolean attackerPresent) {
        VictimHitAbilityCalculator.Outcome abilities =
                VictimHitAbilityCalculator.calculate(activeOwnerKeys(victim), attackerPresent);
        if (abilities.grantSpeedToVictim()) {
            MobEffect speed = BuiltInRegistries.MOB_EFFECT.get(ResourceLocation.tryParse("minecraft:speed"));
            if (speed != null) victim.addEffect(new MobEffectInstance(speed, 120, 1, false, false, true));
        }
        if (abilities.grantHealthBoost()) {
            victim.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 330, 1, false, false, true));
        }
        if (!abilities.igniteNearbyEntities() && !abilities.applyFrozenShieldSlow()
                && !abilities.applyEndOfTimeSlow() && !abilities.applySculkBeltAura()) return;
        for (LivingEntity nearby : victim.serverLevel().getEntitiesOfClass(
                LivingEntity.class, victim.getBoundingBox().inflate(5.0D),
                target -> target != victim && !(target instanceof AbstractVillager)
                            && target.distanceToSqr(victim) >= 1.0D
                            && target.distanceToSqr(victim) <= 25.0D)) {
            if (abilities.igniteNearbyEntities()) nearby.setSecondsOnFire(4);
            if (abilities.applyFrozenShieldSlow()) {
                nearby.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 180, 1, false, true, true));
            }
            if (abilities.applyEndOfTimeSlow()) {
                nearby.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1, false, true, true));
            }
            if (abilities.applySculkBeltAura()) {
                boolean isPlayer = nearby instanceof ServerPlayer;
                boolean isTamed = nearby instanceof TamableAnimal tameable && tameable.isTame();
                boolean isMonster = nearby.getType().getCategory() == MobCategory.MONSTER;
                if (isPlayer || isTamed) {
                    nearby.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 150, 0, false, true, true));
                }
                if (nearby instanceof ServerPlayer nearbyPlayer) {
                    nearbyPlayer.giveExperiencePoints(-20);
                    victim.giveExperiencePoints(-20);
                }
                if (isMonster) {
                    nearby.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0, false, true, true));
                    nearby.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, true, true));
                }
            }
        }
    }

    private static void applyRetaliatoryHitEffects(ServerPlayer victim, LivingEntity attacker) {
        Set<String> ownerKeys = activeOwnerKeys(victim);
        if (VictimHitAbilityCalculator.calculate(ownerKeys).igniteAttacker()) attacker.setSecondsOnFire(5);
        Map<String, ActiveEffectCalculator.ActiveEffect> effects = ActiveEffectCalculator.calculate(
                AccessoryRuntimeData.RETALIATORY_EFFECT_RULES, ownerKeys, path -> null);
        for (ActiveEffectCalculator.ActiveEffect active : effects.values()) {
            ResourceLocation id = ResourceLocation.tryParse(active.effectId().indexOf(':') >= 0 ? active.effectId() : "minecraft:" + active.effectId());
            if (id == null) continue;
            MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(id);
            if (effect == null) continue;
            attacker.addEffect(new MobEffectInstance(effect, active.durationTicks(),
                    Math.max(0, active.amplifierLevel() - 1), false, false, true));
        }
    }
    private static void applySacredSkullCritical(ServerPlayer attacker, LivingEntity target, double baseDamage) {
        String heldItemId = BuiltInRegistries.ITEM.getKey(attacker.getMainHandItem().getItem()).toString();
        if (attacker == target || baseDamage <= 0.0D
                || attacker.getTags().contains("arena:cursed_active")
                || java.util.Set.of("minecraft:wind_charge", "minecraft:egg", "minecraft:brown_egg",
                        "minecraft:blue_egg", "minecraft:snowball", "minecraft:ice_ball").contains(heldItemId)
                || !attacker.getTags().contains("skull_kill")) return;
        int roll = java.util.concurrent.ThreadLocalRandom.current().nextInt(1, 101);
        SacredSkullCalculator.OffensiveOutcome outcome = SacredSkullCalculator.offensive(true, roll);
        if (!outcome.consumeStoredCharge()) return;
        attacker.removeTag("skull_kill");
        APPLYING_SPIKES.set(true);
        try {
            target.hurt(attacker.damageSources().playerAttack(attacker), (float) baseDamage);
        } finally {
            APPLYING_SPIKES.set(false);
        }
    }

    private static void applySacredSkullRetaliation(ServerPlayer victim, LivingEntity attacker,
            double incomingDamage, boolean directAttacker, boolean deferUntilAfterDamage) {
        if (attacker == victim || incomingDamage <= 0.0D
                || !victim.getTags().contains("skull_kill")) return;
        int roll = java.util.concurrent.ThreadLocalRandom.current().nextInt(1, 101);
        if (!SacredSkullCalculator.defensive(true, directAttacker, roll)) return;
        Runnable retaliation = () -> {
            if (!victim.isAlive() || !attacker.isAlive()) return;
            APPLYING_SPIKES.set(true);
            try {
                victim.heal((float) incomingDamage);
                attacker.hurt(victim.damageSources().magic(), (float) incomingDamage);
            } finally {
                APPLYING_SPIKES.set(false);
            }
        };
        if (deferUntilAfterDamage && victim.getServer() != null) {
            victim.getServer().execute(retaliation);
        } else {
            retaliation.run();
        }
    }

    private static boolean applyPlayerEvasion(
            ServerPlayer player, double incomingDamage, String sourceName,
            boolean projectileSource, double healthBeforeDamage, double healthAfterDamage) {
        if (!(incomingDamage > 0.0D) || !Double.isFinite(incomingDamage)) return false;
        Set<String> owners = activeOwnerKeys(player);
        List<String> armorSourceIds = List.of(
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                        BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.HEAD).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                        BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.CHEST).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                        BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.LEGS).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                        BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.FEET).getItem()).toString()));
        int chance = EvasionCalculator.evasionChancePercent(owners, armorSourceIds);
        int roll = chance > 0 ? player.getRandom().nextInt(100) + 1 : 0;
        EvasionCalculator.Outcome outcome = EvasionCalculator.calculate(
                owners, armorSourceIds, incomingDamage,
                EvasionCalculator.mapDamageCause(sourceName, projectileSource), roll, healthAfterDamage);
        for (int i = 0; i < outcome.normalTeleportCount(); i++) teleportPlayerEvasion(player);
        if (outcome.evasiveFire()) teleportPlayerFromFire(player);
        if (outcome.refundIncomingDamage()) {
            player.setHealth((float) Math.min(player.getMaxHealth(), healthBeforeDamage));
            return true;
        }
        return false;
    }

    private static void teleportPlayerEvasion(ServerPlayer player) {
        if (player.isRemoved() || !player.isAlive()) return;
        var level = player.serverLevel();
        double originX = player.getX();
        double originY = player.getY();
        double originZ = player.getZ();
        for (int attempt = 0; attempt < EvasionTeleportCalculator.EVASION_ATTEMPTS; attempt++) {
            double offsetX = (player.getRandom().nextDouble() - 0.5D)
                    * EvasionTeleportCalculator.EVASION_OFFSET_RANGE * 2.0D;
            double offsetZ = (player.getRandom().nextDouble() - 0.5D)
                    * EvasionTeleportCalculator.EVASION_OFFSET_RANGE * 2.0D;
            EvasionTeleportCalculator.Candidate candidate = EvasionTeleportCalculator.evasionCandidate(
                    originX, originY, originZ, new EvasionTeleportCalculator.Offset(offsetX, offsetZ));
            if (candidate == null) continue;
            BlockPos target = new BlockPos(candidate.blockX(), candidate.blockY(), candidate.blockZ());
            BlockPos below = target.below();
            if (!level.isInWorldBounds(target) || !level.isInWorldBounds(target.above())
                    || !level.isInWorldBounds(below) || !level.hasChunkAt(target)) continue;
            if (!level.getBlockState(target).is(net.minecraft.world.level.block.Blocks.AIR)
                    || level.getBlockState(below).is(net.minecraft.world.level.block.Blocks.AIR)) continue;
            AABB destinationBox = player.getBoundingBox().move(
                    candidate.destinationX() - player.getX(),
                    candidate.destinationY() - player.getY(),
                    candidate.destinationZ() - player.getZ());
            if (!level.noCollision(player, destinationBox)) continue;
            player.teleportTo(level, candidate.destinationX(), candidate.destinationY(), candidate.destinationZ(),
                    player.getYRot(), player.getXRot());
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,
                    originX, originY + player.getBbHeight() * 0.5D, originZ,
                    24, 0.35D, 0.45D, 0.35D, 0.2D);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
            return;
        }
    }

    private static void teleportPlayerFromFire(ServerPlayer player) {
        if (player.isRemoved() || !player.isAlive()) return;
        var level = player.serverLevel();
        double originX = player.getX();
        double originY = player.getY();
        double originZ = player.getZ();
        List<EvasionTeleportCalculator.Offset> samples = new ArrayList<>(EvasionTeleportCalculator.FIRE_ATTEMPTS);
        for (int attempt = 0; attempt < EvasionTeleportCalculator.FIRE_ATTEMPTS; attempt++) {
            samples.add(new EvasionTeleportCalculator.Offset(
                    (player.getRandom().nextDouble() - 0.5D) * EvasionTeleportCalculator.FIRE_OFFSET_RANGE * 2.0D,
                    (player.getRandom().nextDouble() - 0.5D) * EvasionTeleportCalculator.FIRE_OFFSET_RANGE * 2.0D));
        }
        for (EvasionTeleportCalculator.Candidate candidate
                : EvasionTeleportCalculator.fireEscapeCandidates(originX, originY, originZ, samples)) {
            BlockPos target = new BlockPos(candidate.blockX(), candidate.blockY(), candidate.blockZ());
            if (!level.isInWorldBounds(target) || !level.isInWorldBounds(target.above())
                    || !level.hasChunkAt(target)) continue;
            if (!level.getBlockState(target).is(net.minecraft.world.level.block.Blocks.WATER)
                    || !level.getBlockState(target.above()).is(net.minecraft.world.level.block.Blocks.AIR)) continue;
            player.teleportTo(level, candidate.destinationX(), candidate.destinationY(), candidate.destinationZ(),
                    player.getYRot(), player.getXRot());
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,
                    originX, originY + player.getBbHeight() * 0.5D, originZ,
                    24, 0.35D, 0.45D, 0.35D, 0.2D);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
            return;
        }
    }

    private static void applyReflectiveSpikes(ServerPlayer victim, LivingEntity attacker,
            double incomingDamage, boolean entityAttackOrProjectile, boolean deferEffectsUntilAfterDamage) {
        Set<String> owners = activeOwnerKeys(victim);
        int counterDamage = SourceCounterService.onPlayerDamaged(
                dynamicStore(victim), owners, attacker != null && attacker != victim);
        boolean shrinkImpressionsReady = SourceCounterService.onShrinkImpressionsHit(
                dynamicStore(victim), owners, attacker != null);
        String mainHandId = AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                BuiltInRegistries.ITEM.getKey(victim.getMainHandItem().getItem()).toString());
        String feetItemId = AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                BuiltInRegistries.ITEM.getKey(victim.getItemBySlot(EquipmentSlot.FEET).getItem()).toString());
        RetaliationCalculator.DamageOutcome outcome = RetaliationCalculator.calculate(
                incomingDamage, owners, mainHandId, feetItemId, victim.isCrouching(), entityAttackOrProjectile);
        List<String> armorSourceIds = List.of(
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES, BuiltInRegistries.ITEM.getKey(victim.getItemBySlot(EquipmentSlot.HEAD).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES, BuiltInRegistries.ITEM.getKey(victim.getItemBySlot(EquipmentSlot.CHEST).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES, BuiltInRegistries.ITEM.getKey(victim.getItemBySlot(EquipmentSlot.LEGS).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES, BuiltInRegistries.ITEM.getKey(victim.getItemBySlot(EquipmentSlot.FEET).getItem()).toString()));
        ArmorSetRetaliationCalculator.Outcome armorOutcome = ArmorSetRetaliationCalculator.calculate(
                incomingDamage, armorSourceIds, owners, attacker instanceof Monster);
        AttackerFamilyRetaliationCalculator.Outcome familyOutcome =
                AttackerFamilyRetaliationCalculator.calculate(owners,
                        attacker != null && attacker.getMobType() == MobType.UNDEAD,
                        attacker instanceof Player);
        boolean offhandIsShield = BuiltInRegistries.ITEM.getKey(victim.getOffhandItem().getItem()).toString().equals("minecraft:shield");
        int blessedShieldRoll = owners.contains("arena:archaic_blessed_shield_archaiccharm")
                ? victim.getRandom().nextInt(100) + 1 : 0;
        int hemlockShieldRoll = owners.contains("arena:archaic_hemlock_shield_archaiccharm")
                ? victim.getRandom().nextInt(100) + 1 : 0;
        int bedrockAmuletRoll = owners.contains("g:bedrock_amulet_amulet")
                ? victim.getRandom().nextInt(100) + 1 : 0;
        int cursedShieldRoll = attacker instanceof Player
                && owners.contains("arena:cursed_shield_archaiccharm")
                ? victim.getRandom().nextInt(100) + 1 : 0;
        RandomShieldRetaliationCalculator.Outcome randomShieldOutcome =
                RandomShieldRetaliationCalculator.calculate(
                        owners, offhandIsShield, attacker instanceof Player,
                        blessedShieldRoll, hemlockShieldRoll, bedrockAmuletRoll, cursedShieldRoll);

        Runnable applySourceEffects = () -> {
            if (outcome.healingAmount() > 0.0D && victim.isAlive()) {
                victim.heal((float) outcome.healingAmount());
            }
            if (shrinkImpressionsReady && victim.isAlive()) {
                victim.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1, false, false, true));
            }
            if (armorOutcome.bonusExperience() > 0) {
                victim.giveExperiencePoints(armorOutcome.bonusExperience());
            }
            if (attacker != null && armorOutcome.attackerFireSeconds() > 0) {
                attacker.setSecondsOnFire(armorOutcome.attackerFireSeconds());
            }
            if (attacker != null) {
                for (int seconds : familyOutcome.fireDurations()) {
                    attacker.setSecondsOnFire(seconds);
                }
            }
            if (attacker != null && randomShieldOutcome.attackerSlownessTicks() > 0) {
                attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                        randomShieldOutcome.attackerSlownessTicks(),
                        randomShieldOutcome.attackerSlownessAmplifier(),
                        false, randomShieldOutcome.attackerSlownessVisible(), true));
            }
        };
        if (deferEffectsUntilAfterDamage && victim.getServer() != null) {
            victim.getServer().execute(applySourceEffects);
        } else {
            applySourceEffects.run();
        }

        double reflectedDamage = entityAttackOrProjectile && attacker != null && attacker != victim
                ? outcome.totalDamage() + incomingDamage * armorOutcome.damageMultiplier()
                        + armorOutcome.flatDamage() + familyOutcome.flatDamage()
                        + randomShieldOutcome.flatDamage() + incomingDamage * randomShieldOutcome.damageMultiplier()
                        + counterDamage
                : 0.0D;
        if (reflectedDamage <= 0.0D) return;
        APPLYING_SPIKES.set(true);
        try {
            attacker.hurt(victim.damageSources().playerAttack(victim), (float) reflectedDamage);
        } finally {
            APPLYING_SPIKES.set(false);
        }
    }

    private static void recordBlockBreak(ServerPlayer player) {
        Set<String> owners = activeOwnerKeys(player);
        TaggedSourceDynamicPropertyStore store = dynamicStore(player);
        long gameTime = player.level().getGameTime();
        if (owners.contains("arena:tool_belt_body") && SourceCounterService.onBlockBroken(store, gameTime)) {
            repairEquippedEquipment(player, true);
        }
        SourceCounterService.onMomentumBlockBroken(store, owners, gameTime);
    }

    private static TaggedSourceDynamicPropertyStore dynamicStore(ServerPlayer player) {
        return new TaggedSourceDynamicPropertyStore(player::getTags, player::addTag, player::removeTag);
    }

    private static Set<String> activeOwnerKeys(ServerPlayer player) {
        List<AccessoryEffectService.EquippedAccessory> equipped = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(handler ->
                handler.getCurios().forEach((slotId, stacksHandler) -> {
                    if (!slotId.startsWith("archaism_")) return;
                    IDynamicStackHandler stacks = stacksHandler.getStacks();
                    for (int index = 0; index < stacks.getSlots(); index++) {
                        ItemStack stack = stacks.getStackInSlot(index);
                        if (stack.isEmpty()) continue;
                        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                        equipped.add(new AccessoryEffectService.EquippedAccessory(itemId, slotId));
                    }
                })
        );
        Set<String> runtime = AccessoryRuntimeData.collectRuntimeOwnerKeys(player.getTags());
        return AccessoryEffectService.collectActiveOwnerKeys(AccessoryRuntimeData.ACCESSORIES, equipped, runtime);
    }

    /** Executes the Bedrock death_mark.js self-damage pulse every 60 server ticks. */
    private static void applyArchaicArnoldDeathMark(ServerPlayer player, long gameTime) {
        if (!player.isAlive()
                || !ArchaicArnoldCalculator.shouldPulse(activeOwnerKeys(player), gameTime)) return;
        var level = player.serverLevel();
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        float damage = (float) ArchaicArnoldCalculator.damageForCurrentHealth(player.getHealth());
        player.hurt(player.damageSources().fellOutOfWorld(), damage);
        level.playSound(null, x, y, z, net.minecraft.sounds.SoundEvents.WITHER_AMBIENT,
                net.minecraft.sounds.SoundSource.PLAYERS, ArchaicArnoldCalculator.SOUND_VOLUME,
                ArchaicArnoldCalculator.SOUND_PITCH);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL, x,
                y + ArchaicArnoldCalculator.PARTICLE_Y_OFFSET, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    private static void updatePersistentTimers(ServerPlayer player, long gameTime) {
        SourceDynamicPropertyStore dynamic = dynamicStore(player);
        SourceCounterService.expireBloodEmblem(dynamic, gameTime, new SourceCounterService.ConsumerTagAccess() {
            @Override public void add(String tag) { player.addTag(tag); }
            @Override public void remove(String tag) { player.removeTag(tag); }
        });


        SourceCounterService.expireTimedCounters(dynamic, gameTime);
        SourceCounterService.expireMomentumCounter(dynamic, gameTime);
        SourceCounterService.expireBeltBreakerCounter(dynamic, gameTime);
    }

    private static void reconcilePassiveEffects(ServerPlayer player) {
        List<AccessoryEffectService.EquippedAccessory> equipped = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(handler ->
                handler.getCurios().forEach((slotId, stacksHandler) -> {
                    if (!slotId.startsWith("archaism_")) return;
                    IDynamicStackHandler stacks = stacksHandler.getStacks();
                    for (int slotIndex = 0; slotIndex < stacks.getSlots(); slotIndex++) {
                        ItemStack stack = stacks.getStackInSlot(slotIndex);
                        if (stack.isEmpty()) continue;
                        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                        equipped.add(new AccessoryEffectService.EquippedAccessory(itemId, slotId));
                    }
                })
        );
        Set<String> runtimeOwnerKeys = AccessoryRuntimeData.collectRuntimeOwnerKeys(player.getTags());
        SourceDynamicPropertyStore dynamic = dynamicStore(player);
        SourceConditionContext context = createContext(player);
        Map<String, PassiveEffectCalculator.ActiveEffect> effects =
                AccessoryEffectService.calculatePassiveEffects(
                        AccessoryRuntimeData.ACCESSORIES,
                        equipped,
                        runtimeOwnerKeys,
                        AccessoryRuntimeData.PASSIVE_RULES,
                        AccessoryRuntimeData.IMMUNITIES,
                        path -> resolveSourcePath(path, context, player, dynamic)
                );
        applyEffects(player, effects);
        applyAccessoryAttributes(player, equipped);
    }

    private static void updatePlayer(ServerPlayer player) {
        List<AccessoryEffectService.EquippedAccessory> equipped = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(handler ->
                handler.getCurios().forEach((slotId, stacksHandler) -> {
                    if (!slotId.startsWith("archaism_")) return;
                    IDynamicStackHandler stacks = stacksHandler.getStacks();
                    for (int index = 0; index < stacks.getSlots(); index++) {
                        ItemStack stack = stacks.getStackInSlot(index);
                        if (stack.isEmpty()) continue;
                        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                        equipped.add(new AccessoryEffectService.EquippedAccessory(itemId, slotId));
                    }
                })
        );
        Set<String> runtimeOwnerKeys = AccessoryRuntimeData.collectRuntimeOwnerKeys(player.getTags());
        SourceDynamicPropertyStore dynamic = new TaggedSourceDynamicPropertyStore(player::getTags, player::addTag, player::removeTag);
        long currentGameTick = player.level().getGameTime();
        Set<String> activeOwnerKeys = AccessoryEffectService.collectActiveOwnerKeys(
                AccessoryRuntimeData.ACCESSORIES, equipped, runtimeOwnerKeys);
        long timeOfDay = Math.floorMod(player.level().getDayTime(), 24000L);
        boolean isNight = timeOfDay >= 13000 && timeOfDay <= 23000;
        SourceCounterService.updateNightCounter(
                dynamic,
                player.getTags(),
                activeOwnerKeys.contains("arena:nights_devouring_mask_face"),
                player.isSleeping(),
                isNight,
                Math.floorMod(currentGameTick, 1200L) == 0,
                new SourceCounterService.ConsumerTagAccess() {
                    @Override public void add(String tag) { player.addTag(tag); }
                    @Override public void remove(String tag) { player.removeTag(tag); }
                }
        );
        SourceCounterService.resetUnequippedCounters(
                dynamic, activeOwnerKeys, player.getTags(),
                new SourceCounterService.ConsumerTagAccess() {
                    @Override public void add(String tag) { player.addTag(tag); }
                    @Override public void remove(String tag) { player.removeTag(tag); }
                });
        boolean hasMenderPendant = activeOwnerKeys.contains("twm:mender_pendant_necklace");
        boolean hasRepairTalisman = activeOwnerKeys.contains("twm:repair_talis_necklace");
        if (hasMenderPendant || hasRepairTalisman) repairEquippedEquipment(player, hasMenderPendant);
        SourceConditionContext context = createContext(player);
        Map<String, PassiveEffectCalculator.ActiveEffect> effects =
                AccessoryEffectService.calculatePassiveEffects(
                        AccessoryRuntimeData.ACCESSORIES,
                        equipped,
                        runtimeOwnerKeys,
                        AccessoryRuntimeData.PASSIVE_RULES,
                        AccessoryRuntimeData.IMMUNITIES,
                        path -> resolveSourcePath(path, context, player, dynamic)
                );
        applyEffects(player, effects);
    }


    /** Applies source static stats as transient vanilla attribute modifiers. */
    private static void applyAccessoryAttributes(ServerPlayer player,
            List<AccessoryEffectService.EquippedAccessory> equipped) {
        var definitions = AccessoryEffectService.resolveEquippedDefinitions(AccessoryRuntimeData.ACCESSORIES, equipped);
        var stats = AccessoryStats.calculate(definitions, player.getTags().contains("rush_of_fear_on"));
        var deltas = AccessoryAttributeProjection.from(stats);
        applyAttributeModifier(player.getAttribute(Attributes.MAX_HEALTH),
                UUID.fromString("4a1f94ce-7e67-4f17-a98b-000000000001"), "archaism_trinkets_max_health", deltas.maxHealth());
        applyAttributeModifier(player.getAttribute(Attributes.ATTACK_DAMAGE),
                UUID.fromString("4a1f94ce-7e67-4f17-a98b-000000000002"), "archaism_trinkets_attack_damage", deltas.attackDamage());
        applyAttributeModifier(player.getAttribute(Attributes.MOVEMENT_SPEED),
                UUID.fromString("4a1f94ce-7e67-4f17-a98b-000000000003"), "archaism_trinkets_movement_speed", deltas.movementSpeed());
        // Removing a health bonus must not leave current health above the new maximum.
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void applyAttributeModifier(AttributeInstance instance, UUID id, String name, double amount) {
        if (instance == null) return;
        AttributeModifier current = instance.getModifier(id);
        if (current != null && Math.abs(current.getAmount() - amount) < 1.0e-9) return;
        instance.removeModifier(id);
        if (Math.abs(amount) > 1.0e-9) {
            instance.addTransientModifier(new AttributeModifier(id, name, amount, AttributeModifier.Operation.ADDITION));
        }
    }

    private static void repairEquippedEquipment(ServerPlayer player, boolean includeArmorAndOffhand) {
        repairSlot(player, EquipmentSlot.MAINHAND);
        if (!includeArmorAndOffhand) return;
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.OFFHAND
        }) {
            repairSlot(player, slot);
        }
    }

    private static void repairSlot(ServerPlayer player, EquipmentSlot slot) {
        ItemStack stack = player.getItemBySlot(slot);
        if (!stack.isEmpty() && stack.isDamageableItem() && stack.getDamageValue() > 0) {
            stack.setDamageValue(stack.getDamageValue() - 1);
        }
    }

    private static SourceConditionContext createContext(ServerPlayer player) {
        BlockPos feet = player.blockPosition();
        BlockPos below = feet.below();
        BlockPos head = feet.above();
        Vec3 velocity = player.getDeltaMovement();
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        ItemStack headItem = player.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack chestItem = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack legsItem = player.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack feetItem = player.getItemBySlot(EquipmentSlot.FEET);

        return SourceConditionContext.builder()
                .put("player.dimension.id", player.level().dimension().location().toString())
                .put("belowBlock?.typeId", blockId(player.level().getBlockState(below).getBlock()))
                .put("feetBlock?.typeId", blockId(player.level().getBlockState(feet).getBlock()))
                .put("headBlock.typeId", blockId(player.level().getBlockState(head).getBlock()))
                .put("player.getComponent('minecraft:health').currentValue", (double) player.getHealth())
                .put("player.getComponent('equippable').getEquipment('Head')?.typeId", itemId(headItem))
                .put("player.getComponent('equippable').getEquipment('Offhand')?.typeId", itemId(offHand))
                .put("mainhand?.typeId", itemId(mainHand))
                .put("mainhand?.amount", (double) mainHand.getCount())
                .put("headItem?.typeId", itemId(headItem))
                .put("chestItem?.typeId", itemId(chestItem))
                .put("legsItem?.typeId", itemId(legsItem))
                .put("feetItem?.typeId", itemId(feetItem))
                .put("player.isSleeping", player.isSleeping())
                .put("player.isSneaking", player.isShiftKeyDown())
                .put("player.isFalling", !player.onGround() && velocity.y < -0.08)
                .put("player.level", (double) player.experienceLevel)
                .put("world.getTimeOfDay()", (double) Math.floorMod(player.level().getDayTime(), 24000L))
                .put("player.getVelocity().x", velocity.x)
                .put("player.getVelocity().y", velocity.y)
                .put("player.getVelocity().z", velocity.z)
                .build();
    }

    private static Object resolveSourcePath(String path, SourceConditionContext context, ServerPlayer player, SourceDynamicPropertyStore dynamic) {
        if (path.startsWith("player.hasTag(")) {
            String tag = quotedArgument(path);
            return tag != null && player.getTags().contains(tag);
        }
        if (path.startsWith("player.getDynamicProperty(")) {
            String property = quotedArgument(path);
            return property == null ? null : dynamic.getNumberOrNull(property);
        }
        return context.resolve(path);
    }

    private static String quotedArgument(String expression) {
        int first = expression.indexOf('(');
        int last = expression.lastIndexOf(')');
        if (first < 0 || last <= first + 2) return null;
        String value = expression.substring(first + 1, last).trim();
        if (value.length() < 2) return null;
        char quote = value.charAt(0);
        if ((quote != '\'' && quote != '"') || value.charAt(value.length() - 1) != quote) return null;
        return value.substring(1, value.length() - 1);
    }

    private static String blockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    private static String itemId(ItemStack stack) {
        return stack.isEmpty() ? "minecraft:air" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static void applyEffects(
            ServerPlayer player,
            Map<String, PassiveEffectCalculator.ActiveEffect> effects
    ) {
        long currentTick = player.level().getGameTime();
        Set<String> desiredEffectIds = new HashSet<>();
        for (PassiveEffectCalculator.ActiveEffect active : effects.values()) {
            String namespaced = active.effectId().indexOf(':') >= 0
                    ? active.effectId() : "minecraft:" + active.effectId();
            ResourceLocation id = ResourceLocation.tryParse(namespaced);
            if (id == null) continue;
            MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(id);
            if (effect == null) continue;

            String effectId = id.toString();
            int amplifier = Math.max(0, active.amplifierLevel() - 1);
            desiredEffectIds.add(effectId);
            ManagedStatusEffectOwnership.Ownership ownership =
                    ManagedStatusEffectOwnership.find(player.getTags(), effectId).orElse(null);
            MobEffectInstance current = player.getEffect(effect);
            if (ownership == null) {
                ownership = current == null
                        ? new ManagedStatusEffectOwnership.Ownership(
                                effectId, false, -1, 0, false, false, false, currentTick, amplifier)
                        : new ManagedStatusEffectOwnership.Ownership(
                                effectId, true, current.getAmplifier(), current.getDuration(),
                                current.isAmbient(), current.isVisible(), current.showIcon(),
                                currentTick, amplifier);
                player.addTag(ManagedStatusEffectOwnership.encode(ownership));
            } else if (ownership.appliedAmplifier() != amplifier) {
                player.removeTag(ManagedStatusEffectOwnership.encode(ownership));
                ownership = ownership.withAppliedAmplifier(amplifier);
                player.addTag(ManagedStatusEffectOwnership.encode(ownership));
            }

            current = player.getEffect(effect);
            if (current == null || current.getDuration() != -1 || current.getAmplifier() != amplifier
                    || current.isAmbient() || current.isVisible() || current.showIcon()) {
                player.removeEffect(effect);
                player.addEffect(new MobEffectInstance(effect, -1, amplifier, false, false, false));
            }
        }

        for (ManagedStatusEffectOwnership.Ownership ownership
                : ManagedStatusEffectOwnership.readAll(player.getTags())) {
            if (desiredEffectIds.contains(ownership.effectId())) continue;
            String namespaced = ownership.effectId().indexOf(':') >= 0
                    ? ownership.effectId() : "minecraft:" + ownership.effectId();
            ResourceLocation id = ResourceLocation.tryParse(namespaced);
            if (id != null) {
                MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(id);
                if (effect != null) {
                    MobEffectInstance current = player.getEffect(effect);
                    if (current != null && current.getDuration() == -1
                            && current.getAmplifier() == ownership.appliedAmplifier()
                            && !current.isAmbient() && !current.isVisible() && !current.showIcon()) {
                        player.removeEffect(effect);
                        if (ownership.hadPreviousEffect()) {
                            int remaining = ManagedStatusEffectOwnership.remainingPreviousDuration(ownership, currentTick);
                            if (remaining == -1 || remaining > 0) {
                                player.addEffect(new MobEffectInstance(
                                        effect, remaining, ownership.previousAmplifier(),
                                        ownership.previousAmbient(), ownership.previousShowParticles(),
                                        ownership.previousShowIcon()));
                            }
                        }
                    }
                }
            }
            player.removeTag(ManagedStatusEffectOwnership.encode(ownership));
        }
    }


}
