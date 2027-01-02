package dev.apotheotic.archaism.fabric;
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
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.chunk.ChunkStatus;

import dev.apotheotic.archaism.common.effects.ActiveEffectCalculator;
import dev.apotheotic.archaism.common.effects.AccessoryEffectService;
import dev.apotheotic.archaism.common.effects.AccessoryRuntimeData;
import dev.apotheotic.archaism.common.effects.ManagedStatusEffectOwnership;
import dev.apotheotic.archaism.common.effects.PassiveEffectCalculator;
import dev.apotheotic.archaism.common.effects.SourceConditionContext;
import dev.apotheotic.archaism.common.state.TaggedSourceDynamicPropertyStore;
import dev.apotheotic.archaism.common.state.SourceDynamicPropertyStore;
import dev.apotheotic.archaism.common.state.SourceCounterService;
import dev.apotheotic.archaism.common.effects.SourceValueResolver;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.TrinketComponent;
import dev.emi.trinkets.api.TrinketsApi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.VexEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.EntityType;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.entity.Npc;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.util.math.Box;
import net.minecraft.text.Text;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Pair;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.UUID;
import dev.apotheotic.archaism.common.stats.AccessoryAttributeProjection;
import dev.apotheotic.archaism.common.stats.AccessoryStats;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.util.Identifier;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Server-authoritative adapter from Trinkets 3.10 to the common source effect engine. */
final class FabricPassiveEffects {
    private static final int UPDATE_INTERVAL_TICKS = 50;
    private static final String DASH_USES_KEY = "archaism:dash_uses";
    private static final String DASH_LAST_TICK_KEY = "archaism:dash_last_tick";
    private static final String JUMP_USES_KEY = "archaism:jump_uses";
    private static final String INFERNAL_CHARGE_TAG = "arena:infernal_charge";
    private static final String INFERNAL_CHARGE_UNTIL_KEY = "archaism:infernal_charge_until";
    private static final String INFERNAL_CHARGE_NEXT_DAMAGE_KEY = "archaism:infernal_charge_next_damage";
    private static final String JUMP_LAST_TICK_KEY = "archaism:jump_last_tick";
    private static final ThreadLocal<Boolean> APPLYING_SPIKES = ThreadLocal.withInitial(() -> false);
    private static final Map<ServerPlayerEntity, Float> PENDING_EVASION_HEALTH = new java.util.WeakHashMap<>();

