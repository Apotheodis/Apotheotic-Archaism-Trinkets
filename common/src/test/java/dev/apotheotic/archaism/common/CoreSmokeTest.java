                || !calamityMode.abilityId().equals("summon_knight")
                || calamityMode.kind() != StaffAbilityCalculator.Kind.SUMMON_CALAMITY_SKELETONS
                || calamityMode.baseCooldownTicks() != 2400 || calamityMode.delayTicks() != 15
                || StaffAbilityCalculator.modeBySourceId(22) != calamityMode
                || angelMode == null || angelMode.sourceModeId() != 23
                || !angelMode.abilityId().equals("summon_angels")
                || angelMode.kind() != StaffAbilityCalculator.Kind.SUMMON_ANGELIC_VEXES
                || angelMode.baseCooldownTicks() != 1600 || angelMode.delayTicks() != 15
                || StaffAbilityCalculator.modeBySourceId(23) != angelMode
                || StaffSummonCalculator.summonCount(2, 0, 0) != 2
                || StaffSummonCalculator.summonCount(2, 3, 4) != 1
                || StaffSummonCalculator.summonCount(2, 3, 5) != 0) {
            throw new AssertionError("Calamity/Angelic summon gates, metadata or shared capacity changed");
        }

        StaffSummonCalculator.Bonuses summonBonuses = StaffSummonCalculator.calculateBonuses(
                Set.of("arena:celestial_emblem_amulet", "arena:haunted_ring_ring",
                        "arena:summoner_wand_amulet", "arena:overflowing_core_charm"),
                Set.of("arena:hades_chestplate", "arena:witch_hat", "arena:mage_boots"),
                "arena:marble_staff");
        if (summonBonuses.summonCount() != 3
                || summonBonuses.meleeDamage() != 2
                || summonBonuses.rangedAttackBonus() != 3
                || summonBonuses.health() != 12
                || StaffSummonCalculator.availableSlots(3, 2, 4) != 1
                || StaffSummonCalculator.summonCount(3, 2, 4) != 1
                || StaffSummonCalculator.summonCount(3, 2, 5) != 0) {
            throw new AssertionError("Vex summon cap or source-derived equipment bonuses changed");
        }
        List<StaffSummonCalculator.SummonPosition> vexRing =
                StaffSummonCalculator.ring(0.0D, 1.0D, 3);
        if (vexRing.size() != 3
                || Math.abs(vexRing.get(0).x()) > 1.0E-9D
                || Math.abs(vexRing.get(0).z() - 2.5D) > 1.0E-9D
                || Math.abs(vexRing.get(0).y() - 1.2D) > 1.0E-9D) {
            throw new AssertionError("Vex summons must use the source 2.5-block radial formation and 1.2-block vertical offset");
        }
        List<StaffFangPattern.FangPosition> circleFangs = StaffFangPattern.circle(0.0D, 1.0D);
        if (circleFangs.size() != 8
                || Math.abs(circleFangs.get(0).x()) > 1.0E-9D
                || Math.abs(circleFangs.get(0).z() - 2.0D) > 1.0E-9D