    private FabricPassiveEffects() {}

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(FabricPassiveEffects::onServerTick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                StaffAbilityScheduler.clear(handler.player.getUuid()));
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) ->
                StaffTeleportState.copyPersistentTags(oldPlayer.getCommandTags(), newPlayer.getCommandTags(),
                        newPlayer::addCommandTag, newPlayer::removeCommandTag));
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer) {
                performConsciousStar(serverPlayer);
                performStaffUse(serverPlayer, player.getStackInHand(hand));
            }
            return TypedActionResult.pass(player.getStackInHand(hand));
        });
        PayloadTypeRegistry.playC2S().register(DashPayload.ID, DashPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DashPayload.ID, (payload, context) -> performDash(context.player()));
        PayloadTypeRegistry.playC2S().register(ExtraJumpPayload.ID, ExtraJumpPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ExtraJumpPayload.ID, (payload, context) -> performExtraJump(context.player()));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity victim && amount > 0.0F
                    && !APPLYING_SPIKES.get()
                    && !victim.getCommandTags().contains("arena:cursed_active")) {
                PENDING_EVASION_HEALTH.put(victim, victim.getHealth());
            }
            return true;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, damageAmount) -> {
            if (!(entity instanceof ServerPlayerEntity victim) || APPLYING_SPIKES.get()
                    || victim.getCommandTags().contains("arena:cursed_active")) return true;
            Float savedHealth = PENDING_EVASION_HEALTH.remove(victim);
            double healthBefore = savedHealth != null
                    ? savedHealth.doubleValue()
                    : Math.max(0.0D, victim.getHealth() + damageAmount);
            if (healthBefore <= 0.0D) return true;
            double fatalHealth = victim.getHealth();
            victim.setHealth((float) healthBefore);
            boolean refunded = applyPlayerEvasion(victim, damageAmount, source.getName(),
                    source.getSource() instanceof ProjectileEntity, healthBefore, 0.0D);
            if (refunded) return false;
            victim.setHealth((float) fatalHealth);
            return true;
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            if (damageTaken > 0 && !APPLYING_SPIKES.get()
                    && source.getAttacker() instanceof LivingEntity attacker
                    && source.getSource() == attacker) {
                applyStraySummonMeleeEffect(attacker, entity);
            }
            if (damageTaken > 0 && !APPLYING_SPIKES.get()
                    && source.getAttacker() instanceof LivingEntity attacker
                    && source.getSource() == attacker
                    && attacker.getCommandTags().contains(StaffSummonCalculator.CALAMITY_KNIGHT_TAG)) {
                entity.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER,
                        StaffSummonCalculator.CALAMITY_WITHER_DURATION_TICKS, 0, false, true, true));
            }
            ServerPlayerEntity evasionVictim = entity instanceof ServerPlayerEntity candidate
                    && !candidate.getCommandTags().contains("arena:cursed_active")
                    && !APPLYING_SPIKES.get() ? candidate : null;
            Float savedEvasionHealth = evasionVictim == null ? null : PENDING_EVASION_HEALTH.remove(evasionVictim);
            double evasionHealthAfter = evasionVictim == null ? 0.0D : evasionVictim.getHealth();
            double evasionHealthBefore = evasionVictim == null ? 0.0D
                    : savedEvasionHealth != null ? savedEvasionHealth.doubleValue()
                    : evasionHealthAfter + baseDamage;
            if (damageTaken <= 0 || APPLYING_SPIKES.get()) return;
            if (entity instanceof ServerPlayerEntity victim
                    && !victim.getCommandTags().contains("arena:cursed_active")) {
                applyVictimHitEffects(victim, source.getAttacker() != null);
                LivingEntity attacker = source.getAttacker() instanceof LivingEntity livingAttacker
                        ? livingAttacker : null;
                boolean entityAttackOrProjectile = attacker != null
                        && (source.getSource() == attacker || source.getSource() instanceof ProjectileEntity);
                applyReflectiveSpikes(victim, attacker, damageTaken, entityAttackOrProjectile, false);
                if (attacker != null) {
                    applyRetaliatoryHitEffects(victim, attacker);
                    applySacredSkullRetaliation(victim, attacker, damageTaken, source.getSource() == attacker, false);
                }
            }
            if (source.getAttacker() instanceof ServerPlayerEntity attacker && entity instanceof LivingEntity target) {
                if (attacker.getCommandTags().contains(INFERNAL_CHARGE_TAG)
                        && !attacker.getCommandTags().contains("arena:cursed_active")) {
                    attacker.heal(dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator
                            .calculateLifeStealHealing(damageTaken));
                }
                SourceCounterService.OffensiveHitOutcome outcome = recordPlayerHit(attacker);
                applyOffensiveStatusEffects(attacker, target, outcome);
                applySourceHitEffects(attacker, target,
                        source.getSource() instanceof ProjectileEntity ? "projectile" : "entityAttack");
                applySacredSkullCritical(attacker, target, damageTaken);
            }
            if (evasionVictim != null) {
                applyPlayerEvasion(evasionVictim, baseDamage, source.getName(),
                        source.getSource() instanceof ProjectileEntity,
                        evasionHealthBefore, evasionHealthAfter);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player) {
                StaffAbilityScheduler.clear(player.getUuid());
                StaffTeleportState.recordDeath(dynamicStore(player), player.getX(), player.getY(), player.getZ(),
                        player.getWorld().getRegistryKey().getValue().toString(), player.getCommandTags(),
                        player::addCommandTag, player::removeCommandTag);
                SourceCounterService.onPlayerDeath(dynamicStore(player));
            }
        });
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity) -> {
            if (entity instanceof ServerPlayerEntity attacker) {
                applyKillAbilities(attacker, killedEntity);
                recordPlayerKill(attacker);
            }
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayerEntity serverPlayer) recordBlockBreak(serverPlayer);
        });
    }

    private static void onServerTick(MinecraftServer server) {
        long tick = server.getOverworld().getTime();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            SourceDynamicPropertyStore movementState = dynamicStore(player);
            applyArchaicArnoldDeathMark(player, tick);
            if (player.isOnGround()) {
                if (movementState.getInt(DASH_USES_KEY, 0) != 0) movementState.setInt(DASH_USES_KEY, 0);
                if (movementState.getInt(JUMP_USES_KEY, 0) != 0) movementState.setInt(JUMP_USES_KEY, 0);
            }
            updatePersistentTimers(player, tick);
            processPendingStaffCasts(player);
            processPendingStaffLightning(player);
            processOwnedVexSummons(player);
            processStaffInfernalCharge(player);
            processStaffMaskCharge(player);
            reconcilePassiveEffects(player);
            if (Math.floorMod(tick, UPDATE_INTERVAL_TICKS) == 0) updatePlayer(player);
        }
    }


    /** Resolves staff use and mode selection on the logical server. */
    private static void performStaffUse(ServerPlayerEntity player, ItemStack usedStack) {
        if (player.isRemoved() || !player.isAlive() || usedStack.isEmpty()) return;
        String usedItemId = Registries.ITEM.getId(usedStack.getItem()).toString();
        String usedSourceId = AccessoryEffectService.resolveSourceIdentifier(
                AccessoryRuntimeData.ACCESSORIES, usedItemId);
        if (!StaffAbilityCalculator.isStaffItem(usedSourceId)) return;

        String mainHandId = Registries.ITEM.getId(player.getMainHandStack().getItem()).toString();
        String mainHandSourceId = AccessoryEffectService.resolveSourceIdentifier(
                AccessoryRuntimeData.ACCESSORIES, mainHandId);
        String headItemId = Registries.ITEM.getId(
                player.getEquippedStack(EquipmentSlot.HEAD).getItem()).toString();
        String headItemSourceId = AccessoryEffectService.resolveSourceIdentifier(
                AccessoryRuntimeData.ACCESSORIES, headItemId);
        long tick = player.getWorld().getTime();
        StaffAbilityCalculator.UseResult result = StaffAbilityCalculator.resolveUse(
                activeOwnerKeys(player), headItemSourceId, usedSourceId, mainHandSourceId,
                player.isSneaking(), tick, dynamicStore(player));
        switch (result.action()) {
            case MODE_CHANGED -> player.sendMessage(Text.literal(result.mode().displayName()), true);
            case ON_COOLDOWN -> player.sendMessage(Text.literal(
                    "Cooldown: " + (long) Math.ceil(result.remainingCooldownTicks() / 20.0D) + "s"), true);
            case ACTIVATED -> {
                if (result.mode().sourceModeId() == 21) playStaffSupersonicCharge(player);
                boolean ready = result.mode().sourceModeId() != 15 || captureStaffSpawnTarget(player);
                if (ready) StaffAbilityScheduler.schedule(player.getUuid(),
                        tick + result.mode().delayTicks(), result.mode().sourceModeId());
                else playStaffTeleportFailure(player);
                damageStaffMainHand(player);
            }
            default -> { }
        }
    }

    private static void damageStaffMainHand(ServerPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        if (stack.isEmpty() || !stack.isDamageable()) return;
        int nextDamage = stack.getDamage() + 3;
        if (nextDamage >= stack.getMaxDamage()) {
            player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            player.sendEquipmentBreakStatus(stack.getItem(), EquipmentSlot.MAINHAND);
        } else {
            stack.setDamage(nextDamage);
        }
    }

    private static void processPendingStaffCasts(ServerPlayerEntity player) {
        long tick = player.getWorld().getTime();
        for (StaffAbilityScheduler.PendingCast pending
                : StaffAbilityScheduler.drainDue(player.getUuid(), tick)) {
            if (pending.taskType() == StaffAbilityScheduler.TaskType.TELEPORT_ARRIVAL_FEEDBACK) {
                playStaffTeleportArrivalFeedback(player);
                continue;
            }
            StaffAbilityCalculator.Mode mode = StaffAbilityCalculator.modeBySourceId(pending.sourceModeId());
            if (mode != null) executeStaffMode(player, mode);
        }
    }

    /** Spawns source-positioned vanilla Evoker Fangs after the source cast delay. */
    private static void spawnStaffFangs(ServerPlayerEntity player, boolean line) {
        Vec3d direction = player.getRotationVec(1.0F);
        var positions = line
                ? StaffFangPattern.line(direction.x, direction.y, direction.z)
                : StaffFangPattern.circle(direction.x, direction.z);
        var world = player.getServerWorld();
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
        for (StaffFangPattern.FangPosition offset : positions) {
            double x = player.getX() + offset.x();
            double y = player.getY() + offset.y();
            double z = player.getZ() + offset.z();
            var hit = world.raycast(new net.minecraft.world.RaycastContext(
                    new Vec3d(x, y + 1.0D, z),
                    new Vec3d(x, world.getBottomY() - 1.0D, z),
                    net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
            if (hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS) continue;
            double fangX = Math.floor(hit.getPos().x) + 0.5D;
            double fangZ = Math.floor(hit.getPos().z) + 0.5D;
            var fang = new net.minecraft.entity.mob.EvokerFangsEntity(
                    world, fangX, hit.getPos().y, fangZ, 0.0F, offset.warmupTicks(), player);
            world.spawnEntity(fang);
        }
    }

    private static String vexOwnerTag(ServerPlayerEntity player) {
        return "archaism:vex_owner:" + player.getUuid().toString();
    }

    private static String vexControllerTag(ServerPlayerEntity player) {
        return "archaism:vex_controller:" + player.getUuid().toString();
    }

    private static String vexTeamName(ServerPlayerEntity player) {
        return "avx" + player.getUuid().toString().replace("-", "").substring(0, 12);
    }

    private static Team ensureVexTeam(ServerPlayerEntity player) {
        Scoreboard scoreboard = player.getServer().getScoreboard();
        Team team = player.getScoreboardTeam() instanceof Team current ? current : null;
        if (team == null) {
            String name = vexTeamName(player);
            team = scoreboard.getTeam(name);
            if (team == null) team = scoreboard.addTeam(name);
            scoreboard.addScoreHolderToTeam(player.getName().getString(), team);
            player.addCommandTag("archaism:vex_temp_team");
        }
        return team;
    }

    private static void addToVexTeam(ServerPlayerEntity player, net.minecraft.entity.Entity entity) {
        Team team = ensureVexTeam(player);
        player.getServer().getScoreboard().addScoreHolderToTeam(entity.getUuid().toString(), team);
    }

    private static Set<String> staffEquipmentSourceIds(ServerPlayerEntity player) {
        Set<String> ids = new HashSet<>();
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack stack = player.getEquippedStack(slot);
            if (stack.isEmpty()) continue;
            String itemId = Registries.ITEM.getId(stack.getItem()).toString();
            ids.add(AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES, itemId));
        }
        return ids;
    }

    private static EvokerEntity findOrCreateVexController(ServerPlayerEntity player, List<VexEntity> vexes) {
        var world = player.getServerWorld();
        String tag = vexControllerTag(player);
        for (net.minecraft.entity.Entity entity : world.iterateEntities()) {
            if (entity instanceof EvokerEntity controller && controller.getCommandTags().contains(tag)) {
                controller.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(),
                        player.getYaw(), player.getPitch());
                addToVexTeam(player, controller);
                return controller;
            }
        }
        if (vexes.isEmpty()) return null;
        EvokerEntity controller = EntityType.EVOKER.create(world);
        if (controller == null) return null;
        controller.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(),
                player.getYaw(), player.getPitch());
        controller.setAiDisabled(true);
        controller.setInvisible(true);
        controller.setInvulnerable(true);
        controller.setSilent(true);
        controller.setNoGravity(true);
        controller.addCommandTag(tag);
        world.spawnEntity(controller);
        addToVexTeam(player, controller);
        for (VexEntity vex : vexes) vex.setOwner(controller);
        return controller;
    }

    private static List<VexEntity> getOwnedVexes(ServerPlayerEntity player) {
        List<VexEntity> result = new ArrayList<>();
        String ownerTag = vexOwnerTag(player);
        for (net.minecraft.entity.Entity entity : player.getServerWorld().iterateEntities()) {
            if (entity instanceof VexEntity vex && vex.isAlive()
                    && vex.getCommandTags().contains(ownerTag)) result.add(vex);
        }
        return result;
    }

    private static String staffSummonOwnerTag(ServerPlayerEntity player) {
        return "archaism:staff_summon_owner:" + player.getUuid().toString();
    }

    /** Includes legacy Vexes and every new staff summon for one shared source cap. */
    private static List<LivingEntity> getOwnedStaffSummons(ServerPlayerEntity player) {
        List<LivingEntity> result = new ArrayList<>();
        String ownerTag = staffSummonOwnerTag(player);
        String legacyVexTag = vexOwnerTag(player);
        for (net.minecraft.entity.Entity entity : player.getServerWorld().iterateEntities()) {
            if (entity instanceof LivingEntity living && living.isAlive()
                    && (living.getCommandTags().contains(ownerTag)
                    || (living instanceof VexEntity && living.getCommandTags().contains(legacyVexTag)))) {
                result.add(living);
            }
        }
        return result;
    }

    private static void relocateOwnedStaffSummons(ServerPlayerEntity player, List<LivingEntity> summons) {
        Vec3d direction = player.getRotationVec(1.0F);
        List<StaffSummonCalculator.SummonPosition> positions =
                StaffSummonCalculator.ring(direction.x, direction.z, summons.size());
        for (int index = 0; index < summons.size(); index++) {
            LivingEntity summon = summons.get(index);
            if (summon.squaredDistanceTo(player) < 20.0D * 20.0D) continue;
            StaffSummonCalculator.SummonPosition offset = positions.get(index);
            summon.refreshPositionAndAngles(player.getX() + offset.x(), player.getY() + offset.y(),
                    player.getZ() + offset.z(), summon.getYaw(), summon.getPitch());
        }
    }

    private static void applyStraySummonMeleeEffect(LivingEntity attacker, LivingEntity target) {
        if (!attacker.getCommandTags().contains(StaffSummonCalculator.STRAY_SUMMON_TAG)) return;
        int meleeBonus = 0;
        for (int candidate = 1; candidate <= 10; candidate++) {
            if (attacker.getCommandTags().contains(StaffSummonCalculator.strayMeleeBonusTag(candidate))) {
                meleeBonus = candidate;
                break;
            }
        }
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,
                StaffSummonCalculator.strayMeleeSlownessDurationTicks(meleeBonus),
                0, false, true, true));
    }

    private static void processOwnedVexSummons(ServerPlayerEntity player) {
        if (!player.getCommandTags().contains("archaism:has_vex_summons")
                && !player.getCommandTags().contains("archaism:has_staff_summons")
                && !player.getCommandTags().contains("archaism:vex_temp_team")) return;
        List<VexEntity> vexes = getOwnedVexes(player);
        List<LivingEntity> summons = getOwnedStaffSummons(player);
        EvokerEntity controller = findOrCreateVexController(player, vexes);
        if (vexes.isEmpty() && controller != null) {
            controller.discard();
            controller = null;
        }
        if (summons.isEmpty()) {
            if (player.getCommandTags().contains("archaism:vex_temp_team")) {
                Scoreboard scoreboard = player.getServer().getScoreboard();
                Team team = scoreboard.getTeam(vexTeamName(player));
                if (team != null) {
                    scoreboard.removeScoreHolderFromTeam(player.getName().getString(), team);
                    scoreboard.removeTeam(team);
                }
                player.getCommandTags().remove("archaism:vex_temp_team");
            }
            player.getCommandTags().remove("archaism:has_vex_summons");
            player.getCommandTags().remove("archaism:has_staff_summons");
            return;
        }
        for (LivingEntity summon : summons) {
            addToVexTeam(player, summon);
            if (summon instanceof VexEntity vex) {
                if (controller != null && vex.getOwner() != controller) vex.setOwner(controller);
            }
            if (summon instanceof MobEntity mob) {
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
    private static void updateOwnedSummonTargeting(ServerPlayerEntity player, MobEntity mob,
            EvokerEntity controller) {
        LivingEntity attacker = player.getAttacker();
        int attackerTimestamp = player.getLastAttackedTime();
        String attackerTimestampTag = StaffSummonCalculator.ownerHurtByTimestampTag(attackerTimestamp);
        boolean attackerEventPending = !mob.getCommandTags().contains(attackerTimestampTag);
        boolean attackerTargetValid = isValidOwnedSummonTarget(player, mob, attacker, controller);

        LivingEntity attackedTarget = player.getAttacking();
        int targetTimestamp = player.getLastAttackTime();
        String targetTimestampTag = StaffSummonCalculator.ownerHurtTargetTimestampTag(targetTimestamp);
        boolean attackedTargetEventPending = !mob.getCommandTags().contains(targetTimestampTag);

        // A consumed priority-1 owner-hurt-by goal continues to hold the target while it remains alive.
        if (attacker != null && attacker.isAlive() && mob.getTarget() == attacker
                && mob.getCommandTags().contains(attackerTimestampTag)) return;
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
        if (!mob.getCommandTags().contains(StaffSummonCalculator.ANGELIC_VEX_SOURCE_TAG)) return;

        LivingEntity nearest = player.getServerWorld().getEntitiesByType(
                net.minecraft.util.TypeFilter.instanceOf(LivingEntity.class),
                mob.getBoundingBox().expand(70.0D),
                candidate -> candidate.isAlive() && candidate != mob && candidate != controller
                        && candidate.getType().getSpawnGroup() == SpawnGroup.MONSTER
                        && !candidate.isTeammate(player) && mob.canSee(candidate)
                        && StaffSummonCalculator.isWithinAngelicVexMonsterTargetRange(
                                mob.squaredDistanceTo(candidate)))
                .stream().min(java.util.Comparator.comparingDouble(
                        (LivingEntity candidate) -> mob.squaredDistanceTo(candidate))).orElse(null);
        if (nearest != null) mob.setTarget(nearest);
    }


    private static boolean isValidOwnedSummonTarget(ServerPlayerEntity player, MobEntity mob,
            LivingEntity target, EvokerEntity controller) {
        return target != null && target.isAlive() && target != player && target != mob && target != controller
                && !target.isTeammate(player)
                && StaffSummonCalculator.isWithinOwnerTargetRange(mob.squaredDistanceTo(target));
    }

    private static void replaceOwnedSummonTimestampTag(MobEntity mob, String prefix, String replacement) {
        for (String tag : new ArrayList<>(mob.getCommandTags())) {
            if (tag.startsWith(prefix)) mob.getCommandTags().remove(tag);
        }
        mob.addCommandTag(replacement);
    }


    /**
     * Bedrock owner-follow equivalent: start beyond 8 blocks, stop inside 4,
     * and let the mob's combat target take precedence over owner navigation.
     */
    private static void updateOwnedSummonFollow(ServerPlayerEntity player,
            net.minecraft.entity.mob.MobEntity mob) {
        boolean following = mob.getCommandTags().contains(StaffSummonCalculator.OWNER_FOLLOW_TAG);
        if (mob.getTarget() != null && mob.getTarget().isAlive()) {
            if (following) {
                mob.getNavigation().stop();
                mob.getCommandTags().remove(StaffSummonCalculator.OWNER_FOLLOW_TAG);
            }
            return;
        }

        double distanceSquared = mob.squaredDistanceTo(player);
        if (StaffSummonCalculator.shouldStopOwnerFollow(distanceSquared)) {
            if (following) {
                mob.getNavigation().stop();
                mob.getCommandTags().remove(StaffSummonCalculator.OWNER_FOLLOW_TAG);
            }
            return;
        }

        if ((StaffSummonCalculator.shouldStartOwnerFollow(distanceSquared) || following)
                && (!following || mob.getNavigation().isIdle())) {
            if (mob.getNavigation().startMovingTo(player, StaffSummonCalculator.OWNER_FOLLOW_SPEED)) {
                mob.addCommandTag(StaffSummonCalculator.OWNER_FOLLOW_TAG);
            }
        }
    }

    private static void summonVexes(ServerPlayerEntity player) {
        summonVexes(player, StaffSummonCalculator.VEX_BASE_COUNT, "arena:vex");
    }

    /** Uses source-specific summon identity so fallback attributes match the selected Bedrock entity. */
    private static void summonVexes(ServerPlayerEntity player, int baseCount, String sourceEntityId) {
        var world = player.getServerWorld();
        List<LivingEntity> existingSummons = getOwnedStaffSummons(player);
        relocateOwnedStaffSummons(player, existingSummons);
        List<VexEntity> existingVexes = getOwnedVexes(player);

        String mainHandId = Registries.ITEM.getId(player.getMainHandStack().getItem()).toString();
        String mainHandSource = AccessoryEffectService.resolveSourceIdentifier(
                AccessoryRuntimeData.ACCESSORIES, mainHandId);
        StaffSummonCalculator.Bonuses bonuses = StaffSummonCalculator.calculateBonuses(
                activeOwnerKeys(player), staffEquipmentSourceIds(player), mainHandSource);
        int count = StaffSummonCalculator.summonCount(baseCount, bonuses.summonCount(), existingSummons.size());
        if (count <= 0) return;

        EvokerEntity controller = findOrCreateVexController(player, existingVexes);
        if (controller == null) {
            controller = EntityType.EVOKER.create(world);
            if (controller == null) return;
            controller.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(),
                    player.getYaw(), player.getPitch());
            controller.setAiDisabled(true);
            controller.setInvisible(true);
            controller.setInvulnerable(true);
            controller.setSilent(true);
            controller.setNoGravity(true);
            controller.addCommandTag(vexControllerTag(player));
            world.spawnEntity(controller);
            addToVexTeam(player, controller);
        }

        Vec3d direction = player.getRotationVec(1.0F);
        List<StaffSummonCalculator.SummonPosition> positions =
                StaffSummonCalculator.ring(direction.x, direction.z, count);
        String ownerTag = vexOwnerTag(player);
        String staffOwnerTag = staffSummonOwnerTag(player);
        for (StaffSummonCalculator.SummonPosition offset : positions) {
            ArchaismVexEntity vex = new ArchaismVexEntity(world);
            vex.setIncomingDamageMultiplier(
                    StaffSummonCalculator.sourceSummonIncomingDamageMultiplier(sourceEntityId));
            if (vex == null) continue;
            vex.refreshPositionAndAngles(player.getX() + offset.x(), player.getY() + offset.y(),
                    player.getZ() + offset.z(), player.getYaw(), player.getPitch());
            vex.setOwner(controller);
            vex.addCommandTag(ownerTag);
            vex.addCommandTag(staffOwnerTag);
            vex.addCommandTag("archaism:staff_summon");
            vex.addCommandTag(StaffSummonCalculator.sourceEntityTag(sourceEntityId));
            var attack = vex.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
            if (attack != null) attack.setBaseValue(
                    StaffSummonCalculator.sourceSummonAttackDamage(sourceEntityId) + bonuses.meleeDamage());
            var movement = vex.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
            if (movement != null) movement.setBaseValue(
                    StaffSummonCalculator.sourceSummonMovementSpeed(sourceEntityId));
            var health = vex.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            if (health != null) {
                health.setBaseValue(StaffSummonCalculator.sourceSummonMaxHealth(sourceEntityId, bonuses.health()));
                vex.setHealth((float) health.getValue());
            }
            world.spawnEntity(vex);
            addToVexTeam(player, vex);
        }
        player.addCommandTag("archaism:has_vex_summons");
        player.addCommandTag("archaism:has_staff_summons");
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.POOF,
                player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.4D, 0.25D, 0.4D, 0.02D);
    }

    /** Starts the source 60-second mask charge after its seven-tick cast delay. */
    private static void activateStaffMaskCharge(ServerPlayerEntity player) {
        SourceDynamicPropertyStore state = dynamicStore(player);
        state.setNumber(StaffMaskChargeCalculator.EXPIRY_KEY,
                StaffMaskChargeCalculator.expiryTick(player.getWorld().getTime()));
        player.addCommandTag(StaffMaskChargeCalculator.ACTIVE_TAG);
        var world = player.getServerWorld();
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.POOF,
                player.getX(), player.getY() + 1.0D, player.getZ(), 10,
                0.25D, 0.2D, 0.25D, 0.02D);
        processStaffMaskCharge(player);
    }

    /** Expires the source tag and reconciles both combat modifiers every server tick. */
    private static void processStaffMaskCharge(ServerPlayerEntity player) {
        SourceDynamicPropertyStore state = dynamicStore(player);
        boolean active = player.getCommandTags().contains(StaffMaskChargeCalculator.ACTIVE_TAG);
        double expiresAt = state.getNumber(StaffMaskChargeCalculator.EXPIRY_KEY, 0.0D);
        if (active && !StaffMaskChargeCalculator.isActive(player.getWorld().getTime(), expiresAt)) {
            player.removeCommandTag(StaffMaskChargeCalculator.ACTIVE_TAG);
            state.setNumber(StaffMaskChargeCalculator.EXPIRY_KEY, 0.0D);
            active = false;
        } else if (!active && expiresAt != 0.0D) {
            state.setNumber(StaffMaskChargeCalculator.EXPIRY_KEY, 0.0D);
        }
        applyMaskChargeModifiers(player, active);
    }

    private static void applyMaskChargeModifiers(ServerPlayerEntity player, boolean active) {
        applyMaskChargeModifier(player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE),
                Identifier.of("archaism_trinkets", "mask_charge_attack_damage"),
                StaffMaskChargeCalculator.OUTGOING_DAMAGE_BONUS,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, active);
        applyMaskChargeModifier(player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_KNOCKBACK),
                Identifier.of("archaism_trinkets", "mask_charge_attack_knockback"),
                StaffMaskChargeCalculator.ATTACK_KNOCKBACK_BONUS,
                EntityAttributeModifier.Operation.ADD_VALUE, active);
    }

    private static void applyMaskChargeModifier(EntityAttributeInstance instance, Identifier id, double amount,
            EntityAttributeModifier.Operation operation, boolean active) {
        if (instance == null) return;
        if (!active) {
            instance.removeModifier(id);
            return;
        }
        if (instance.getModifier(id) == null) {
            instance.addTemporaryModifier(new EntityAttributeModifier(id, amount, operation));
        }
    }

    /** Starts the 600-tick Infernal Charge after the source seven-tick cast delay. */
    private static void activateStaffInfernalCharge(ServerPlayerEntity player) {
        long now = player.getWorld().getTime();
        dynamicStore(player).setNumber(INFERNAL_CHARGE_NEXT_DAMAGE_KEY,
                dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator.firstDamageTick(now));
        dynamicStore(player).setNumber(INFERNAL_CHARGE_UNTIL_KEY,
                dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator.expiryTick(now));
        player.addCommandTag(INFERNAL_CHARGE_TAG);
        var world = player.getServerWorld();
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.FLAME,
                player.getX(), player.getY() + 1.0D, player.getZ(), 16, 0.55D, 0.45D, 0.55D, 0.025D);
    }

    /** One server tick of the source aura. Spatially queries only the caster's five-block region. */
    private static void processStaffInfernalCharge(ServerPlayerEntity player) {
        if (!player.getCommandTags().contains(INFERNAL_CHARGE_TAG)) return;
        SourceDynamicPropertyStore state = dynamicStore(player);
        long now = player.getWorld().getTime();
        double expiresAt = state.getNumber(INFERNAL_CHARGE_UNTIL_KEY, 0.0D);
        if (!Double.isFinite(expiresAt) || expiresAt <= now) {
            player.removeCommandTag(INFERNAL_CHARGE_TAG);
            state.setNumber(INFERNAL_CHARGE_UNTIL_KEY, 0.0D);
            state.setNumber(INFERNAL_CHARGE_NEXT_DAMAGE_KEY, 0.0D);
            return;
        }
        player.removeStatusEffect(StatusEffects.FIRE_RESISTANCE);
        player.removeStatusEffect(StatusEffects.RESISTANCE);
        long nextDamageTick = (long) state.getNumber(INFERNAL_CHARGE_NEXT_DAMAGE_KEY, 0.0D);
        if (now < nextDamageTick) return;
        state.setNumber(INFERNAL_CHARGE_NEXT_DAMAGE_KEY,
                dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator.nextDamageTick(now));
        if (player.getCommandTags().contains("arena:cursed_active")) return;
        var world = player.getServerWorld();
        var fireType = world.getRegistryManager().get(net.minecraft.registry.RegistryKeys.DAMAGE_TYPE)
                .entryOf(net.minecraft.entity.damage.DamageTypes.ON_FIRE);
        var fireDamage = new net.minecraft.entity.damage.DamageSource(fireType, player, player);
        for (net.minecraft.entity.Entity target : world.getOtherEntities(
                player, player.getBoundingBox().expand(
                        dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator.MAXIMUM_RADIUS))) {
            if (target instanceof net.minecraft.entity.ItemEntity
                    || target instanceof net.minecraft.entity.ExperienceOrbEntity) continue;
            if (target instanceof TameableEntity tameable && tameable.isTamed()) continue;
            if (target instanceof net.minecraft.entity.passive.AbstractHorseEntity horse && horse.isTame()) continue;
            if (!dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator
                    .isTargetInRange(target.squaredDistanceTo(player))) continue;
            target.setOnFireFor(5);
            target.damage(fireDamage,
                    dev.apotheotic.archaism.common.combat.StaffInfernalChargeCalculator.DAMAGE_PER_TICK);
            world.spawnParticles(net.minecraft.particle.ParticleTypes.FLAME,
                    target.getX(), target.getY() + 0.8D, target.getZ(), 2,
                    0.12D, 0.18D, 0.12D, 0.01D);
        }
    }

    /** Mode 25: Bedrock selfResist is Resistance III for 200 ticks, duration-engine only. */
    private static void executeStaffSelfResistance(ServerPlayerEntity player) {
        int duration = dev.apotheotic.archaism.common.combat.StaffSelfResistanceCalculator
                .durationTicks(activeOwnerKeys(player));
        var world = player.getServerWorld();
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.POOF,
                player.getX(), player.getY() - 0.7D, player.getZ(),
                8, 0.2D, 0.12D, 0.2D, 0.015D);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, duration,
                dev.apotheotic.archaism.common.combat.StaffSelfResistanceCalculator.BASE_AMPLIFIER));
    }

    /** Source mode7: spawn four-plus owned skeleton fallbacks on the source radial formation. */
    private static void summonStaffSkeletons(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        List<LivingEntity> existingSummons = getOwnedStaffSummons(player);
        relocateOwnedStaffSummons(player, existingSummons);
        String mainHandId = Registries.ITEM.getId(player.getMainHandStack().getItem()).toString();
        String mainHandSource = AccessoryEffectService.resolveSourceIdentifier(
                AccessoryRuntimeData.ACCESSORIES, mainHandId);
        StaffSummonCalculator.Bonuses bonuses = StaffSummonCalculator.calculateBonuses(
                activeOwnerKeys(player), staffEquipmentSourceIds(player), mainHandSource);
        int count = StaffSummonCalculator.summonCount(
                StaffSkeletonSummonCalculator.BASE_COUNT, bonuses.summonCount(), existingSummons.size());
        if (count <= 0) return;

        StaffSkeletonSummonCalculator.SourceVariant variant = StaffSkeletonSummonCalculator.resolveVariant(
                world.getRegistryKey().getValue().toString(), world.getTimeOfDay());
        net.minecraft.entity.EntityType<? extends net.minecraft.entity.mob.MobEntity> type =
                switch (variant) {
                    case STRAY -> net.minecraft.entity.EntityType.STRAY;
                    case SKELETON_PIGLIN -> net.minecraft.entity.EntityType.PIGLIN;
                    case SKELETON, PARCHED -> net.minecraft.entity.EntityType.SKELETON;
                };
        Vec3d direction = player.getRotationVec(1.0F);
        List<StaffSummonCalculator.SummonPosition> positions =
                StaffSummonCalculator.ring(direction.x, direction.z, count);
        String ownerTag = staffSummonOwnerTag(player);
        int spawned = 0;
        for (StaffSummonCalculator.SummonPosition offset : positions) {
            double x = player.getX() + offset.x();
            double y = player.getY() + offset.y();
            double z = player.getZ() + offset.z();
            var ground = world.raycast(new net.minecraft.world.RaycastContext(
                    new Vec3d(x, y + 1.0D, z),
                    new Vec3d(x, world.getBottomY() - 1.0D, z),
                    net.minecraft.world.RaycastContext.ShapeType.OUTLINE,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
            if (ground.getType() == net.minecraft.util.hit.HitResult.Type.MISS) continue;
            net.minecraft.entity.mob.MobEntity summon;
            if (variant == StaffSkeletonSummonCalculator.SourceVariant.PARCHED) {
                summon = new ArchaismParchedSkeleton(world);
                summon.addCommandTag("archaism:parched_summon");
                var parchedMovement = summon.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (parchedMovement != null) parchedMovement.setBaseValue(StaffSkeletonSummonCalculator.PARCHED_MOVEMENT_SPEED);
            } else if (variant == StaffSkeletonSummonCalculator.SourceVariant.STRAY) {
                summon = new ArchaismStray(world);
            } else if (variant == StaffSkeletonSummonCalculator.SourceVariant.SKELETON) {
                summon = new ArchaismSkeleton(world);
            } else {
                summon = type.create(world);
            }
            if (summon == null) continue;
            summon.refreshPositionAndAngles(x, y, z, player.getYaw(), player.getPitch());
            summon.addCommandTag(ownerTag);
            summon.addCommandTag("archaism:staff_summon");
            summon.addCommandTag(StaffSummonCalculator.sourceEntityTag(
                    StaffSkeletonSummonCalculator.sourceEntityId(variant)));
            if (variant == StaffSkeletonSummonCalculator.SourceVariant.STRAY) {
                summon.addCommandTag(StaffSummonCalculator.STRAY_SUMMON_TAG);
                summon.addCommandTag(StaffSummonCalculator.strayMeleeBonusTag(bonuses.meleeDamage()));
            }
            int rangedInterval = StaffSkeletonSummonCalculator.rangedAttackIntervalTicks(
                    variant, bonuses.rangedAttackBonus());
            double rangedRadius = StaffSkeletonSummonCalculator.rangedAttackRadius(
                    variant, bonuses.rangedAttackBonus());
            if (summon instanceof ArchaismParchedSkeleton parched) {
                parched.configureRangedGoal(rangedInterval, rangedRadius);
            } else if (summon instanceof ArchaismSkeleton skeleton) {
                skeleton.configureRangedGoal(rangedInterval, rangedRadius);
            } else if (summon instanceof ArchaismStray stray) {
                stray.configureRangedGoal(rangedInterval, rangedRadius);
            }
            if (variant == StaffSkeletonSummonCalculator.SourceVariant.SKELETON_PIGLIN) {
                StaffPiglinSummonCalculator.CombatStyle style = StaffPiglinSummonCalculator.resolveSpawnStyle(player.getRandom().nextBoolean());
                if (style == StaffPiglinSummonCalculator.CombatStyle.RANGED) {
                    summon.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND,
                            new net.minecraft.item.ItemStack(net.minecraft.item.Items.CROSSBOW));
                    summon.equipStack(net.minecraft.entity.EquipmentSlot.OFFHAND,
                            new net.minecraft.item.ItemStack(net.minecraft.item.Items.ARROW));
                    summon.addCommandTag("archaism:piglin_ranged");
                    summon.addCommandTag(
                            StaffPiglinSummonCalculator.rangedBonusTag(bonuses.rangedAttackBonus()));
                    var movement = summon.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
                    if (movement != null) {
                        movement.setBaseValue(StaffPiglinSummonCalculator.BASE_MOVEMENT_SPEED
                                * StaffPiglinSummonCalculator.rangedSpeedMultiplier(bonuses.rangedAttackBonus()));
                    }
                } else {
                    summon.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND,
                            new net.minecraft.item.ItemStack(net.minecraft.item.Items.GOLDEN_SWORD));
                    summon.addCommandTag("archaism:piglin_melee");
                }
            }
            summon.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,
                    StaffSkeletonSummonCalculator.INITIAL_SLOWNESS_TICKS,
                    StaffSkeletonSummonCalculator.INITIAL_SLOWNESS_AMPLIFIER, false, false, false));
            var attack = summon.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
            if (attack != null && (variant != StaffSkeletonSummonCalculator.SourceVariant.SKELETON_PIGLIN
                    || summon.getCommandTags().contains("archaism:piglin_melee"))) {
                double baseAttack = StaffSummonCalculator.sourceSummonAttackDamage(
                        StaffSkeletonSummonCalculator.sourceEntityId(variant));
                attack.setBaseValue(baseAttack + bonuses.meleeDamage());
            }
            var health = summon.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            if (health != null) {
                health.setBaseValue(StaffSummonCalculator.sourceSummonMaxHealth(
                        StaffSkeletonSummonCalculator.sourceEntityId(variant), bonuses.health()));
                summon.setHealth((float) health.getValue());
            }
            if (world.spawnEntity(summon)) {
                addToVexTeam(player, summon);
                spawned++;
            }
        }
        if (spawned > 0) {
            player.addCommandTag("archaism:has_staff_summons");
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                    net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
            world.spawnParticles(net.minecraft.particle.ParticleTypes.POOF,
                    player.getX(), player.getY() + 1.0D, player.getZ(), 12,
                    0.4D, 0.25D, 0.4D, 0.02D);
        }
    }

    /** Source custom Calamity entity is unavailable; use a native Wither Skeleton fallback with shared ownership/cap. */
    private static void summonCalamitySkeletons(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        List<LivingEntity> existingSummons = getOwnedStaffSummons(player);
        relocateOwnedStaffSummons(player, existingSummons);
        String mainHandId = Registries.ITEM.getId(player.getMainHandStack().getItem()).toString();
        String mainHandSource = AccessoryEffectService.resolveSourceIdentifier(
                AccessoryRuntimeData.ACCESSORIES, mainHandId);
        StaffSummonCalculator.Bonuses bonuses = StaffSummonCalculator.calculateBonuses(
                activeOwnerKeys(player), staffEquipmentSourceIds(player), mainHandSource);
        int count = StaffSummonCalculator.summonCount(2, bonuses.summonCount(), existingSummons.size());
        if (count <= 0) return;

        Vec3d direction = player.getRotationVec(1.0F);
        List<StaffSummonCalculator.SummonPosition> positions =
                StaffSummonCalculator.ring(direction.x, direction.z, count);
        String ownerTag = staffSummonOwnerTag(player);
        for (StaffSummonCalculator.SummonPosition offset : positions) {
            var knight = new ArchaismCalamityWitherSkeleton(world);
            if (knight == null) continue;
            knight.refreshPositionAndAngles(player.getX() + offset.x(), player.getY() + offset.y(),
                    player.getZ() + offset.z(), player.getYaw(), player.getPitch());
            knight.addCommandTag(ownerTag);
            knight.addCommandTag(StaffSummonCalculator.CALAMITY_KNIGHT_TAG);
            knight.addCommandTag("archaism:staff_summon");
            knight.addCommandTag(StaffSummonCalculator.sourceEntityTag("arena:calamity_wither_skeleton"));
            var attack = knight.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
            if (attack != null) attack.setBaseValue(StaffSummonCalculator.sourceSummonAttackDamage("arena:calamity_wither_skeleton") + bonuses.meleeDamage());
            var movement = knight.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
            if (movement != null) movement.setBaseValue(
                    StaffSummonCalculator.sourceSummonMovementSpeed("arena:calamity_wither_skeleton"));
            var health = knight.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            if (health != null) {
                health.setBaseValue(StaffSummonCalculator.sourceSummonMaxHealth(
                        "arena:calamity_wither_skeleton", bonuses.health()));
                knight.setHealth((float) health.getValue());
            }
            world.spawnEntity(knight);
            addToVexTeam(player, knight);
        }
        player.addCommandTag("archaism:has_staff_summons");
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.POOF,
                player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.4D, 0.25D, 0.4D, 0.02D);
    }

    /** Fires the source Hydra projectile with source motion and explosion behavior. */
    private static void spawnStaffFireball(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        Vec3d direction = player.getRotationVec(1.0F);
        HydraFireballEntity fireball = new HydraFireballEntity(world, player, direction);
        world.spawnEntity(fireball);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
        Vec3d origin = player.getCameraPosVec(1.0F);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.FLAME,
                origin.x, origin.y, origin.z, 8, 0.18D, 0.18D, 0.18D, 0.01D);
    }

    /** Performs the source 25-to-1 forward scan after its cast delay. */
    private static void teleportStaffForward(ServerPlayerEntity player) {
        if (player.isRemoved() || !player.isAlive()) return;
        var world = player.getServerWorld();
        Vec3d direction = player.getRotationVec(1.0F);
        for (StaffTeleportCalculator.Candidate candidate : StaffTeleportCalculator.forwardCandidates(
                player.getX(), player.getY(), player.getZ(), direction.x, direction.z)) {
            BlockPos target = new BlockPos(candidate.blockX(), candidate.blockY(), candidate.blockZ());
            BlockPos below = target.down();
            if (!world.isInBuildLimit(target) || !world.isInBuildLimit(target.up())
                    || !world.isInBuildLimit(below)
                    || !world.isChunkLoaded(target.getX() >> 4, target.getZ() >> 4)) continue;
            if (!world.getBlockState(target).isAir() || world.getBlockState(below).isAir()) continue;

            double destinationX = candidate.destinationX();
            double destinationY = candidate.destinationY();
            double destinationZ = candidate.destinationZ();
            var destinationBox = player.getBoundingBox().offset(
                    destinationX - player.getX(),
                    destinationY - player.getY(),
                    destinationZ - player.getZ());
            if (!world.isSpaceEmpty(player, destinationBox)) continue;

            player.teleport(world, destinationX, destinationY, destinationZ, player.getYaw(), player.getPitch());
            StaffAbilityScheduler.scheduleTeleportArrivalFeedback(player.getUuid(), world.getTime() + 10L);
            return;
        }
    }

    /** Vanilla substitute for the missing Bedrock Apollo arrival particle. */
    private static void playStaffTeleportArrivalFeedback(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_ENDERMAN_TELEPORT,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.PORTAL,
                player.getX(), player.getY() + player.getHeight() * 0.5D, player.getZ(),
                24, 0.35D, 0.45D, 0.35D, 0.2D);
    }

    private static boolean captureStaffSpawnTarget(ServerPlayerEntity player) {
        BlockPos spawn = player.getSpawnPointPosition();
        if (spawn == null) return false;
        StaffTeleportState.recordSpawn(dynamicStore(player), spawn.getX() + 0.5D, spawn.getY() + 1.0D,
                spawn.getZ() + 0.5D, player.getSpawnPointDimension().getValue().toString(),
                player.getCommandTags(), player::addCommandTag, player::removeCommandTag);
        return true;
    }

    private static void teleportStaffToStoredPosition(ServerPlayerEntity player, boolean spawnPoint) {
        SourceDynamicPropertyStore store = dynamicStore(player);
        StaffTeleportState.Position destination = spawnPoint
                ? StaffTeleportState.spawn(store, player.getCommandTags())
                : StaffTeleportState.death(store, player.getCommandTags());
        if (destination == null) {
            if (!spawnPoint) StaffAbilityScheduler.scheduleTeleportArrivalFeedback(
                    player.getUuid(), player.getServerWorld().getTime() + 20L);
            else playStaffTeleportFailure(player);
            return;
        }
        Identifier id = Identifier.tryParse(destination.dimension());
        if (id == null) { playStaffTeleportFailure(player); return; }
        var target = player.getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD, id));
        if (target == null) { playStaffTeleportFailure(player); return; }
        BlockPos block = BlockPos.ofFloored(destination.x(), destination.y(), destination.z());
        if (!target.isInBuildLimit(block) || !target.getWorldBorder().contains(block)) {
            playStaffTeleportFailure(player); return;
        }
        target.getChunkManager().getChunk(block.getX() >> 4, block.getZ() >> 4, ChunkStatus.FULL, true);
        var box = player.getBoundingBox().offset(destination.x() - player.getX(),
                destination.y() - player.getY(), destination.z() - player.getZ());
        if (!target.isSpaceEmpty(player, box)) { playStaffTeleportFailure(player); return; }
        player.teleport(target, destination.x(), destination.y(), destination.z(), player.getYaw(), player.getPitch());
        if (spawnPoint) StaffTeleportState.clearSpawn(store, player.getCommandTags(), player::removeCommandTag);
        else StaffTeleportState.clearDeath(store, player.getCommandTags(), player::removeCommandTag);
        StaffAbilityScheduler.scheduleTeleportArrivalFeedback(player.getUuid(), target.getTime() + 20L);
    }

    private static void playStaffTeleportFailure(ServerPlayerEntity player) {
        player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_BASS,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
    }

    private static List<LivingEntity> staffAuraTargets(ServerPlayerEntity player) {
        Box bounds = player.getBoundingBox().expand(
                dev.apotheotic.archaism.common.combat.StaffAuraCalculator.MAXIMUM_AURA_DISTANCE);
        return player.getWorld().getEntitiesByClass(LivingEntity.class, bounds,
                target -> target != player
                        && !(target instanceof net.minecraft.entity.decoration.ArmorStandEntity)
                        && dev.apotheotic.archaism.common.combat.StaffAuraCalculator
                                .isWithinAura(target.squaredDistanceTo(player)));
    }

    private static boolean isStaffTargetTamed(LivingEntity target) {
        return (target instanceof net.minecraft.entity.passive.TameableEntity tameable && tameable.isTamed())
                || (target instanceof net.minecraft.entity.passive.AbstractHorseEntity horse && horse.isTame());
    }

    /** Mode 18: grants Regeneration to the aura and adds source magic damage to undead. */
    private static void executeStaffSacredAura(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        List<LivingEntity> targets = staffAuraTargets(player);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.POOF,
                player.getX(), player.getY() + 0.1D, player.getZ(), 14, 0.45D, 0.25D, 0.45D, 0.025D);
        for (LivingEntity target : targets) {
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,
                    dev.apotheotic.archaism.common.combat.StaffAuraCalculator.SACRED_AURA_REGENERATION_DURATION_TICKS,
                    dev.apotheotic.archaism.common.combat.StaffAuraCalculator.SACRED_AURA_REGENERATION_AMPLIFIER));
            if (target.getType().isIn(net.minecraft.registry.tag.EntityTypeTags.UNDEAD)) {
                target.damage(player.getDamageSources().magic(),
                        dev.apotheotic.archaism.common.combat.StaffAuraCalculator.SACRED_AURA_UNDEAD_DAMAGE);
                world.spawnParticles(net.minecraft.particle.ParticleTypes.CRIT,
                        target.getX(), target.getY() + 1.0D, target.getZ(), 5, 0.15D, 0.25D, 0.15D, 0.02D);
            }
        }
    }

    private static void executeStaffLifesteal(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        List<LivingEntity> targets = staffAuraTargets(player);
        float initialHealth = player.getHealth();
        float maximumHealth = player.getMaxHealth();
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.POOF,
                player.getX(), player.getY() + 0.1D, player.getZ(), 14, 0.45D, 0.25D, 0.45D, 0.025D);

        int eligibleTargets = 0;
        for (LivingEntity target : targets) {
            if (isStaffTargetTamed(target)) continue;
            target.damage(player.getDamageSources().magic(),
                    dev.apotheotic.archaism.common.combat.StaffAuraCalculator.LIFESTEAL_DAMAGE);
            world.spawnParticles(net.minecraft.particle.ParticleTypes.CRIT,
                    target.getX(), target.getY() + 1.0D, target.getZ(), 5, 0.15D, 0.25D, 0.15D, 0.02D);
            eligibleTargets++;
        }
        player.heal(dev.apotheotic.archaism.common.combat.StaffAuraCalculator
                .calculateHealingAmount(initialHealth, maximumHealth, eligibleTargets));
    }

    private static void executeStaffAreaFangs(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        List<LivingEntity> targets = staffAuraTargets(player);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.POOF,
                player.getX(), player.getY() + 0.1D, player.getZ(), 14, 0.45D, 0.25D, 0.45D, 0.025D);

        for (LivingEntity target : targets) {
            if (isStaffTargetTamed(target)) continue;
            double x = target.getX();
            double z = target.getZ();
            double rayStartY = dev.apotheotic.archaism.common.combat.StaffAuraCalculator
                    .fangRayStartY(target.getY());
            var hit = world.raycast(new net.minecraft.world.RaycastContext(
                    new Vec3d(x, rayStartY, z),
                    new Vec3d(x, world.getBottomY() - 1.0D, z),
                    net.minecraft.world.RaycastContext.ShapeType.OUTLINE,
                    net.minecraft.world.RaycastContext.FluidHandling.NONE, player));
            if (hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS) continue;
            double fangX = Math.floor(hit.getPos().x) + 0.5D;
            double fangZ = Math.floor(hit.getPos().z) + 0.5D;
            var fang = new net.minecraft.entity.mob.EvokerFangsEntity(
                    world, fangX, hit.getPos().y, fangZ, 0.0F, 0, player);
            world.spawnEntity(fang);
        }
    }

    private static double staffLightningDistanceSquared(double ax, double ay, double az, double bx, double by, double bz) {
        double dx = ax - bx;
        double dy = ay - by;
        double dz = az - bz;
        return dx * dx + dy * dy + dz * dz;
    }

    private static List<LivingEntity> findStaffLightningTargets(
            ServerPlayerEntity player, double x, double y, double z, double range, List<UUID> visited) {
        Box bounds = new Box(x - range, y - range, z - range, x + range, y + range, z + range);
        return player.getServerWorld().getEntitiesByClass(LivingEntity.class, bounds,
                target -> target != player && target.isAlive()
                        && !(target instanceof net.minecraft.entity.decoration.ArmorStandEntity)
                        && !visited.contains(target.getUuid())
                        && dev.apotheotic.archaism.common.combat.StaffLightningCalculator.isWithinRange(
                                staffLightningDistanceSquared(target.getX(), target.getY(), target.getZ(), x, y, z), range));
    }

    private static void startStaffThunderbolt(ServerPlayerEntity player, int sourceModeId) {
        var world = player.getServerWorld();
        int level = sourceModeId == 20 ? 3 : 1;
        var parameters = dev.apotheotic.archaism.common.combat.StaffLightningCalculator.initial(
                level, StaffAbilityCalculator.calculateAmplifierBonus(activeOwnerKeys(player)));
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ITEM_TRIDENT_THUNDER,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, (float) parameters.pitch());
        world.spawnParticles(net.minecraft.particle.ParticleTypes.ELECTRIC_SPARK,
                player.getX(), player.getY() + 1.0D, player.getZ(), 10, 0.35D, 0.35D, 0.35D, 0.04D);

        List<UUID> visited = List.of(player.getUuid());
        List<LivingEntity> targets = findStaffLightningTargets(
                player, player.getX(), player.getY(), player.getZ(), parameters.range(), visited);
        if (targets.isEmpty()) return;
        LivingEntity first = targets.get(0);
        dev.apotheotic.archaism.common.combat.StaffLightningChainScheduler.scheduleSegment(
                player.getUuid(), world.getTime(), world.getRegistryKey().getValue().toString(), first.getUuid(),
                player.getX(), player.getY(), player.getZ(), first.getX(), first.getY(), first.getZ(),
                parameters.damage(), parameters.range(), parameters.pitch(), visited);
    }

    private static void processPendingStaffLightning(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        String dimensionId = world.getRegistryKey().getValue().toString();
        for (var task : dev.apotheotic.archaism.common.combat.StaffLightningChainScheduler.drainDue(
                player.getUuid(), world.getTime(), dimensionId)) {
            if (task.type() == dev.apotheotic.archaism.common.combat.StaffLightningChainScheduler.TaskType.TRAIL_PARTICLE) {
                world.spawnParticles(net.minecraft.particle.ParticleTypes.ELECTRIC_SPARK,
                        task.x(), task.y(), task.z(), 2, 0.0D, 0.0D, 0.0D, 0.01D);
                continue;
            }
            net.minecraft.entity.Entity entity = world.getEntity(task.targetId());
            if (!(entity instanceof LivingEntity target) || !target.isAlive()) continue;
            target.damage(player.getDamageSources().magic(), (float) task.damage());
            world.playSound(null, task.x(), task.y(), task.z(),
                    net.minecraft.sound.SoundEvents.ITEM_TRIDENT_THUNDER,
                    net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, (float) task.pitch());
            world.spawnParticles(net.minecraft.particle.ParticleTypes.ELECTRIC_SPARK,
                    task.x(), task.y() + 1.0D, task.z(), 12, 0.3D, 0.3D, 0.3D, 0.05D);

            var next = dev.apotheotic.archaism.common.combat.StaffLightningCalculator.next(
                    new dev.apotheotic.archaism.common.combat.StaffLightningCalculator.Parameters(
                            task.damage(), task.range(), task.pitch()));
            if (!dev.apotheotic.archaism.common.combat.StaffLightningCalculator.shouldContinue(next.damage())) continue;
            List<UUID> visited = new ArrayList<>(task.visited());
            if (!visited.contains(target.getUuid())) visited.add(target.getUuid());
            List<LivingEntity> candidates = findStaffLightningTargets(
                    player, task.x(), task.y(), task.z(), next.range(), visited);
            if (candidates.isEmpty()) continue;
            LivingEntity nextTarget = candidates.get(0);
            dev.apotheotic.archaism.common.combat.StaffLightningChainScheduler.scheduleSegment(
                    player.getUuid(), world.getTime(), dimensionId, nextTarget.getUuid(),
                    task.x(), task.y(), task.z(), nextTarget.getX(), nextTarget.getY(), nextTarget.getZ(),
                    next.damage(), next.range(), next.pitch(), visited);
        }
    }

    private static void playStaffSupersonicCharge(ServerPlayerEntity player) {
        player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sound.SoundEvents.ENTITY_WARDEN_SONIC_CHARGE,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.5F, 2.5F);
    }

    private static void executeStaffSupersonic(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        double originX = player.getX();
        double originY = player.getY();
        double originZ = player.getZ();
        Set<String> owners = activeOwnerKeys(player);
        int amplifierBonus = StaffAbilityCalculator.calculateAmplifierBonus(owners);
        var parameters = StaffAbilityCalculator.calculateEffectParameters(
                StaffAbilityCalculator.modeBySourceId(21), owners);
        double radius = dev.apotheotic.archaism.common.combat.StaffSupersonicCalculator.MAXIMUM_TARGET_DISTANCE;
        Box bounds = new Box(originX - radius, originY - radius, originZ - radius,
                originX + radius, originY + radius, originZ + radius);
        List<LivingEntity> targets = world.getEntitiesByClass(LivingEntity.class, bounds,
                target -> target != player
                        && !(target instanceof net.minecraft.entity.decoration.ArmorStandEntity)
                        && dev.apotheotic.archaism.common.combat.StaffSupersonicCalculator.isWithinAura(
                                staffLightningDistanceSquared(target.getX(), target.getY(), target.getZ(),
                                        originX, originY, originZ)));
        world.playSound(null, originX, originY, originZ,
                net.minecraft.sound.SoundEvents.ENTITY_GENERIC_EXPLODE,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.5F, 2.3F);
        world.playSound(null, originX, originY, originZ,
                net.minecraft.sound.SoundEvents.ENTITY_WARDEN_SONIC_BOOM,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.5F, 1.0F);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.SONIC_BOOM,
                originX, originY + 1.0D, originZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        world.spawnParticles(net.minecraft.particle.ParticleTypes.CLOUD,
                originX, originY + 0.5D, originZ, 24, 1.1D, 0.35D, 1.1D, 0.08D);
        for (LivingEntity target : targets) {
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,
                    parameters.durationTicks(), parameters.amplifier()));
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS,
                    parameters.durationTicks(), parameters.amplifier()));
            target.damage(player.getDamageSources().magic(),
                    dev.apotheotic.archaism.common.combat.StaffSupersonicCalculator.MAGIC_DAMAGE);
            var knockback = dev.apotheotic.archaism.common.combat.StaffSupersonicCalculator.calculateKnockback(
                    target.getX() - originX, target.getZ() - originZ, amplifierBonus);
            target.addVelocity(knockback.directionX() * knockback.strength(),
                    knockback.verticalStrength(), knockback.directionZ() * knockback.strength());
            target.velocityModified = true;
        }
    }

    private static void executeStaffMode(ServerPlayerEntity player, StaffAbilityCalculator.Mode mode) {
        if (player.isRemoved() || !player.isAlive()) return;
        if (mode.kind() == StaffAbilityCalculator.Kind.SELF_HEAL) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.INSTANT_HEALTH, 1, 1));
            return;
        }
        if (mode.kind() == StaffAbilityCalculator.Kind.DASH) {
            Vec3d direction = player.getRotationVec(1.0F);
            double strength = StaffAbilityCalculator.calculateDashStrength(activeOwnerKeys(player));
            player.addVelocity(direction.x * strength, 0.5D, direction.z * strength);
            player.velocityModified = true;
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
            player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sound.SoundEvents.ENTITY_EVOKER_CAST_SPELL,
                    net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
            player.getServerWorld().spawnParticles(net.minecraft.particle.ParticleTypes.POOF,
                    player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.45D, 0.25D, 0.45D, 0.02D);
            player.getServerWorld().spawnParticles(net.minecraft.particle.ParticleTypes.CLOUD,
                    player.getX(), player.getY() + 1.2D, player.getZ(), 18, 0.55D, 0.25D, 0.55D, 0.04D);
            var bounds = player.getBoundingBox().expand(StaffAbilityCalculator.WIND_KNOCKBACK_RADIUS);
            for (net.minecraft.entity.Entity target : player.getWorld().getOtherEntities(player, bounds,
                    entity -> !(entity instanceof net.minecraft.entity.ItemEntity)
                            && !(entity instanceof net.minecraft.entity.ExperienceOrbEntity))) {
                double distanceSquared = target.squaredDistanceTo(player);
                if (distanceSquared < 1.0D
                        || distanceSquared > StaffAbilityCalculator.WIND_KNOCKBACK_RADIUS
                                * StaffAbilityCalculator.WIND_KNOCKBACK_RADIUS) continue;
                double dx = target.getX() - player.getX();
                double dz = target.getZ() - player.getZ();
                double horizontalDistance = Math.hypot(dx, dz);
                double strength = StaffAbilityCalculator.calculateWindKnockbackStrength(horizontalDistance);
                target.addVelocity(horizontalDistance < 1.0E-7D ? 0.0D : dx / horizontalDistance * strength,
                        StaffAbilityCalculator.WIND_KNOCKBACK_VERTICAL_STRENGTH,
                        horizontalDistance < 1.0E-7D ? 0.0D : dz / horizontalDistance * strength);
            }
            return;
        }

        StaffAbilityCalculator.EffectParameters parameters =
                StaffAbilityCalculator.calculateEffectParameters(mode, activeOwnerKeys(player));
        Identifier effectId = Identifier.tryParse(parameters.effectId());
        if (effectId == null) return;
        StatusEffect effect = Registries.STATUS_EFFECT.get(effectId);
        if (effect == null || parameters.durationTicks() <= 0) return;
        RegistryEntry<StatusEffect> effectEntry = Registries.STATUS_EFFECT.getEntry(effect);

        Box searchBox = player.getBoundingBox().expand(7.0D);
        for (LivingEntity target : player.getWorld().getEntitiesByClass(
                LivingEntity.class, searchBox, entity -> entity != player
                        && entity.squaredDistanceTo(player) >= 1.0D
                        && entity.squaredDistanceTo(player) <= 49.0D)) {
            boolean eligible = mode.targetGroup() == StaffAbilityCalculator.TargetGroup.MONSTERS
                    ? target.getType().getSpawnGroup() == SpawnGroup.MONSTER
                    : target instanceof ServerPlayerEntity
                            || target instanceof TameableEntity tameable && tameable.isTamed()
                            || target instanceof IronGolemEntity;
            if (!eligible) continue;
            target.addStatusEffect(new StatusEffectInstance(
                    effectEntry, parameters.durationTicks(), parameters.amplifier(), false, true, true));
        }
    }

    /** Validates and executes a dash entirely on the logical server. */
    private static void performDash(ServerPlayerEntity player) {
        if ( player.isRemoved() || !player.isAlive()) return;
        Vec3d velocity = player.getVelocity();
        SourceDynamicPropertyStore movementState = dynamicStore(player);
        int usedDashes = Math.max(0, movementState.getInt(DASH_USES_KEY, 0));
        long currentTick = player.getWorld().getTime();
        if (currentTick <= (long) movementState.getNumber(DASH_LAST_TICK_KEY, -1.0D)) return;
        boolean falling = !player.isOnGround() && velocity.y < -0.08D;
        boolean cursed = player.getCommandTags().contains("arena:cursed_active");
        DashImpulseCalculator.Result dash = DashImpulseCalculator.resolve(
                activeOwnerKeys(player), usedDashes, falling, cursed,
                velocity.x, velocity.z);
        if (!dash.allowed()) return;
        player.addVelocity(dash.impulseX(), dash.impulseY(), dash.impulseZ());
        player.velocityModified = true;
        movementState.setInt(DASH_USES_KEY, dash.nextUsedCount());
        movementState.setNumber(DASH_LAST_TICK_KEY, currentTick);
    }

    /** Server-authoritative extra-jump validation and impulse application. */
    private static void performExtraJump(ServerPlayerEntity player) {
        if (player.isRemoved() || !player.isAlive()) return;
        Vec3d velocity = player.getVelocity();
        SourceDynamicPropertyStore state = dynamicStore(player);
        long tick = player.getWorld().getTime();
        if (tick <= (long) state.getNumber(JUMP_LAST_TICK_KEY, -1.0D)) return;
        boolean falling = !player.isOnGround() && velocity.y < -0.08D;
        ExtraJumpImpulseCalculator.Result jump = ExtraJumpImpulseCalculator.resolve(
                activeOwnerKeys(player), Math.max(0, state.getInt(JUMP_USES_KEY, 0)),
                falling, player.getCommandTags().contains("arena:cursed_active"),
                velocity.x, velocity.z);
        if (!jump.allowed()) return;
        player.addVelocity(jump.impulseX(), jump.impulseY(), jump.impulseZ());
        player.velocityModified = true;
        state.setInt(JUMP_USES_KEY, jump.nextUsedCount());
        state.setNumber(JUMP_LAST_TICK_KEY, tick);
    }

    /** Executes the Bedrock death_mark.js self-damage pulse every 60 server ticks. */
    private static void applyArchaicArnoldDeathMark(ServerPlayerEntity player, long gameTime) {
        if (!player.isAlive()
                || !ArchaicArnoldCalculator.shouldPulse(activeOwnerKeys(player), gameTime)) return;
        var world = player.getWorld();
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        float damage = (float) ArchaicArnoldCalculator.damageForCurrentHealth(player.getHealth());
        player.damage(player.getDamageSources().outOfWorld(), damage);
        world.playSound(null, x, y, z, net.minecraft.sound.SoundEvents.ENTITY_WITHER_AMBIENT,
                net.minecraft.sound.SoundCategory.PLAYERS, ArchaicArnoldCalculator.SOUND_VOLUME,
                ArchaicArnoldCalculator.SOUND_PITCH);
        player.getServerWorld().spawnParticles(net.minecraft.particle.ParticleTypes.SOUL, x,
                y + ArchaicArnoldCalculator.PARTICLE_Y_OFFSET, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    private static void updatePersistentTimers(ServerPlayerEntity player, long gameTime) {
        SourceDynamicPropertyStore dynamic = dynamicStore(player);
        SourceCounterService.expireBloodEmblem(dynamic, gameTime, new SourceCounterService.ConsumerTagAccess() {
            @Override public void add(String tag) { player.addCommandTag(tag); }
            @Override public void remove(String tag) { player.removeCommandTag(tag); }
        });


        SourceCounterService.expireTimedCounters(dynamic, gameTime);
        SourceCounterService.expireMomentumCounter(dynamic, gameTime);
        SourceCounterService.expireBeltBreakerCounter(dynamic, gameTime);
    }

    private static void reconcilePassiveEffects(ServerPlayerEntity player) {
        List<AccessoryEffectService.EquippedAccessory> equipped = new ArrayList<>();
        TrinketsApi.getTrinketComponent(player).ifPresent(component -> collectEquipped(component, equipped));
        Set<String> runtimeOwnerKeys = AccessoryRuntimeData.collectRuntimeOwnerKeys(player.getCommandTags());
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

    private static void updatePlayer(ServerPlayerEntity player) {
        List<AccessoryEffectService.EquippedAccessory> equipped = new ArrayList<>();
        TrinketsApi.getTrinketComponent(player).ifPresent(component -> collectEquipped(component, equipped));
        Set<String> runtimeOwnerKeys = AccessoryRuntimeData.collectRuntimeOwnerKeys(player.getCommandTags());
        SourceDynamicPropertyStore dynamic = new TaggedSourceDynamicPropertyStore(player::getCommandTags, player::addCommandTag, player::removeCommandTag);
        long currentGameTick = player.getWorld().getTime();
        Set<String> activeOwnerKeys = AccessoryEffectService.collectActiveOwnerKeys(
                AccessoryRuntimeData.ACCESSORIES, equipped, runtimeOwnerKeys);
        long timeOfDay = Math.floorMod(player.getWorld().getTimeOfDay(), 24000L);
        boolean isNight = timeOfDay >= 13000 && timeOfDay <= 23000;
        SourceCounterService.updateNightCounter(
                dynamic,
                player.getCommandTags(),
                activeOwnerKeys.contains("arena:nights_devouring_mask_face"),
                player.isSleeping(),
                isNight,
                Math.floorMod(currentGameTick, 1200L) == 0,
                new SourceCounterService.ConsumerTagAccess() {
                    @Override public void add(String tag) { player.addCommandTag(tag); }
                    @Override public void remove(String tag) { player.removeCommandTag(tag); }
                }
        );
        SourceCounterService.resetUnequippedCounters(
                dynamic, activeOwnerKeys, player.getCommandTags(),
                new SourceCounterService.ConsumerTagAccess() {
                    @Override public void add(String tag) { player.addCommandTag(tag); }
                    @Override public void remove(String tag) { player.removeCommandTag(tag); }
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

    /** Executes the source-defined Conscious Star active charm on the logical server. */
    private static void performConsciousStar(ServerPlayerEntity player) {
        if (player.isRemoved() || !player.isAlive()) return;
        ItemStack mainHand = player.getStackInHand(Hand.MAIN_HAND);
        SourceDynamicPropertyStore state = dynamicStore(player);
        long tick = player.getWorld().getTime();
        ConsciousStarCalculator.Result activation = ConsciousStarCalculator.resolve(
                activeOwnerKeys(player), player.isSneaking(), !mainHand.isEmpty(),
                player.experienceLevel, tick,
                state.getNumber(ConsciousStarCalculator.COOLDOWN_KEY, 0.0D));
        if (!activation.allowed()) {
            if (activation.denial() == ConsciousStarCalculator.Denial.INSUFFICIENT_EXPERIENCE) {
                player.sendMessage(net.minecraft.text.Text.literal("Conscious Star requires 10 XP levels."), true);
            }
            return;
        }

        player.addExperienceLevels(-activation.experienceLevelCost());
        state.setNumber(ConsciousStarCalculator.COOLDOWN_KEY, activation.cooldownUntilTick());
        var world = player.getWorld();
        var damageSource = player.getDamageSources().indirectMagic(player, player);
        double range = ConsciousStarCalculator.MAXIMUM_TARGET_DISTANCE;
        for (var target : world.getOtherEntities(player, player.getBoundingBox().expand(range))) {
            if (target instanceof net.minecraft.entity.ItemEntity
                    || target instanceof net.minecraft.entity.ExperienceOrbEntity) continue;
            double distanceSquared = target.squaredDistanceTo(player);
            if (distanceSquared < ConsciousStarCalculator.MINIMUM_TARGET_DISTANCE
                    * ConsciousStarCalculator.MINIMUM_TARGET_DISTANCE
                    || distanceSquared > range * range) continue;

            double dx = target.getX() - player.getX();
            double dz = target.getZ() - player.getZ();
            double horizontalLength = Math.sqrt(dx * dx + dz * dz);
            double scale = horizontalLength < 1.0E-7D ? 0.0D : 1.0D / horizontalLength;
            target.damage(damageSource, (float) ConsciousStarCalculator.DAMAGE);
            target.addVelocity(
                    dx * scale * ConsciousStarCalculator.HORIZONTAL_KNOCKBACK,
                    ConsciousStarCalculator.VERTICAL_KNOCKBACK,
                    dz * scale * ConsciousStarCalculator.HORIZONTAL_KNOCKBACK);
        }
    }

    private static TaggedSourceDynamicPropertyStore dynamicStore(ServerPlayerEntity player) {
        return new TaggedSourceDynamicPropertyStore(
                player::getCommandTags, player::addCommandTag, player::removeCommandTag);
    }

    private static Set<String> activeOwnerKeys(ServerPlayerEntity player) {
        List<AccessoryEffectService.EquippedAccessory> equipped = new ArrayList<>();
        TrinketsApi.getTrinketComponent(player).ifPresent(component -> collectEquipped(component, equipped));
        Set<String> runtime = AccessoryRuntimeData.collectRuntimeOwnerKeys(player.getCommandTags());
        return AccessoryEffectService.collectActiveOwnerKeys(AccessoryRuntimeData.ACCESSORIES, equipped, runtime);
    }

    /** Applies original Bedrock active hit effects with finite source durations. */
    private static Map<String, ActiveEffectCalculator.ActiveEffect> calculateActiveHitEffects(ServerPlayerEntity attacker, String damageCause) {
        return ActiveEffectCalculator.calculate(
                AccessoryRuntimeData.ACTIVE_EFFECT_RULES,
                activeOwnerKeys(attacker),
                path -> {
                    if ("damageSource.cause".equals(path)) return damageCause;
                    if ("attacker.getComponent('minecraft:health').currentValue".equals(path)) return attacker.getHealth();
                    if ("attacker.dimension.id".equals(path)) return attacker.getWorld().getRegistryKey().getValue().toString();
                    throw new IllegalArgumentException("Unsupported source active-effect path: " + path);
                });
    }

    private static void applySourceHitEffects(ServerPlayerEntity attacker, LivingEntity target, String damageCause) {
        if (attacker == target) return;
        Map<String, ActiveEffectCalculator.ActiveEffect> effects = calculateActiveHitEffects(attacker, damageCause);
        for (ActiveEffectCalculator.ActiveEffect active : effects.values()) {
            int amplifier = Math.max(0, active.amplifierLevel() - 1);
            int duration = active.durationTicks();
            if ("freezing".equals(active.effectId())) {
                target.setFrozenTicks(Math.min(140, Math.max(target.getFrozenTicks(), duration)));
                continue;
            }
            Identifier id = parseEffectId(active.effectId());
            if (id == null) continue;
            RegistryEntry<StatusEffect> effect = Registries.STATUS_EFFECT.getEntry(id).orElse(null);
            if (effect == null) continue;
            target.addStatusEffect(new StatusEffectInstance(effect, duration, amplifier, false, true, true));
        }
    }
    private static void applyOffensiveStatusEffects(ServerPlayerEntity attacker, LivingEntity target,
                                                        SourceCounterService.OffensiveHitOutcome outcome) {
        if (attacker == target) return;
        if (outcome.demonMask()) target.setOnFireFor(10.0F);
        if (outcome.tripleEdged()) target.setOnFireFor(4.0F);
        else if (outcome.doubleEdged()) target.setOnFireFor(2.0F);
        if (outcome.cherrySword()) {
            for (TameableEntity ally : attacker.getWorld().getEntitiesByClass(
                    TameableEntity.class, attacker.getBoundingBox().expand(4.0), TameableEntity::isTamed)) {
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 180, 0));
            }
        }
    }

    private static SourceCounterService.OffensiveHitOutcome recordPlayerHit(ServerPlayerEntity player) {
        return SourceCounterService.resolvePlayerHit(
                dynamicStore(player),
                activeOwnerKeys(player),
                player.getCommandTags(),
                new SourceCounterService.ConsumerTagAccess() {
                    @Override public void add(String tag) { player.addCommandTag(tag); }
                    @Override public void remove(String tag) { player.removeCommandTag(tag); }
                }
        );
    }

    private static void applyKillAbilities(ServerPlayerEntity attacker, LivingEntity killedEntity) {
        awardKillExperience(attacker, killedEntity);
        KillAbilityCalculator.Outcome outcome = KillAbilityCalculator.calculate(
                activeOwnerKeys(attacker), killedEntity.getType().getSpawnGroup() == SpawnGroup.MONSTER,
                Set.of("minecraft:pillager", "minecraft:evoker", "minecraft:vindicator",
                        "minecraft:illusioner", "minecraft:ravager").contains(Registries.ENTITY_TYPE.getId(killedEntity.getType()).toString()),
                Registries.ENTITY_TYPE.getId(killedEntity.getType()).toString());
        for (KillAbilityCalculator.DropGrant drop : outcome.drops()) {
            Identifier itemId = Identifier.tryParse(drop.itemId());
            if (itemId == null || attacker.getRandom().nextFloat() >= drop.chance()) continue;
            var soulItem = Registries.ITEM.getOrEmpty(itemId).orElse(null);
            if (soulItem != null) killedEntity.dropStack(new ItemStack(soulItem));
        }
        for (KillAbilityCalculator.EffectGrant grant : outcome.effects()) {
            Identifier id = parseEffectId(grant.effectId());
            if (id == null) continue;
            RegistryEntry<StatusEffect> effect = Registries.STATUS_EFFECT.getEntry(id).orElse(null);
            if (effect != null) {
                attacker.addStatusEffect(new StatusEffectInstance(effect, grant.durationTicks(),
                        grant.amplifier(), false, true, true));
            }
        }
        if (outcome.regenerateNearbyNonMonsters()) {
            for (LivingEntity nearby : attacker.getWorld().getEntitiesByClass(
                    LivingEntity.class, attacker.getBoundingBox().expand(4.0D),
                    target -> target.getType().getSpawnGroup() != SpawnGroup.MONSTER
                            && target.squaredDistanceTo(attacker) <= 16.0D)) {
                nearby.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 140, 0,
                        false, true, true));
            }
        }
        if (outcome.buryNearbyMonsters()) {
            for (LivingEntity nearby : killedEntity.getWorld().getEntitiesByClass(
                    LivingEntity.class, killedEntity.getBoundingBox().expand(2.0D),
                    target -> target != killedEntity
                            && target.getType().getSpawnGroup() == SpawnGroup.MONSTER
                            && target.squaredDistanceTo(killedEntity) <= 4.0D)) {
                nearby.teleport(nearby.getX(), nearby.getY() - 2.0D, nearby.getZ(), false);
            }
        }
        if (outcome.activateSkullKill()) attacker.addCommandTag("skull_kill");
        if (outcome.activateBloodEmblem()) {
            SourceCounterService.activateBloodEmblem(dynamicStore(attacker), attacker.getWorld().getTime(),
                    new SourceCounterService.ConsumerTagAccess() {
                        @Override public void add(String tag) { attacker.addCommandTag(tag); }
                        @Override public void remove(String tag) { attacker.removeCommandTag(tag); }
                    });
        }
    }

    private static void awardKillExperience(ServerPlayerEntity attacker, LivingEntity killedEntity) {
        if (attacker.getCommandTags().contains("arena:cursed_active")) return;
        Set<String> owners = activeOwnerKeys(attacker);
        String entityId = Registries.ENTITY_TYPE.getId(killedEntity.getType()).toString();
        boolean boss = KillExperienceCalculator.isBossEntityType(entityId);
        boolean brute = KillExperienceCalculator.isBruteEntityType(entityId);
        boolean special = KillExperienceCalculator.isSpecialEntityType(entityId);
        boolean normalMob = killedEntity.getType().getSpawnGroup() == SpawnGroup.MONSTER;
        boolean passive = killedEntity instanceof MobEntity && !normalMob;
        boolean baby = killedEntity.isBaby();
        boolean undead = killedEntity.getType().isIn(net.minecraft.registry.tag.EntityTypeTags.UNDEAD);
        double bonus = KillExperienceCalculator.calculateBonus(
                owners, passive, baby, undead, normalMob, special, brute, boss);
        int points = SourceCounterService.accrueExperienceBonus(dynamicStore(attacker), bonus);
        if (points > 0) attacker.addExperience(points);
    }

    private static void recordPlayerKill(ServerPlayerEntity player) {
        Set<String> owners = activeOwnerKeys(player);
        String mainHandId = Registries.ITEM.getId(player.getMainHandStack().getItem()).toString();
        SourceCounterService.onPlayerKill(
                dynamicStore(player), owners,
                mainHandId.equals(SourceCounterService.FALLEN_SCYTHE_JAVA_ITEM_ID),
                player.getWorld().getTime()
        );
    }

    /** Source-backed retaliation effects granted by accessories on the victim. */
    private static void applyVictimHitEffects(ServerPlayerEntity victim, boolean attackerPresent) {
        VictimHitAbilityCalculator.Outcome abilities =
                VictimHitAbilityCalculator.calculate(activeOwnerKeys(victim), attackerPresent);
        if (abilities.grantSpeedToVictim()) {
            Identifier speedId = parseEffectId("speed");
            RegistryEntry<StatusEffect> speed = speedId == null ? null : Registries.STATUS_EFFECT.getEntry(speedId).orElse(null);
            if (speed != null) victim.addStatusEffect(new StatusEffectInstance(speed, 120, 1, false, false, true));
        }
        if (abilities.grantHealthBoost()) {
            victim.addStatusEffect(new StatusEffectInstance(StatusEffects.HEALTH_BOOST, 330, 1, false, false, true));
        }
        if (!abilities.igniteNearbyEntities() && !abilities.applyFrozenShieldSlow()
                && !abilities.applyEndOfTimeSlow() && !abilities.applySculkBeltAura()) return;
        for (LivingEntity nearby : victim.getWorld().getEntitiesByClass(
                LivingEntity.class, victim.getBoundingBox().expand(5.0D),
                target -> target != victim && !(target instanceof Npc)
                            && target.squaredDistanceTo(victim) >= 1.0D
                            && target.squaredDistanceTo(victim) <= 25.0D)) {
            if (abilities.igniteNearbyEntities()) nearby.setOnFireFor(4.0F);
            if (abilities.applyFrozenShieldSlow()) {
                nearby.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 180, 1, false, true, true));
            }
            if (abilities.applyEndOfTimeSlow()) {
                nearby.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 1, false, true, true));
            }
            if (abilities.applySculkBeltAura()) {
                boolean isPlayer = nearby instanceof ServerPlayerEntity;
                boolean isTamed = nearby instanceof TameableEntity tameable && tameable.isTamed();
                boolean isMonster = nearby.getType().getSpawnGroup() == SpawnGroup.MONSTER;
                if (isPlayer || isTamed) {
                    nearby.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 150, 0, false, true, true));
                }
                if (nearby instanceof ServerPlayerEntity nearbyPlayer) {
                    nearbyPlayer.addExperience(-20);
                    victim.addExperience(-20);
                }
                if (isMonster) {
                    nearby.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 200, 0, false, true, true));
                    nearby.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 200, 0, false, true, true));
                }
            }
        }
    }

    private static void applyRetaliatoryHitEffects(ServerPlayerEntity victim, LivingEntity attacker) {
        Set<String> ownerKeys = activeOwnerKeys(victim);
        if (VictimHitAbilityCalculator.calculate(ownerKeys).igniteAttacker()) attacker.setOnFireFor(5.0F);
        Map<String, ActiveEffectCalculator.ActiveEffect> effects = ActiveEffectCalculator.calculate(
                AccessoryRuntimeData.RETALIATORY_EFFECT_RULES, ownerKeys, path -> null);
        for (ActiveEffectCalculator.ActiveEffect active : effects.values()) {
            Identifier id = parseEffectId(active.effectId());
            if (id == null) continue;
            RegistryEntry<StatusEffect> effect = Registries.STATUS_EFFECT.getEntry(id).orElse(null);
            if (effect == null) continue;
            attacker.addStatusEffect(new StatusEffectInstance(effect, active.durationTicks(),
                    Math.max(0, active.amplifierLevel() - 1), false, false, true));
        }
    }
    private static void applySacredSkullCritical(ServerPlayerEntity attacker, LivingEntity target, double baseDamage) {
        String heldItemId = Registries.ITEM.getId(attacker.getMainHandStack().getItem()).toString();
        if (attacker == target || baseDamage <= 0.0D
                || attacker.getCommandTags().contains("arena:cursed_active")
                || java.util.Set.of("minecraft:wind_charge", "minecraft:egg", "minecraft:brown_egg",
                        "minecraft:blue_egg", "minecraft:snowball", "minecraft:ice_ball").contains(heldItemId)
                || !attacker.getCommandTags().contains("skull_kill")) return;
        int roll = java.util.concurrent.ThreadLocalRandom.current().nextInt(1, 101);
        SacredSkullCalculator.OffensiveOutcome outcome = SacredSkullCalculator.offensive(true, roll);
        if (!outcome.consumeStoredCharge()) return;
        attacker.removeCommandTag("skull_kill");
        APPLYING_SPIKES.set(true);
        try {
            target.damage(attacker.getDamageSources().playerAttack(attacker), (float) baseDamage);
        } finally {
            APPLYING_SPIKES.set(false);
        }
    }

    private static void applySacredSkullRetaliation(ServerPlayerEntity victim, LivingEntity attacker,
            double incomingDamage, boolean directAttacker, boolean deferUntilAfterDamage) {
        if (attacker == victim || incomingDamage <= 0.0D
                || !victim.getCommandTags().contains("skull_kill")) return;
        int roll = java.util.concurrent.ThreadLocalRandom.current().nextInt(1, 101);
        if (!SacredSkullCalculator.defensive(true, directAttacker, roll)) return;
        Runnable retaliation = () -> {
            if (!victim.isAlive() || !attacker.isAlive()) return;
            APPLYING_SPIKES.set(true);
            try {
                victim.heal((float) incomingDamage);
                attacker.damage(victim.getDamageSources().magic(), (float) incomingDamage);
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
            ServerPlayerEntity player, double incomingDamage, String sourceName,
            boolean projectileSource, double healthBeforeDamage, double healthAfterDamage) {
        if (!(incomingDamage > 0.0D) || !Double.isFinite(incomingDamage)) return false;
        Set<String> owners = activeOwnerKeys(player);
        List<String> armorSourceIds = List.of(
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                        Registries.ITEM.getId(player.getEquippedStack(EquipmentSlot.HEAD).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                        Registries.ITEM.getId(player.getEquippedStack(EquipmentSlot.CHEST).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                        Registries.ITEM.getId(player.getEquippedStack(EquipmentSlot.LEGS).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                        Registries.ITEM.getId(player.getEquippedStack(EquipmentSlot.FEET).getItem()).toString()));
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

    private static void teleportPlayerEvasion(ServerPlayerEntity player) {
        if (player.isRemoved() || !player.isAlive()) return;
        var world = player.getServerWorld();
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
            BlockPos below = target.down();
            if (!world.isInBuildLimit(target) || !world.isInBuildLimit(target.up())
                    || !world.isInBuildLimit(below)
                    || !world.isChunkLoaded(target.getX() >> 4, target.getZ() >> 4)) continue;
            if (!world.getBlockState(target).isOf(net.minecraft.block.Blocks.AIR)
                    || world.getBlockState(below).isOf(net.minecraft.block.Blocks.AIR)) continue;
            var destinationBox = player.getBoundingBox().offset(
                    candidate.destinationX() - player.getX(),
                    candidate.destinationY() - player.getY(),
                    candidate.destinationZ() - player.getZ());
            if (!world.isSpaceEmpty(player, destinationBox)) continue;
            player.teleport(world, candidate.destinationX(), candidate.destinationY(), candidate.destinationZ(),
                    player.getYaw(), player.getPitch());
            world.spawnParticles(net.minecraft.particle.ParticleTypes.PORTAL,
                    originX, originY + player.getHeight() * 0.5D, originZ,
                    24, 0.35D, 0.45D, 0.35D, 0.2D);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sound.SoundEvents.ENTITY_ENDERMAN_TELEPORT,
                    net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
            return;
        }
    }

    private static void teleportPlayerFromFire(ServerPlayerEntity player) {
        if (player.isRemoved() || !player.isAlive()) return;
        var world = player.getServerWorld();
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
            if (!world.isInBuildLimit(target) || !world.isInBuildLimit(target.up())
                    || !world.isChunkLoaded(target.getX() >> 4, target.getZ() >> 4)) continue;
            if (!world.getBlockState(target).isOf(net.minecraft.block.Blocks.WATER)
                    || !world.getBlockState(target.up()).isOf(net.minecraft.block.Blocks.AIR)) continue;
            player.teleport(world, candidate.destinationX(), candidate.destinationY(), candidate.destinationZ(),
                    player.getYaw(), player.getPitch());
            world.spawnParticles(net.minecraft.particle.ParticleTypes.PORTAL,
                    originX, originY + player.getHeight() * 0.5D, originZ,
                    24, 0.35D, 0.45D, 0.35D, 0.2D);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sound.SoundEvents.ENTITY_ENDERMAN_TELEPORT,
                    net.minecraft.sound.SoundCategory.PLAYERS, 1.0F, 1.0F);
            return;
        }
    }

    private static void applyReflectiveSpikes(ServerPlayerEntity victim, LivingEntity attacker,
            double incomingDamage, boolean entityAttackOrProjectile, boolean deferEffectsUntilAfterDamage) {
        Set<String> owners = activeOwnerKeys(victim);
        int counterDamage = SourceCounterService.onPlayerDamaged(
                dynamicStore(victim), owners, attacker != null && attacker != victim);
        boolean shrinkImpressionsReady = SourceCounterService.onShrinkImpressionsHit(
                dynamicStore(victim), owners, attacker != null);
        String mainHandId = AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                Registries.ITEM.getId(victim.getMainHandStack().getItem()).toString());
        String feetItemId = AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES,
                Registries.ITEM.getId(victim.getEquippedStack(EquipmentSlot.FEET).getItem()).toString());
        RetaliationCalculator.DamageOutcome outcome = RetaliationCalculator.calculate(
                incomingDamage, owners, mainHandId, feetItemId, victim.isSneaking(), entityAttackOrProjectile);
        List<String> armorSourceIds = List.of(
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES, Registries.ITEM.getId(victim.getEquippedStack(EquipmentSlot.HEAD).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES, Registries.ITEM.getId(victim.getEquippedStack(EquipmentSlot.CHEST).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES, Registries.ITEM.getId(victim.getEquippedStack(EquipmentSlot.LEGS).getItem()).toString()),
                AccessoryEffectService.resolveSourceIdentifier(AccessoryRuntimeData.ACCESSORIES, Registries.ITEM.getId(victim.getEquippedStack(EquipmentSlot.FEET).getItem()).toString()));
        ArmorSetRetaliationCalculator.Outcome armorOutcome = ArmorSetRetaliationCalculator.calculate(
                incomingDamage, armorSourceIds, owners, attacker instanceof Monster);
        AttackerFamilyRetaliationCalculator.Outcome familyOutcome =
                AttackerFamilyRetaliationCalculator.calculate(owners,
                        attacker != null && attacker.getType().isIn(EntityTypeTags.UNDEAD),
                        attacker instanceof PlayerEntity);
        boolean offhandIsShield = Registries.ITEM.getId(victim.getOffHandStack().getItem()).toString().equals("minecraft:shield");
        int blessedShieldRoll = owners.contains("arena:archaic_blessed_shield_archaiccharm")
                ? victim.getRandom().nextInt(100) + 1 : 0;
        int hemlockShieldRoll = owners.contains("arena:archaic_hemlock_shield_archaiccharm")
                ? victim.getRandom().nextInt(100) + 1 : 0;
        int bedrockAmuletRoll = owners.contains("g:bedrock_amulet_amulet")
                ? victim.getRandom().nextInt(100) + 1 : 0;
        int cursedShieldRoll = attacker instanceof PlayerEntity
                && owners.contains("arena:cursed_shield_archaiccharm")
                ? victim.getRandom().nextInt(100) + 1 : 0;
        RandomShieldRetaliationCalculator.Outcome randomShieldOutcome =
                RandomShieldRetaliationCalculator.calculate(
                        owners, offhandIsShield, attacker instanceof PlayerEntity,
                        blessedShieldRoll, hemlockShieldRoll, bedrockAmuletRoll, cursedShieldRoll);

        Runnable applySourceEffects = () -> {
            if (outcome.healingAmount() > 0.0D && victim.isAlive()) {
                victim.heal((float) outcome.healingAmount());
            }
            if (shrinkImpressionsReady && victim.isAlive()) {
                victim.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 80, 1, false, false, true));
            }
            if (armorOutcome.bonusExperience() > 0) {
                victim.addExperience(armorOutcome.bonusExperience());
            }
            if (attacker != null && armorOutcome.attackerFireSeconds() > 0) {
                attacker.setOnFireFor(armorOutcome.attackerFireSeconds());
            }
            if (attacker != null) {
                for (int seconds : familyOutcome.fireDurations()) {
                    attacker.setOnFireFor(seconds);
                }
            }
            if (attacker != null && randomShieldOutcome.attackerSlownessTicks() > 0) {
                attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,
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
            attacker.damage(victim.getDamageSources().playerAttack(victim), (float) reflectedDamage);
        } finally {
            APPLYING_SPIKES.set(false);
        }
    }

    private static void recordBlockBreak(ServerPlayerEntity player) {
        Set<String> owners = activeOwnerKeys(player);
        TaggedSourceDynamicPropertyStore store = dynamicStore(player);
        long gameTime = player.getWorld().getTime();
        if (owners.contains("arena:tool_belt_body") && SourceCounterService.onBlockBroken(store, gameTime)) {
            repairEquippedEquipment(player, true);
        }
        SourceCounterService.onMomentumBlockBroken(store, owners, gameTime);
    }

    private static void collectEquipped(
            TrinketComponent component,
            List<AccessoryEffectService.EquippedAccessory> equipped
    ) {
        for (Pair<SlotReference, ItemStack> pair : component.getAllEquipped()) {
            SlotReference reference = pair.getLeft();
            String group = reference.inventory().getSlotType().getGroup();
            if (!"archaism".equals(group)) continue;
            String slot = reference.inventory().getSlotType().getName();
            String itemId = Registries.ITEM.getId(pair.getRight().getItem()).toString();
            equipped.add(new AccessoryEffectService.EquippedAccessory(itemId, group + "/" + slot));
        }
    }


    /** Applies source static stats as transient vanilla attribute modifiers. */
    private static void applyAccessoryAttributes(ServerPlayerEntity player,
            List<AccessoryEffectService.EquippedAccessory> equipped) {
        var definitions = AccessoryEffectService.resolveEquippedDefinitions(AccessoryRuntimeData.ACCESSORIES, equipped);
        var stats = AccessoryStats.calculate(definitions, player.getCommandTags().contains("rush_of_fear_on"));
        var deltas = AccessoryAttributeProjection.from(stats);
        applyAttributeModifier(player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH),
                Identifier.of("archaism_trinkets", "accessory_max_health"), deltas.maxHealth());
        applyAttributeModifier(player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE),
                Identifier.of("archaism_trinkets", "accessory_attack_damage"), deltas.attackDamage());
        applyAttributeModifier(player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED),
                Identifier.of("archaism_trinkets", "accessory_movement_speed"), deltas.movementSpeed());
        // Removing a health bonus must not leave current health above the new maximum.
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void applyAttributeModifier(EntityAttributeInstance instance, Identifier id, double amount) {
        if (instance == null) return;
        EntityAttributeModifier current = instance.getModifier(id);
        if (current != null && Math.abs(current.value() - amount) < 1.0e-9) return;
        instance.removeModifier(id);
        if (Math.abs(amount) > 1.0e-9) {
            instance.addTemporaryModifier(new EntityAttributeModifier(id, amount, EntityAttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void repairEquippedEquipment(ServerPlayerEntity player, boolean includeArmorAndOffhand) {
        repairSlot(player, EquipmentSlot.MAINHAND);
        if (!includeArmorAndOffhand) return;
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.OFFHAND
        }) {
            repairSlot(player, slot);
        }
    }

    private static void repairSlot(ServerPlayerEntity player, EquipmentSlot slot) {
        ItemStack stack = player.getEquippedStack(slot);
        if (!stack.isEmpty() && stack.isDamageable() && stack.getDamage() > 0) {
            stack.setDamage(stack.getDamage() - 1);
        }
    }

    private static SourceConditionContext createContext(ServerPlayerEntity player) {
        BlockPos feet = player.getBlockPos();
        BlockPos below = feet.down();
        BlockPos head = feet.up();
        Vec3d velocity = player.getVelocity();
        ItemStack mainHand = player.getMainHandStack();
        ItemStack offHand = player.getOffHandStack();
        ItemStack headItem = player.getEquippedStack(EquipmentSlot.HEAD);
        ItemStack chestItem = player.getEquippedStack(EquipmentSlot.CHEST);
        ItemStack legsItem = player.getEquippedStack(EquipmentSlot.LEGS);
        ItemStack feetItem = player.getEquippedStack(EquipmentSlot.FEET);

        return SourceConditionContext.builder()
                .put("player.dimension.id", player.getWorld().getRegistryKey().getValue().toString())
                .put("belowBlock?.typeId", blockId(player.getWorld().getBlockState(below).getBlock()))
                .put("feetBlock?.typeId", blockId(player.getWorld().getBlockState(feet).getBlock()))
                .put("headBlock.typeId", blockId(player.getWorld().getBlockState(head).getBlock()))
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
                .put("player.isSneaking", player.isSneaking())
                .put("player.isFalling", !player.isOnGround() && velocity.y < -0.08)
                .put("player.level", (double) player.experienceLevel)
                .put("world.getTimeOfDay()", (double) Math.floorMod(player.getWorld().getTimeOfDay(), 24000L))
                .put("player.getVelocity().x", velocity.x)
                .put("player.getVelocity().y", velocity.y)
                .put("player.getVelocity().z", velocity.z)
                .build();
    }

    private static Object resolveSourcePath(String path, SourceConditionContext context, ServerPlayerEntity player, SourceDynamicPropertyStore dynamic) {
        if (path.startsWith("player.hasTag(")) {
            String tag = quotedArgument(path);
            return tag != null && player.getCommandTags().contains(tag);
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
        return Registries.BLOCK.getId(block).toString();
    }

    private static String itemId(ItemStack stack) {
        return stack.isEmpty() ? "minecraft:air" : Registries.ITEM.getId(stack.getItem()).toString();
    }

    private static void applyEffects(
            ServerPlayerEntity player,
            Map<String, PassiveEffectCalculator.ActiveEffect> effects
    ) {
        long currentTick = player.getWorld().getTime();
        Set<String> desiredEffectIds = new HashSet<>();
        for (PassiveEffectCalculator.ActiveEffect active : effects.values()) {
            Identifier id = parseEffectId(active.effectId());
            if (id == null) continue;
            RegistryEntry<StatusEffect> effect = Registries.STATUS_EFFECT.getEntry(id).orElse(null);
            if (effect == null) continue;

            String effectId = id.toString();
            int amplifier = Math.max(0, active.amplifierLevel() - 1);
            desiredEffectIds.add(effectId);

            ManagedStatusEffectOwnership.Ownership ownership =
                    ManagedStatusEffectOwnership.find(player.getCommandTags(), effectId).orElse(null);
            StatusEffectInstance current = player.getStatusEffect(effect);
            if (ownership == null) {
                ownership = current == null
                        ? new ManagedStatusEffectOwnership.Ownership(
                                effectId, false, -1, 0, false, false, false, currentTick, amplifier)
                        : new ManagedStatusEffectOwnership.Ownership(
                                effectId, true, current.getAmplifier(), current.getDuration(),
                                current.isAmbient(), current.shouldShowParticles(), current.shouldShowIcon(),
                                currentTick, amplifier);
                player.addCommandTag(ManagedStatusEffectOwnership.encode(ownership));
            } else if (ownership.appliedAmplifier() != amplifier) {
                player.removeCommandTag(ManagedStatusEffectOwnership.encode(ownership));
                ownership = ownership.withAppliedAmplifier(amplifier);
                player.addCommandTag(ManagedStatusEffectOwnership.encode(ownership));
            }

            current = player.getStatusEffect(effect);
            if (current == null || current.getDuration() != -1 || current.getAmplifier() != amplifier
                    || current.isAmbient() || current.shouldShowParticles() || current.shouldShowIcon()) {
                player.removeStatusEffect(effect);
                player.addStatusEffect(new StatusEffectInstance(effect, -1, amplifier, false, false, false));
            }
        }

        for (ManagedStatusEffectOwnership.Ownership ownership
                : ManagedStatusEffectOwnership.readAll(player.getCommandTags())) {
            if (desiredEffectIds.contains(ownership.effectId())) continue;
            Identifier id = parseEffectId(ownership.effectId());
            if (id != null) {
                RegistryEntry<StatusEffect> effect = Registries.STATUS_EFFECT.getEntry(id).orElse(null);
                if (effect != null) {
                    StatusEffectInstance current = player.getStatusEffect(effect);
                    if (current != null && current.getDuration() == -1
                            && current.getAmplifier() == ownership.appliedAmplifier()
                            && !current.isAmbient() && !current.shouldShowParticles() && !current.shouldShowIcon()) {
                        player.removeStatusEffect(effect);
                        if (ownership.hadPreviousEffect()) {
                            int remaining = ManagedStatusEffectOwnership.remainingPreviousDuration(ownership, currentTick);
                            if (remaining == -1 || remaining > 0) {
                                player.addStatusEffect(new StatusEffectInstance(
                                        effect, remaining, ownership.previousAmplifier(),
                                        ownership.previousAmbient(), ownership.previousShowParticles(),
                                        ownership.previousShowIcon()));
                            }
                        }
                    }
                }
            }
            player.removeCommandTag(ManagedStatusEffectOwnership.encode(ownership));
        }
    }

    private static Identifier parseEffectId(String value) {
        String namespaced = value.indexOf(':') >= 0 ? value : "minecraft:" + value;
        return Identifier.tryParse(namespaced);
    }
}
